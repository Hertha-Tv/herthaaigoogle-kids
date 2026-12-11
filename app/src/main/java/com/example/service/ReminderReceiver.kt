package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R

/** Shows a notification shortly before a marked program starts. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val channel = intent.getStringExtra(EXTRA_CHANNEL_NAME).orEmpty()
        val program = intent.getStringExtra(EXTRA_PROGRAM_TITLE).orEmpty()
        if (channel.isBlank()) return

        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Sendungs-Erinnerungen", NotificationManager.IMPORTANCE_HIGH)
        )
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            (channel + program).hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_hometv_notif)
            .setContentTitle("Gleich im TV: $channel")
            .setContentText(program)
            .setStyle(NotificationCompat.BigTextStyle().bigText(program))
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        manager.notify((channel + program).hashCode(), notification)
    }

    companion object {
        const val CHANNEL_ID = "hertha_reminders"
        const val EXTRA_CHANNEL_NAME = "reminder_channel"
        const val EXTRA_PROGRAM_TITLE = "reminder_program"
    }
}
