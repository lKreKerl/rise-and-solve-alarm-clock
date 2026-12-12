package com.example.alarmnew.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.platform.app.InstrumentationRegistry
import com.example.alarmnew.R
import com.example.alarmnew.alarm.AlarmTask
import com.example.alarmnew.alarm.AlarmTaskSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class TaskCountTest {
    @get:Rule val compose = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val settings = mutableStateOf(AlarmTaskSettings())

    private fun showEditor(available: Int, random: Int? = null) {
        settings.value = AlarmTaskSettings(selected = AlarmTask.entries.take(available).toSet(), randomCount = random)
        compose.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    TaskSettingsEditor(settings.value) { settings.value = it }
                }
            }
        }
    }

    private fun button(id: Int) = compose.onNodeWithText(context.getString(id))
    private fun menu() = compose.onNodeWithContentDescription(context.getString(R.string.task_selection))
    private fun slider() = compose.onNodeWithContentDescription(context.getString(R.string.task_count))
    private fun choose(value: Int) {
        slider().performSemanticsAction(SemanticsActions.SetProgress) { it(value.toFloat()) }
    }

    @Test fun chooseTwoOfThreeAndCancelFurtherChanges() {
        showEditor(3)
        menu().performClick()
        choose(2)
        compose.onNodeWithText(context.getString(R.string.task_progress, 2, 3)).assertIsDisplayed()
        button(R.string.apply).performClick()
        compose.onNodeWithText(context.getString(R.string.random_task_count, 2, 3)).assertIsDisplayed()
        menu().performClick()
        compose.onNodeWithText(context.getString(R.string.task_progress, 2, 3)).assertIsDisplayed()
        choose(1)
        button(R.string.cancel).performClick()
        compose.runOnIdle { assertEquals(2, settings.value.randomCount) }
    }

    @Test fun fullListCanSlideToOneAndReturnToAll() {
        val size = AlarmTask.entries.size
        showEditor(size)
        menu().performClick()
        slider().performTouchInput { swipeLeft() }
        button(R.string.apply).performClick()
        compose.runOnIdle { assertEquals(1, settings.value.randomCount) }
        menu().performClick()
        choose(size)
        button(R.string.apply).performClick()
        compose.runOnIdle {
            assertNull(settings.value.randomCount)
            assertEquals(size, settings.value.chooseTasks().size)
        }
    }

    @Test fun shrinkingSelectionResetsInvalidCountAndHidesUnneededSlider() {
        showEditor(3, random = 2)
        button(R.string.task_addition).performScrollTo().performClick()
        compose.runOnIdle { assertNull(settings.value.randomCount) }
        menu().performScrollTo().performClick()
        choose(1)
        button(R.string.apply).performClick()
        compose.runOnIdle { assertEquals(1, settings.value.randomCount) }
        button(R.string.task_memory).performScrollTo().performClick()
        compose.runOnIdle { assertNull(settings.value.randomCount) }
        menu().assertDoesNotExist()
        button(R.string.single_task).assertExists()
        button(R.string.task_chase).performScrollTo().performClick()
        menu().assertDoesNotExist()
        button(R.string.no_tasks).assertExists()
    }
}
