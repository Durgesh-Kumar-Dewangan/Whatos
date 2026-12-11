package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class PriorityLevel(val code: String, val label: String, val rank: Int) {
    P0("P0", "Critical", 0),
    P1("P1", "Urgent", 1),
    P2("P2", "Important", 2),
    P3("P3", "Informational", 3),
    P4("P4", "Low priority", 4),
    P5("P5", "Noise", 5);

    companion object {
        fun fromCode(code: String): PriorityLevel =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: P3
    }
}

enum class ReadingMode(val displayName: String) {
    READ_ALL("Read All"),
    IMPORTANT_ONLY("Important Only"),
    URGENT_ONLY("Urgent Only"),
    SCHEDULED_DIGEST("Scheduled Digest"),
    SILENT("Silent"),
    MUTED("Muted");

    companion object {
        fun fromName(raw: String): ReadingMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: IMPORTANT_ONLY
    }
}

@Entity(
    tableName = "conversations",
    indices = [
        Index(value = ["conversationKey"], unique = true),
        Index(value = ["lastMessageAt"])
    ]
)
data class ConversationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationKey: String,
    val name: String,
    val packageName: String = "com.whatsapp",
    val isGroup: Boolean = true,
    val isMonitoringEnabled: Boolean = true,
    val priority: String = PriorityLevel.P2.code,
    val readingMode: String = ReadingMode.IMPORTANT_ONLY.name,
    val digestIntervalMinutes: Int = 60,
    val quietHoursStart: String = "22:00",
    val quietHoursEnd: String = "07:00",
    val aiProcessingEnabled: Boolean = true,
    val messageCount: Int = 0,
    val lastMessagePreview: String = "",
    val lastMessageAt: Long = System.currentTimeMillis(),
    val isDemoData: Boolean = false
)

@Entity(
    tableName = "messages",
    indices = [
        Index(value = ["conversationId"]),
        Index(value = ["dedupHash"], unique = true),
        Index(value = ["timestamp"]),
        Index(value = ["priority"])
    ]
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationId: Long,
    val conversationName: String,
    val senderName: String,
    val rawText: String,
    val redactedText: String,
    val packageName: String = "com.whatsapp",
    val timestamp: Long,
    val priority: String = PriorityLevel.P3.code,
    val classification: String = "Informational",
    val isFiltered: Boolean = false,
    val isSaved: Boolean = false,
    val isMarkedImportant: Boolean = false,
    val hasMention: Boolean = false,
    val hasDeadline: Boolean = false,
    val hasTask: Boolean = false,
    val attachmentFilename: String? = null,
    val extractedLink: String? = null,
    val speechStatus: String = "PENDING", // PENDING, SPOKEN, SKIPPED, MUTED
    val extractionQuality: String = "COMPLETE", // COMPLETE, PARTIAL, AMBIGUOUS
    val dedupHash: String,
    val userOverridePriority: String? = null,
    val isDemoData: Boolean = false
)

@Entity(
    tableName = "senders",
    indices = [Index(value = ["senderKey"], unique = true)]
)
data class SenderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val senderKey: String,
    val displayName: String,
    val lastConversationId: Long,
    val messageCount: Int = 1,
    val lastSeenAt: Long = System.currentTimeMillis(),
    val isDemoData: Boolean = false
)

@Entity(
    tableName = "attachments",
    indices = [Index(value = ["conversationId"]), Index(value = ["timestamp"])]
)
data class AttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val messageId: Long,
    val conversationId: Long,
    val groupName: String,
    val senderName: String,
    val filename: String,
    val fileType: String, // PDF, DOC, PPT, XLS, IMG, VID, AUD, ARC, OTHER
    val sizeLabel: String = "Notification metadata only",
    val fileUri: String? = null,
    val extractedTextPreview: String? = null,
    val isLocallyAccessible: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
    val isDemoData: Boolean = false
)

@Entity(
    tableName = "links",
    indices = [Index(value = ["conversationId"]), Index(value = ["timestamp"])]
)
data class LinkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val messageId: Long,
    val conversationId: Long,
    val groupName: String,
    val senderName: String,
    val url: String,
    val linkType: String = "URL", // URL, MEET, MAP
    val title: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isDemoData: Boolean = false
)

@Entity(
    tableName = "tasks",
    indices = [Index(value = ["status"]), Index(value = ["dueAt"])]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val messageId: Long? = null,
    val title: String,
    val description: String = "",
    val sourceMessage: String = "",
    val groupName: String = "Personal",
    val senderName: String = "Self",
    val deadlineLabel: String = "Today",
    val dueDateText: String = "",
    val dueTimeText: String = "",
    val dueAt: Long = System.currentTimeMillis() + 3_600_000L,
    val priority: String = PriorityLevel.P2.code,
    val status: String = "PENDING", // PENDING, COMPLETED, SNOOZED
    val isAiSuggested: Boolean = false,
    val isConfirmedByUser: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val isDemoData: Boolean = false
)

@Entity(
    tableName = "reminders",
    indices = [Index(value = ["taskId"]), Index(value = ["triggerAt"])]
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val title: String,
    val triggerAt: Long,
    val isEnabled: Boolean = true,
    val isFired: Boolean = false,
    val isDemoData: Boolean = false
)

@Entity(
    tableName = "summaries",
    indices = [Index(value = ["generatedAt"])]
)
data class SummaryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationId: Long? = null,
    val groupName: String,
    val intervalLabel: String, // Manual, 10m, 15m, 30m, Hourly, Morning, Afternoon, Evening
    val updateCount: Int,
    val summaryText: String,
    val decisionsText: String = "",
    val deadlinesText: String = "",
    val unansweredQuestionsText: String = "",
    val sourceMessageIds: String = "",
    val generatedBy: String = "Local Offline Engine",
    val generatedAt: Long = System.currentTimeMillis(),
    val isDemoData: Boolean = false
)

@Entity(
    tableName = "group_rules",
    indices = [Index(value = ["conversationId"])]
)
data class GroupRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationId: Long,
    val keyword: String,
    val action: String, // PROMOTE_URGENT, FILTER_NOISE, ALWAYS_SPEAK
    val isEnabled: Boolean = true
)

@Entity(
    tableName = "vip_senders",
    indices = [Index(value = ["conversationId"])]
)
data class VIPSenderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationId: Long,
    val senderName: String,
    val alwaysAnnounce: Boolean = true
)

@Entity(
    tableName = "speech_history",
    indices = [Index(value = ["spokenAt"])]
)
data class SpeechHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val messageId: Long? = null,
    val title: String,
    val spokenText: String,
    val outputRoute: String = "Speaker",
    val status: String = "COMPLETED", // COMPLETED, SKIPPED, INTERRUPTED
    val spokenAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ai_usage",
    indices = [Index(value = ["timestamp"])]
)
data class AIUsageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val providerName: String,
    val operation: String,
    val success: Boolean,
    val latencyMs: Long = 0L,
    val errorMessage: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "processing_events",
    indices = [Index(value = ["timestamp"])]
)
data class ProcessingEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val stage: String,
    val status: String,
    val detail: String,
    val timestamp: Long = System.currentTimeMillis()
)
