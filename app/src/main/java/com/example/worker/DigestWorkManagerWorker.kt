package com.example.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.WhatsAppAssistantApp
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class DigestWorkManagerWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? WhatsAppAssistantApp ?: return Result.success()
        val container = app.container
        return runCatching {
            val settings = container.preferences.settingsFlow.first()
            container.digestGenerator.generateConsolidatedDigest(intervalLabel = "Scheduled (${settings.digestIntervalMinutes}m)")
            val cutoff = System.currentTimeMillis() - (settings.retentionDays * 24L * 60L * 60L * 1000L)
            container.database.messageDao().deleteOlderThan(cutoff)
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "whatsapp_ai_periodic_digest"

        fun schedule(context: Context, intervalMinutes: Int) {
            val safeMinutes = intervalMinutes.coerceAtLeast(15).toLong()
            val request = PeriodicWorkRequestBuilder<DigestWorkManagerWorker>(safeMinutes, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
