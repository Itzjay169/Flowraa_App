package com.flowra.flowra

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.flowra.flowra.ui.screens.donation.DonationScreen
import com.flowra.flowra.ui.theme.FlowraaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp", application = android.app.Application::class)
class DonationScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersPresetDonationAmountsAndCustomInput() {
        var donatedAmount = -1
        var copiedUpi = false

        composeRule.setContent {
            FlowraaTheme {
                DonationScreen(
                    versionLabel = "Version ${BuildConfig.VERSION_NAME}",
                    showThankYou = false,
                    onBack = {},
                    onOpenGitHub = {},
                    onOpenInstagram = {},
                    onCopyUpiId = { copiedUpi = true },
                    onDonate = { donatedAmount = it },
                )
            }
        }

        composeRule.onNodeWithText("About the Developer").assertIsDisplayed()
        composeRule.onNodeWithText("Support Flowraa").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Flowraa is free and 100% offline", substring = true).assertIsDisplayed()

        composeRule.onNodeWithText("₹10").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("₹20").assertIsDisplayed()
        composeRule.onNodeWithText("₹50").assertIsDisplayed()
        composeRule.onNodeWithText("₹100").assertIsDisplayed()

        composeRule.onNodeWithText("Copy UPI ID", substring = true).performScrollTo().performClick()
        assertTrue(copiedUpi)

        composeRule.onNodeWithText("Select an Amount").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("₹100").performScrollTo().performClick()
        composeRule.onNodeWithText("Donate ₹100").performScrollTo().assertIsDisplayed()

        composeRule.onNode(hasSetTextAction()).performScrollTo().performTextInput("300")
        composeRule.onNodeWithText("Donate ₹300").performScrollTo().performClick()
        assertEquals(300, donatedAmount)
    }

    @Test
    fun rendersFooterSocialLinksCopyrightAndThankYouBanner() {
        composeRule.setContent {
            FlowraaTheme {
                DonationScreen(
                    versionLabel = "Version ${BuildConfig.VERSION_NAME}",
                    showThankYou = true,
                    onBack = {},
                    onOpenGitHub = {},
                    onOpenInstagram = {},
                    onCopyUpiId = {},
                    onDonate = {},
                )
            }
        }

        composeRule.onNodeWithText("GitHub").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Instagram").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Thank you for your support! 🙏").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Flowraa • Version ${BuildConfig.VERSION_NAME}").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("© 2026 Vexora Technology. All rights reserved.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Made with ❤️ in India").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("open-source", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText(
            "If Flowraa helps you, consider supporting its development by some donation",
        ).performScrollTo().assertIsDisplayed()
    }
}
