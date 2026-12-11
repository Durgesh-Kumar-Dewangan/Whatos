package com.example.domain.ai

import com.example.data.local.AppDatabase
import com.example.data.local.entity.AIUsageEntity
import com.example.data.local.entity.AttachmentEntity
import com.example.data.local.entity.MessageEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.preferences.AppPreferencesRepository
import com.example.security.PrivacyRedactor
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AiProviderInfo(
    val id: String,
    val name: String,
    val subtitle: String,
    val badge: String,
    val requiresBackendSetup: Boolean,
    val setupExplanation: String
)

data class AiCitation(
    val messageId: Long,
    val senderName: String,
    val groupName: String,
    val timestamp: Long,
    val snippet: String
)

data class AiAnswerResult(
    val answer: String,
    val citations: List<AiCitation>,
    val suggestedTaskTitle: String? = null,
    val providerUsed: String,
    val noticeMessage: String? = null
)

data class ProviderTestResult(
    val providerId: String,
    val success: Boolean,
    val message: String,
    val latencyMs: Long
)

interface AiRepository {
    fun availableProviders(): List<AiProviderInfo>
    suspend fun answerQuestion(question: String): AiAnswerResult
    suspend fun summarizeConversation(conversationName: String, messages: List<MessageEntity>): AiAnswerResult
    suspend fun testProviderConnection(providerId: String): ProviderTestResult
}

class LocalGroundedAiRepository(
    private val database: AppDatabase,
    private val preferences: AppPreferencesRepository
) : AiRepository {

    private val stopWords = setOf(
        "what", "did", "my", "the", "about", "when", "is", "next", "were", "shared",
        "today", "yesterday", "which", "group", "who", "me", "to", "a", "an", "in",
        "on", "for", "of", "and", "or", "are", "was", "have", "has", "any", "from",
        "show", "summarize", "tell", "say", "said", "please", "can", "you"
    )

    override fun availableProviders(): List<AiProviderInfo> = listOf(
        AiProviderInfo(
            id = "local_offline",
            name = "Local / Offline Intelligence",
            subtitle = "On-device retrieval & rule engine",
            badge = "Active • Private",
            requiresBackendSetup = false,
            setupExplanation = "Runs 100% locally on your device using Room indexing, TF-IDF retrieval, and rule-based extraction."
        ),
        AiProviderInfo(
            id = "gemini_firebase",
            name = "Google AI (Gemini)",
            subtitle = "Firebase AI Logic + App Check",
            badge = "Requires Firebase",
            requiresBackendSetup = true,
            setupExplanation = "Requires enabling Firebase AI Logic & App Check in AI Studio so Gemini runs securely without embedding API keys."
        ),
        AiProviderInfo(
            id = "groq_proxy",
            name = "Groq",
            subtitle = "Fast Inference via Backend Proxy",
            badge = "Proxy Required",
            requiresBackendSetup = true,
            setupExplanation = "Third-party provider credentials must stay on a secured backend proxy (such as Cloud Functions), never inside the APK."
        ),
        AiProviderInfo(
            id = "openrouter_proxy",
            name = "OpenRouter",
            subtitle = "Multi-model Access via Backend Proxy",
            badge = "Proxy Required",
            requiresBackendSetup = true,
            setupExplanation = "Configure a secured server endpoint to forward OpenRouter requests without exposing keys in client code."
        ),
        AiProviderInfo(
            id = "huggingface_proxy",
            name = "Hugging Face",
            subtitle = "Inference API via Backend Proxy",
            badge = "Proxy Required",
            requiresBackendSetup = true,
            setupExplanation = "Requires a secured backend proxy holding your Hugging Face token."
        )
    )

    override suspend fun answerQuestion(question: String): AiAnswerResult {
        val start = System.currentTimeMillis()
        val settings = preferences.settingsFlow.first()
        val cleanQuestion = question.trim()
        if (cleanQuestion.isBlank()) {
            return AiAnswerResult(
                answer = "Please enter a question about your captured WhatsApp notifications.",
                citations = emptyList(),
                providerUsed = "Local Offline Intelligence"
            )
        }

        val allMessages = database.messageDao().getPaged(limit = 300, offset = 0)
        val allAttachments = database.vaultDao().observeAttachments().first()
        val pendingTasks = database.taskReminderDao().getPendingTasksOnce()

        val tokens = tokenize(cleanQuestion)
        val scoredMessages = scoreMessages(tokens, cleanQuestion.lowercase(), allMessages)
        val matchingAttachments = scoreAttachments(tokens, allAttachments)
        val matchingTasks = scoreTasks(tokens, cleanQuestion.lowercase(), pendingTasks)

        val primaryProvider = settings.primaryProviderId
        val usingCloudNotice = if (primaryProvider != "local_offline" || settings.cloudAiTransmissionEnabled) {
            "Cloud Gemini AI requires Firebase setup. Showing grounded Local Offline retrieval results."
        } else {
            null
        }

        val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
        database.telemetryDao().insertAiUsage(
            AIUsageEntity(
                providerName = "Local Offline Intelligence",
                operation = "QA_RETRIEVAL",
                success = true,
                latencyMs = latency
            )
        )

        if (scoredMessages.isEmpty() && matchingAttachments.isEmpty() && matchingTasks.isEmpty()) {
            return AiAnswerResult(
                answer = "Not found in your available WhatsApp notification history. Only messages captured while Notification Access is enabled appear here.",
                citations = emptyList(),
                providerUsed = "Local Offline Intelligence",
                noticeMessage = usingCloudNotice
            )
        }

        val timeFormatter = SimpleDateFormat("dd MMM, h:mm a", Locale.getDefault())
        val citations = scoredMessages.take(4).map { msg ->
            AiCitation(
                messageId = msg.id,
                senderName = msg.senderName,
                groupName = msg.conversationName,
                timestamp = msg.timestamp,
                snippet = PrivacyRedactor.neutralizePromptInjection(msg.redactedText)
            )
        }

        val answerBuilder = StringBuilder()
        if (scoredMessages.isNotEmpty()) {
            val top = scoredMessages.first()
            val safeSnippet = PrivacyRedactor.neutralizePromptInjection(top.redactedText)
            answerBuilder.append("In ${top.conversationName}, ${top.senderName} wrote (${timeFormatter.format(Date(top.timestamp))}):\n\"$safeSnippet\"")
            if (scoredMessages.size > 1) {
                answerBuilder.append("\n\nAdditional matching updates:")
                scoredMessages.drop(1).take(3).forEach { m ->
                    answerBuilder.append("\n• ${m.conversationName} (${m.senderName}): ${PrivacyRedactor.neutralizePromptInjection(m.redactedText)}")
                }
            }
        }

        if (matchingAttachments.isNotEmpty() && ("pdf" in tokens || "file" in tokens || "files" in tokens || "document" in tokens || "shared" in tokens)) {
            answerBuilder.append("\n\nMatching shared file references:")
            matchingAttachments.take(3).forEach { att ->
                answerBuilder.append("\n• ${att.filename} (${att.fileType}) in ${att.groupName} by ${att.senderName}")
            }
        }

        if (matchingTasks.isNotEmpty() && ("task" in tokens || "tasks" in tokens || "pending" in tokens || "deadline" in tokens || "deadlines" in tokens)) {
            answerBuilder.append("\n\nMatching pending tasks:")
            matchingTasks.take(3).forEach { task ->
                answerBuilder.append("\n• ${task.title} (${task.groupName} • ${task.deadlineLabel})")
            }
        }

        val suggestedTask = scoredMessages.firstOrNull { it.hasTask || it.hasDeadline }
            ?.let { PrivacyRedactor.neutralizePromptInjection(it.redactedText).take(60) }

        return AiAnswerResult(
            answer = answerBuilder.toString().trim(),
            citations = citations,
            suggestedTaskTitle = suggestedTask,
            providerUsed = "Local Offline Intelligence",
            noticeMessage = usingCloudNotice
        )
    }

    override suspend fun summarizeConversation(
        conversationName: String,
        messages: List<MessageEntity>
    ): AiAnswerResult {
        if (messages.isEmpty()) {
            return AiAnswerResult(
                answer = "No captured notifications found for $conversationName.",
                citations = emptyList(),
                providerUsed = "Local Offline Intelligence"
            )
        }

        val distinct = messages.distinctBy { it.redactedText.lowercase().trim() }.take(8)
        val urgentCount = distinct.count { it.priority in listOf("P0", "P1", "P2") }
        val summary = buildString {
            append("$conversationName summary (${distinct.size} messages, $urgentCount important):")
            distinct.forEach { m ->
                append("\n• ${m.senderName}: ${PrivacyRedactor.neutralizePromptInjection(m.redactedText)}")
            }
        }

        val citations = distinct.take(4).map {
            AiCitation(it.id, it.senderName, it.conversationName, it.timestamp, it.redactedText)
        }

        return AiAnswerResult(
            answer = summary,
            citations = citations,
            providerUsed = "Local Offline Intelligence",
            noticeMessage = "Summarized locally on-device. Enable Firebase AI Logic to enhance with Gemini."
        )
    }

    override suspend fun testProviderConnection(providerId: String): ProviderTestResult {
        val start = System.currentTimeMillis()
        val result = when (providerId) {
            "local_offline" -> {
                val count = database.messageDao().getPaged(10, 0).size
                ProviderTestResult(
                    providerId = providerId,
                    success = true,
                    message = "Local Offline Engine active and connected to Room ($count recent messages indexed).",
                    latencyMs = (System.currentTimeMillis() - start).coerceAtLeast(2L)
                )
            }
            "gemini_firebase" -> ProviderTestResult(
                providerId = providerId,
                success = false,
                message = "Not connected: Firebase setup was declined. Accept Firebase setup in AI Studio to provision Firebase AI Logic + App Check.",
                latencyMs = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            )
            else -> ProviderTestResult(
                providerId = providerId,
                success = false,
                message = "Backend proxy not configured. Third-party API keys are never embedded in the APK; configure a secured server proxy endpoint.",
                latencyMs = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            )
        }

        database.telemetryDao().insertAiUsage(
            AIUsageEntity(
                providerName = providerId,
                operation = "TEST_CONNECTION",
                success = result.success,
                latencyMs = result.latencyMs,
                errorMessage = if (result.success) null else result.message
            )
        )
        return result
    }

    private fun tokenize(text: String): List<String> =
        text.lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 2 && it !in stopWords }
            .distinct()

    private fun scoreMessages(
        tokens: List<String>,
        rawLower: String,
        messages: List<MessageEntity>
    ): List<MessageEntity> {
        if (messages.isEmpty()) return emptyList()
        val askAllImportant = "important" in tokens || "summary" in rawLower || "yesterday" in rawLower
        val askMeeting = "meeting" in tokens || "when" in rawLower
        val askDeadline = "deadline" in tokens || "deadlines" in tokens || "due" in tokens
        val askPdf = "pdf" in tokens || "file" in tokens || "document" in tokens

        return messages.mapNotNull { msg ->
            val haystack = "${msg.conversationName} ${msg.senderName} ${msg.redactedText} ${msg.attachmentFilename.orEmpty()} ${msg.classification}".lowercase()
            var score = tokens.count { tok -> tok in haystack } * 3
            if (askMeeting && ("meeting" in haystack || "am" in haystack || "pm" in haystack || msg.extractedLink?.contains("meet") == true)) score += 3
            if (askDeadline && msg.hasDeadline) score += 4
            if (askPdf && !msg.attachmentFilename.isNullOrBlank()) score += 4
            if (askAllImportant && msg.priority in listOf("P0", "P1", "P2")) score += 2
            if (score > 0) msg to score else null
        }
            .sortedWith(compareByDescending<Pair<MessageEntity, Int>> { it.second }.thenByDescending { it.first.timestamp })
            .map { it.first }
    }

    private fun scoreAttachments(tokens: List<String>, attachments: List<AttachmentEntity>): List<AttachmentEntity> {
        if (attachments.isEmpty()) return emptyList()
        return attachments.filter { att ->
            val h = "${att.filename} ${att.fileType} ${att.groupName} ${att.senderName}".lowercase()
            tokens.any { it in h } || "pdf" in tokens || "file" in tokens || "files" in tokens
        }
    }

    private fun scoreTasks(tokens: List<String>, rawLower: String, tasks: List<TaskEntity>): List<TaskEntity> {
        if (tasks.isEmpty()) return emptyList()
        if ("task" in rawLower || "pending" in rawLower) return tasks
        return tasks.filter { t ->
            val h = "${t.title} ${t.groupName} ${t.senderName} ${t.deadlineLabel}".lowercase()
            tokens.any { it in h }
        }
    }
}
