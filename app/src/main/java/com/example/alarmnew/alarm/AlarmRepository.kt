package com.example.alarmnew.alarm

import android.content.Context
import android.content.SharedPreferences
import android.os.UserManager
import android.util.Log
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal class AlarmRepository(context: Context) {
    private val preferences = context.createDeviceProtectedStorageContext()
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    init {
        val userManager = context.getSystemService(UserManager::class.java)
        if (!context.isDeviceProtectedStorage && userManager.isUserUnlocked &&
            !preferences.getBoolean(LEGACY_IMPORTED, false)
        ) {
            importLegacyAlarms(context)
        }
    }

    fun load(): List<Alarm> = preferences.all.mapNotNull { (id, value) -> decode(id, value) }

    fun find(id: String): Alarm? = decode(id, preferences.getString(id, null))

    fun observe(onChange: () -> Unit): () -> Unit {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> onChange() }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        return { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    private fun importLegacyAlarms(context: Context) {
        val legacy = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        val editor = preferences.edit()
        legacy.all.forEach { (id, value) ->
            if (!preferences.contains(id)) {
                val alarm = decode(id, value) ?: return@forEach
                editor.putString(id, encode(alarm.copy(scheduledAtMillis = null)))
            }
        }
        editor.putBoolean(LEGACY_IMPORTED, true).apply()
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
                snoozeEnabled = data.optBoolean("snoozeEnabled", true),
                snoozedUntilMillis = data.optLong("snoozedUntilMillis").takeIf { it > 0 },
                tasks = decodeTasks(data.optJSONObject("tasks")),
                ringtoneUri = data.optString("ringtoneUri").takeIf { it.isNotBlank() },
            )
        } catch (exception: JSONException) {
            Log.w("AlarmRepository", "Could not read a saved alarm", exception)
            null
        }
    }

    fun save(alarm: Alarm) {
        preferences.edit().putString(alarm.id, encode(alarm)).apply()
    }

    fun delete(alarm: Alarm) {
        preferences.edit().remove(alarm.id).apply()
    }

    private fun encode(alarm: Alarm): String = JSONObject()
        .put("hour", alarm.hour)
        .put("minute", alarm.minute)
        .put("repeatDays", JSONArray(alarm.repeatDays.map { it.name }))
        .put("enabled", alarm.enabled)
        .put("scheduledAtMillis", alarm.scheduledAtMillis)
        .put("snoozeEnabled", alarm.snoozeEnabled)
        .put("snoozedUntilMillis", alarm.snoozedUntilMillis)
        .put("tasks", encodeTasks(alarm.tasks))
        .put("ringtoneUri", alarm.ringtoneUri)
        .toString()

    private fun decodeTasks(data: JSONObject?): AlarmTaskSettings {
        val defaults = AlarmTaskSettings()
        if (data == null) return defaults
        val selected = data.optJSONArray("selected") ?: JSONArray()
        val names = (0 until selected.length()).map(selected::optString).toSet()
        val tasks = AlarmTask.entries.filter { it.name in names }.toSet()
        val options = data.optJSONObject("options")
        return AlarmTaskSettings(
            selected = tasks,
            randomCount = data.optInt("randomCount").takeIf { it in 1 until tasks.size },
            additionCount = data.optInt("additionCount", defaults.additionCount).coerceIn(AlarmTaskSettings.ADDITION_RANGE),
            arithmeticDifficulty = ArithmeticDifficulty.entries.firstOrNull { it.name == data.optString("arithmeticDifficulty") }
                ?: defaults.arithmeticDifficulty,
            memoryLength = data.optInt("memoryLength", defaults.memoryLength).coerceIn(AlarmTaskSettings.MEMORY_RANGE),
            memoryDifficulty = TaskDifficulty.entries.firstOrNull { it.name == data.optString("memoryDifficulty") }
                ?: defaults.memoryDifficulty,
            memoryRounds = data.optInt("memoryRounds", defaults.memoryRounds).coerceIn(AlarmTaskSettings.ROUNDS_RANGE),
            chaseTaps = data.optInt("chaseTaps", defaults.chaseTaps).coerceIn(AlarmTaskSettings.CHASE_RANGE),
            chaseDifficulty = TaskDifficulty.entries.firstOrNull { it.name == data.optString("chaseDifficulty") }
                ?: defaults.chaseDifficulty,
            options = buildMap {
                for (task in AlarmTask.entries) {
                    val saved = options?.optJSONObject(task.name) ?: continue
                    val difficulty = TaskDifficulty.entries.firstOrNull { it.name == saved.optString("difficulty") }
                        ?: TaskDifficulty.EASY
                    val rounds = saved.optInt("rounds", 1).coerceIn(AlarmTaskSettings.ROUNDS_RANGE)
                    put(task, TaskOptions(difficulty, rounds))
                }
            },
        )
    }

    private fun encodeTasks(tasks: AlarmTaskSettings): JSONObject = JSONObject()
        .put("selected", JSONArray(tasks.selected.map { it.name }))
        .put("randomCount", tasks.randomCount)
        .put("additionCount", tasks.additionCount)
        .put("arithmeticDifficulty", tasks.arithmeticDifficulty.name)
        .put("memoryLength", tasks.memoryLength)
        .put("memoryDifficulty", tasks.memoryDifficulty.name)
        .put("memoryRounds", tasks.memoryRounds)
        .put("chaseTaps", tasks.chaseTaps)
        .put("chaseDifficulty", tasks.chaseDifficulty.name)
        .put("options", JSONObject().apply {
            tasks.options.forEach { (task, option) ->
                put(task.name, JSONObject().put("difficulty", option.difficulty.name).put("rounds", option.rounds))
            }
        })

    private companion object {
        const val PREFERENCES_NAME = "alarms"
        const val LEGACY_IMPORTED = "legacy_imported"
    }
}
