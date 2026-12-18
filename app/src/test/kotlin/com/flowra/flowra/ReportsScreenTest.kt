package com.flowra.flowra

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.flowra.flowra.data.repository.ExpenseDashboardSnapshot
import com.flowra.flowra.data.repository.TaskDashboardSnapshot
import com.flowra.flowra.domain.model.AppSettings
import com.flowra.flowra.domain.model.StudyStreakStats
import com.flowra.flowra.ui.screens.reports.ReportsScreen
import com.flowra.flowra.ui.screens.reports.ReportsUiState
import com.flowra.flowra.ui.theme.FlowraaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp", application = android.app.Application::class)
class ReportsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersScheduleReportTabByDefaultWithStatCardsAndWeeklyChart() {
        val state = ReportsUiState(
            taskSnapshot = TaskDashboardSnapshot(
                monthStats = mapOf("Completed" to 8, "Missed" to 2, "Upcoming" to 2),
                todayStats = mapOf("Completed" to 2, "Missed" to 1),
                streakStats = StudyStreakStats(currentStreak = 4, bestStreak = 7, totalStudyMinutes = 750),
            ),
            weeklyCompletedCounts = listOf(1, 2, 0, 3, 2, 0, 0),
        )

        composeRule.setContent {
            FlowraaTheme {
                ReportsScreen(
                    state = state,
                    onRefresh = {},
                )
            }
        }

        composeRule.onNodeWithText("Reports").assertIsDisplayed()
        composeRule.onNodeWithText("Schedule").assertIsDisplayed()
        composeRule.onNodeWithText("Money").assertIsDisplayed()

        composeRule.onNodeWithText("Planned").assertIsDisplayed()
        composeRule.onNodeWithText("Completed").assertIsDisplayed()
        composeRule.onNodeWithText("Missed").assertIsDisplayed()
        composeRule.onNodeWithText("Completion Rate").assertIsDisplayed()
        composeRule.onNodeWithText("Current Streak").assertIsDisplayed()
        composeRule.onNodeWithText("Study Hours").assertIsDisplayed()

        composeRule.onNodeWithTag("reports_schedule_list").performScrollToNode(hasText("Today's Summary"))
        composeRule.onNodeWithText("Today's Summary").assertIsDisplayed()
    }

    @Test
    fun switchesToMoneyReportTabAndRendersSpendingCardsAndInsights() {
        val state = ReportsUiState(
            settings = AppSettings(monthlyBudget = 1000.0, currencySymbol = "₹"),
            prevMonthTotal = 800.0,
            expenseSnapshot = ExpenseDashboardSnapshot(
                monthTotal = 1200.0,
                categoryTotals = mapOf("Food" to 800.0, "Travel" to 400.0),
            ),
        )

        composeRule.setContent {
            FlowraaTheme {
                ReportsScreen(
                    state = state,
                    onRefresh = {},
                )
            }
        }

        composeRule.onNodeWithText("Money").performClick()

        composeRule.onNodeWithText("Monthly Total").assertIsDisplayed()
        composeRule.onNodeWithText("Daily Average").assertIsDisplayed()
        composeRule.onNodeWithText("Top Category").assertIsDisplayed()
        composeRule.onNodeWithText("Budget Left").assertIsDisplayed()
        composeRule.onNodeWithText("Over budget!").assertIsDisplayed()

        composeRule.onNodeWithTag("reports_money_list").performScrollToNode(hasText("Spending Insight"))
        composeRule.onNodeWithText("Category Breakdown").assertIsDisplayed()
        composeRule.onNodeWithText("Spending is up 50% vs last month").assertIsDisplayed()
        composeRule.onNodeWithText("Spending Insight").assertIsDisplayed()
    }
}
