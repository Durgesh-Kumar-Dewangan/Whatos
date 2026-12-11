package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.ConversationDao
import com.example.data.local.dao.MessageDao
import com.example.data.local.dao.RulesAndVipDao
import com.example.data.local.dao.SenderDao
import com.example.data.local.dao.SummaryDao
import com.example.data.local.dao.TaskReminderDao
import com.example.data.local.dao.TelemetryDao
import com.example.data.local.dao.VaultDao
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

@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        SenderEntity::class,
        AttachmentEntity::class,
        LinkEntity::class,
        TaskEntity::class,
        ReminderEntity::class,
        SummaryEntity::class,
        GroupRuleEntity::class,
        VIPSenderEntity::class,
        SpeechHistoryEntity::class,
        AIUsageEntity::class,
        ProcessingEventEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
    abstract fun senderDao(): SenderDao
    abstract fun vaultDao(): VaultDao
    abstract fun taskReminderDao(): TaskReminderDao
    abstract fun summaryDao(): SummaryDao
    abstract fun rulesAndVipDao(): RulesAndVipDao
    abstract fun telemetryDao(): TelemetryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Reserved schema migration hook for future database upgrades
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "whatsapp_ai_assistant.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
