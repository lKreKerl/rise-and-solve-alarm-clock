package com.example.alarmnew.alarm

import java.io.Serializable
import kotlin.random.Random

internal enum class AlarmTask {
    ADDITION, MEMORY, CHASE, COLOR, ORDER, ODD_ONE, MAZE, OPPOSITE, PICTURE, TIMING, RETYPE,
}

internal enum class ArithmeticDifficulty(val example: String) {
    VERY_EASY("8 − 3"),
    EASY("47 + 28"),
    MEDIUM("(56 − 24) × 3"),
    HARD("24 × 4 − 31"),
    VERY_HARD("(72 − 18) × 23"),
}

internal enum class TaskDifficulty(val boardSize: Int, val flashMillis: Long) {
    EASY(2, 640),
    MEDIUM(3, 480),
    HARD(4, 340),
}

internal data class TaskOptions(
    val difficulty: TaskDifficulty = TaskDifficulty.EASY,
    val rounds: Int = 1,
) : Serializable

internal data class ArithmeticProblem(val expression: String, val answer: Int) : Serializable

internal fun ArithmeticDifficulty.newProblem(random: Random = Random.Default): ArithmeticProblem {
    fun digit() = random.nextInt(2, 10)
    fun twoDigits() = random.nextInt(10, 100)

    return when (this) {
        ArithmeticDifficulty.VERY_EASY -> sumOrDifference(random.nextInt(10), random.nextInt(10), random)
        ArithmeticDifficulty.EASY -> sumOrDifference(twoDigits(), twoDigits(), random)
        ArithmeticDifficulty.MEDIUM, ArithmeticDifficulty.VERY_HARD -> {
            val pair = sumOrDifference(twoDigits(), twoDigits(), random)
            val multiplier = if (this == ArithmeticDifficulty.MEDIUM) digit() else twoDigits()
            ArithmeticProblem("(${pair.expression}) × $multiplier", pair.answer * multiplier)
        }
        ArithmeticDifficulty.HARD -> {
            val first = twoDigits()
            val multiplier = digit()
            val last = twoDigits()
            val product = first * multiplier
            if (product >= last && random.nextBoolean()) {
                ArithmeticProblem("$first × $multiplier − $last", product - last)
            } else {
                ArithmeticProblem("$first × $multiplier + $last", product + last)
            }
        }
    }
}

private fun sumOrDifference(first: Int, second: Int, random: Random): ArithmeticProblem =
    if (random.nextBoolean()) {
        ArithmeticProblem("$first + $second", first + second)
    } else {
        val greater = maxOf(first, second)
        val smaller = minOf(first, second)
        ArithmeticProblem("$greater − $smaller", greater - smaller)
    }

internal fun memorySequence(tileCount: Int, length: Int, random: Random = Random.Default): List<Int> = buildList {
    repeat(length) {
        val previous = lastOrNull()
        val tile = if (previous == null) {
            random.nextInt(tileCount)
        } else {
            (previous + random.nextInt(1, tileCount)) % tileCount
        }
        add(tile)
    }
}

internal data class AlarmTaskSettings(
    val selected: Set<AlarmTask> = emptySet(),
    val randomCount: Int? = null,
    val additionCount: Int = 1,
    val arithmeticDifficulty: ArithmeticDifficulty = ArithmeticDifficulty.VERY_EASY,
    val memoryLength: Int = 4,
    val memoryDifficulty: TaskDifficulty = TaskDifficulty.MEDIUM,
    val memoryRounds: Int = 1,
    val chaseTaps: Int = 3,
    val chaseDifficulty: TaskDifficulty = TaskDifficulty.MEDIUM,
    val options: Map<AlarmTask, TaskOptions> = emptyMap(),
) : Serializable {
    fun optionsFor(task: AlarmTask): TaskOptions = when (task) {
        AlarmTask.MEMORY -> TaskOptions(memoryDifficulty, memoryRounds)
        AlarmTask.CHASE -> TaskOptions(chaseDifficulty, chaseTaps)
        else -> options[task] ?: TaskOptions()
    }

    fun withOptions(task: AlarmTask, value: TaskOptions): AlarmTaskSettings = when (task) {
        AlarmTask.MEMORY -> copy(memoryDifficulty = value.difficulty, memoryRounds = value.rounds)
        AlarmTask.CHASE -> copy(chaseDifficulty = value.difficulty, chaseTaps = value.rounds)
        else -> copy(options = options + (task to value))
    }

    fun chooseTasks(): List<AlarmTask> {
        val available = AlarmTask.entries.filter { it in selected }
        val count = randomCount?.takeIf { it in 1 until available.size } ?: return available
        return available.shuffled().take(count)
    }

    companion object {
        val ADDITION_RANGE = 1..5
        val MEMORY_RANGE = 3..8
        val ROUNDS_RANGE = 1..5
        val CHASE_RANGE = 1..8
    }
}
