package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.data.local.AppDatabase
import com.example.data.local.entity.ConversationEntity
import com.example.data.local.entity.MessageEntity
import com.example.data.local.entity.TaskEntity
import com.example.domain.parser.WhatsAppNotificationParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class BackupExportManager(
    private val context: Context,
    private val database: AppDatabase
) {
    suspend fun exportToJsonString(): String = withContext(Dispatchers.IO) {
        val conversations = database.conversationDao().getAllOnce()
        val messages = database.messageDao().getPaged(1000, 0)
        val tasks = database.taskReminderDao().observeTasks().first()

        val root = JSONObject()
        root.put("exportedAt", System.currentTimeMillis())
        root.put("app", "WhatsAppAIAssistant")

        val convArray = JSONArray()
        conversations.forEach { c ->
            convArray.put(JSONObject().apply {
                put("conversationKey", c.conversationKey)
                put("name", c.name)
                put("packageName", c.packageName)
                put("isGroup", c.isGroup)
                put("priority", c.priority)
                put("readingMode", c.readingMode)
                put("messageCount", c.messageCount)
                put("lastMessageAt", c.lastMessageAt)
            })
        }
        root.put("conversations", convArray)

        val msgArray = JSONArray()
        messages.forEach { m ->
            msgArray.put(JSONObject().apply {
                put("conversationName", m.conversationName)
                put("senderName", m.senderName)
                put("redactedText", m.redactedText)
                put("timestamp", m.timestamp)
                put("priority", m.priority)
                put("classification", m.classification)
                put("packageName", m.packageName)
            })
        }
        root.put("messages", msgArray)

        val taskArray = JSONArray()
        tasks.forEach { t ->
            taskArray.put(JSONObject().apply {
                put("title", t.title)
                put("groupName", t.groupName)
                put("senderName", t.senderName)
                put("deadlineLabel", t.deadlineLabel)
                put("priority", t.priority)
                put("status", t.status)
            })
        }
        root.put("tasks", taskArray)

        root.toString(2)
    }

    suspend fun writeExportToUri(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val json = exportToJsonString()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open output stream")
            json.length
        }
    }

    suspend fun restoreFromUri(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: error("Unable to read backup file")
            val root = JSONObject(text)
            var restored = 0

            val messages = root.optJSONArray("messages") ?: JSONArray()
            for (i in 0 until messages.length()) {
                val obj = messages.getJSONObject(i)
                val convName = obj.optString("conversationName", "Restored Chat")
                val pkg = obj.optString("packageName", "com.whatsapp")
                val convKey = "$pkg:${convName.lowercase()}"
                val existingConv = database.conversationDao().findByKey(convKey)
                val convId = existingConv?.id ?: database.conversationDao().upsert(
                    ConversationEntity(
                        conversationKey = convKey,
                        name = convName,
                        packageName = pkg,
                        lastMessagePreview = obj.optString("redactedText").take(80),
                        lastMessageAt = obj.optLong("timestamp", System.currentTimeMillis())
                    )
                )
                val body = obj.optString("redactedText")
                val sender = obj.optString("senderName", "Unknown")
                val ts = obj.optLong("timestamp", System.currentTimeMillis())
                val hash = WhatsAppNotificationParser.buildDedupHash(pkg, convKey, sender, body, ts)
                val inserted = database.messageDao().insert(
                    MessageEntity(
                        conversationId = convId,
                        conversationName = convName,
                        senderName = sender,
                        rawText = body,
                        redactedText = body,
                        packageName = pkg,
                        timestamp = ts,
                        priority = obj.optString("priority", "P3"),
                        classification = obj.optString("classification", "Restored"),
                        dedupHash = hash
                    )
                )
                if (inserted > 0) restored++
            }

            val tasks = root.optJSONArray("tasks") ?: JSONArray()
            for (i in 0 until tasks.length()) {
                val obj = tasks.getJSONObject(i)
                database.taskReminderDao().upsertTask(
                    TaskEntity(
                        title = obj.optString("title", "Restored Task"),
                        groupName = obj.optString("groupName", "Restored"),
                        senderName = obj.optString("senderName", "Self"),
                        deadlineLabel = obj.optString("deadlineLabel", "Today"),
                        priority = obj.optString("priority", "P2"),
                        status = obj.optString("status", "PENDING")
                    )
                )
                restored++
            }
            restored
        }
    }

    suspend fun deleteConversationHistory(conversationId: Long) = withContext(Dispatchers.IO) {
        database.messageDao().deleteByConversation(conversationId)
        database.vaultDao().deleteAttachmentsByConversation(conversationId)
        database.vaultDao().deleteLinksByConversation(conversationId)
        database.conversationDao().deleteById(conversationId)
    }

    suspend fun deleteAllHistory() = withContext(Dispatchers.IO) {
        database.messageDao().deleteAll()
        database.conversationDao().deleteAll()
        database.senderDao().deleteAll()
        database.vaultDao().deleteAllAttachments()
        database.vaultDao().deleteAllLinks()
        database.taskReminderDao().deleteAllTasks()
        database.taskReminderDao().deleteAllReminders()
        database.summaryDao().deleteAll()
        database.telemetryDao().clearSpeechHistory()
        database.telemetryDao().clearProcessingEvents()
    }
}
