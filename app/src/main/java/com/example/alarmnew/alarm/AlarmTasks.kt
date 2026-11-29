package com.example.alarmnew.alarm

import java.io.Serializable

internal enum class AlarmTask { ADDITION, MEMORY, CHASE }

internal data class AlarmTaskSettings(
    val selected: Set<AlarmTask> = emptySet(),
    val randomCount: Int? = null,
    val additionCount: Int = 1,
    val memoryLength: Int = 4,
    val chaseTaps: Int = 3,
) : Serializable {
    fun chooseTasks(): List<AlarmTask> {
        val available = AlarmTask.entries.filter { it in selected }
        val count = randomCount?.takeIf { it in 1 until available.size } ?: return available
        return available.shuffled().take(count)
    }

    companion object {
        val ADDITION_RANGE = 1..5
        val MEMORY_RANGE = 3..8
        val CHASE_RANGE = 1..8
    }
}
