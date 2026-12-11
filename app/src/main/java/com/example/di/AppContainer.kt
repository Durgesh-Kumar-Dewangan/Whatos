package com.example.di

import android.content.Context
import com.example.data.backup.BackupExportManager
import com.example.data.demo.DemoDataSeeder
import com.example.data.local.AppDatabase
import com.example.data.preferences.AppPreferencesRepository
import com.example.domain.ai.AiRepository
import com.example.domain.ai.LocalGroundedAiRepository
import com.example.domain.digest.DigestGenerator
import com.example.domain.processing.MessageProcessingPipeline
import com.example.security.KeystoreCryptoManager
import com.example.service.AudioRoutingManager
import com.example.service.SpeechQueueManager

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val cryptoManager = KeystoreCryptoManager()
    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }
    val preferences: AppPreferencesRepository by lazy {
        AppPreferencesRepository(appContext, cryptoManager)
    }
    val audioRoutingManager: AudioRoutingManager by lazy {
        AudioRoutingManager(appContext)
    }
    val speechQueueManager: SpeechQueueManager by lazy {
        SpeechQueueManager(appContext, database, preferences, audioRoutingManager)
    }
    val processingPipeline: MessageProcessingPipeline by lazy {
        MessageProcessingPipeline(database, preferences, speechQueueManager)
    }
    val aiRepository: AiRepository by lazy {
        LocalGroundedAiRepository(database, preferences)
    }
    val digestGenerator: DigestGenerator by lazy {
        DigestGenerator(database, aiRepository)
    }
    val demoDataSeeder: DemoDataSeeder by lazy {
        DemoDataSeeder(database)
    }
    val backupExportManager: BackupExportManager by lazy {
        BackupExportManager(appContext, database)
    }
}
