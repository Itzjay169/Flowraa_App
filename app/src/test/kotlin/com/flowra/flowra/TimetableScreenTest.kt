package com.flowra.flowra

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.flowra.flowra.domain.model.Task
import com.flowra.flowra.ui.screens.task.AddEditTaskScreen
import com.flowra.flowra.ui.screens.task.AddEditTaskUiState
import com.flowra.flowra.ui.screens.timetable.TimetableScreen
import com.flowra.flowra.ui.screens.timetable.TimetableUiState
import com.flowra.flowra.ui.theme.FlowraaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp", application = android.app.Application::class)
class TimetableScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersAppBarDateHeaderFilterChipsAndEmptyState() {
        var selectedSubject = "All"
        var selectedDate = LocalDate.now()

        composeRule.setContent {
            FlowraaTheme {
                TimetableScreen(
                    state = TimetableUiState(isLoading = false, selectedDate = selectedDate),
                    onSelectDate = { selectedDate = it },
                    onSelectSubject = { selectedSubject = it },
                    onRefresh = {},
                    onFixNotification = {},
                    onFixAlarm = {},
                    onAddTask = {},
                    onEditTask = {},
                    onFocusTask = {},
                    onStartTask = {},
                    onCompleteTask = {},
                    onDeleteTask = {},
                )
            }
        }

        composeRule.onNodeWithText("Timetable").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Pick Date").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Go to Today").assertIsDisplayed()
        composeRule.onNodeWithText("Today").assertIsDisplayed()
        composeRule.onNodeWithText("All").assertIsDisplayed()
        composeRule.onNodeWithText("Study").assertIsDisplayed()
        composeRule.onNodeWithText("No tasks").assertIsDisplayed()
        composeRule.onNodeWithText("No study sessions scheduled for this day").assertIsDisplayed()
        composeRule.onNodeWithText("Add Task").assertIsDisplayed()

        composeRule.onNodeWithText("Study").performClick()
        assertEquals("Study", selectedSubject)

        composeRule.onNodeWithContentDescription("Go to Today").performClick()
        assertEquals(LocalDate.now(), selectedDate)
    }

    @Test
    fun addEditTaskShowsOverlapDialogAndStudyLockToggleForStudySubjects() {
        var forceOverlapCalled = false
        val overlappingTask = Task(
            id = 5,
            title = "Existing Chemistry",
            startTime = "10:00",
            endTime = "11:00",
            date = "2026-10-15",
            createdAt = "",
            updatedAt = "",
        )
        var title by mutableStateOf("Calculus")

        composeRule.setContent {
            FlowraaTheme {
                AddEditTaskScreen(
                    state = AddEditTaskUiState(
                        title = title,
                        subject = "Study",
                        date = LocalDate.of(2026, 10, 15),
                        startTime = LocalTime.of(10, 30),
                        endTime = LocalTime.of(11, 30),
                        overlappingTasks = listOf(overlappingTask),
                    ),
                    onBack = {},
                    onDeleteConfirm = {},
                    onTitleChange = { title = it },
                    onSubjectChange = {},
                    onStudyLockChange = {},
                    onDateChange = {},
                    onStartTimeChange = {},
                    onEndTimeChange = {},
                    onRepeatTypeChange = {},
                    onToggleCustomDay = {},
                    onPriorityChange = {},
                    onNotificationTypeChange = {},
                    onNotesChange = {},
                    onDismissOverlap = {},
                    onConfirmOverlapSave = { forceOverlapCalled = true },
                    onSaveClick = {},
                )
            }
        }

        composeRule.onNodeWithText("Enable Study Lock when task starts").assertIsDisplayed()
        composeRule.onNodeWithText("Time Overlap").assertIsDisplayed()
        composeRule.onNodeWithText("Save Anyway").performClick()
        assertTrue(forceOverlapCalled)
    }

    @Test
    fun addEditTaskFormAllowsTypingTitleAndTogglingCustomRepeatDays() {
        var toggledDay = -1
        var title by mutableStateOf("")

        composeRule.setContent {
            FlowraaTheme {
                AddEditTaskScreen(
                    state = AddEditTaskUiState(
                        title = title,
                        subject = "Work",
                        repeatType = "Custom",
                    ),
                    onBack = {},
                    onDeleteConfirm = {},
                    onTitleChange = { title = it },
                    onSubjectChange = {},
                    onStudyLockChange = {},
                    onDateChange = {},
                    onStartTimeChange = {},
                    onEndTimeChange = {},
                    onRepeatTypeChange = {},
                    onToggleCustomDay = { toggledDay = it },
                    onPriorityChange = {},
                    onNotificationTypeChange = {},
                    onNotesChange = {},
                    onDismissOverlap = {},
                    onConfirmOverlapSave = {},
                    onSaveClick = {},
                )
            }
        }

        // Work does not show Study Lock switch
        composeRule.onNodeWithText("Enable Study Lock when task starts").assertDoesNotExist()
        composeRule.onNodeWithText("Task Title").performTextInput("Sprint Planning")
        assertEquals("Sprint Planning", title)

        composeRule.onNodeWithText("Wed").performScrollTo().performClick()
        assertEquals(3, toggledDay)
    }
}
