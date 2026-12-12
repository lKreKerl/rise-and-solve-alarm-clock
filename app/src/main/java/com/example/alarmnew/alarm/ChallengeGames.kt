package com.example.alarmnew.alarm

import kotlin.math.abs
import kotlin.random.Random

internal fun shuffledTiles(side: Int, random: Random): List<Int> {
    val tiles = (0 until side * side).toMutableList()
    do {
        tiles.shuffle(random)
    } while (tiles.indices.all { tiles[it] == it })
    return tiles
}

internal data class ColorQuestion(val word: Int, val ink: Int, val choices: List<Int>)

internal fun colorQuestion(level: TaskDifficulty, random: Random): ColorQuestion {
    val choices = (0 until 5).shuffled(random).take(level.boardSize + 1)
    val (word, ink) = choices.shuffled(random)
    return ColorQuestion(word, ink, choices)
}

internal fun oddSymbols(level: TaskDifficulty, random: Random): List<Char> {
    val side = level.boardSize + 1
    val pair = listOf("69", "8B", "PR", "CG", "EF", "HM").random(random).toList().shuffled(random)
    val odd = random.nextInt(side * side)
    return List(side * side) { if (it == odd) pair.first() else pair.last() }
}

internal fun newCode(level: TaskDifficulty, random: Random): String {
    val letters = "ABCDEFGHJKLMNPQRSTUVWXYZ"
    val digits = "23456789"
    val alphabet = letters + digits
    val characters = mutableListOf(letters.random(random), digits.random(random))
    repeat(level.boardSize * 2 - 2) { characters.add(alphabet.random(random)) }
    return characters.shuffled(random).joinToString("")
}

internal enum class Direction(val dx: Int, val dy: Int, val arrow: String) {
    LEFT(-1, 0, "←"), RIGHT(1, 0, "→"), UP(0, -1, "↑"), DOWN(0, 1, "↓"),
    UP_LEFT(-1, -1, "↖"), UP_RIGHT(1, -1, "↗"), DOWN_LEFT(-1, 1, "↙"), DOWN_RIGHT(1, 1, "↘");

    val opposite: Direction get() = entries.first { it.dx == -dx && it.dy == -dy }

    companion object {
        val cardinal = listOf(LEFT, RIGHT, UP, DOWN)

        fun choices(level: TaskDifficulty): List<Direction> = when (level) {
            TaskDifficulty.EASY -> listOf(LEFT, RIGHT)
            TaskDifficulty.MEDIUM -> cardinal
            TaskDifficulty.HARD -> entries
        }

        fun fromMotion(x: Float, y: Float, diagonals: Boolean): Direction {
            val dx = if (x > 0) 1 else -1
            val dy = if (y > 0) 1 else -1
            val horizontal = abs(x)
            val vertical = abs(y)
            // A diagonal occupies the sector between 22.5 and 67.5 degrees.
            if (diagonals && minOf(horizontal, vertical) > maxOf(horizontal, vertical) * 0.4142f) {
                return entries.first { it.dx == dx && it.dy == dy }
            }
            return if (horizontal > vertical) {
                if (dx == 1) RIGHT else LEFT
            } else {
                if (dy == 1) DOWN else UP
            }
        }
    }
}

internal data class TimingTarget(val start: Float, val end: Float, val travelMillis: Int) {
    fun contains(position: Float) = position in start..end
}

internal fun timingTarget(level: TaskDifficulty, random: Random): TimingTarget {
    val (width, duration) = when (level) {
        TaskDifficulty.EASY -> 0.36f to 1800
        TaskDifficulty.MEDIUM -> 0.25f to 1400
        TaskDifficulty.HARD -> 0.16f to 1100
    }
    val start = 0.12f + random.nextFloat() * (0.76f - width)
    return TimingTarget(start, start + width, duration)
}
