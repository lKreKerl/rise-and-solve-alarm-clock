package com.example.alarmnew.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.alarmnew.R

class RingingService : Service() {
    private val signal by lazy { AlarmSignal(this) }
    private var displayedAlarm: RingingAlarm? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val active = RingingState.alarm.value
        when {
            intent?.action == ACTION_START && active != null -> {
                showAlarm(active)
                signal.start()
            }

            intent?.action == ACTION_DISMISS && active != null && intent.ringingAlarm() == active -> {
                val next = RingingState.advance()
                Log.d("RingingService", "Alarm dismissed, another is waiting: ${next != null}")
                if (next != null) {
                    showAlarm(next, launchFullScreen = false)
                } else {
                    signal.stop()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf(startId)
                }
            }

            active == null -> stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        signal.stop()
        RingingState.clearIfCurrent(displayedAlarm)
        super.onDestroy()
    }

    private fun showAlarm(alarm: RingingAlarm, launchFullScreen: Boolean = true) {
        displayedAlarm = alarm
        val notification = notification(alarm, launchFullScreen)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun notification(alarm: RingingAlarm, launchFullScreen: Boolean): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, getString(R.string.alarm_channel), NotificationManager.IMPORTANCE_HIGH)
            channel.setSound(null, null)
            channel.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val screen = PendingIntent.getActivity(
            this,
            0,
            Intent(this, RingingActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val dismiss = PendingIntent.getService(this, 0, serviceIntent(this, ACTION_DISMISS, alarm), PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_alarm_notification)
            .setContentTitle(getString(R.string.ringing_title))
            .setContentText(getString(R.string.alarm_time_format, alarm.hour, alarm.minute))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setOngoing(true)
            .setContentIntent(screen)
            .setOnlyAlertOnce(!launchFullScreen)
            .addAction(0, getString(R.string.dismiss_alarm), dismiss)
            .apply { if (launchFullScreen) setFullScreenIntent(screen, true) }
            .build()
    }

    private fun Intent.ringingAlarm(): RingingAlarm? {
        val id = data?.pathSegments?.firstOrNull() ?: return null
        val timestamp = getLongExtra(AlarmReceiver.EXTRA_TRIGGER_AT, -1)
        if (timestamp <= 0) return null
        return RingingAlarm(id, timestamp, getIntExtra(EXTRA_HOUR, 0), getIntExtra(EXTRA_MINUTE, 0))
    }

    internal companion object {
        private const val NOTIFICATION_ID = 1
        private const val CHANNEL_ID = "ringing_alarms"
        private const val ACTION_START = "com.example.alarmnew.action.START_RINGING"
        private const val ACTION_DISMISS = "com.example.alarmnew.action.DISMISS_RINGING"
        private const val EXTRA_HOUR = "hour"
        private const val EXTRA_MINUTE = "minute"

        fun start(context: Context, alarm: RingingAlarm) {
            if (!RingingState.enqueue(alarm)) return
            try {
                val intent = Intent(context, RingingService::class.java).setAction(ACTION_START)
                ContextCompat.startForegroundService(context, intent)
            } catch (exception: RuntimeException) {
                RingingState.clearIfCurrent(alarm)
                throw exception
            }
        }

        fun dismiss(context: Context, alarm: RingingAlarm) {
            context.startService(serviceIntent(context, ACTION_DISMISS, alarm))
        }

        private fun serviceIntent(context: Context, action: String, alarm: RingingAlarm) =
            Intent(context, RingingService::class.java).apply {
                this.action = action
                data = Uri.Builder().scheme("alarmnew").authority("ringing")
                    .appendPath(alarm.id).appendPath(alarm.triggerAt.toString()).build()
                putExtra(AlarmReceiver.EXTRA_TRIGGER_AT, alarm.triggerAt)
                putExtra(EXTRA_HOUR, alarm.hour)
                putExtra(EXTRA_MINUTE, alarm.minute)
            }
    }
}
