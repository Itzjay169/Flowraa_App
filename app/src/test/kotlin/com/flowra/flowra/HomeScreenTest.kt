package com.flowra.flowra

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.flowra.flowra.data.repository.ExpenseDashboardSnapshot
import com.flowra.flowra.data.repository.TaskDashboardSnapshot
import com.flowra.flowra.domain.model.AppSettings
import com.flowra.flowra.domain.model.PermissionStatus
import com.flowra.flowra.domain.model.StudyStreakStats
import com.flowra.flowra.domain.model.Task
import com.flowra.flowra.ui.screens.home.HomeScreen
import com.flowra.flowra.ui.screens.home.HomeUiState
import com.flowra.flowra.ui.theme.FlowraaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp", application = android.app.Application::class)
class HomeScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersStreakBannerQuickActionsStatsAndEmptyTasksState() {
        var addTaskTriggered = false
        var addExpenseTriggered = false
        var focusTriggered = false

        val state = HomeUiState(
            isLoading = false,
            settings = AppSettings(userName = "Jay"),
            permissions = PermissionStatus(notification = true, exactAlarm = true),
            now = LocalDateTime.of(2026, 10, 15, 9, 0),
        )

        composeRule.setContent {
            FlowraaTheme {
                HomeScreen(
                    state = state,
                    onRefresh = {},
                    onFixNotification = {},
                    onFixAlarm = {},
                    onOpenStudyLock = {},
                    onStartTask = {},
                    onCompleteTask = {},
                    onFocusTask = {},
                    onAddTask = { addTaskTriggered = true },
                    onAddExpense = { addExpenseTriggered = true },
                    onOpenFocus = { focusTriggered = true },
                    onEditTask = {},
                )
            }
        }

        composeRule.onNodeWithText("Good morning, Jay 👋").assertIsDisplayed()
        composeRule.onNodeWithText("Offline").assertIsDisplayed()
        composeRule.onNodeWithText("Ignite Your Study Streak").assertIsDisplayed()
        composeRule.onNodeWithText("Study Lock Distraction Shield").assertIsDisplayed()
        composeRule.onNodeWithText("All caught up!").assertIsDisplayed()
        composeRule.onNodeWithText("No upcoming tasks for now").assertIsDisplayed()
        composeRule.onNodeWithText("Focus Timer").assertIsDisplayed()
        composeRule.onNodeWithText("Add Expense").assertIsDisplayed()
        composeRule.onNodeWithText("Tasks Done").assertIsDisplayed()
        composeRule.onNodeWithText("Today's Spend").assertIsDisplayed()
        composeRule.onNodeWithText("Today's Schedule").assertIsDisplayed()

        composeRule.onNodeWithText("Add Expense").performClick()
        assertTrue(addExpenseTriggered)

        composeRule.onAllNodesWithText("Add Task").onFirst().performClick()
        assertTrue(addTaskTriggered)

        composeRule.onNodeWithText("Focus Timer").performClick()
        assertTrue(focusTriggered)

        composeRule.onNodeWithTag("home_list").performScrollToNode(hasText("No tasks today"))
        composeRule.onNodeWithText("No tasks today").assertIsDisplayed()
    }

    @Test
    fun rendersNextUpTaskCardAndTriggersStartAction() {
        var startedId = -1
        val nextTask = Task(
            id = 42,
            title = "Algorithms Graph Theory",
            subject = "Study",
            startTime = "14:00",
            endTime = "15:30",
            date = "2026-10-15",
            createdAt = "2026-10-15T08:00:00",
            updatedAt = "2026-10-15T08:00:00",
        )
        val state = HomeUiState(
            isLoading = false,
            taskDashboard = TaskDashboardSnapshot(
                todayTasks = listOf(nextTask),
                nextTask = nextTask,
                todayStats = mapOf("Upcoming" to 1),
                streakStats = StudyStreakStats(currentStreak = 4, bestStreak = 7, totalStudyMinutes = 300),
            ),
            expenseDashboard = ExpenseDashboardSnapshot(todayTotal = 125.0, monthTotal = 2500.0),
            permissions = PermissionStatus(notification = true, exactAlarm = true),
            now = LocalDateTime.of(2026, 10, 15, 13, 30),
        )

        composeRule.setContent {
            FlowraaTheme {
                HomeScreen(
                    state = state,
                    onRefresh = {},
                    onFixNotification = {},
                    onFixAlarm = {},
                    onOpenStudyLock = {},
                    onStartTask = { startedId = it },
                    onCompleteTask = {},
                    onFocusTask = {},
                    onAddTask = {},
                    onAddExpense = {},
                    onOpenFocus = {},
                    onEditTask = {},
                )
            }
        }

        composeRule.onNodeWithText("4 Day Study Streak! 🔥").assertIsDisplayed()
        composeRule.onNodeWithText("NEXT UP").assertIsDisplayed()
        composeRule.onNodeWithText("Start Now").performClick()
        assertEquals(42, startedId)
    }
}
