package com.example.reminders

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
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.core.CrashGuard

object ReminderScheduler {
    const val CHANNEL_ID = "docscanner_reminders"
    const val ACTION_OPEN_REMINDER_DOC = "com.example.ACTION_OPEN_REMINDER_DOC"
    const val EXTRA_DOC_ID = "extra_reminder_doc_id"
    const val EXTRA_TITLE = "extra_reminder_title"
    const val EXTRA_NOTE = "extra_reminder_note"

    private const val WINDOW_LENGTH_MS = 15L * 60L * 1000L

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Belge Hatırlatıcıları",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Fatura, sözleşme ve garanti bitiş hatırlatıcıları"
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun scheduleReminder(
        context: Context,
        documentId: Long,
        documentTitle: String,
        note: String,
        triggerAtMs: Long
    ) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildBroadcastPendingIntent(
            context = context,
            documentId = documentId,
            title = documentTitle,
            note = note
        )
        val safeTrigger = triggerAtMs.coerceAtLeast(System.currentTimeMillis() + 10_000L)
        try {
            alarmManager.setWindow(
                AlarmManager.RTC_WAKEUP,
                safeTrigger,
                WINDOW_LENGTH_MS,
                pendingIntent
            )
        } catch (e: SecurityException) {
            CrashGuard.recordException(context, "Hatırlatıcı Alarm İzni", e)
            try {
                alarmManager.set(AlarmManager.RTC_WAKEUP, safeTrigger, pendingIntent)
            } catch (fallbackError: Throwable) {
                CrashGuard.recordException(context, "Hatırlatıcı Yedek Alarm", fallbackError)
            }
        }
    }

    fun cancelReminder(context: Context, documentId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildBroadcastPendingIntent(
            context = context,
            documentId = documentId,
            title = "",
            note = ""
        )
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
        NotificationManagerCompat.from(context).cancel(documentId.toInt())
    }

    private fun buildBroadcastPendingIntent(
        context: Context,
        documentId: Long,
        title: String,
        note: String
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_DOC_ID, documentId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_NOTE, note)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(
            context,
            documentId.toInt(),
            intent,
            flags
        )
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val documentId = intent.getLongExtra(ReminderScheduler.EXTRA_DOC_ID, -1L)
        if (documentId <= 0L) return
        if (!ReminderScheduler.hasNotificationPermission(context)) return

        val docTitle = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE)
            ?.takeIf { it.isNotBlank() } ?: "Belge Hatırlatıcısı"
        val note = intent.getStringExtra(ReminderScheduler.EXTRA_NOTE)
            ?.takeIf { it.isNotBlank() } ?: "Belgenizin hatırlatma tarihi geldi."

        ReminderScheduler.ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            action = ReminderScheduler.ACTION_OPEN_REMINDER_DOC
            putExtra(ReminderScheduler.EXTRA_DOC_ID, documentId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            documentId.toInt() + 10_000,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_shortcut_scan)
            .setContentTitle(docTitle)
            .setContentText(note)
            .setStyle(NotificationCompat.BigTextStyle().bigText(note))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(documentId.toInt(), notification)
        } catch (e: SecurityException) {
            CrashGuard.recordException(context, "Hatırlatıcı Bildirim Gönderimi", e)
        }
    }
}
