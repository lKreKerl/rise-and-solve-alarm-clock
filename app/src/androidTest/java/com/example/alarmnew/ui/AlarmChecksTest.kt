package com.example.alarmnew.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.example.alarmnew.MainActivity
import com.example.alarmnew.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AlarmChecksTest {
    @get:Rule val compose = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun mutedAlarmOffersSoundSettings() {
        var opened: AlarmAccess? = null
        compose.setContent {
            MaterialTheme {
                AlarmChecksScreen(
                    mapOf(AlarmAccess.Volume to false, AlarmAccess.Exact to true),
                    onOpenAccess = { opened = it },
                    onBack = {},
                )
            }
        }
        compose.onNodeWithText(context.getString(R.string.volume_warning)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.open_android_settings)).performClick()
        compose.runOnIdle { assertEquals(AlarmAccess.Volume, opened) }
    }
}

class AlarmChecksNavigationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun settingsOpensChecksAndBackReturnsToSettings() {
        fun label(id: Int) = compose.activity.getString(id)
        compose.onNodeWithContentDescription(label(R.string.settings)).performClick()
        compose.onNodeWithText(label(R.string.alarm_checks)).performScrollTo().performClick()
        compose.onNodeWithText(label(R.string.check_volume)).assertIsDisplayed()
        compose.onNodeWithText(label(R.string.check_exact)).assertIsDisplayed()
        compose.onNodeWithContentDescription(label(R.string.back)).performClick()
        compose.onNodeWithText(label(R.string.alarm_style)).assertIsDisplayed()
    }
}
