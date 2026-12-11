package com.example.service

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import com.example.WhatsAppAssistantApp
import com.example.domain.parser.WhatsAppNotificationParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

object NotificationActionCache {
    private val cache = object : LinkedHashMap<String, PendingIntent>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, PendingIntent>?): Boolean {
            return size > 64
        }
    }

    @Synchronized
    fun put(dedupHash: String, intent: PendingIntent?) {
        if (intent != null) {
            cache[dedupHash] = intent
        }
    }

    @Synchronized
    fun get(dedupHash: String): PendingIntent? = cache[dedupHash]
}

object ListenerConnectionState {
    private val _isServiceBound = MutableStateFlow(false)
    val isServiceBound: StateFlow<Boolean> = _isServiceBound.asStateFlow()

    fun setBound(bound: Boolean) {
        _isServiceBound.value = bound
    }
}

object NotificationPermissionHelper {
    fun isNotificationAccessGranted(context: Context): Boolean {
        val enabledPackages = NotificationManagerCompat.getEnabledListenerPackages(context)
        return enabledPackages.contains(context.packageName)
    }

    fun openNotificationAccessSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).apply {
                putExtra(
                    Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                    ComponentName(context, WhatsAppNotificationListenerService::class.java).flattenToString()
                )
            }
        } else {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure {
                val fallback = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
            }
    }

    fun openAppDetailsSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = android.net.Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun requestRebindIfGranted(context: Context) {
        if (!isNotificationAccessGranted(context)) return
        runCatching {
            val component = ComponentName(context, WhatsAppNotificationListenerService::class.java)
            NotificationListenerService.requestRebind(component)
        }
    }

    fun isWhatsAppInstalled(context: Context): Boolean =
        isPackageInstalled(context, "com.whatsapp") || isPackageInstalled(context, "com.whatsapp.w4b")

    fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}

class WhatsAppNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onListenerConnected() {
        super.onListenerConnected()
        ListenerConnectionState.setBound(true)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        ListenerConnectionState.setBound(false)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (!WhatsAppNotificationParser.isSupportedPackage(sbn.packageName)) return

        val parsed = WhatsAppNotificationParser.parse(sbn)
        if (parsed.isEmpty()) return

        val contentIntent = sbn.notification?.contentIntent
        parsed.forEach { NotificationActionCache.put(it.dedupHash, contentIntent) }

        val app = applicationContext as? WhatsAppAssistantApp ?: return
        serviceScope.launch {
            runCatching {
                app.container.processingPipeline.processBatch(parsed, markAsDemo = false)
            }
        }
    }

    override fun onDestroy() {
        ListenerConnectionState.setBound(false)
        serviceScope.cancel()
        super.onDestroy()
    }
}
