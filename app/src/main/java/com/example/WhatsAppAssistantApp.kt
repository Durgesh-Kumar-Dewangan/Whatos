package com.example

import android.app.Application
import com.example.di.AppContainer
import com.example.worker.DigestWorkManagerWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class WhatsAppAssistantApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            runCatching {
                val settings = container.preferences.settingsFlow.first()
                DigestWorkManagerWorker.schedule(this@WhatsAppAssistantApp, settings.digestIntervalMinutes)
            }
        }
    }
}
