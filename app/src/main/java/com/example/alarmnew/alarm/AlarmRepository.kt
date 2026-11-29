package com.example.alarmnew.alarm

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal class AlarmRepository(context: Context) {
    private val preferences = context.getSharedPreferences("alarms", Context.MODE_PRIVATE)

    fun load(): List<Alarm> = preferences.all.mapNotNull { (id, value) ->
        val json = value as? String ?: return@mapNotNull null
        try {
            val data = JSONObject(json)
            val hour = data.getInt("hour")
            val minute = data.getInt("minute")
            if (hour !in 0..23 || minute !in 0..59) return@mapNotNull null
            val repeatDays = data.getJSONArray("repeatDays")
            val dayNames = (0 until repeatDays.length()).map(repeatDays::getString).toSet()
            Alarm(
                id = id,
                hour = hour,
                minute = minute,
                repeatDays = AlarmDay.entries.filter { it.name in dayNames }.toSet(),
                enabled = data.optBoolean("enabled", true),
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
        preferences.edit().putString(alarm.id, data.toString()).apply()
    }

    fun delete(alarm: Alarm) {
        preferences.edit().remove(alarm.id).apply()
    }
}
