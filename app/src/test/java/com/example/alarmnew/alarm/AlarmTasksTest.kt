package com.example.alarmnew.alarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AlarmTasksTest {
    @Test
    fun generatedExpressionsMatchTheLevelAndAnswer() {
        val random = Random(17)
        ArithmeticDifficulty.entries.forEach { difficulty ->
            repeat(80) {
                val problem = difficulty.newProblem(random)
                val numbers = Regex("\\d+").findAll(problem.expression).map { it.value.toInt() }.toList()
                val adds = '+' in problem.expression
                fun signed(value: Int) = if (adds) value else -value

                val answer = when (difficulty) {
                    ArithmeticDifficulty.VERY_EASY -> {
                        assertEquals(2, numbers.size)
                        assertTrue(numbers.all { it in 0..9 })
                        numbers[0] + signed(numbers[1])
                    }
                    ArithmeticDifficulty.EASY -> {
                        assertEquals(2, numbers.size)
                        assertTrue(numbers.all { it in 10..99 })
                        numbers[0] + signed(numbers[1])
                    }
                    ArithmeticDifficulty.MEDIUM, ArithmeticDifficulty.VERY_HARD -> {
                        assertEquals(3, numbers.size)
                        assertTrue(problem.expression.startsWith("(") && ") × " in problem.expression)
                        assertTrue(numbers.take(2).all { it in 10..99 })
                        val multiplierRange = if (difficulty == ArithmeticDifficulty.MEDIUM) 2..9 else 10..99
                        assertTrue(numbers[2] in multiplierRange)
                        (numbers[0] + signed(numbers[1])) * numbers[2]
                    }
                    ArithmeticDifficulty.HARD -> {
                        assertEquals(3, numbers.size)
                        assertTrue(numbers[0] in 10..99 && numbers[1] in 2..9 && numbers[2] in 10..99)
                        numbers[0] * numbers[1] + signed(numbers[2])
                    }
                }
                assertEquals(answer, problem.answer)
                assertTrue(problem.answer in 0..99_999)
            }
        }
    }

    @Test
    fun memoryPatternsUseTheSelectedBoardWithoutConsecutiveDuplicates() {
        val random = Random(5)
        TaskDifficulty.entries.forEach { difficulty ->
            val tiles = difficulty.boardSize * difficulty.boardSize
            repeat(20) {
                val pattern = memorySequence(tiles, 8, random)
                assertEquals(8, pattern.size)
                assertTrue(pattern.all { it in 0 until tiles })
                assertTrue(pattern.zipWithNext().all { (left, right) -> left != right })
            }
        }
    }
}
