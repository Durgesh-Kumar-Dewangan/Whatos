package com.example.domain.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.nio.charset.StandardCharsets

enum class ByokProtocol {
    GEMINI,
    OPENAI_COMPATIBLE,
    ANTHROPIC
}

data class ByokRequest(
    val providerId: String,
    val protocol: ByokProtocol,
    val baseUrl: String,
    val apiKey: String,
    val model: String,
    val systemPrompt: String,
    val userPrompt: String,
    val maxTokens: Int = 512,
    val temperature: Double = 0.2
)

sealed class ByokResponse {
    data class Success(
        val text: String,
        val modelUsed: String,
        val latencyMs: Long
    ) : ByokResponse()

    data class Failure(
        val httpCode: Int?,
        val message: String,
        val latencyMs: Long
    ) : ByokResponse()
}

/**
 * Pure HTTPS client for user-supplied (BYOK) AI provider endpoints.
 * Zero credentials are hardcoded or logged; every error string strips the caller's key.
 */
object ByokProviderClient {
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 35_000

    fun validateHttpsBaseUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isBlank()) return "Base URL cannot be empty."
        if (trimmed.any { it.isWhitespace() || it.isISOControl() }) {
            return "Base URL contains invalid whitespace or control characters."
        }
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return "Invalid URL format."
        if (!uri.scheme.equals("https", ignoreCase = true)) {
            return "Only secure https:// endpoints are allowed for API keys."
        }
        if (uri.host.isNullOrBlank()) {
            return "Base URL must include a valid domain host."
        }
        return null
    }

    fun buildEndpointUrl(request: ByokRequest): String {
        val cleanBase = request.baseUrl.trim().trimEnd('/')
        val cleanModel = request.model.trim()
        return when (request.protocol) {
            ByokProtocol.GEMINI -> {
                if (cleanBase.contains(":generateContent")) cleanBase
                else "$cleanBase/models/$cleanModel:generateContent"
            }
            ByokProtocol.ANTHROPIC -> {
                if (cleanBase.endsWith("/messages")) cleanBase
                else "$cleanBase/messages"
            }
            ByokProtocol.OPENAI_COMPATIBLE -> {
                if (cleanBase.endsWith("/chat/completions")) cleanBase
                else "$cleanBase/chat/completions"
            }
        }
    }

    fun buildRequestBody(request: ByokRequest): String = when (request.protocol) {
        ByokProtocol.GEMINI -> JSONObject().apply {
            if (request.systemPrompt.isNotBlank()) {
                put(
                    "systemInstruction",
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", request.systemPrompt))
                    )
                )
            }
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().put(JSONObject().put("text", request.userPrompt)))
                    }
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", request.temperature)
                    put("maxOutputTokens", request.maxTokens)
                }
            )
        }.toString()

        ByokProtocol.ANTHROPIC -> JSONObject().apply {
            put("model", request.model.trim())
            put("max_tokens", request.maxTokens)
            if (request.systemPrompt.isNotBlank()) {
                put("system", request.systemPrompt)
            }
            put(
                "messages",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("content", request.userPrompt)
                    }
                )
            )
        }.toString()

        ByokProtocol.OPENAI_COMPATIBLE -> JSONObject().apply {
            put("model", request.model.trim())
            put("max_tokens", request.maxTokens)
            put("temperature", request.temperature)
            val msgs = JSONArray()
            if (request.systemPrompt.isNotBlank()) {
                msgs.put(JSONObject().put("role", "system").put("content", request.systemPrompt))
            }
            msgs.put(JSONObject().put("role", "user").put("content", request.userPrompt))
            put("messages", msgs)
        }.toString()
    }

    fun extractResponseText(protocol: ByokProtocol, rawJson: String): String? {
        return runCatching {
            val root = JSONObject(rawJson)
            when (protocol) {
                ByokProtocol.GEMINI -> {
                    val candidates = root.optJSONArray("candidates") ?: return null
                    if (candidates.length() == 0) return null
                    val parts = candidates.getJSONObject(0)
                        .optJSONObject("content")
                        ?.optJSONArray("parts") ?: return null
                    buildString {
                        for (i in 0 until parts.length()) {
                            val t = parts.optJSONObject(i)?.optString("text").orEmpty()
                            if (t.isNotEmpty()) append(t)
                        }
                    }.trim().ifBlank { null }
                }
                ByokProtocol.ANTHROPIC -> {
                    val content = root.optJSONArray("content") ?: return null
                    buildString {
                        for (i in 0 until content.length()) {
                            val block = content.optJSONObject(i)
                            if (block?.optString("type") == "text") {
                                append(block.optString("text"))
                            }
                        }
                    }.trim().ifBlank { null }
                }
                ByokProtocol.OPENAI_COMPATIBLE -> {
                    val choices = root.optJSONArray("choices") ?: return null
                    if (choices.length() == 0) return null
                    val message = choices.getJSONObject(0).optJSONObject("message")
                    message?.optString("content")?.trim()?.ifBlank { null }
                        ?: choices.getJSONObject(0).optString("text").trim().ifBlank { null }
                }
            }
        }.getOrNull()
    }

    fun extractErrorMessage(rawBody: String, httpCode: Int): String {
        val parsed = runCatching {
            val root = JSONObject(rawBody)
            when {
                root.has("error") -> {
                    val err = root.get("error")
                    if (err is JSONObject) err.optString("message").ifBlank { err.optString("type") }
                    else err.toString()
                }
                root.has("message") -> root.optString("message")
                else -> ""
            }
        }.getOrDefault("").trim()
        val statusHint = when (httpCode) {
            400 -> "Bad request or unsupported model"
            401 -> "Invalid or unauthorized API key"
            403 -> "Access denied — check API key permissions or billing"
            404 -> "Endpoint or model name not found"
            429 -> "Rate limit or quota exceeded"
            in 500..599 -> "Provider server error"
            else -> "HTTP $httpCode error"
        }
        return if (parsed.isNotBlank()) "HTTP $httpCode: ${parsed.take(180)}" else "HTTP $httpCode: $statusHint"
    }

    suspend fun complete(request: ByokRequest): ByokResponse = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        val urlError = validateHttpsBaseUrl(request.baseUrl)
        if (urlError != null) {
            return@withContext ByokResponse.Failure(null, urlError, 1L)
        }
        if (request.apiKey.isBlank()) {
            return@withContext ByokResponse.Failure(null, "No API key configured for this provider.", 1L)
        }
        if (request.model.isBlank()) {
            return@withContext ByokResponse.Failure(null, "Model name cannot be empty.", 1L)
        }

        val endpoint = buildEndpointUrl(request)
        val payload = buildRequestBody(request)
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doInput = true
                doOutput = true
                useCaches = false
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
                when (request.protocol) {
                    ByokProtocol.GEMINI -> {
                        setRequestProperty("x-goog-api-key", request.apiKey.trim())
                    }
                    ByokProtocol.ANTHROPIC -> {
                        setRequestProperty("x-api-key", request.apiKey.trim())
                        setRequestProperty("anthropic-version", "2023-06-01")
                    }
                    ByokProtocol.OPENAI_COMPATIBLE -> {
                        setRequestProperty("Authorization", "Bearer ${request.apiKey.trim()}")
                        if (request.providerId == "openrouter_proxy") {
                            setRequestProperty("X-Title", "WhatsApp AI Assistant")
                        }
                    }
                }
            }

            conn.outputStream.use { os ->
                os.write(payload.toByteArray(StandardCharsets.UTF_8))
                os.flush()
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.use { input ->
                BufferedReader(InputStreamReader(input, StandardCharsets.UTF_8)).readText()
            }.orEmpty()

            val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            if (code in 200..299) {
                val text = extractResponseText(request.protocol, body)
                if (text.isNullOrBlank()) {
                    ByokResponse.Failure(code, "Provider returned an empty response.", elapsed)
                } else {
                    ByokResponse.Success(text = text, modelUsed = request.model.trim(), latencyMs = elapsed)
                }
            } else {
                val safeMsg = scrubSecret(extractErrorMessage(body, code), request.apiKey)
                ByokResponse.Failure(code, safeMsg, elapsed)
            }
        } catch (ex: Exception) {
            val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            val rawMsg = ex.localizedMessage ?: ex.javaClass.simpleName
            val safeMsg = scrubSecret("Network request failed: $rawMsg", request.apiKey)
            ByokResponse.Failure(null, safeMsg, elapsed)
        } finally {
            conn?.disconnect()
        }
    }

    private fun scrubSecret(text: String, secret: String): String {
        val trimmed = secret.trim()
        return if (trimmed.length >= 4) text.replace(trimmed, "[REDACTED]") else text
    }
}
