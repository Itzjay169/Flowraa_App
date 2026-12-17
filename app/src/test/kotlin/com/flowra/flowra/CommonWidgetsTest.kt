package com.flowra.flowra

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Check
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.flowra.flowra.domain.model.Task
import com.flowra.flowra.ui.components.AnimatedStatusBadge
import com.flowra.flowra.ui.components.AppFooter
import com.flowra.flowra.ui.components.EmptyState
import com.flowra.flowra.ui.components.PrimaryButton
import com.flowra.flowra.ui.components.ScrollingButtonLabel
import com.flowra.flowra.ui.components.SectionHeader
import com.flowra.flowra.ui.components.StatCard
import com.flowra.flowra.ui.components.TaskCard
import com.flowra.flowra.ui.theme.FlowraaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class CommonWidgetsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun statCardRendersTitleAndValue() {
        composeRule.setContent {
            FlowraaTheme {
                StatCard(
                    title = "Total Spent",
                    value = "₹1,500",
                    icon = Icons.Rounded.AccountBalanceWallet,
                    color = Color(0xFF3F51B5),
                )
            }
        }
        composeRule.onNodeWithText("Total Spent").assertIsDisplayed()
        composeRule.onNodeWithText("₹1,500").assertIsDisplayed()
    }

    @Test
    fun sectionHeaderDisplaysTitleAndAction() {
        var actionTapped = false
        composeRule.setContent {
            FlowraaTheme {
                SectionHeader(
                    title = "Today Schedule",
                    actionLabel = "See All",
                    onAction = { actionTapped = true },
                )
            }
        }
        composeRule.onNodeWithText("Today Schedule").assertIsDisplayed()
        composeRule.onNodeWithText("See All").performClick()
        assertTrue(actionTapped)
    }

    @Test
    fun emptyStateDisplaysTitleSubtitleAndActionButton() {
        var actionPressed = false
        composeRule.setContent {
            FlowraaTheme {
                EmptyState(
                    title = "No Tasks",
                    subtitle = "Create a task to get started",
                    icon = Icons.Rounded.Assignment,
                    buttonLabel = "Add Task",
                    onAction = { actionPressed = true },
                )
            }
        }
        composeRule.onNodeWithText("No Tasks").assertIsDisplayed()
        composeRule.onNodeWithText("Create a task to get started").assertIsDisplayed()
        composeRule.onNodeWithText("Add Task").performClick()
        assertTrue(actionPressed)
    }

    @Test
    fun primaryButtonRendersAndTriggersCallback() {
        var pressed = false
        composeRule.setContent {
            FlowraaTheme {
                PrimaryButton(
                    label = "Save Task",
                    icon = Icons.Rounded.Check,
                    onPressed = { pressed = true },
                )
            }
        }
        composeRule.onNodeWithText("Save Task").performClick()
        assertTrue(pressed)
    }

    @Test
    fun taskCardRendersTaskInfoAndTriggersOnFocus() {
        var focusTapped = false
        val task = Task(
            id = 1,
            title = "Physics Lab Session",
            subject = "Study",
            startTime = "10:00",
            endTime = "11:30",
            date = "2026-09-25",
            priority = "Important",
            createdAt = "2026-09-25T08:00:00",
            updatedAt = "2026-09-25T08:00:00",
        )
        composeRule.setContent {
            FlowraaTheme {
                TaskCard(
                    task = task,
                    onFocus = { focusTapped = true },
                )
            }
        }

        composeRule.onNodeWithText("Physics Lab Session").assertIsDisplayed()
        composeRule.onNodeWithText("10:00 – 11:30").assertIsDisplayed()
        composeRule.onNodeWithText("Important").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Focus Mode").performClick()
        assertTrue(focusTapped)
    }

    @Test
    fun animatedStatusBadgeRendersAllStatuses() {
        composeRule.setContent {
            FlowraaTheme {
                Column {
                    AnimatedStatusBadge(status = "Completed")
                    AnimatedStatusBadge(status = "Running")
                    AnimatedStatusBadge(status = "Missed")
                }
            }
        }
        composeRule.onNodeWithText("Completed").assertIsDisplayed()
        composeRule.onNodeWithText("Running").assertIsDisplayed()
        composeRule.onNodeWithText("Missed").assertIsDisplayed()
    }

    @Test
    fun scrollingButtonLabelRendersWithSemanticLabel() {
        composeRule.setContent {
            FlowraaTheme {
                ScrollingButtonLabel(
                    text = "Very Long Subject Button Name",
                    maxWidth = 80.dp,
                    autoScroll = false,
                )
            }
        }
        composeRule.onNodeWithContentDescription("Very Long Subject Button Name").assertIsDisplayed()
    }

    @Test
    fun appFooterRendersAllFiveTabsAndSwitchesTab() {
        var selectedTab = -1
        composeRule.setContent {
            FlowraaTheme {
                AppFooter(
                    currentIndex = 0,
                    onTabSelected = { selectedTab = it },
                )
            }
        }
        composeRule.onNodeWithText("Home").assertIsDisplayed()
        composeRule.onNodeWithText("Timetable").assertIsDisplayed()
        composeRule.onNodeWithText("Expenses").assertIsDisplayed()
        composeRule.onNodeWithText("Reports").assertIsDisplayed()
        composeRule.onNodeWithText("Settings").assertIsDisplayed()

        composeRule.onNodeWithText("Timetable").performClick()
        assertEquals(1, selectedTab)
    }
}
