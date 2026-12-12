package com.example.alarmnew.settings

import android.content.Context

internal enum class AlarmThemeMode { SYSTEM, LIGHT, DARK }

internal enum class AlarmAccent { SYSTEM, PURPLE, BLUE, GREEN, ORANGE }

internal enum class AlarmStyle { MATERIAL, LIQUID_GLASS }

internal val alarmTimeouts = listOf(1, 5, 10, 15, 30)

internal data class AlarmSettings(
    val timeoutMinutes: Int = 10,
    val ringtoneUri: String? = null,
    val theme: AlarmThemeMode = AlarmThemeMode.SYSTEM,
    val accent: AlarmAccent = AlarmAccent.SYSTEM,
    val style: AlarmStyle = AlarmStyle.MATERIAL,
)

internal class AlarmSettingsRepository(context: Context) {
    private val preferences = context.createDeviceProtectedStorageContext()
        .getSharedPreferences("alarm_settings", Context.MODE_PRIVATE)

    fun load(): AlarmSettings {
        val storedTheme = preferences.getString("theme", null)
        val storedAccent = preferences.getString("accent", null)
        val storedStyle = preferences.getString("style", null)
        return AlarmSettings(
            timeoutMinutes = preferences.getInt("timeout_minutes", 10).takeIf { it in alarmTimeouts } ?: 10,
            ringtoneUri = preferences.getString("ringtoneUri", null),
            theme = AlarmThemeMode.entries.firstOrNull { it.name == storedTheme } ?: AlarmThemeMode.SYSTEM,
            accent = AlarmAccent.entries.firstOrNull { it.name == storedAccent } ?: AlarmAccent.SYSTEM,
            style = AlarmStyle.entries.firstOrNull { it.name == storedStyle } ?: AlarmStyle.MATERIAL,
        )
    }

    fun save(settings: AlarmSettings) {
        preferences.edit()
            .putInt("timeout_minutes", settings.timeoutMinutes)
            .putString("ringtoneUri", settings.ringtoneUri)
            .putString("theme", settings.theme.name)
            .putString("accent", settings.accent.name)
            .putString("style", settings.style.name)
            .apply()
    }
}
