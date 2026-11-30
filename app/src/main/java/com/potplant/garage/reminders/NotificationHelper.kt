package com.potplant.garage.reminders

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.potplant.garage.MainActivity
import com.potplant.garage.R

object NotificationHelper {
    private const val CHANNEL_ID = "garage_reminders"

    // Android groups notifications into "channels" so users can mute one kind.
    // Create it once when the app starts (creating it again does nothing).
    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID, "Garage reminders", NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = "Renewals, service and mileage reminders" }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    // We check areNotificationsEnabled() ourselves, so the permission lint warning is safe to silence.
    @SuppressLint("MissingPermission")
    fun show(context: Context, reminder: Reminder) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return

        // Tapping the notification opens the app.
        val openApp = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF00D1B2.toInt())                 // our teal tints the icon
            .setContentTitle(reminder.title)
            .setContentText(reminder.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(reminder.text)) // long text can expand
            .setContentIntent(openApp)
            .setAutoCancel(true)                          // swipe-free: tapping dismisses it
            .build()

        manager.notify(reminder.id, notification)
    }
}