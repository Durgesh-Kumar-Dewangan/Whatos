package com.example.domain.processing

import com.example.data.local.entity.GroupRuleEntity
import com.example.data.local.entity.PriorityLevel
import com.example.data.local.entity.VIPSenderEntity

data class ExtractedLinkInfo(
    val url: String,
    val linkType: String, // URL, MEET, MAP
    val title: String
)

data class ExtractedAttachmentInfo(
    val filename: String,
    val fileType: String // PDF, DOC, PPT, XLS, IMG, VID, AUD, ARC, OTHER
)

data class ExtractedTaskCandidate(
    val title: String,
    val deadlineLabel: String,
    val dueDateText: String,
    val dueTimeText: String,
    val priority: PriorityLevel
)

data class ClassificationResult(
    val priority: PriorityLevel,
    val classification: String,
    val isFiltered: Boolean,
    val hasMention: Boolean,
    val hasDeadline: Boolean,
    val hasTask: Boolean,
    val isEmergency: Boolean,
    val isChangeUpdate: Boolean,
    val links: List<ExtractedLinkInfo>,
    val attachments: List<ExtractedAttachmentInfo>,
    val taskCandidate: ExtractedTaskCandidate?
)

object MessageClassifier {

    private val urlRegex = Regex("https?://[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+", RegexOption.IGNORE_CASE)
    private val fileRegex = Regex(
        "([\\w\\-.]+\\.(?:pdf|docx?|pptx?|xlsx?|csv|txt|zip|rar|7z|png|jpe?g|webp|mp4|mp3|m4a|ogg))",
        RegexOption.IGNORE_CASE
    )
    private val timeRegex = Regex("\\b(\\d{1,2}(?::\\d{2})?\\s*(?:AM|PM|am|pm))\\b")
    private val dateWordRegex = Regex("\\b(today|tomorrow|monday|tuesday|wednesday|thursday|friday|saturday|sunday|next week|\\d{1,2}\\s+(?:jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec))\\b", RegexOption.IGNORE_CASE)

    private val criticalKeywords = listOf(
        "emergency", "critical", "server down", "outage", "hospital", "accident", "fire", "evacuate", "security breach"
    )
    private val urgentKeywords = listOf(
        "urgent", "asap", "immediately", "right now", "deadline today", "in 10 min", "in 15 min", "call me now", "mandatory"
    )
    private val importantKeywords = listOf(
        "meeting", "deadline", "submit", "assignment", "report", "exam", "rescheduled", "cancelled",
        "postponed", "updated", "decision", "approved", "finalized", "review", "bring", "slides", "project"
    )
    private val taskVerbs = listOf(
        "submit", "complete", "prepare", "send", "review", "bring", "upload", "buy", "schedule", "call", "check", "update", "finish"
    )
    private val noiseMessages = setOf(
        "ok", "okay", "k", "kk", "hm", "hmm", "lol", "haha", "hahaha", "gm", "good morning", "gn",
        "good night", "thanks", "thank you", "ty", "nice", "cool", "welcome", "👍", "👌", "😂", "❤️", "🙏"
    )

    fun classify(
        text: String,
        senderName: String,
        vipSenders: List<VIPSenderEntity> = emptyList(),
        groupRules: List<GroupRuleEntity> = emptyList(),
        isRepeatedMessage: Boolean = false
    ): ClassificationResult {
        val lower = text.lowercase().trim()
        val isVip = vipSenders.any { it.senderName.equals(senderName, ignoreCase = true) }

        val links = extractLinks(text)
        val attachments = extractAttachments(text)
        val hasMention = text.contains("@")
        val hasDeadline = dateWordRegex.containsMatchIn(text) || lower.contains("deadline") || lower.contains("due ")
        val isEmergency = criticalKeywords.any { it in lower }
        val isChangeUpdate = listOf("rescheduled", "extended", "postponed", "cancelled", "moved to", "changed to").any { it in lower }
        val taskCandidate = extractTaskCandidate(text, hasDeadline)

        // Check custom group keyword rules first
        val matchingRule = groupRules.firstOrNull { it.isEnabled && lower.contains(it.keyword.lowercase()) }

        var priority = when {
            isEmergency -> PriorityLevel.P0
            urgentKeywords.any { it in lower } || matchingRule?.action == "PROMOTE_URGENT" -> PriorityLevel.P1
            isVip || isChangeUpdate || hasDeadline || taskCandidate != null || importantKeywords.any { it in lower } || attachments.isNotEmpty() -> PriorityLevel.P2
            lower in noiseMessages || (lower.length <= 4 && links.isEmpty() && attachments.isEmpty()) -> PriorityLevel.P5
            matchingRule?.action == "FILTER_NOISE" -> PriorityLevel.P5
            text.contains("?") || links.isNotEmpty() -> PriorityLevel.P3
            else -> PriorityLevel.P4
        }

        if (isRepeatedMessage && priority.rank > PriorityLevel.P2.rank) {
            priority = PriorityLevel.P2
        }

        val classification = when {
            isEmergency -> "Emergency"
            isChangeUpdate -> "Schedule Change"
            taskCandidate != null -> "Action Item"
            hasDeadline -> "Deadline"
            lower.contains("meeting") || links.any { it.linkType == "MEET" } -> "Meeting"
            attachments.isNotEmpty() -> "Document"
            text.contains("?") -> "Question"
            isVip -> "VIP Update"
            priority == PriorityLevel.P5 -> "Noise"
            else -> "Informational"
        }

        val isFiltered = priority == PriorityLevel.P4 || priority == PriorityLevel.P5

        return ClassificationResult(
            priority = priority,
            classification = classification,
            isFiltered = isFiltered,
            hasMention = hasMention,
            hasDeadline = hasDeadline,
            hasTask = taskCandidate != null,
            isEmergency = isEmergency,
            isChangeUpdate = isChangeUpdate,
            links = links,
            attachments = attachments,
            taskCandidate = taskCandidate?.copy(priority = priority)
        )
    }

    fun extractLinks(text: String): List<ExtractedLinkInfo> {
        return urlRegex.findAll(text).map { match ->
            val url = match.value.trimEnd('.', ',', ')', ']')
            val lower = url.lowercase()
            val type = when {
                "meet.google" in lower || "zoom.us" in lower || "teams.microsoft" in lower -> "MEET"
                "maps.google" in lower || "maps.app.goo.gl" in lower || "goo.gl/maps" in lower -> "MAP"
                else -> "URL"
            }
            val title = when (type) {
                "MEET" -> "Meeting Link"
                "MAP" -> "Location Map Link"
                else -> url.removePrefix("https://").removePrefix("http://").substringBefore("/").ifBlank { "Shared Link" }
            }
            ExtractedLinkInfo(url = url, linkType = type, title = title)
        }.distinctBy { it.url }.toList()
    }

    fun extractAttachments(text: String): List<ExtractedAttachmentInfo> {
        val sanitizedForFiles = text.replace(urlRegex, " ")
        val matches = fileRegex.findAll(sanitizedForFiles).map { match ->
            val filename = match.groupValues[1].trim()
            val ext = filename.substringAfterLast('.', "").lowercase()
            val type = when (ext) {
                "pdf" -> "PDF"
                "doc", "docx" -> "DOC"
                "ppt", "pptx" -> "PPT"
                "xls", "xlsx", "csv" -> "XLS"
                "png", "jpg", "jpeg", "webp" -> "IMG"
                "mp4" -> "VID"
                "mp3", "m4a", "ogg" -> "AUD"
                "zip", "rar", "7z" -> "ARC"
                else -> "OTHER"
            }
            ExtractedAttachmentInfo(filename = filename, fileType = type)
        }.toMutableList()

        // Handle WhatsApp generic attachment indicators if no explicit filename appeared
        if (matches.isEmpty()) {
            val lower = text.lowercase()
            when {
                lower.startsWith("📄") || lower.contains("document") && lower.contains("page") ->
                    matches.add(ExtractedAttachmentInfo("Shared_Document.pdf", "PDF"))
                lower.startsWith("📷") || lower == "photo" ->
                    matches.add(ExtractedAttachmentInfo("Shared_Photo.jpg", "IMG"))
                lower.startsWith("🎥") || lower == "video" ->
                    matches.add(ExtractedAttachmentInfo("Shared_Video.mp4", "VID"))
            }
        }
        return matches.distinctBy { it.filename }
    }

    fun extractTaskCandidate(text: String, hasDeadline: Boolean): ExtractedTaskCandidate? {
        val lower = text.lowercase()
        val matchedVerb = taskVerbs.firstOrNull { Regex("\\b$it\\b").containsMatchIn(lower) }
        if (matchedVerb == null && !hasDeadline && !lower.contains("assignment")) return null

        val dateText = dateWordRegex.find(text)?.value?.replaceFirstChar { it.uppercase() } ?: "Today"
        val timeText = timeRegex.find(text)?.value?.uppercase() ?: "5:00 PM"
        val deadlineLabel = "$dateText • $timeText"

        // Derive a concise task title
        val cleanSentence = text
            .replace(urlRegex, "")
            .split(".", "\n", "!")
            .firstOrNull { it.isNotBlank() }
            ?.trim()
            ?.take(64)
            ?: return null

        return ExtractedTaskCandidate(
            title = cleanSentence,
            deadlineLabel = deadlineLabel,
            dueDateText = dateText,
            dueTimeText = timeText,
            priority = PriorityLevel.P2
        )
    }
}
