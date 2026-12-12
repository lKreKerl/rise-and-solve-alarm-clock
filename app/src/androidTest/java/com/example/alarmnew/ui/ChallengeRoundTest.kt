package com.example.alarmnew.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.example.alarmnew.R
import com.example.alarmnew.alarm.Alarm
import com.example.alarmnew.alarm.AlarmRepository
import com.example.alarmnew.alarm.AlarmTask
import com.example.alarmnew.alarm.AlarmTaskSettings
import com.example.alarmnew.alarm.Direction
import com.example.alarmnew.alarm.Maze
import com.example.alarmnew.alarm.TaskDifficulty
import com.example.alarmnew.alarm.TaskOptions
import com.example.alarmnew.alarm.colorQuestion
import com.example.alarmnew.alarm.newCode
import com.example.alarmnew.alarm.oddSymbols
import com.example.alarmnew.alarm.shuffledTiles
import com.example.alarmnew.alarm.timingTarget
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ChallengeRoundTest {
    @get:Rule val compose = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val seed = 42
    private val level = TaskDifficulty.MEDIUM
    private var completions = 0
    private var inputs = 0

    private fun show(task: AlarmTask, roundSeed: Int = seed) {
        compose.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ChallengeRound(task, level, roundSeed, onInput = { inputs++ }) { completions++ }
                }
            }
        }
    }

    private fun checkCompletions(expected: Int) {
        compose.runOnIdle { assertEquals(expected, completions) }
    }

    @Test
    fun colorRequiresInkInsteadOfWord() {
        val question = colorQuestion(level, Random(seed))
        val colors = listOf(R.string.ink_red, R.string.ink_blue, R.string.ink_green, R.string.ink_orange, R.string.ink_purple)
        show(AlarmTask.COLOR)
        fun choose(index: Int) {
            compose.onNode(hasClickAction() and hasText(context.getString(colors[index]))).performClick()
        }
        choose(question.word)
        checkCompletions(0)
        choose(question.ink)
        checkCompletions(1)
    }

    @Test
    fun orderNeedsEveryNumber() {
        show(AlarmTask.ORDER)
        compose.onNodeWithText("2").performClick()
        val count = level.boardSize * level.boardSize
        for (number in 1 until count) compose.onNodeWithText(number.toString()).performClick()
        checkCompletions(0)
        compose.onNodeWithText(count.toString()).performClick()
        checkCompletions(1)
    }

    @Test
    fun oddSymbolIsSelectable() {
        val tiles = oddSymbols(level, Random(seed))
        val odd = tiles.single { candidate -> tiles.count { it == candidate } == 1 }
        show(AlarmTask.ODD_ONE)
        compose.onNodeWithText(odd.toString()).performClick()
        checkCompletions(1)
    }

    @Test
    fun arrowButtonsCanFinishMazeWithoutSensorInput() {
        val maze = Maze(level.boardSize + 1, Random(seed))
        fun route(cell: Int, previous: Int): List<Direction>? {
            if (cell == maze.exit) return emptyList()
            for (direction in Direction.cardinal) {
                val next = maze.move(cell, direction)
                if (next != cell && next != previous) {
                    val rest = route(next, cell) ?: continue
                    return listOf(direction) + rest
                }
            }
            return null
        }
        show(AlarmTask.MAZE)
        compose.onNodeWithText(Direction.LEFT.arrow).performClick()
        checkCompletions(0)
        for (step in requireNotNull(route(0, -1))) compose.onNodeWithText(step.arrow).performClick()
        checkCompletions(1)
        assertTrue(inputs > 0)
    }

    @Test
    fun oppositeSwipeWorksInsideScrollableAlarmScreen() {
        val arrow = Direction.UP
        val verticalSeed = (0..100).first { Direction.choices(level).random(Random(it)) == arrow }
        show(AlarmTask.OPPOSITE, verticalSeed)
        fun gesture(direction: Direction) {
            compose.onNodeWithText(arrow.arrow).performTouchInput {
                val distance = Offset(direction.dx * 80.dp.toPx(), direction.dy * 80.dp.toPx())
                swipe(center - distance / 2f, center + distance / 2f)
            }
        }
        gesture(arrow)
        checkCompletions(0)
        gesture(arrow.opposite)
        checkCompletions(1)
    }

    @Test
    fun pictureNeedsAllPiecesInPlace() {
        val pieces = shuffledTiles(level.boardSize, Random(seed)).toMutableList()
        show(AlarmTask.PICTURE)
        fun tap(index: Int) {
            val label = context.getString(R.string.picture_piece, pieces[index] + 1, index + 1)
            compose.onNodeWithContentDescription(label).performClick()
        }
        for (index in pieces.indices) {
            if (pieces[index] == index) continue
            checkCompletions(0)
            val other = pieces.indexOf(index)
            tap(index)
            tap(other)
            pieces[other] = pieces[index]
            pieces[index] = index
        }
        checkCompletions(1)
    }

    @Test
    fun timingRejectsMissThenAcceptsHit() {
        val target = timingTarget(level, Random(seed))
        val clock = compose.mainClock
        clock.autoAdvance = false
        show(AlarmTask.TIMING)
        clock.advanceTimeBy(64)
        compose.onNodeWithText(context.getString(R.string.timing_stop)).performClick()
        clock.advanceTimeBy(64)
        checkCompletions(0)
        compose.onNodeWithText(context.getString(R.string.timing_retry)).performClick()
        clock.advanceTimeBy((target.travelMillis * (target.start + target.end) / 2).toLong() + 32)
        compose.onNodeWithText(context.getString(R.string.timing_stop)).performClick()
        checkCompletions(1)
    }

    @Test
    fun typingChecksCodeAndNotifiesInactivityTimer() {
        val code = newCode(level, Random(seed))
        show(AlarmTask.RETYPE)
        fun submit(value: String) {
            compose.onNode(hasSetTextAction()).performTextReplacement(value)
            compose.onNodeWithText(context.getString(R.string.check_answer)).performClick()
        }
        submit("XYZ")
        checkCompletions(0)
        submit(code.lowercase())
        checkCompletions(1)
        assertTrue(inputs >= 4)
    }

    @Test
    fun aNewBoardAppearsForEachConfiguredRound() {
        compose.setContent {
            MaterialTheme {
                Column {
                    ChallengeRounds(AlarmTask.ORDER, TaskOptions(rounds = 2), onInput = {}) { completions++ }
                }
            }
        }
        repeat(2) {
            checkCompletions(0)
            for (number in 1..4) compose.onNodeWithText(number.toString()).performClick()
        }
        checkCompletions(1)
    }

    @Test
    fun editorSavesDifficultyAndRoundsForTheSelectedCard() {
        var saved = AlarmTaskSettings()
        compose.setContent {
            var settings by remember { mutableStateOf(saved) }
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    TaskSettingsEditor(settings) {
                        settings = it
                        saved = it
                    }
                }
            }
        }
        val name = context.getString(R.string.task_retype)
        compose.onNodeWithText(name).performScrollTo().performClick()
        compose.onNodeWithContentDescription(context.getString(R.string.task_open_settings, name)).performClick()
        compose.onNodeWithText(context.getString(R.string.difficulty_hard)).performScrollTo().performClick()
        val increase = context.getString(R.string.task_increase_value, context.getString(R.string.task_rounds))
        compose.onNodeWithContentDescription(increase).performScrollTo().performClick()
        compose.onNodeWithText(context.getString(R.string.save)).performClick()
        compose.runOnIdle {
            assertEquals(setOf(AlarmTask.RETYPE), saved.selected)
            assertEquals(TaskOptions(TaskDifficulty.HARD, 2), saved.optionsFor(AlarmTask.RETYPE))
        }
    }

    @Test
    fun repositoryPreservesAllTaskSettings() {
        val repository = AlarmRepository(context)
        var settings = AlarmTaskSettings(selected = AlarmTask.entries.toSet(), randomCount = 5)
        for (task in AlarmTask.entries - AlarmTask.ADDITION) {
            settings = settings.withOptions(task, TaskOptions(TaskDifficulty.HARD, 3))
        }
        val alarm = Alarm(id = java.util.UUID.randomUUID().toString(), hour = 8, minute = 30, repeatDays = emptySet(), tasks = settings)
        try {
            repository.save(alarm)
            assertEquals(alarm, repository.find(alarm.id))
        } finally {
            repository.delete(alarm)
        }
    }
}
