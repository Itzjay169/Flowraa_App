package com.flowra.flowra

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.flowra.flowra.ui.screens.focus.FocusCompletionSummary
import com.flowra.flowra.ui.screens.focus.StudyFocusScreen
import com.flowra.flowra.ui.screens.focus.StudyFocusUiState
import com.flowra.flowra.ui.theme.FlowraaTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp", application = android.app.Application::class)
class StudyFocusScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersFocusTimerPresetsAndControls() {
        var state by mutableStateOf(StudyFocusUiState())

        composeRule.setContent {
            FlowraaTheme {
                StudyFocusScreen(
                    state = state,
                    onBack = {},
                    onSelectTask = {},
                    onSelectPreset = { mins ->
                        state = state.copy(
                            selectedMinutes = mins,
                            customMinutes = null,
                            remainingSeconds = mins * 60,
                        )
                    },
                    onSetCustomMinutes = {},
                    onToggleTimer = {
                        state = state.copy(isRunning = !state.isRunning)
                    },
                    onResetTimer = {},
                    onCompleteEarly = {},
                    onDismissCompletion = {},
                )
            }
        }

        composeRule.onNodeWithText("25:00").assertIsDisplayed()
        composeRule.onNodeWithText("READY").assertIsDisplayed()
        composeRule.onNodeWithText("Start Focus").assertIsDisplayed()
        composeRule.onNodeWithText("25m Study").assertIsDisplayed()
        composeRule.onNodeWithText("45m Study").assertIsDisplayed()
        composeRule.onNodeWithText("5m Break").assertIsDisplayed()

        composeRule.onNodeWithText("5m Break").performClick()
        composeRule.onNodeWithText("05:00").assertIsDisplayed()

        composeRule.onNodeWithText("Start Focus").performClick()
        composeRule.onNodeWithText("FOCUSING").assertIsDisplayed()
        composeRule.onNodeWithText("Pause").assertIsDisplayed()
    }

    @Test
    fun allowsSettingCustomTimerDurationAndShowsCelebrationOnComplete() {
        var state by mutableStateOf(StudyFocusUiState())
        var dismissed = false

        composeRule.setContent {
            FlowraaTheme {
                StudyFocusScreen(
                    state = state,
                    onBack = {},
                    onSelectTask = {},
                    onSelectPreset = {},
                    onSetCustomMinutes = { mins ->
                        state = state.copy(
                            selectedMinutes = mins,
                            customMinutes = mins,
                            remainingSeconds = mins * 60,
                        )
                    },
                    onToggleTimer = {},
                    onResetTimer = {},
                    onCompleteEarly = {
                        state = state.copy(
                            isRunning = false,
                            completionSummary = FocusCompletionSummary(
                                title = "Session Completed! 🎉",
                                subtitle = "Great job! You completed your ${state.selectedMinutes} minute focus session.",
                                durationMinutes = state.selectedMinutes,
                            ),
                        )
                    },
                    onDismissCompletion = { state = state.copy(completionSummary = null) },
                    onConfirmCompletion = { dismissed = true },
                )
            }
        }

        composeRule.onNodeWithText("Custom").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Custom Focus Timer").assertIsDisplayed()
        composeRule.onNodeWithText("e.g. 30").performTextInput("35")
        composeRule.onNodeWithText("Set Timer").performClick()

        composeRule.onNodeWithText("35:00").assertIsDisplayed()
        composeRule.onNodeWithText("35m Custom").assertIsDisplayed()

        // Simulate elapsed progress and complete early -> CelebrationDialog
        state = state.copy(isRunning = true)
        composeRule.onNodeWithContentDescription("Complete Session").performClick()
        composeRule.onNodeWithText("Session Completed! 🎉").assertIsDisplayed()
        composeRule.onNodeWithText("Awesome!").performClick()
        assertTrue(dismissed)
    }
}
