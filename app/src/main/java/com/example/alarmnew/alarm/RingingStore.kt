package com.example.alarmnew.alarm

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

// The first entry is ringing. Following entries wait for their own full time window.
internal class RingingStore(private val context: Context) {
    private val preferences = context.createDeviceProtectedStorageContext()
        .getSharedPreferences("ringing", Context.MODE_PRIVATE)

    fun save(alarms: List<RingingAlarm>) {
        val editor = preferences.edit()
        if (alarms.isEmpty()) {
            editor.remove("queue")
        } else {
            val queue = JSONArray()
            alarms.forEach { alarm ->
                queue.put(JSONObject()
                    .put("id", alarm.id)
                    .put("trigger", alarm.triggerAt)
                    .put("hour", alarm.hour)
                    .put("minute", alarm.minute)
                    .put("snooze", alarm.snoozeEnabled)
                    .put("tone", alarm.ringtoneUri)
                    .put("tasks", JSONArray(alarm.tasks.map { it.name }))
                    .put("settings", TaskJson.encodeTasks(alarm.taskSettings))
                    .put("deadline", alarm.deadlineElapsed))
            }
            editor.putString("queue", queue.toString())
        }
        // Finish the write before the service can be stopped or recreated.
        if (!editor.commit()) Log.w("RingingStore", "Could not persist ringing state")
    }

    fun markInterruptedAsMissed() {
        val alarms = load()
        if (alarms.isEmpty()) return
        val missed = MissedAlarms(context)
        alarms.forEach { missed.show(it.id, it.triggerAt) }
        save(emptyList())
    }

    fun load(): List<RingingAlarm> {
        val json = preferences.getString("queue", null) ?: return emptyList()
        return try {
            val queue = JSONArray(json)
            List(queue.length()) { index ->
                val item = queue.getJSONObject(index)
                val tasks = item.getJSONArray("tasks")
                RingingAlarm(
                    id = item.getString("id"),
                    triggerAt = item.getLong("trigger"),
                    hour = item.getInt("hour"),
                    minute = item.getInt("minute"),
                    snoozeEnabled = item.getBoolean("snooze"),
                    tasks = (0 until tasks.length()).mapNotNull { i ->
                        AlarmTask.entries.find { it.name == tasks.optString(i) }
                    },
                    taskSettings = TaskJson.decodeTasks(item.getJSONObject("settings")),
                    ringtoneUri = item.optString("tone").takeIf { it.isNotBlank() },
                    deadlineElapsed = item.getLong("deadline"),
                )
            }
        } catch (exception: JSONException) {
            Log.w("RingingStore", "Invalid ringing state", exception)
            emptyList()
        }
    }
}
