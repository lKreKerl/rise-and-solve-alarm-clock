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
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.alarmnew.R

class RingingService : Service() {
    private val signal by lazy { AlarmSignal(this) }
    private val handler = Handler(Looper.getMainLooper())
    private var displayedAlarm: RingingAlarm? = null
    private var musicMuted = false
    private var challengeShown = false
    private var resumeMusic: Runnable? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val active = RingingState.alarm.value
        when {
            intent?.action == ACTION_START && active != null -> startAlarm(active, fromQueue = false)

            intent?.action == ACTION_DISMISS && active != null && intent.matches(active) -> {
                if (active.tasks.isEmpty() || intent.getBooleanExtra(EXTRA_TASKS_COMPLETED, false)) finishAlarm(startId)
            }

            intent?.action == ACTION_CHALLENGE_SHOWN && active != null && active.tasks.isNotEmpty() && intent.matches(active) -> {
                if (!challengeShown) {
                    challengeShown = true
                    postponeMusic(active)
                }
            }

            intent?.action == ACTION_CHALLENGE_TOUCH && active != null && active.tasks.isNotEmpty() && intent.matches(active) -> {
                postponeMusic(active)
            }

            intent?.action == ACTION_SNOOZE && active != null && active.snoozeEnabled && intent.matches(active) -> {
                if (AlarmController(this).snooze(active)) finishAlarm(startId)
                else Toast.makeText(this, R.string.snooze_unavailable, Toast.LENGTH_SHORT).show()
            }

            active == null -> stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        cancelMusicTimer()
        signal.stop()
        RingingState.clearIfCurrent(displayedAlarm)
        super.onDestroy()
    }

    private fun finishAlarm(startId: Int) {
        cancelMusicTimer()
        val next = RingingState.advance()
        Log.d("RingingService", "Alarm finished, another is waiting: ${next != null}")
        if (next != null) {
            startAlarm(next, fromQueue = true)
        } else {
            signal.stop()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf(startId)
        }
    }

    private fun startAlarm(alarm: RingingAlarm, fromQueue: Boolean) {
        val previous = displayedAlarm
        val wasMuted = musicMuted
        val hasTasks = alarm.tasks.isNotEmpty()
        challengeShown = false
        showAlarm(alarm, launchFullScreen = !fromQueue)

        if (!fromQueue) {
            signal.start(alarm.ringtoneUri, playMusic = !hasTasks)
        } else if (hasTasks) {
            signal.stopAudio()
        } else if (wasMuted || previous?.ringtoneUri != alarm.ringtoneUri) {
            signal.changeRingtone(alarm.ringtoneUri)
        }
        musicMuted = hasTasks
        if (hasTasks) postponeMusic(alarm)
    }

    private fun postponeMusic(alarm: RingingAlarm) {
        cancelMusicTimer()
        if (!musicMuted) {
            musicMuted = true
            signal.stopAudio()
        }
        val resume = Runnable {
            resumeMusic = null
            if (RingingState.alarm.value == alarm) {
                musicMuted = false
                signal.changeRingtone(alarm.ringtoneUri)
            }
        }
        resumeMusic = resume
        handler.postDelayed(resume, CHALLENGE_INACTIVITY_MILLIS)
    }

    private fun cancelMusicTimer() {
        resumeMusic?.let(handler::removeCallbacks)
        resumeMusic = null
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
            .apply {
                if (launchFullScreen) setFullScreenIntent(screen, true)
                if (alarm.tasks.isEmpty()) addAction(0, getString(R.string.dismiss_alarm), notificationAction(ACTION_DISMISS, alarm))
                if (alarm.snoozeEnabled) addAction(0, getString(R.string.snooze_alarm), notificationAction(ACTION_SNOOZE, alarm))
            }
            .build()
    }

    private fun notificationAction(action: String, alarm: RingingAlarm): PendingIntent =
        PendingIntent.getService(this, 0, serviceIntent(this, action, alarm), PendingIntent.FLAG_IMMUTABLE)

    private fun Intent.matches(alarm: RingingAlarm) = data?.pathSegments?.firstOrNull() == alarm.id &&
        getLongExtra(AlarmReceiver.EXTRA_TRIGGER_AT, -1) == alarm.triggerAt

    internal companion object {
        private const val NOTIFICATION_ID = 1
        const val CHANNEL_ID = "ringing_alarms"
        private const val ACTION_START = "com.example.alarmnew.action.START_RINGING"
        private const val ACTION_DISMISS = "com.example.alarmnew.action.DISMISS_RINGING"
        private const val ACTION_SNOOZE = "com.example.alarmnew.action.SNOOZE_RINGING"
        private const val ACTION_CHALLENGE_SHOWN = "com.example.alarmnew.action.CHALLENGE_SHOWN"
        private const val ACTION_CHALLENGE_TOUCH = "com.example.alarmnew.action.CHALLENGE_TOUCH"
        private const val EXTRA_TASKS_COMPLETED = "tasksCompleted"
        private const val CHALLENGE_INACTIVITY_MILLIS = 15_000L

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

        fun dismiss(context: Context, alarm: RingingAlarm, tasksCompleted: Boolean = false) {
            context.startService(
                serviceIntent(context, ACTION_DISMISS, alarm).putExtra(EXTRA_TASKS_COMPLETED, tasksCompleted),
            )
        }

        fun snooze(context: Context, alarm: RingingAlarm) {
            context.startService(serviceIntent(context, ACTION_SNOOZE, alarm))
        }

        fun challengeShown(context: Context, alarm: RingingAlarm) {
            context.startService(serviceIntent(context, ACTION_CHALLENGE_SHOWN, alarm))
        }

        fun challengeTouched(context: Context, alarm: RingingAlarm) {
            context.startService(serviceIntent(context, ACTION_CHALLENGE_TOUCH, alarm))
        }

        private fun serviceIntent(context: Context, action: String, alarm: RingingAlarm) =
            Intent(context, RingingService::class.java).apply {
                this.action = action
                data = Uri.Builder().scheme("alarmnew").authority("ringing")
                    .appendPath(alarm.id).appendPath(alarm.triggerAt.toString()).build()
                putExtra(AlarmReceiver.EXTRA_TRIGGER_AT, alarm.triggerAt)
            }
    }
}
