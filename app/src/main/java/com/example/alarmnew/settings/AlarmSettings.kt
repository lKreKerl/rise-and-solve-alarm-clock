package com.example.alarmnew.settings

import android.content.Context

internal data class AlarmSettings(val ringtoneUri: String? = null)

internal class AlarmSettingsRepository(context: Context) {
    private val preferences = context.createDeviceProtectedStorageContext()
        .getSharedPreferences("alarm_settings", Context.MODE_PRIVATE)

    fun load(): AlarmSettings = AlarmSettings(ringtoneUri = preferences.getString("ringtoneUri", null))

    fun save(settings: AlarmSettings) {
        preferences.edit().putString("ringtoneUri", settings.ringtoneUri).apply()
    }
}
