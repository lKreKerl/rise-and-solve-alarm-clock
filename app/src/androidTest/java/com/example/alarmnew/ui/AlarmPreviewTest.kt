package com.example.alarmnew.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.example.alarmnew.R
import com.example.alarmnew.alarm.Alarm
import com.example.alarmnew.alarm.AlarmRepository
import com.example.alarmnew.alarm.AlarmTask
import com.example.alarmnew.alarm.AlarmTaskSettings
import com.example.alarmnew.alarm.RingingState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class AlarmPreviewTest {
    @get:Rule val compose = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun showEditor(tasks: AlarmTaskSettings) {
        val draft = Alarm("draft", 7, 30, emptySet(), enabled = false, tasks = tasks)
        compose.setContent {
            MaterialTheme {
                AlarmEditorScreen(
                    alarm = draft,
                    appDefaultRingtone = null,
                    onBack = {},
                    onSave = { error("Preview saved an alarm") },
                    onDelete = { error("Preview deleted an alarm") },
                )
            }
        }
        compose.onNodeWithText(context.getString(R.string.test_alarm)).performClick()
        compose.onNodeWithText(context.getString(R.string.preview_alarm)).assertIsDisplayed()
    }

    private fun stop() {
        compose.onNodeWithText(context.getString(R.string.stop_preview)).assertIsDisplayed().performClick()
        compose.onNodeWithText(context.getString(R.string.preview_alarm)).assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.test_alarm)).assertIsDisplayed()
        assertNull(RingingState.alarm.value)
    }

    @Test fun testWithoutTasksDoesNotCreateOrChangeAlarms() {
        val alarms = AlarmRepository(context)
        val before = alarms.load()
        showEditor(AlarmTaskSettings())
        stop()
        assertEquals(before, alarms.load())
    }

    @Test fun randomSubsetPreviewIncludesAllSelectedTasksAndCanBeCancelled() {
        val selected = setOf(AlarmTask.ADDITION, AlarmTask.MEMORY, AlarmTask.MAZE)
        showEditor(AlarmTaskSettings(selected = selected, randomCount = 2))
        compose.onNodeWithText(context.getString(R.string.task_progress, 1, 3)).assertIsDisplayed()
        stop()
    }
}
