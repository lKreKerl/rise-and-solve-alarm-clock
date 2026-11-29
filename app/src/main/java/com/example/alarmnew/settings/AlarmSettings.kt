package com.example.alarmnew.settings

import android.content.Context

internal enum class AlarmThemeMode { SYSTEM, LIGHT, DARK }

internal enum class AlarmAccent { SYSTEM, PURPLE, BLUE, GREEN, ORANGE }

internal data class AlarmSettings(
    val ringtoneUri: String? = null,
    val theme: AlarmThemeMode = AlarmThemeMode.SYSTEM,
    val accent: AlarmAccent = AlarmAccent.SYSTEM,
)

internal class AlarmSettingsRepository(context: Context) {
    private val preferences = context.createDeviceProtectedStorageContext()
        .getSharedPreferences("alarm_settings", Context.MODE_PRIVATE)

    fun load(): AlarmSettings {
        val storedTheme = preferences.getString("theme", null)
        val storedAccent = preferences.getString("accent", null)
        return AlarmSettings(
            ringtoneUri = preferences.getString("ringtoneUri", null),
            theme = AlarmThemeMode.entries.firstOrNull { it.name == storedTheme } ?: AlarmThemeMode.SYSTEM,
            accent = AlarmAccent.entries.firstOrNull { it.name == storedAccent } ?: AlarmAccent.SYSTEM,
        )
    }

    fun save(settings: AlarmSettings) {
        preferences.edit()
            .putString("ringtoneUri", settings.ringtoneUri)
            .putString("theme", settings.theme.name)
            .putString("accent", settings.accent.name)
            .apply()
    }
}
