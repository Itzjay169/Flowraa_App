package com.flowra.flowra

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.flowra.flowra.domain.model.BlockedApp
import com.flowra.flowra.domain.model.PermissionStatus
import com.flowra.flowra.domain.model.StudyLockAttempt
import com.flowra.flowra.domain.model.StudyLockLiveState
import com.flowra.flowra.domain.model.StudyLockSession
import com.flowra.flowra.ui.screens.studylock.StudyLockCelebration
import com.flowra.flowra.ui.screens.studylock.StudyLockScreen
import com.flowra.flowra.ui.screens.studylock.StudyLockUiState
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
class StudyLockScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersStatusTabPermissionsAndActiveSessionWithCelebration() {
        var startedTitle = ""
        var startedDuration = 0
        var endEarlyCalled = false
        var celebrationDismissed = false

        var state by mutableStateOf(
            StudyLockUiState(
                masterEnabled = true,
                permissions = PermissionStatus(notification = true, exactAlarm = true),
            ),
        )

        composeRule.setContent {
            FlowraaTheme {
                StudyLockScreen(
                    state = state,
                    onBack = {},
                    onRefresh = {},
                    onToggleMaster = { state = state.copy(masterEnabled = it) },
                    onStartStudyLock = { t, d ->
                        startedTitle = t
                        startedDuration = d
                        state = state.copy(
                            liveState = StudyLockLiveState(
                                isActive = true,
                                taskTitle = t,
                                durationMinutes = d,
                                remainingSeconds = d * 60L,
                                blockedAttempts = 2,
                            ),
                        )
                    },
                    onEndSessionEarly = { endEarlyCalled = true },
                    onDismissCelebration = {
                        celebrationDismissed = true
                        state = state.copy(celebration = null)
                    },
                    onOpenAppInfo = {},
                    onRequestNotificationPermission = {},
                    onOpenExactAlarm = {},
                    onOpenUsageAccess = {},
                    onOpenAccessibility = {},
                    onOpenOverlay = {},
                    onOpenBatteryOptimization = {},
                    onSearchQueryChange = {},
                    onToggleAppBlocked = { _, _ -> },
                    onRemoveBlockedApp = {},
                    onAddBlockedApp = { _, _ -> },
                    onResetDefaultApps = {},
                    onLoadInstalledApps = {},
                    onToggleSessionExpanded = {},
                )
            }
        }

        composeRule.onNodeWithText("Study Lock").assertIsDisplayed()
        composeRule.onNodeWithText("Study Lock Shield").assertIsDisplayed()
        composeRule.onNodeWithText("Self-Discipline / Focus Timer Mode").assertIsDisplayed()
        composeRule.onNodeWithText("Seeing \"App was denied access\"?").assertIsDisplayed()
        composeRule.onNodeWithText("Open Flowraa App Info").assertIsDisplayed()

        // Scroll to permissions
        composeRule.onNodeWithTag("studylock_status_list")
            .performScrollToNode(hasText("Permission Health Status"))
        composeRule.onNodeWithText("Permission Health Status").assertIsDisplayed()

        // Start Study Lock via bottom sheet with Custom duration (1h 15m = 75m)
        composeRule.onNodeWithText("Start Study Lock", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Custom").performClick()
        composeRule.onNodeWithTag("studylock_custom_hours").performTextClearance()
        composeRule.onNodeWithTag("studylock_custom_hours").performTextInput("1")
        composeRule.onNodeWithTag("studylock_custom_minutes").performTextClearance()
        composeRule.onNodeWithTag("studylock_custom_minutes").performTextInput("15")
        composeRule.onNodeWithText("Start Focus Session (Self-Discipline)").performClick()

        assertEquals("Deep Focus Session", startedTitle)
        assertEquals(75, startedDuration)

        composeRule.onNodeWithTag("studylock_status_list")
            .performScrollToNode(hasText("01:15:00"))
        composeRule.onNodeWithText("01:15:00").assertIsDisplayed()
        composeRule.onNodeWithText("End Study Session Early").performClick()
        composeRule.onNodeWithText("End Study Session Early?").assertIsDisplayed()
        composeRule.onNodeWithText("End Session").performClick()
        assertTrue(endEarlyCalled)

        // Show confetti celebration
        state = state.copy(
            celebration = StudyLockCelebration(
                title = "Study Lock Completed! 🎉",
                subtitle = "Great job!",
                durationMinutes = 45,
                blockedAttempts = 2,
            ),
        )
        composeRule.onNodeWithText("Study Lock Completed! 🎉").assertIsDisplayed()
        composeRule.onNodeWithText("Awesome!").performClick()
        assertTrue(celebrationDismissed)
    }

    @Test
    fun switchesBlockedAppsAndHistoryTabsWithAttemptLogs() {
        var resetDefaultsCalled = false
        var expandedSessionId by mutableStateOf<Int?>(null)

        val youtube = BlockedApp(
            id = 1,
            packageName = "com.google.android.youtube",
            appName = "YouTube",
            isBlocked = true,
            createdAt = "2026-10-15T10:00:00",
        )
        val session = StudyLockSession(
            id = 10,
            taskTitle = "OS Revision",
            startTime = "2026-10-15T14:00:00",
            plannedDurationMinutes = 25,
            actualDurationMinutes = 25,
            status = "completed",
            blockedAttemptsCount = 1,
            createdAt = "2026-10-15T14:00:00",
        )
        val attempt = StudyLockAttempt(
            id = 1,
            sessionId = 10,
            packageName = "com.google.android.youtube",
            appName = "YouTube",
            timestamp = "2026-10-15T14:12:00",
        )

        var state by mutableStateOf(
            StudyLockUiState(
                blockedApps = listOf(youtube),
                sessionHistory = listOf(session),
                sessionAttempts = mapOf(10 to listOf(attempt)),
            ),
        )

        composeRule.setContent {
            FlowraaTheme {
                StudyLockScreen(
                    state = state.copy(expandedSessionId = expandedSessionId),
                    onBack = {},
                    onRefresh = {},
                    onToggleMaster = {},
                    onStartStudyLock = { _, _ -> },
                    onEndSessionEarly = {},
                    onDismissCelebration = {},
                    onOpenAppInfo = {},
                    onRequestNotificationPermission = {},
                    onOpenExactAlarm = {},
                    onOpenUsageAccess = {},
                    onOpenAccessibility = {},
                    onOpenOverlay = {},
                    onOpenBatteryOptimization = {},
                    onSearchQueryChange = { q -> state = state.copy(searchQuery = q) },
                    onToggleAppBlocked = { _, _ -> },
                    onRemoveBlockedApp = {},
                    onAddBlockedApp = { _, _ -> },
                    onResetDefaultApps = { resetDefaultsCalled = true },
                    onLoadInstalledApps = {},
                    onToggleSessionExpanded = { id ->
                        expandedSessionId = if (expandedSessionId == id) null else id
                    },
                )
            }
        }

        // Blocked tab
        composeRule.onNodeWithText("Blocked").performClick()
        composeRule.onNodeWithText("1 of 1 blocked").assertIsDisplayed()
        composeRule.onNodeWithText("YouTube").assertIsDisplayed()
        composeRule.onNodeWithText("Reset Defaults").performClick()
        assertTrue(resetDefaultsCalled)
        composeRule.onNodeWithText("Search blocked apps...").performTextInput("Instagram")
        composeRule.onNodeWithText("No matching apps").assertIsDisplayed()

        // History tab & attempt logs
        composeRule.onNodeWithText("History").performClick()
        composeRule.onNodeWithText("OS Revision").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Attempt Logs").assertIsDisplayed()
        composeRule.onNodeWithText("YouTube").assertIsDisplayed()
    }
}
