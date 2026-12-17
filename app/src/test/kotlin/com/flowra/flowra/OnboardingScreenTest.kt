package com.flowra.flowra

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.flowra.flowra.core.constants.AppConstants
import com.flowra.flowra.data.preferences.SettingsManager
import com.flowra.flowra.ui.screens.onboarding.OnboardingScreen
import com.flowra.flowra.ui.screens.onboarding.OnboardingViewModel
import com.flowra.flowra.ui.theme.FlowraaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp", application = android.app.Application::class)
class OnboardingScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var settingsManager: SettingsManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(AppConstants.SETTINGS_PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(AppConstants.FLUTTER_PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        settingsManager = SettingsManager(context)
    }

    @Test
    fun rendersIntroPagesNavigatesThroughAndCompletesSetup() {
        val viewModel = OnboardingViewModel(settingsManager)
        var finished = false

        composeRule.setContent {
            val state by viewModel.uiState.collectAsState()
            FlowraaTheme {
                OnboardingScreen(
                    state = state,
                    onShowSetupSheet = viewModel::setShowSetupSheet,
                    onUserNameChange = viewModel::updateUserName,
                    onRoleSelected = viewModel::updateRole,
                    onCurrencySelected = viewModel::updateCurrency,
                    onBudgetChange = viewModel::updateBudgetInput,
                    onCompleteSetup = {
                        viewModel.setShowSetupSheet(false)
                        viewModel.completeOnboarding()
                        finished = true
                    },
                )
            }
        }

        // Page 1
        composeRule.onNodeWithText("100% Offline").assertIsDisplayed()
        composeRule.onNodeWithText("Plan your day").assertIsDisplayed()
        composeRule.onNodeWithText("Skip").assertIsDisplayed()

        // Go to page 2
        composeRule.onNodeWithContentDescription("Next").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Get reminders even in silent mode").assertIsDisplayed()

        // Go to page 3
        composeRule.onNodeWithContentDescription("Next").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Track where your money goes").assertIsDisplayed()

        // Open setup sheet from page 3
        composeRule.onNodeWithContentDescription("Open Setup").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Quick Setup").assertIsDisplayed()
        composeRule.onNodeWithText("Currency").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Monthly Budget (optional)").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Get Started").performScrollTo().assertIsDisplayed()

        // Enter name, select role, budget, complete
        composeRule.onNodeWithText("e.g. Alex").performScrollTo().performTextInput("Jay")
        composeRule.onNodeWithText("Working Professional").performScrollTo().performClick()
        composeRule.onNodeWithText("e.g. 5000").performScrollTo().performTextInput("7500")
        composeRule.onNodeWithText("Get Started").performScrollTo().performClick()

        assertTrue(finished)
        assertTrue(settingsManager.isOnboardingComplete)
        assertEquals("Jay", settingsManager.userName)
        assertEquals(AppConstants.ROLE_PROFESSIONAL, settingsManager.userRole)
        assertEquals(7500.0, settingsManager.monthlyBudget, 0.001)
    }

    @Test
    fun skipButtonOpensSetupSheetImmediately() {
        val viewModel = OnboardingViewModel(settingsManager)
        composeRule.setContent {
            val state by viewModel.uiState.collectAsState()
            FlowraaTheme {
                OnboardingScreen(
                    state = state,
                    onShowSetupSheet = viewModel::setShowSetupSheet,
                    onUserNameChange = viewModel::updateUserName,
                    onRoleSelected = viewModel::updateRole,
                    onCurrencySelected = viewModel::updateCurrency,
                    onBudgetChange = viewModel::updateBudgetInput,
                    onCompleteSetup = {},
                )
            }
        }

        composeRule.onNodeWithText("Skip").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Quick Setup").assertIsDisplayed()
        composeRule.onNodeWithText("Currency").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Get Started").performScrollTo().assertIsDisplayed()
    }
}
