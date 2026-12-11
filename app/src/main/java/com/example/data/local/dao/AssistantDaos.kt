package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.AIUsageEntity
import com.example.data.local.entity.AttachmentEntity
import com.example.data.local.entity.ConversationEntity
import com.example.data.local.entity.GroupRuleEntity
import com.example.data.local.entity.LinkEntity
import com.example.data.local.entity.MessageEntity
import com.example.data.local.entity.ProcessingEventEntity
import com.example.data.local.entity.ReminderEntity
import com.example.data.local.entity.SenderEntity
import com.example.data.local.entity.SpeechHistoryEntity
import com.example.data.local.entity.SummaryEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.VIPSenderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversations ORDER BY lastMessageAt DESC")
    fun observeAll(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations ORDER BY lastMessageAt DESC")
    suspend fun getAllOnce(): List<ConversationEntity>

    @Query("SELECT * FROM conversations WHERE conversationKey = :key LIMIT 1")
    suspend fun findByKey(key: String): ConversationEntity?

    @Query("SELECT * FROM conversations WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): ConversationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(conversation: ConversationEntity): Long

    @Update
    suspend fun update(conversation: ConversationEntity)

    @Query("DELETE FROM conversations WHERE id = :conversationId")
    suspend fun deleteById(conversationId: Long)

    @Query("DELETE FROM conversations WHERE isDemoData = 1")
    suspend fun deleteDemoData()

    @Query("DELETE FROM conversations")
    suspend fun deleteAll()
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp DESC")
    fun observeByConversation(conversationId: Long): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages ORDER BY timestamp DESC LIMIT :limit OFFSET :offset")
    suspend fun getPaged(limit: Int, offset: Int): List<MessageEntity>

    @Query(
        """
        SELECT * FROM messages
        WHERE redactedText LIKE '%' || :query || '%'
           OR senderName LIKE '%' || :query || '%'
           OR conversationName LIKE '%' || :query || '%'
        ORDER BY timestamp DESC
        LIMIT :limit
        """
    )
    suspend fun searchMessages(query: String, limit: Int = 50): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE timestamp >= :since ORDER BY timestamp DESC")
    suspend fun getSince(since: Long): List<MessageEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM messages WHERE dedupHash = :dedupHash)")
    suspend fun existsByHash(dedupHash: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(message: MessageEntity): Long

    @Query("UPDATE messages SET isSaved = :saved WHERE id = :messageId")
    suspend fun setSaved(messageId: Long, saved: Boolean)

    @Query("UPDATE messages SET isMarkedImportant = :important, priority = :priority WHERE id = :messageId")
    suspend fun setImportant(messageId: Long, important: Boolean, priority: String)

    @Query("UPDATE messages SET userOverridePriority = :priority, priority = :priority WHERE id = :messageId")
    suspend fun overridePriority(messageId: Long, priority: String)

    @Query("UPDATE messages SET speechStatus = :status WHERE id = :messageId")
    suspend fun updateSpeechStatus(messageId: Long, status: String)

    @Query("DELETE FROM messages WHERE conversationId = :conversationId")
    suspend fun deleteByConversation(conversationId: Long)

    @Query("DELETE FROM messages WHERE timestamp < :cutoff")
    suspend fun deleteOlderThan(cutoff: Long): Int

    @Query("DELETE FROM messages WHERE isDemoData = 1")
    suspend fun deleteDemoData()

    @Query("DELETE FROM messages")
    suspend fun deleteAll()
}

@Dao
interface SenderDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(sender: SenderEntity): Long

    @Query("SELECT * FROM senders WHERE senderKey = :key LIMIT 1")
    suspend fun findByKey(key: String): SenderEntity?

    @Query("DELETE FROM senders WHERE isDemoData = 1")
    suspend fun deleteDemoData()

    @Query("DELETE FROM senders")
    suspend fun deleteAll()
}

@Dao
interface VaultDao {
    @Query("SELECT * FROM attachments ORDER BY timestamp DESC")
    fun observeAttachments(): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM links ORDER BY timestamp DESC")
    fun observeLinks(): Flow<List<LinkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttachment(attachment: AttachmentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLink(link: LinkEntity): Long

    @Query("UPDATE attachments SET fileUri = :uri, extractedTextPreview = :preview, isLocallyAccessible = 1, sizeLabel = :sizeLabel WHERE id = :id")
    suspend fun linkLocalFile(id: Long, uri: String, preview: String?, sizeLabel: String)

    @Query("DELETE FROM attachments WHERE conversationId = :conversationId")
    suspend fun deleteAttachmentsByConversation(conversationId: Long)

    @Query("DELETE FROM links WHERE conversationId = :conversationId")
    suspend fun deleteLinksByConversation(conversationId: Long)

    @Query("DELETE FROM attachments WHERE isDemoData = 1")
    suspend fun deleteDemoAttachments()

    @Query("DELETE FROM links WHERE isDemoData = 1")
    suspend fun deleteDemoLinks()

    @Query("DELETE FROM attachments")
    suspend fun deleteAllAttachments()

    @Query("DELETE FROM links")
    suspend fun deleteAllLinks()
}

@Dao
interface TaskReminderDao {
    @Query("SELECT * FROM tasks ORDER BY CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END, dueAt ASC")
    fun observeTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE status = 'PENDING' ORDER BY dueAt ASC")
    suspend fun getPendingTasksOnce(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("UPDATE tasks SET status = :status WHERE id = :taskId")
    suspend fun updateStatus(taskId: Long, status: String)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTask(taskId: Long)

    @Query("SELECT * FROM reminders ORDER BY triggerAt ASC")
    fun observeReminders(): Flow<List<ReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderEntity): Long

    @Query("UPDATE reminders SET isFired = 1 WHERE id = :reminderId")
    suspend fun markReminderFired(reminderId: Long)

    @Query("DELETE FROM tasks WHERE isDemoData = 1")
    suspend fun deleteDemoTasks()

    @Query("DELETE FROM reminders WHERE isDemoData = 1")
    suspend fun deleteDemoReminders()

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()

    @Query("DELETE FROM reminders")
    suspend fun deleteAllReminders()
}

@Dao
interface SummaryDao {
    @Query("SELECT * FROM summaries ORDER BY generatedAt DESC")
    fun observeSummaries(): Flow<List<SummaryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(summary: SummaryEntity): Long

    @Query("DELETE FROM summaries WHERE isDemoData = 1")
    suspend fun deleteDemoData()

    @Query("DELETE FROM summaries")
    suspend fun deleteAll()
}

@Dao
interface RulesAndVipDao {
    @Query("SELECT * FROM group_rules WHERE conversationId = :conversationId")
    fun observeRules(conversationId: Long): Flow<List<GroupRuleEntity>>

    @Query("SELECT * FROM group_rules WHERE conversationId = :conversationId AND isEnabled = 1")
    suspend fun getActiveRules(conversationId: Long): List<GroupRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: GroupRuleEntity): Long

    @Query("DELETE FROM group_rules WHERE id = :ruleId")
    suspend fun deleteRule(ruleId: Long)

    @Query("SELECT * FROM vip_senders WHERE conversationId = :conversationId")
    fun observeVipSenders(conversationId: Long): Flow<List<VIPSenderEntity>>

    @Query("SELECT * FROM vip_senders WHERE conversationId = :conversationId")
    suspend fun getVipSendersOnce(conversationId: Long): List<VIPSenderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVipSender(vip: VIPSenderEntity): Long

    @Query("DELETE FROM vip_senders WHERE id = :vipId")
    suspend fun deleteVipSender(vipId: Long)
}

@Dao
interface TelemetryDao {
    @Query("SELECT * FROM speech_history ORDER BY spokenAt DESC LIMIT 100")
    fun observeSpeechHistory(): Flow<List<SpeechHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpeechHistory(entry: SpeechHistoryEntity): Long

    @Query("SELECT * FROM ai_usage ORDER BY timestamp DESC LIMIT 100")
    fun observeAiUsage(): Flow<List<AIUsageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAiUsage(entry: AIUsageEntity): Long

    @Query("SELECT * FROM processing_events ORDER BY timestamp DESC LIMIT 50")
    fun observeProcessingEvents(): Flow<List<ProcessingEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProcessingEvent(event: ProcessingEventEntity): Long

    @Query("DELETE FROM speech_history")
    suspend fun clearSpeechHistory()

    @Query("DELETE FROM ai_usage")
    suspend fun clearAiUsage()

    @Query("DELETE FROM processing_events")
    suspend fun clearProcessingEvents()
}
