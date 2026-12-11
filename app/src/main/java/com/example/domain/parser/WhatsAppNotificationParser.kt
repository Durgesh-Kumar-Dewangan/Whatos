package com.example.domain.parser

import android.app.Notification
import android.app.Person
import android.os.Build
import android.os.Bundle
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import java.security.MessageDigest

data class ParsedMessageItem(
    val packageName: String,
    val conversationKey: String,
    val conversationName: String,
    val isGroup: Boolean,
    val senderName: String,
    val text: String,
    val timestamp: Long,
    val extractionQuality: String, // COMPLETE, PARTIAL, AMBIGUOUS
    val dedupHash: String
)

object WhatsAppNotificationParser {
    val SUPPORTED_PACKAGES = setOf("com.whatsapp", "com.whatsapp.w4b")

    private val groupCountSuffixRegex = Regex("\\s*\\(\\d+\\s+messages?\\)\\s*$")
    private val ignoredSystemTexts = setOf(
        "checking for new messages",
        "whatsapp web is currently active",
        "backing up messages",
        "finished backup",
        "deleting messages"
    )

    fun isSupportedPackage(packageName: String?): Boolean =
        packageName != null && packageName in SUPPORTED_PACKAGES

    fun parse(sbn: StatusBarNotification): List<ParsedMessageItem> {
        val pkg = sbn.packageName ?: return emptyList()
        if (!isSupportedPackage(pkg)) return emptyList()

        val notification = sbn.notification ?: return emptyList()
        val extras = notification.extras ?: Bundle.EMPTY
        val isSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0

        val rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val rawText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val conversationTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()?.trim()
        val isGroupExtra = if (extras.containsKey(Notification.EXTRA_IS_GROUP_CONVERSATION)) {
            extras.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION, false)
        } else {
            null
        }
        val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.mapNotNull { it?.toString()?.trim() }
            ?.filter { it.isNotBlank() }
            .orEmpty()

        val messagingStyleMessages = extractMessagingStyleBundles(extras, sbn.postTime)

        return parseExtractedFields(
            packageName = pkg,
            notificationKey = sbn.key ?: "${pkg}_${sbn.id}",
            postTime = sbn.postTime,
            isGroupSummary = isSummary,
            title = rawTitle,
            text = rawText,
            bigText = bigText,
            conversationTitle = conversationTitle,
            isGroupExtra = isGroupExtra,
            textLines = textLines,
            bundleMessages = messagingStyleMessages
        )
    }

    data class BundleMessageData(
        val sender: String?,
        val text: String,
        val timestamp: Long
    )

    @Suppress("DEPRECATION")
    private fun extractMessagingStyleBundles(extras: Bundle, fallbackTime: Long): List<BundleMessageData> {
        val parcelables = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelableArray(Notification.EXTRA_MESSAGES, Bundle::class.java)
        } else {
            extras.getParcelableArray(Notification.EXTRA_MESSAGES)?.filterIsInstance<Bundle>()?.toTypedArray()
        } ?: return emptyList()

        return parcelables.mapNotNull { bundle ->
            val msgText = bundle.getCharSequence("text")?.toString()?.trim().orEmpty()
            if (msgText.isBlank()) return@mapNotNull null

            val senderFromPerson = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val person = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    bundle.getParcelable("sender_person", Person::class.java)
                } else {
                    bundle.getParcelable("sender_person")
                }
                person?.name?.toString()?.trim()
            } else {
                null
            }
            val senderName = senderFromPerson
                ?: bundle.getCharSequence("sender")?.toString()?.trim()

            val time = bundle.getLong("time", fallbackTime).takeIf { it > 0L } ?: fallbackTime
            BundleMessageData(sender = senderName, text = msgText, timestamp = time)
        }
    }

    /**
     * Pure JVM-testable notification parser supporting MessagingStyle bundles,
     * InboxStyle text lines, BigText, and standard Title/Text fallbacks.
     */
    fun parseExtractedFields(
        packageName: String,
        notificationKey: String,
        postTime: Long,
        isGroupSummary: Boolean,
        title: String,
        text: String,
        bigText: String,
        conversationTitle: String?,
        isGroupExtra: Boolean?,
        textLines: List<String>,
        bundleMessages: List<BundleMessageData>
    ): List<ParsedMessageItem> {
        if (!isSupportedPackage(packageName)) return emptyList()
        if (isIgnoredSystemMessage(title, text)) return emptyList()

        // 1. Best fidelity: MessagingStyle android.messages bundles
        if (bundleMessages.isNotEmpty()) {
            val cleanGroupTitle = conversationTitle?.replace(groupCountSuffixRegex, "")?.trim()
            val cleanMainTitle = title.replace(groupCountSuffixRegex, "").trim()
            val isGroup = isGroupExtra ?: (!cleanGroupTitle.isNullOrBlank())
            val convName = when {
                !cleanGroupTitle.isNullOrBlank() -> cleanGroupTitle
                cleanMainTitle.isNotBlank() -> cleanMainTitle
                else -> "Unknown Conversation"
            }
            val convKey = "${packageName}:${convName.lowercase()}"

            return bundleMessages.mapNotNull { item ->
                val cleanBody = normalizeContent(item.text)
                if (cleanBody.isBlank() || isIgnoredSystemMessage(convName, cleanBody)) return@mapNotNull null
                val resolvedSender = item.sender?.takeIf { it.isNotBlank() }
                    ?: if (!isGroup && cleanMainTitle.isNotBlank()) cleanMainTitle else "Unknown Sender"
                val quality = if (convName != "Unknown Conversation" && resolvedSender != "Unknown Sender") {
                    "COMPLETE"
                } else {
                    "PARTIAL"
                }
                ParsedMessageItem(
                    packageName = packageName,
                    conversationKey = convKey,
                    conversationName = convName,
                    isGroup = isGroup,
                    senderName = resolvedSender,
                    text = cleanBody,
                    timestamp = item.timestamp,
                    extractionQuality = quality,
                    dedupHash = buildDedupHash(packageName, convKey, resolvedSender, cleanBody, item.timestamp)
                )
            }
        }

        // Skip collapsed summary-only shell notifications that contain no individual lines
        if (isGroupSummary && textLines.isEmpty() && bigText.isBlank()) {
            return emptyList()
        }

        // 2. Fallback: InboxStyle textLines (often used on grouped/collapsed notifications)
        if (textLines.isNotEmpty()) {
            val cleanTitle = (conversationTitle ?: title).replace(groupCountSuffixRegex, "").trim()
            return textLines.mapNotNull { line ->
                val parsed = splitSenderAndMessage(line, fallbackConversation = cleanTitle, isGroupExtra = isGroupExtra)
                if (parsed.text.isBlank() || isIgnoredSystemMessage(parsed.conversationName, parsed.text)) {
                    return@mapNotNull null
                }
                val convKey = "${packageName}:${parsed.conversationName.lowercase()}"
                ParsedMessageItem(
                    packageName = packageName,
                    conversationKey = convKey,
                    conversationName = parsed.conversationName,
                    isGroup = parsed.isGroup,
                    senderName = parsed.senderName,
                    text = parsed.text,
                    timestamp = postTime,
                    extractionQuality = parsed.quality,
                    dedupHash = buildDedupHash(packageName, convKey, parsed.senderName, parsed.text, postTime)
                )
            }
        }

        // 3. Fallback: BigText or standard Title/Text
        val primaryBody = normalizeContent(bigText.ifBlank { text })
        if (primaryBody.isBlank() || primaryBody.lowercase().matches(Regex("^\\d+ new messages?$"))) {
            return emptyList()
        }

        val cleanTitle = (conversationTitle ?: title).replace(groupCountSuffixRegex, "").trim()
        val (resolvedConv, resolvedSender, isGroup, quality) = resolveTitleAndSender(
            cleanTitle = cleanTitle,
            conversationTitle = conversationTitle,
            isGroupExtra = isGroupExtra,
            body = primaryBody
        )
        val finalBody = if (resolvedSender != "Unknown Sender" && primaryBody.startsWith("$resolvedSender: ")) {
            primaryBody.removePrefix("$resolvedSender: ").trim()
        } else {
            primaryBody
        }
        if (finalBody.isBlank()) return emptyList()

        val convKey = "${packageName}:${resolvedConv.lowercase()}"
        return listOf(
            ParsedMessageItem(
                packageName = packageName,
                conversationKey = convKey,
                conversationName = resolvedConv,
                isGroup = isGroup,
                senderName = resolvedSender,
                text = finalBody,
                timestamp = postTime,
                extractionQuality = quality,
                dedupHash = buildDedupHash(packageName, convKey, resolvedSender, finalBody, postTime)
            )
        )
    }

    private data class SplitLineResult(
        val conversationName: String,
        val senderName: String,
        val text: String,
        val isGroup: Boolean,
        val quality: String
    )

    private fun splitSenderAndMessage(
        line: String,
        fallbackConversation: String,
        isGroupExtra: Boolean?
    ): SplitLineResult {
        val normalizedLine = normalizeContent(line)
        val colonIdx = normalizedLine.indexOf(": ")
        if (colonIdx in 1..45) {
            val left = normalizedLine.substring(0, colonIdx).trim()
            val right = normalizedLine.substring(colonIdx + 2).trim()
            val atIndex = left.indexOf(" @ ")
            return if (atIndex > 0) {
                val sender = left.substring(0, atIndex).trim()
                val group = left.substring(atIndex + 3).trim()
                SplitLineResult(group, sender, right, true, "COMPLETE")
            } else {
                val conv = fallbackConversation.ifBlank { left }
                val isGroup = isGroupExtra ?: (conv != left && fallbackConversation.isNotBlank() && !fallbackConversation.equals("WhatsApp", ignoreCase = true))
                val sender = if (conv.equals("WhatsApp", ignoreCase = true)) left else left
                val finalConv = if (fallbackConversation.equals("WhatsApp", ignoreCase = true) || fallbackConversation.isBlank()) left else fallbackConversation
                SplitLineResult(finalConv, sender, right, isGroup, "PARTIAL")
            }
        }
        val conv = fallbackConversation.ifBlank { "WhatsApp" }
        return SplitLineResult(conv, "Unknown Sender", normalizedLine, isGroupExtra ?: false, "AMBIGUOUS")
    }

    private data class TitleResolution(
        val conversationName: String,
        val senderName: String,
        val isGroup: Boolean,
        val quality: String
    )

    private fun resolveTitleAndSender(
        cleanTitle: String,
        conversationTitle: String?,
        isGroupExtra: Boolean?,
        body: String
    ): TitleResolution {
        if (cleanTitle.isBlank()) {
            return TitleResolution("Unknown Conversation", "Unknown Sender", isGroupExtra ?: false, "AMBIGUOUS")
        }
        // Pattern: "Group Name: Sender Name"
        val colonIdx = cleanTitle.indexOf(": ")
        if (colonIdx in 1..45) {
            val group = cleanTitle.substring(0, colonIdx).trim()
            val sender = cleanTitle.substring(colonIdx + 2).trim()
            return TitleResolution(group, sender, true, "COMPLETE")
        }
        // Pattern: "Sender @ Group Name"
        val atIdx = cleanTitle.indexOf(" @ ")
        if (atIdx in 1..45) {
            val sender = cleanTitle.substring(0, atIdx).trim()
            val group = cleanTitle.substring(atIdx + 3).trim()
            return TitleResolution(group, sender, true, "COMPLETE")
        }
        // Check if body begins with "Sender: message"
        val bodyColon = body.indexOf(": ")
        if (!conversationTitle.isNullOrBlank() && bodyColon in 1..40) {
            val sender = body.substring(0, bodyColon).trim()
            return TitleResolution(conversationTitle, sender, true, "COMPLETE")
        }
        val isGroup = isGroupExtra ?: false
        val sender = if (!isGroup) cleanTitle else "Unknown Sender"
        val quality = if (sender == "Unknown Sender") "PARTIAL" else "COMPLETE"
        return TitleResolution(cleanTitle, sender, isGroup, quality)
    }

    fun normalizeContent(raw: String): String =
        raw.replace("\u200E", "")
            .replace("\u200F", "")
            .replace(Regex("[ \\t]+"), " ")
            .trim()

    private fun isIgnoredSystemMessage(title: String, text: String): Boolean {
        val combined = "${title.lowercase()} ${text.lowercase()}"
        return ignoredSystemTexts.any { it in combined }
    }

    fun buildDedupHash(
        packageName: String,
        conversationKey: String,
        senderName: String,
        text: String,
        timestamp: Long
    ): String {
        // Bucket to 30-second window so minor notification update re-posts don't create duplicates
        val bucket = timestamp / 30_000L
        val payload = "$packageName|$conversationKey|${senderName.lowercase()}|${text.lowercase()}|$bucket"
        val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }
}
