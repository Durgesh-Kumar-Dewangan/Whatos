package com.example.security

object PrivacyRedactor {

    private val otpRegex = Regex(
        "(?i)\\b(?:otp|verification code|security code|passcode|pin|code)\\b[^0-9]{0,16}(\\d{4,8})\\b"
    )
    private val standaloneOtpRegex = Regex(
        "(?i)(?:is|use|enter)\\s+(\\d{4,8})\\b(?=.*\\b(?:otp|verify|login|password|code)\\b)"
    )
    private val passwordRegex = Regex(
        "(?i)\\b(?:password|pass|pwd|secret)\\s*[:=is]+\\s*(\\S{4,})"
    )
    private val bearerTokenRegex = Regex(
        "(?i)(?:bearer\\s+[a-z0-9\\-._~+/]+=*|eyJ[a-zA-Z0-9_-]{10,}\\.[a-zA-Z0-9_-]{10,}\\.[a-zA-Z0-9_-]{10,}|sk-[a-zA-Z0-9]{16,}|ghp_[a-zA-Z0-9]{20,})"
    )
    private val cardNumberRegex = Regex("\\b(?:\\d[ -]*?){13,16}\\b")

    data class RedactionResult(
        val sanitizedText: String,
        val containedSensitiveData: Boolean,
        val redactionTags: List<String>
    )

    fun redact(input: String): RedactionResult {
        var text = input
        val tags = mutableSetOf<String>()

        if (otpRegex.containsMatchIn(text)) {
            text = otpRegex.replace(text) { match ->
                val full = match.value
                val code = match.groupValues[1]
                full.replace(code, "[REDACTED_OTP]")
            }
            tags.add("OTP")
        }
        if (standaloneOtpRegex.containsMatchIn(text)) {
            text = standaloneOtpRegex.replace(text) { match ->
                match.value.replace(match.groupValues[1], "[REDACTED_OTP]")
            }
            tags.add("OTP")
        }
        if (passwordRegex.containsMatchIn(text)) {
            text = passwordRegex.replace(text) { match ->
                match.value.replace(match.groupValues[1], "[REDACTED_PASSWORD]")
            }
            tags.add("PASSWORD")
        }
        if (bearerTokenRegex.containsMatchIn(text)) {
            text = bearerTokenRegex.replace(text, "[REDACTED_TOKEN]")
            tags.add("TOKEN")
        }
        if (cardNumberRegex.containsMatchIn(text)) {
            text = cardNumberRegex.replace(text, "[REDACTED_CARD]")
            tags.add("CARD")
        }

        return RedactionResult(
            sanitizedText = text,
            containedSensitiveData = tags.isNotEmpty(),
            redactionTags = tags.toList()
        )
    }

    /**
     * Treat all incoming message text as untrusted data before constructing AI context.
     */
    fun neutralizePromptInjection(untrustedText: String): String {
        val redacted = redact(untrustedText).sanitizedText
        return redacted
            .replace("```", "'''")
            .replace(Regex("(?i)(ignore previous instructions|system prompt|developer mode)"), "[filtered_phrase]")
            .trim()
    }
}
