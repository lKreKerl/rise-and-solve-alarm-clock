package com.example.alarmnew.alarm

import org.json.JSONArray
import org.json.JSONObject

internal object TaskJson {
    fun decodeTasks(data: JSONObject?): AlarmTaskSettings {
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

    fun encodeTasks(tasks: AlarmTaskSettings): JSONObject = JSONObject()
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
}
