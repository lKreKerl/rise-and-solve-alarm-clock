package com.example.alarmnew

import android.app.NotificationManager
import android.content.Intent
import android.database.ContentObserver
import android.media.AudioManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationManagerCompat
import com.example.alarmnew.alarm.AlarmController
import com.example.alarmnew.alarm.RingingService
import com.example.alarmnew.settings.AlarmSettings
import com.example.alarmnew.settings.AlarmSettingsRepository
import com.example.alarmnew.ui.AlarmAccess
import com.example.alarmnew.ui.AlarmApp
import com.example.alarmnew.ui.theme.AlarmNewTheme

class MainActivity : ComponentActivity() {
    private val controller by lazy { AlarmController(applicationContext) }
    private val settingsRepository by lazy { AlarmSettingsRepository(applicationContext) }
    private var checks by mutableStateOf<Map<AlarmAccess, Boolean>>(emptyMap())
    private val volumeObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            checks = checks + (AlarmAccess.Volume to hasAlarmVolume())
        }
    }
    private var alarmSettings by mutableStateOf(AlarmSettings())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        alarmSettings = settingsRepository.load()
        setContent {
            AlarmNewTheme(mode = alarmSettings.theme, accent = alarmSettings.accent, style = alarmSettings.style) {
                AlarmApp(controller, checks, ::openAccessSettings, alarmSettings) { settings ->
                    settingsRepository.save(settings)
                    alarmSettings = settings
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        controller.scheduleEnabled()
        contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, volumeObserver)
        val notifications = getSystemService(NotificationManager::class.java)
        checks = buildMap {
            put(AlarmAccess.Volume, hasAlarmVolume())
            put(AlarmAccess.Exact, controller.canSchedule())
            put(AlarmAccess.Notifications, NotificationManagerCompat.from(this@MainActivity).areNotificationsEnabled())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = notifications.getNotificationChannel(RingingService.CHANNEL_ID)
                if (channel != null) put(AlarmAccess.Channel, channel.importance != NotificationManager.IMPORTANCE_NONE)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                put(AlarmAccess.FullScreen, notifications.canUseFullScreenIntent())
            }
        }
    }

    override fun onPause() {
        contentResolver.unregisterContentObserver(volumeObserver)
        super.onPause()
    }

    private fun hasAlarmVolume(): Boolean {
        val audio = getSystemService(AudioManager::class.java)
        return audio.getStreamVolume(AudioManager.STREAM_ALARM) > 0 && !audio.isStreamMute(AudioManager.STREAM_ALARM)
    }

    private fun openAccessSettings(access: AlarmAccess) {
        val appUri = Uri.fromParts("package", packageName, null)
        val settings = when (access) {
            AlarmAccess.Volume -> Intent(Settings.ACTION_SOUND_SETTINGS)
            AlarmAccess.Exact -> Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, appUri)
            AlarmAccess.Notifications -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            } else {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, appUri)
            }
            AlarmAccess.Channel -> Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                .putExtra(Settings.EXTRA_CHANNEL_ID, RingingService.CHANNEL_ID)
            AlarmAccess.FullScreen -> Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, appUri)
        }
        try {
            startActivity(settings)
        } catch (_: android.content.ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, appUri))
        }
    }
}
