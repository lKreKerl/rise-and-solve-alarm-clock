package com.example.alarmnew.alarm

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChallengeGamesTest {
    @Test
    fun boardsAndQuestionsHaveValidAnswersAtEveryLevel() {
        val random = Random(9)
        for (level in TaskDifficulty.entries) {
            val side = level.boardSize
            repeat(100) {
                val tiles = shuffledTiles(side, random)
                assertEquals((0 until side * side).toList(), tiles.sorted())
                assertNotEquals(tiles.sorted(), tiles)

                val symbols = oddSymbols(level, random)
                assertEquals((side + 1) * (side + 1), symbols.size)
                assertEquals(listOf(1, symbols.size - 1), symbols.groupingBy { it }.eachCount().values.sorted())

                val question = colorQuestion(level, random)
                assertEquals(side + 1, question.choices.toSet().size)
                assertNotEquals(question.word, question.ink)
                assertTrue(question.word in question.choices && question.ink in question.choices)

                val code = newCode(level, random)
                assertEquals(2 * side, code.length)
                assertTrue(code.any(Char::isDigit) && code.any(Char::isLetter))
                val target = timingTarget(level, random)
                assertFalse(target.contains(0f))
                assertFalse(target.contains(1f))
                assertTrue(target.contains((target.start + target.end) / 2))
            }
        }
    }

    @Test
    fun everyMazeIsConnectedAndHasNoOneWayWalls() {
        val random = Random(93)
        for (level in TaskDifficulty.entries) {
            repeat(50) {
                val maze = Maze(level.boardSize + 1, random)
                val visited = mutableSetOf(0)
                val pending = ArrayDeque(listOf(0))
                while (pending.isNotEmpty()) {
                    val cell = pending.removeFirst()
                    for (direction in Direction.cardinal) {
                        val next = maze.move(cell, direction)
                        if (next == cell) continue
                        assertTrue(next in 0..maze.exit)
                        assertEquals(cell % maze.side + direction.dx, next % maze.side)
                        assertEquals(cell, maze.move(next, direction.opposite))
                        if (visited.add(next)) pending.addLast(next)
                    }
                }
                assertEquals(maze.exit + 1, visited.size)
            }
        }
    }

    @Test
    fun oppositeSwipeIsRecognizedForEveryArrow() {
        for (level in TaskDifficulty.entries) {
            for (arrow in Direction.choices(level)) {
                val swipe = Direction.fromMotion(-arrow.dx * 50f, -arrow.dy * 50f, level == TaskDifficulty.HARD)
                assertEquals(arrow.opposite, swipe)
            }
        }
    }

    @Test
    fun randomSelectionReturnsUniqueTasksWithIndependentSettings() {
        val tasks = AlarmTask.entries.toSet()
        val settings = AlarmTaskSettings(selected = tasks)
            .withOptions(AlarmTask.MAZE, TaskOptions(TaskDifficulty.HARD, 3))
            .withOptions(AlarmTask.ORDER, TaskOptions(TaskDifficulty.MEDIUM, 2))
        assertEquals(tasks, settings.chooseTasks().toSet())
        assertEquals(TaskOptions(TaskDifficulty.HARD, 3), settings.optionsFor(AlarmTask.MAZE))
        assertEquals(TaskOptions(TaskDifficulty.MEDIUM, 2), settings.optionsFor(AlarmTask.ORDER))
        assertEquals(TaskOptions(), settings.optionsFor(AlarmTask.COLOR))
        for (count in 1 until tasks.size) {
            assertEquals(count, settings.copy(randomCount = count).chooseTasks().toSet().size)
        }
    }
}
