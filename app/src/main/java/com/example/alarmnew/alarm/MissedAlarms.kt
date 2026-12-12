package com.example.alarmnew.alarm

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.alarmnew.MainActivity
import com.example.alarmnew.R
import java.text.DateFormat
import java.util.Date

internal class MissedAlarms(private val context: Context) {
    @SuppressLint("MissingPermission") // areNotificationsEnabled also covers POST_NOTIFICATIONS.
    fun show(id: String, triggerAt: Long) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) return
        val channel = "missed_alarms"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(channel, context.getString(R.string.missed_channel), NotificationManager.IMPORTANCE_LOW),
            )
        }
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val time = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(triggerAt))
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_alarm_notification)
            .setContentTitle(context.getString(R.string.missed_alarm))
            .setContentText(time)
            .setWhen(triggerAt)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setSilent(true)
            .build()
        manager.notify("$id/$triggerAt", 2, notification)
    }
}
