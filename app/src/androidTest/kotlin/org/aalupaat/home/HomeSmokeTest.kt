package org.aalupaat.home

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeSmokeTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()

    private fun control(resource:Int): SemanticsNodeInteraction {
        val label=rule.activity.getString(resource)
        rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(label))
        return rule.onNodeWithText(label)
    }

    @Test fun opensAppsAndSettings() {
        control(R.string.open_apps).performClick()
        control(R.string.search).assertExists()
        control(R.string.settings).performClick()
        control(R.string.choose_home).assertExists()
    }

    @Test fun startsAndStopsCustomTimer() {
        control(R.string.care).performClick()
        control(R.string.custom_minutes).performTextInput("3")
        control(R.string.start_timer).performClick()
        control(R.string.focus_stop).performClick()
        control(R.string.custom_minutes).assertExists()
    }

    @Test fun filesReturnToDeviceHealth() {
        control(R.string.care).performClick()
        control(R.string.files).performClick()
        control(R.string.choose_folder).assertExists()
        control(R.string.back).performClick()
        control(R.string.health_hint).assertExists()
    }
}
