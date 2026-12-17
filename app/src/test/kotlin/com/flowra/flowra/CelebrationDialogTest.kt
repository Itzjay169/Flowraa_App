package com.flowra.flowra

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.flowra.flowra.ui.components.CelebrationDialog
import com.flowra.flowra.ui.theme.FlowraaTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class CelebrationDialogTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun celebrationDialogDisplaysTitleSubtitleMetricsAndDismisses() {
        var confirmed = false

        composeRule.setContent {
            FlowraaTheme {
                var show by remember { mutableStateOf(false) }
                Button(onClick = { show = true }) {
                    Text("Open Dialog")
                }
                if (show) {
                    CelebrationDialog(
                        title = "Outstanding Focus!",
                        subtitle = "You completed your study session without quitting.",
                        durationMinutes = 45,
                        blockedAttempts = 4,
                        onDismiss = { show = false },
                        onConfirm = { confirmed = true },
                    )
                }
            }
        }

        composeRule.onNodeWithText("Open Dialog").performClick()

        composeRule.onNodeWithText("Outstanding Focus!").assertIsDisplayed()
        composeRule.onNodeWithText("You completed your study session without quitting.").assertIsDisplayed()
        composeRule.onNodeWithText("45m").assertIsDisplayed()
        composeRule.onNodeWithText("4").assertIsDisplayed()
        composeRule.onNodeWithText("Distractions Blocked").assertIsDisplayed()

        composeRule.onNodeWithText("Awesome!").performClick()
        assertTrue(confirmed)
    }
}
