package com.example.alarmnew.alarm

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal class AlarmRepository(context: Context) {
    private val preferences = context.getSharedPreferences("alarms", Context.MODE_PRIVATE)

    fun load(): List<Alarm> = preferences.all.mapNotNull { (id, value) -> decode(id, value) }

    fun find(id: String): Alarm? = decode(id, preferences.getString(id, null))

    fun observe(onChange: () -> Unit): () -> Unit {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> onChange() }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        return { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    private fun decode(id: String, value: Any?): Alarm? {
        val json = value as? String ?: return null
        return try {
            val data = JSONObject(json)
            val hour = data.getInt("hour")
            val minute = data.getInt("minute")
            if (hour !in 0..23 || minute !in 0..59) return null
            val repeatDays = data.getJSONArray("repeatDays")
            val dayNames = (0 until repeatDays.length()).map(repeatDays::getString).toSet()
            Alarm(
                id = id,
                hour = hour,
                minute = minute,
                repeatDays = AlarmDay.entries.filter { it.name in dayNames }.toSet(),
                enabled = data.optBoolean("enabled", true),
                scheduledAtMillis = data.optLong("scheduledAtMillis").takeIf { it > 0 },
            )
        } catch (exception: JSONException) {
            Log.w("AlarmRepository", "Could not read a saved alarm", exception)
            null
        }
    }

    fun save(alarm: Alarm) {
        val data = JSONObject()
            .put("hour", alarm.hour)
            .put("minute", alarm.minute)
            .put("repeatDays", JSONArray(alarm.repeatDays.map { it.name }))
            .put("enabled", alarm.enabled)
            .put("scheduledAtMillis", alarm.scheduledAtMillis)
        preferences.edit().putString(alarm.id, data.toString()).apply()
    }

    fun delete(alarm: Alarm) {
        preferences.edit().remove(alarm.id).apply()
    }
}
