package com.example.data.demo

import com.example.data.local.AppDatabase
import com.example.data.local.entity.AttachmentEntity
import com.example.data.local.entity.ConversationEntity
import com.example.data.local.entity.LinkEntity
import com.example.data.local.entity.MessageEntity
import com.example.data.local.entity.PriorityLevel
import com.example.data.local.entity.ReadingMode
import com.example.data.local.entity.SummaryEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.VIPSenderEntity
import com.example.domain.parser.WhatsAppNotificationParser

class DemoDataSeeder(private val database: AppDatabase) {

    suspend fun loadSampleDemoData() {
        val now = System.currentTimeMillis()
        val convDao = database.conversationDao()
        val msgDao = database.messageDao()
        val vaultDao = database.vaultDao()
        val taskDao = database.taskReminderDao()
        val summaryDao = database.summaryDao()
        val vipDao = database.rulesAndVipDao()

        val officeId = convDao.upsert(
            ConversationEntity(
                conversationKey = "com.whatsapp:office team",
                name = "Office Team",
                packageName = "com.whatsapp",
                isGroup = true,
                isMonitoringEnabled = true,
                priority = PriorityLevel.P1.code,
                readingMode = ReadingMode.IMPORTANT_ONLY.name,
                digestIntervalMinutes = 30,
                messageCount = 12,
                lastMessagePreview = "Meeting tomorrow at 10 AM. Bring the project report.",
                lastMessageAt = now - 600_000L,
                isDemoData = true
            )
        )
        val collegeId = convDao.upsert(
            ConversationEntity(
                conversationKey = "com.whatsapp:college cse (ai)",
                name = "College CSE (AI)",
                packageName = "com.whatsapp",
                isGroup = true,
                isMonitoringEnabled = true,
                priority = PriorityLevel.P2.code,
                readingMode = ReadingMode.IMPORTANT_ONLY.name,
                digestIntervalMinutes = 60,
                messageCount = 8,
                lastMessagePreview = "Assignment deadline extended to Friday.",
                lastMessageAt = now - 1_800_000L,
                isDemoData = true
            )
        )
        val familyId = convDao.upsert(
            ConversationEntity(
                conversationKey = "com.whatsapp:family group",
                name = "Family Group",
                packageName = "com.whatsapp",
                isGroup = true,
                isMonitoringEnabled = true,
                priority = PriorityLevel.P2.code,
                readingMode = ReadingMode.SCHEDULED_DIGEST.name,
                digestIntervalMinutes = 120,
                messageCount = 6,
                lastMessagePreview = "Family gathering on Sunday at 6 PM.",
                lastMessageAt = now - 3_600_000L,
                isDemoData = true
            )
        )
        convDao.upsert(
            ConversationEntity(
                conversationKey = "com.whatsapp:friends forever",
                name = "Friends Forever",
                packageName = "com.whatsapp",
                isGroup = true,
                isMonitoringEnabled = false,
                priority = PriorityLevel.P4.code,
                readingMode = ReadingMode.MUTED.name,
                messageCount = 24,
                lastMessagePreview = "Haha check this meme out!",
                lastMessageAt = now - 7_200_000L,
                isDemoData = true
            )
        )

        vipDao.insertVipSender(VIPSenderEntity(conversationId = officeId, senderName = "Anuj (Manager)", alwaysAnnounce = true))

        val m1Text = "Meeting tomorrow at 10 AM. Bring the Project_Report.pdf and updated Presentation.pptx slides. Join: https://meet.google.com/abc-defg-hij"
        val m1Id = msgDao.insert(
            MessageEntity(
                conversationId = officeId,
                conversationName = "Office Team",
                senderName = "Anuj (Manager)",
                rawText = m1Text,
                redactedText = m1Text,
                timestamp = now - 600_000L,
                priority = PriorityLevel.P1.code,
                classification = "Meeting & Task",
                isMarkedImportant = true,
                hasDeadline = true,
                hasTask = true,
                attachmentFilename = "Project_Report.pdf",
                extractedLink = "https://meet.google.com/abc-defg-hij",
                speechStatus = "SPOKEN",
                dedupHash = WhatsAppNotificationParser.buildDedupHash("com.whatsapp", "office", "anuj", m1Text, now - 600_000L),
                isDemoData = true
            )
        )

        val m2Text = "Assignment deadline extended to Friday 5:00 PM. See Assignment_Guidelines.docx"
        val m2Id = msgDao.insert(
            MessageEntity(
                conversationId = collegeId,
                conversationName = "College CSE (AI)",
                senderName = "Prof. Sharma",
                rawText = m2Text,
                redactedText = m2Text,
                timestamp = now - 1_800_000L,
                priority = PriorityLevel.P2.code,
                classification = "Deadline",
                isMarkedImportant = true,
                hasDeadline = true,
                hasTask = true,
                attachmentFilename = "Assignment_Guidelines.docx",
                speechStatus = "SPOKEN",
                dedupHash = WhatsAppNotificationParser.buildDedupHash("com.whatsapp", "college", "sharma", m2Text, now - 1_800_000L),
                isDemoData = true
            )
        )

        val m3Text = "Family gathering on Sunday. Please buy items for gathering and check Event_Poster.jpg at https://maps.app.goo.gl/samplelocation"
        val m3Id = msgDao.insert(
            MessageEntity(
                conversationId = familyId,
                conversationName = "Family Group",
                senderName = "Mom",
                rawText = m3Text,
                redactedText = m3Text,
                timestamp = now - 3_600_000L,
                priority = PriorityLevel.P2.code,
                classification = "Task",
                isMarkedImportant = true,
                hasTask = true,
                attachmentFilename = "Event_Poster.jpg",
                extractedLink = "https://maps.app.goo.gl/samplelocation",
                speechStatus = "PENDING",
                dedupHash = WhatsAppNotificationParser.buildDedupHash("com.whatsapp", "family", "mom", m3Text, now - 3_600_000L),
                isDemoData = true
            )
        )

        val m4Text = "Ok haha 👍"
        msgDao.insert(
            MessageEntity(
                conversationId = officeId,
                conversationName = "Office Team",
                senderName = "Rohan",
                rawText = m4Text,
                redactedText = m4Text,
                timestamp = now - 5_400_000L,
                priority = PriorityLevel.P5.code,
                classification = "Noise",
                isFiltered = true,
                speechStatus = "MUTED",
                dedupHash = WhatsAppNotificationParser.buildDedupHash("com.whatsapp", "office", "rohan", m4Text, now - 5_400_000L),
                isDemoData = true
            )
        )

        if (m1Id > 0) {
            vaultDao.insertAttachment(
                AttachmentEntity(
                    messageId = m1Id, conversationId = officeId, groupName = "Office Team",
                    senderName = "Anuj (Manager)", filename = "Project_Report.pdf", fileType = "PDF",
                    sizeLabel = "Sample • 2.4 MB (metadata)", timestamp = now - 600_000L, isDemoData = true
                )
            )
            vaultDao.insertAttachment(
                AttachmentEntity(
                    messageId = m1Id, conversationId = officeId, groupName = "Office Team",
                    senderName = "Anuj (Manager)", filename = "Presentation.pptx", fileType = "PPT",
                    sizeLabel = "Sample • 5.6 MB (metadata)", timestamp = now - 900_000L, isDemoData = true
                )
            )
            vaultDao.insertLink(
                LinkEntity(
                    messageId = m1Id, conversationId = officeId, groupName = "Office Team",
                    senderName = "Anuj (Manager)", url = "https://meet.google.com/abc-defg-hij",
                    linkType = "MEET", title = "Office Team Standup Meet", timestamp = now - 600_000L, isDemoData = true
                )
            )
        }
        if (m2Id > 0) {
            vaultDao.insertAttachment(
                AttachmentEntity(
                    messageId = m2Id, conversationId = collegeId, groupName = "College CSE (AI)",
                    senderName = "Prof. Sharma", filename = "Assignment_Guidelines.docx", fileType = "DOC",
                    sizeLabel = "Sample • 1.8 MB (metadata)", timestamp = now - 1_800_000L, isDemoData = true
                )
            )
        }
        if (m3Id > 0) {
            vaultDao.insertAttachment(
                AttachmentEntity(
                    messageId = m3Id, conversationId = familyId, groupName = "Family Group",
                    senderName = "Mom", filename = "Event_Poster.jpg", fileType = "IMG",
                    sizeLabel = "Sample • 1.2 MB (metadata)", timestamp = now - 3_600_000L, isDemoData = true
                )
            )
            vaultDao.insertLink(
                LinkEntity(
                    messageId = m3Id, conversationId = familyId, groupName = "Family Group",
                    senderName = "Mom", url = "https://maps.app.goo.gl/samplelocation",
                    linkType = "MAP", title = "Family Gathering Venue", timestamp = now - 3_600_000L, isDemoData = true
                )
            )
        }

        taskDao.upsertTask(
            TaskEntity(
                messageId = if (m1Id > 0) m1Id else null,
                title = "Submit project report",
                description = "Bring Project_Report.pdf to 10 AM meeting",
                sourceMessage = m1Text,
                groupName = "Office Team",
                senderName = "Anuj (Manager)",
                deadlineLabel = "Fri, 13 Dec • 5:00 PM",
                dueDateText = "Fri, 13 Dec",
                dueTimeText = "5:00 PM",
                dueAt = now + 86_400_000L,
                priority = PriorityLevel.P1.code,
                status = "PENDING",
                isDemoData = true
            )
        )
        taskDao.upsertTask(
            TaskEntity(
                messageId = if (m2Id > 0) m2Id else null,
                title = "Complete assignment",
                description = "Follow Assignment_Guidelines.docx",
                sourceMessage = m2Text,
                groupName = "College CSE (AI)",
                senderName = "Prof. Sharma",
                deadlineLabel = "Fri, 13 Dec",
                dueDateText = "Fri, 13 Dec",
                dueTimeText = "11:59 PM",
                dueAt = now + 172_800_000L,
                priority = PriorityLevel.P2.code,
                status = "PENDING",
                isDemoData = true
            )
        )
        taskDao.upsertTask(
            TaskEntity(
                messageId = if (m3Id > 0) m3Id else null,
                title = "Buy items for gathering",
                description = "Sunday family dinner preparation",
                sourceMessage = m3Text,
                groupName = "Family Group",
                senderName = "Mom",
                deadlineLabel = "Sun, 15 Dec",
                dueDateText = "Sun, 15 Dec",
                dueTimeText = "4:00 PM",
                dueAt = now + 259_200_000L,
                priority = PriorityLevel.P2.code,
                status = "COMPLETED",
                isDemoData = true
            )
        )

        summaryDao.insert(
            SummaryEntity(
                conversationId = officeId,
                groupName = "Office Team",
                intervalLabel = "Morning",
                updateCount = 2,
                summaryText = "Meeting at 10 AM • Bring Project_Report.pdf & updated slides",
                decisionsText = "Sprint review scheduled at 10 AM",
                deadlinesText = "Project report due Fri 5 PM",
                generatedAt = now - 300_000L,
                isDemoData = true
            )
        )
        summaryDao.insert(
            SummaryEntity(
                conversationId = collegeId,
                groupName = "College CSE (AI)",
                intervalLabel = "Morning",
                updateCount = 2,
                summaryText = "Assignment deadline extended to Friday • Guidelines shared",
                deadlinesText = "Assignment extended to Friday",
                generatedAt = now - 900_000L,
                isDemoData = true
            )
        )
        summaryDao.insert(
            SummaryEntity(
                conversationId = familyId,
                groupName = "Family Group",
                intervalLabel = "Morning",
                updateCount = 1,
                summaryText = "Gathering on Sunday at 6 PM • Venue map shared",
                generatedAt = now - 1_500_000L,
                isDemoData = true
            )
        )
    }

    suspend fun clearSampleDemoData() {
        database.conversationDao().deleteDemoData()
        database.messageDao().deleteDemoData()
        database.senderDao().deleteDemoData()
        database.vaultDao().deleteDemoAttachments()
        database.vaultDao().deleteDemoLinks()
        database.taskReminderDao().deleteDemoTasks()
        database.taskReminderDao().deleteDemoReminders()
        database.summaryDao().deleteDemoData()
    }
}
