package com.example.alarmnew

import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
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
    private var missingAccess by mutableStateOf<AlarmAccess?>(null)
    private var alarmSettings by mutableStateOf(AlarmSettings())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        alarmSettings = settingsRepository.load()
        setContent {
            AlarmNewTheme(mode = alarmSettings.theme, accent = alarmSettings.accent, style = alarmSettings.style) {
                AlarmApp(controller, missingAccess, ::openAccessSettings, alarmSettings) { settings ->
                    settingsRepository.save(settings)
                    alarmSettings = settings
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        controller.scheduleEnabled()
        val notifications = getSystemService(NotificationManager::class.java)
        missingAccess = when {
            !controller.canSchedule() -> AlarmAccess.Exact
            !NotificationManagerCompat.from(this).areNotificationsEnabled() -> AlarmAccess.Notifications
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                notifications.getNotificationChannel(RingingService.CHANNEL_ID)?.importance ==
                NotificationManager.IMPORTANCE_NONE -> AlarmAccess.Channel
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                !notifications.canUseFullScreenIntent() -> AlarmAccess.FullScreen
            else -> null
        }
    }

    private fun openAccessSettings(access: AlarmAccess) {
        val appUri = Uri.fromParts("package", packageName, null)
        val settings = when (access) {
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
