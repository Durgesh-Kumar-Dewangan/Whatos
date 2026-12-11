package com.example.receiver

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.WhatsAppAssistantApp
import com.example.worker.DigestWorkManagerWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val title = intent?.getStringExtra(EXTRA_TITLE) ?: "Task Reminder"
        val detail = intent?.getStringExtra(EXTRA_DETAIL) ?: "Scheduled WhatsApp task reminder"
        val reminderId = intent?.getLongExtra(EXTRA_REMINDER_ID, 0L) ?: 0L

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Task Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                )
            )
        }

        val tapIntent = PendingIntent.getActivity(
            context,
            reminderId.toInt(),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

        if (canNotify) {
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_assistant)
                .setContentTitle(title)
                .setContentText(detail)
                .setContentIntent(tapIntent)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()

            nm.notify(5000 + reminderId.toInt(), notification)
        }

        if (reminderId > 0L) {
            val app = context.applicationContext as? WhatsAppAssistantApp ?: return
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    app.container.database.taskReminderDao().markReminderFired(reminderId)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val CHANNEL_ID = "task_reminder_channel"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_DETAIL = "extra_detail"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"

        fun scheduleReminder(context: Context, reminderId: Long, triggerAtMillis: Long, title: String, detail: String) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
                putExtra(EXTRA_REMINDER_ID, reminderId)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_DETAIL, detail)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                reminderId.toInt(),
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        }
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val app = context.applicationContext as? WhatsAppAssistantApp ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = app.container.preferences.settingsFlow.first()
                DigestWorkManagerWorker.schedule(context, settings.digestIntervalMinutes)
                val now = System.currentTimeMillis()
                val reminders = app.container.database.taskReminderDao().observeReminders().first()
                reminders.filter { !it.isFired && it.triggerAt > now }.forEach { r ->
                    ReminderAlarmReceiver.scheduleReminder(
                        context = context,
                        reminderId = r.id,
                        triggerAtMillis = r.triggerAt,
                        title = "WhatsApp Task: ${r.title}",
                        detail = "Scheduled reminder restored after restart"
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
