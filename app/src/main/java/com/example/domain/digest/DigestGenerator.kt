package com.example.domain.digest

import com.example.data.local.AppDatabase
import com.example.data.local.entity.MessageEntity
import com.example.data.local.entity.PriorityLevel
import com.example.data.local.entity.SummaryEntity

import com.example.domain.ai.AiRepository

class DigestGenerator(
    private val database: AppDatabase,
    private val aiRepository: AiRepository? = null
) {

    suspend fun generateConsolidatedDigest(
        intervalLabel: String = "Manual",
        sinceMillis: Long = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
    ): List<SummaryEntity> {
        val messages = database.messageDao().getSince(sinceMillis)
        if (messages.isEmpty()) return emptyList()

        val grouped = messages.groupBy { it.conversationId }
        val generated = mutableListOf<SummaryEntity>()

        for ((convId, convMessages) in grouped) {
            val baseSummary = buildSummaryForGroup(convId, convMessages, intervalLabel)
            if (baseSummary != null) {
                val repo = aiRepository
                val enriched = if (repo != null) {
                    val aiResult = runCatching {
                        repo.summarizeConversation(baseSummary.groupName, convMessages)
                    }.getOrNull()
                    if (aiResult != null && aiResult.providerUsed != "Local Offline Intelligence" && aiResult.answer.isNotBlank()) {
                        baseSummary.copy(
                            summaryText = aiResult.answer.trim(),
                            generatedBy = aiResult.providerUsed
                        )
                    } else {
                        baseSummary
                    }
                } else {
                    baseSummary
                }
                database.summaryDao().insert(enriched)
                generated.add(enriched)
            }
        }
        return generated
    }

    fun buildSummaryForGroup(
        conversationId: Long,
        messages: List<MessageEntity>,
        intervalLabel: String
    ): SummaryEntity? {
        if (messages.isEmpty()) return null
        val groupName = messages.first().conversationName

        // Deduplicate by normalized text to prevent repeated update spam
        val uniqueMessages = messages
            .filter { !it.isFiltered || PriorityLevel.fromCode(it.priority).rank <= PriorityLevel.P3.rank }
            .distinctBy { it.redactedText.lowercase().trim() }

        if (uniqueMessages.isEmpty()) return null

        val important = uniqueMessages.filter { PriorityLevel.fromCode(it.priority).rank <= PriorityLevel.P2.rank }
        val decisions = uniqueMessages.filter {
            val l = it.redactedText.lowercase()
            "approved" in l || "finalized" in l || "decided" in l || "decision" in l
        }
        val deadlines = uniqueMessages.filter { it.hasDeadline }
        val unanswered = uniqueMessages.filter { it.redactedText.contains("?") }
        val docsAndLinks = uniqueMessages.filter { !it.attachmentFilename.isNullOrBlank() || !it.extractedLink.isNullOrBlank() }

        val highlights = (important.ifEmpty { uniqueMessages }).take(3).joinToString(" • ") {
            "${it.senderName}: ${it.redactedText.take(70)}"
        }

        val decisionsText = decisions.joinToString("; ") { "${it.senderName}: ${it.redactedText.take(60)}" }
        val deadlinesText = deadlines.joinToString("; ") { "${it.senderName}: ${it.redactedText.take(60)}" }
        val questionsText = unanswered.take(2).joinToString("; ") { "${it.senderName}: ${it.redactedText.take(60)}" }
        val docSuffix = if (docsAndLinks.isNotEmpty()) " (${docsAndLinks.size} shared files/links)" else ""

        return SummaryEntity(
            conversationId = conversationId,
            groupName = groupName,
            intervalLabel = intervalLabel,
            updateCount = important.size.coerceAtLeast(1),
            summaryText = "$highlights$docSuffix",
            decisionsText = decisionsText,
            deadlinesText = deadlinesText,
            unansweredQuestionsText = questionsText,
            sourceMessageIds = uniqueMessages.joinToString(",") { it.id.toString() },
            generatedBy = "Local Offline Engine",
            generatedAt = System.currentTimeMillis(),
            isDemoData = uniqueMessages.all { it.isDemoData }
        )
    }
}
