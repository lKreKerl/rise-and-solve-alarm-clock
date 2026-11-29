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
import com.example.alarmnew.ui.AlarmAccess
import com.example.alarmnew.ui.AlarmApp
import com.example.alarmnew.ui.theme.AlarmNewTheme

class MainActivity : ComponentActivity() {
    private val controller by lazy { AlarmController(applicationContext) }
    private var missingAccess by mutableStateOf<AlarmAccess?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AlarmNewTheme {
                AlarmApp(controller, missingAccess, ::openAccessSettings)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        controller.scheduleEnabled()
        missingAccess = when {
            !controller.canSchedule() -> AlarmAccess.Exact
            !NotificationManagerCompat.from(this).areNotificationsEnabled() -> AlarmAccess.Notifications
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                !getSystemService(NotificationManager::class.java).canUseFullScreenIntent() -> AlarmAccess.FullScreen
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
            AlarmAccess.FullScreen -> Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, appUri)
        }
        try {
            startActivity(settings)
        } catch (_: android.content.ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, appUri))
        }
    }
}
