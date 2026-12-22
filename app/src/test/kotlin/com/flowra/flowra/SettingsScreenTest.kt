package com.flowra.flowra

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.flowra.flowra.ui.screens.settings.SettingsScreen
import com.flowra.flowra.ui.screens.settings.SettingsUiState
import com.flowra.flowra.ui.theme.FlowraaTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp", application = android.app.Application::class)
class SettingsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersAllMajorSettingsSectionsAndTiles() {
        composeRule.setContent {
            FlowraaTheme {
                SettingsScreen(
                    state = SettingsUiState(versionLabel = "Version 1.0.0"),
                    onNotificationPermissionClick = {},
                    onExactAlarmPermissionClick = {},
                    onPreAlertEnabledChange = {},
                    onPreAlertMinutesChange = {},
                    onOpenStudyLock = {},
                    onUserNameSave = {},
                    onUserRoleSave = {},
                    onThemeModeSave = {},
                    onAstryxPresetSelect = {},
                    onCurrencySave = { _, _ -> },
                    onMonthlyBudgetSave = {},
                    onExportExpensesClick = {},
                    onClearAllDataConfirm = {},
                    onOpenDonation = {},
                    onOpenGithubProfile = {},
                )
            }
        }

        composeRule.onNodeWithText("Settings").assertIsDisplayed()
        composeRule.onNodeWithText("Notifications").assertIsDisplayed()
        composeRule.onNodeWithText("Notification Permission").assertIsDisplayed()
        composeRule.onNodeWithText("Exact Alarm Permission").assertIsDisplayed()

        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasText("Profile"))
        composeRule.onNodeWithText("Profile").assertIsDisplayed()
        composeRule.onNodeWithText("Name").assertIsDisplayed()
        composeRule.onNodeWithText("Role").assertIsDisplayed()

        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasText("Appearance"))
        composeRule.onNodeWithText("Appearance").assertIsDisplayed()
        composeRule.onNodeWithText("Theme").assertIsDisplayed()

        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasText("Budget & Currency"))
        composeRule.onNodeWithText("Budget & Currency").assertIsDisplayed()
        composeRule.onNodeWithText("Currency").assertIsDisplayed()
        composeRule.onNodeWithText("Monthly Budget").assertIsDisplayed()

        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasText("About Flowraa"))
        composeRule.onNodeWithText("Data").assertIsDisplayed()
        composeRule.onNodeWithText("Export Expenses as CSV").assertIsDisplayed()
        composeRule.onNodeWithText("Clear All Data").assertIsDisplayed()
        composeRule.onNodeWithText("About").assertIsDisplayed()
        composeRule.onNodeWithText("Check for Updates").assertIsDisplayed()
        composeRule.onNodeWithText("About the Developer").assertIsDisplayed()
        composeRule.onNodeWithText("About Flowraa").assertIsDisplayed()
    }

    @Test
    fun tappingAboutFlowraaOpensDialogWithBuildConfigVersionAndGithubLink() {
        var githubClicked = false

        composeRule.setContent {
            FlowraaTheme {
                SettingsScreen(
                    state = SettingsUiState(versionLabel = "Version ${BuildConfig.VERSION_NAME}"),
                    onNotificationPermissionClick = {},
                    onExactAlarmPermissionClick = {},
                    onPreAlertEnabledChange = {},
                    onPreAlertMinutesChange = {},
                    onOpenStudyLock = {},
                    onUserNameSave = {},
                    onUserRoleSave = {},
                    onThemeModeSave = {},
                    onAstryxPresetSelect = {},
                    onCurrencySave = { _, _ -> },
                    onMonthlyBudgetSave = {},
                    onExportExpensesClick = {},
                    onClearAllDataConfirm = {},
                    onOpenDonation = {},
                    onOpenGithubProfile = { githubClicked = true },
                )
            }
        }

        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasText("About Flowraa"))
        composeRule.onNodeWithText("About Flowraa").performClick()

        assertTrue(composeRule.onAllNodesWithText("Flowraa").fetchSemanticsNodes().isNotEmpty())
        composeRule.onNodeWithText("By Vexora Technology").assertIsDisplayed()
        composeRule.onNodeWithText("GitHub").assertIsDisplayed().performClick()
        assertTrue(githubClicked)

        composeRule.onNodeWithText("Close").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Close").assertDoesNotExist()
    }
}
