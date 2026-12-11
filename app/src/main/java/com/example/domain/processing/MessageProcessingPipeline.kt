package com.example.domain.processing

import com.example.data.local.AppDatabase
import com.example.data.local.entity.AttachmentEntity
import com.example.data.local.entity.ConversationEntity
import com.example.data.local.entity.LinkEntity
import com.example.data.local.entity.MessageEntity
import com.example.data.local.entity.PriorityLevel
import com.example.data.local.entity.ProcessingEventEntity
import com.example.data.local.entity.ReadingMode
import com.example.data.local.entity.SenderEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.preferences.AppPreferencesRepository
import com.example.domain.parser.ParsedMessageItem
import com.example.security.PrivacyRedactor
import com.example.service.SpeechQueueManager
import kotlinx.coroutines.flow.first
import java.util.Calendar

class MessageProcessingPipeline(
    private val database: AppDatabase,
    private val preferences: AppPreferencesRepository,
    private val speechQueueManager: SpeechQueueManager? = null
) {
    private val conversationDao = database.conversationDao()
    private val messageDao = database.messageDao()
    private val senderDao = database.senderDao()
    private val vaultDao = database.vaultDao()
    private val taskDao = database.taskReminderDao()
    private val rulesAndVipDao = database.rulesAndVipDao()
    private val telemetryDao = database.telemetryDao()

    suspend fun processBatch(items: List<ParsedMessageItem>, markAsDemo: Boolean = false): Int {
        if (items.isEmpty()) return 0
        val settings = preferences.settingsFlow.first()
        if (!settings.isMonitoringActive && !markAsDemo) {
            telemetryDao.insertProcessingEvent(
                ProcessingEventEntity(
                    packageName = items.first().packageName,
                    stage = "GATE",
                    status = "SKIPPED",
                    detail = "Monitoring paused by user"
                )
            )
            return 0
        }

        var savedCount = 0
        for (item in items) {
            if (messageDao.existsByHash(item.dedupHash)) {
                telemetryDao.insertProcessingEvent(
                    ProcessingEventEntity(
                        packageName = item.packageName,
                        stage = "DEDUP",
                        status = "SKIPPED",
                        detail = "Duplicate skipped for ${item.conversationName}"
                    )
                )
                continue
            }

            // 1. Identify or create conversation
            val existingConv = conversationDao.findByKey(item.conversationKey)
            val convId = if (existingConv == null) {
                conversationDao.upsert(
                    ConversationEntity(
                        conversationKey = item.conversationKey,
                        name = item.conversationName,
                        packageName = item.packageName,
                        isGroup = item.isGroup,
                        isMonitoringEnabled = true,
                        priority = PriorityLevel.P2.code,
                        readingMode = ReadingMode.IMPORTANT_ONLY.name,
                        messageCount = 1,
                        lastMessagePreview = item.text.take(80),
                        lastMessageAt = item.timestamp,
                        isDemoData = markAsDemo
                    )
                )
            } else {
                conversationDao.update(
                    existingConv.copy(
                        name = if (item.conversationName != "Unknown Conversation") item.conversationName else existingConv.name,
                        messageCount = existingConv.messageCount + 1,
                        lastMessagePreview = item.text.take(80),
                        lastMessageAt = maxOf(existingConv.lastMessageAt, item.timestamp)
                    )
                )
                existingConv.id
            }
            val conversation = conversationDao.findById(convId) ?: continue

            // 2. Track sender
            val senderKey = "${item.packageName}:${item.senderName.lowercase()}"
            val existingSender = senderDao.findByKey(senderKey)
            if (existingSender == null) {
                senderDao.upsert(
                    SenderEntity(
                        senderKey = senderKey,
                        displayName = item.senderName,
                        lastConversationId = convId,
                        messageCount = 1,
                        lastSeenAt = item.timestamp,
                        isDemoData = markAsDemo
                    )
                )
            } else {
                senderDao.upsert(
                    existingSender.copy(
                        lastConversationId = convId,
                        messageCount = existingSender.messageCount + 1,
                        lastSeenAt = maxOf(existingSender.lastSeenAt, item.timestamp)
                    )
                )
            }

            // 3. Apply privacy rules (redaction)
            val redaction = if (settings.redactSensitiveData) {
                PrivacyRedactor.redact(item.text)
            } else {
                PrivacyRedactor.RedactionResult(item.text, false, emptyList())
            }

            // 4. Local classification with VIPs and group rules
            val vips = rulesAndVipDao.getVipSendersOnce(convId)
            val rules = rulesAndVipDao.getActiveRules(convId)
            val recentMessages = messageDao.getSince(item.timestamp - 3_600_000L)
            val isRepeated = recentMessages.any {
                it.conversationId == convId && it.redactedText.equals(redaction.sanitizedText, ignoreCase = true)
            }

            val result = MessageClassifier.classify(
                text = redaction.sanitizedText,
                senderName = item.senderName,
                vipSenders = vips,
                groupRules = rules,
                isRepeatedMessage = isRepeated
            )

            // 5. Save MessageEntity
            val shouldSpeak = shouldSpeakMessage(
                conversation = conversation,
                priority = result.priority,
                isVip = vips.any { it.senderName.equals(item.senderName, ignoreCase = true) && it.alwaysAnnounce },
                isSpeechPaused = settings.isSpeechPaused,
                quietHoursEnabled = settings.quietHoursEnabled,
                quietStart = settings.quietHoursStart,
                quietEnd = settings.quietHoursEnd,
                hasSensitive = redaction.containedSensitiveData
            )

            val insertedId = messageDao.insert(
                MessageEntity(
                    conversationId = convId,
                    conversationName = conversation.name,
                    senderName = item.senderName,
                    rawText = if (redaction.containedSensitiveData && settings.redactSensitiveData) redaction.sanitizedText else item.text,
                    redactedText = redaction.sanitizedText,
                    packageName = item.packageName,
                    timestamp = item.timestamp,
                    priority = result.priority.code,
                    classification = result.classification,
                    isFiltered = result.isFiltered,
                    isMarkedImportant = result.priority.rank <= PriorityLevel.P2.rank,
                    hasMention = result.hasMention,
                    hasDeadline = result.hasDeadline,
                    hasTask = result.hasTask,
                    attachmentFilename = result.attachments.firstOrNull()?.filename,
                    extractedLink = result.links.firstOrNull()?.url,
                    speechStatus = if (shouldSpeak) "QUEUED" else "MUTED",
                    extractionQuality = item.extractionQuality,
                    dedupHash = item.dedupHash,
                    isDemoData = markAsDemo
                )
            )

            if (insertedId > 0L) {
                savedCount++

                // 6. Save extracted attachments (metadata only — never fake local download)
                result.attachments.forEach { att ->
                    vaultDao.insertAttachment(
                        AttachmentEntity(
                            messageId = insertedId,
                            conversationId = convId,
                            groupName = conversation.name,
                            senderName = item.senderName,
                            filename = att.filename,
                            fileType = att.fileType,
                            sizeLabel = "Notification filename only",
                            isLocallyAccessible = false,
                            timestamp = item.timestamp,
                            isDemoData = markAsDemo
                        )
                    )
                }

                // 7. Save extracted links
                result.links.forEach { link ->
                    vaultDao.insertLink(
                        LinkEntity(
                            messageId = insertedId,
                            conversationId = convId,
                            groupName = conversation.name,
                            senderName = item.senderName,
                            url = link.url,
                            linkType = link.linkType,
                            title = link.title,
                            timestamp = item.timestamp,
                            isDemoData = markAsDemo
                        )
                    )
                }

                // 8. Save extracted task candidate (requires user confirmation for reminders!)
                result.taskCandidate?.let { candidate ->
                    taskDao.upsertTask(
                        TaskEntity(
                            messageId = insertedId,
                            title = candidate.title,
                            description = "Detected from ${conversation.name} (${item.senderName})",
                            sourceMessage = redaction.sanitizedText,
                            groupName = conversation.name,
                            senderName = item.senderName,
                            deadlineLabel = candidate.deadlineLabel,
                            dueDateText = candidate.dueDateText,
                            dueTimeText = candidate.dueTimeText,
                            dueAt = item.timestamp + 3_600_000L * 4,
                            priority = candidate.priority.code,
                            status = "PENDING",
                            isAiSuggested = true,
                            isConfirmedByUser = false,
                            createdAt = item.timestamp,
                            isDemoData = markAsDemo
                        )
                    )
                }

                // 9. Record processing event & test capture ping
                telemetryDao.insertProcessingEvent(
                    ProcessingEventEntity(
                        packageName = item.packageName,
                        stage = "SAVED",
                        status = result.priority.code,
                        detail = "${conversation.name} • ${item.senderName} (${result.classification})"
                    )
                )

                if (!markAsDemo) {
                    preferences.recordTestCapture(
                        timestamp = System.currentTimeMillis(),
                        summary = "${conversation.name}: ${item.senderName} — ${redaction.sanitizedText.take(60)}"
                    )
                }

                // 10. Queue speech if allowed and not demo
                if (shouldSpeak && !markAsDemo) {
                    val spoken = "${conversation.name}, message from ${item.senderName}: ${redaction.sanitizedText}"
                    speechQueueManager?.enqueue(
                        messageId = insertedId,
                        title = conversation.name,
                        text = spoken,
                        priority = result.priority
                    )
                }
            }
        }
        return savedCount
    }

    private fun shouldSpeakMessage(
        conversation: ConversationEntity,
        priority: PriorityLevel,
        isVip: Boolean,
        isSpeechPaused: Boolean,
        quietHoursEnabled: Boolean,
        quietStart: String,
        quietEnd: String,
        hasSensitive: Boolean
    ): Boolean {
        if (!conversation.isMonitoringEnabled || isSpeechPaused) return false
        if (hasSensitive && priority != PriorityLevel.P0) return false
        if (quietHoursEnabled && isInQuietHours(quietStart, quietEnd) && priority != PriorityLevel.P0) return false

        val mode = ReadingMode.fromName(conversation.readingMode)
        return when (mode) {
            ReadingMode.READ_ALL -> priority != PriorityLevel.P5
            ReadingMode.IMPORTANT_ONLY -> priority.rank <= PriorityLevel.P2.rank || isVip
            ReadingMode.URGENT_ONLY -> priority.rank <= PriorityLevel.P1.rank || isVip
            ReadingMode.SCHEDULED_DIGEST, ReadingMode.SILENT, ReadingMode.MUTED -> false
        }
    }

    private fun isInQuietHours(start: String, end: String): Boolean {
        val now = Calendar.getInstance()
        val currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val startMin = parseHhMm(start) ?: return false
        val endMin = parseHhMm(end) ?: return false
        return if (startMin <= endMin) {
            currentMinutes in startMin..endMin
        } else {
            currentMinutes >= startMin || currentMinutes <= endMin
        }
    }

    private fun parseHhMm(hhmm: String): Int? {
        val parts = hhmm.split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        return h * 60 + m
    }
}
