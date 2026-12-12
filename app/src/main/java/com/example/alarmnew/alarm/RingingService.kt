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
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.alarmnew.R

class RingingService : Service() {
    private val signal by lazy { AlarmSignal(this) }
    private val handler = Handler(Looper.getMainLooper())
    private var displayedAlarm: RingingAlarm? = null
    private var challengeShown = false
    private var latestStartId = 0
    private val autoStop = Runnable {
        val active = displayedAlarm ?: return@Runnable
        MissedAlarms(this).show(active.id, active.triggerAt)
        finishAlarm(latestStartId)
    }
    private val ringingWakeLock by lazy {
        getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AlarmNew:ringing")
            .apply { setReferenceCounted(false) }
    }
    private val resumeSignal = Runnable {
        val alarm = displayedAlarm
        if (alarm != null && alarm == RingingState.alarm.value) signal.start(alarm.ringtoneUri)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        latestStartId = startId
        RingingState.restore(this)
        val active = RingingState.alarm.value
        if (active == null) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        if (displayedAlarm == null) {
            startAlarm(active, fromQueue = false)
            if (displayedAlarm != active) return restartMode()
        }
        when {
            intent?.action == ACTION_DISMISS && intent.matches(active) -> {
                if (active.tasks.isEmpty() || intent.getBooleanExtra(EXTRA_TASKS_COMPLETED, false)) finishAlarm(startId)
            }

            intent?.action == ACTION_CHALLENGE_SHOWN && active.tasks.isNotEmpty() && intent.matches(active) -> {
                if (!challengeShown) {
                    challengeShown = true
                    postponeSignal()
                }
            }

            intent?.action == ACTION_CHALLENGE_TOUCH && active.tasks.isNotEmpty() && intent.matches(active) -> {
                postponeSignal()
            }

            intent?.action == ACTION_SNOOZE && active.snoozeEnabled && intent.matches(active) -> {
                if (AlarmController(this).snooze(active)) finishAlarm(startId)
                else Toast.makeText(this, R.string.snooze_unavailable, Toast.LENGTH_SHORT).show()
            }
        }
        return restartMode()
    }

    private fun restartMode() = if (RingingState.alarm.value == null) START_NOT_STICKY else START_STICKY

    override fun onDestroy() {
        cancelSignalTimer()
        signal.stop()
        if (RingingState.alarm.value == displayedAlarm) RingingState.clearMemory()
        super.onDestroy()
    }

    private fun finishAlarm(startId: Int) {
        cancelSignalTimer()
        displayedAlarm = null
        val next = RingingState.advance(this)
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
        challengeShown = false
        val remaining = alarm.deadlineElapsed - SystemClock.elapsedRealtime()
        showAlarm(alarm, launchFullScreen = !fromQueue && remaining > 0)
        if (remaining <= 0) {
            autoStop.run()
            return
        }
        // Handler delays use uptime. Bound the lock to this alarm even during silent challenges.
        ringingWakeLock.acquire(remaining + 5_000L)
        handler.postDelayed(autoStop, remaining)
        if (alarm.tasks.isEmpty()) signal.start(alarm.ringtoneUri) else postponeSignal()
    }

    private fun postponeSignal() {
        handler.removeCallbacks(resumeSignal)
        signal.stop()
        handler.postDelayed(resumeSignal, CHALLENGE_INACTIVITY_MILLIS)
    }

    private fun cancelSignalTimer() {
        handler.removeCallbacks(resumeSignal)
        handler.removeCallbacks(autoStop)
        if (ringingWakeLock.isHeld) ringingWakeLock.release()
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
            if (!RingingState.enqueue(context, alarm)) return
            try {
                val intent = Intent(context, RingingService::class.java).setAction(ACTION_START)
                ContextCompat.startForegroundService(context, intent)
            } catch (exception: RuntimeException) {
                RingingStore(context).markInterruptedAsMissed()
                RingingState.clearMemory()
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
