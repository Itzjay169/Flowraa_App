package com.flowra.flowra

import com.flowra.flowra.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class TaskModelTest {
    private val now = LocalDateTime.now().toString()

    @Test
    fun serializesToAndFromMap() {
        val task = Task(
            id = 1,
            title = "Math Study",
            subject = "Study",
            startTime = "09:00",
            endTime = "10:30",
            date = "2026-09-25",
            repeatType = "Daily",
            repeatDays = "1,2,3,4,5",
            priority = "Critical",
            notificationType = "Alarm-style reminder",
            notes = "Chapter 4 calculus",
            status = "Upcoming",
            createdAt = now,
            updatedAt = now,
        )

        val map = task.toMap()
        assertEquals(1, map["id"])
        assertEquals("Math Study", map["title"])
        assertEquals("09:00", map["start_time"])
        assertEquals("10:30", map["end_time"])
        assertEquals("2026-09-25", map["date"])
        assertEquals("Critical", map["priority"])

        val deserialized = Task.fromMap(map)
        assertEquals(task.id, deserialized.id)
        assertEquals(task.title, deserialized.title)
        assertEquals(task.subject, deserialized.subject)
        assertEquals(task.startTime, deserialized.startTime)
        assertEquals(task.endTime, deserialized.endTime)
        assertEquals(task.date, deserialized.date)
        assertEquals(task.repeatType, deserialized.repeatType)
        assertEquals(task.repeatDays, deserialized.repeatDays)
        assertEquals(task.priority, deserialized.priority)
        assertEquals(task.notificationType, deserialized.notificationType)
        assertEquals(task.notes, deserialized.notes)
        assertEquals(task.status, deserialized.status)
    }

    @Test
    fun calculatesStartAndEndDateTimeAccurately() {
        val task = Task(
            id = 2,
            title = "Physics Lab",
            startTime = "14:15",
            endTime = "16:45",
            date = "2026-09-25",
            createdAt = now,
            updatedAt = now,
        )

        val start = task.startDateTime
        assertEquals(2026, start.year)
        assertEquals(9, start.monthValue)
        assertEquals(25, start.dayOfMonth)
        assertEquals(14, start.hour)
        assertEquals(15, start.minute)

        val end = task.endDateTime
        assertEquals(2026, end.year)
        assertEquals(9, end.monthValue)
        assertEquals(25, end.dayOfMonth)
        assertEquals(16, end.hour)
        assertEquals(45, end.minute)
    }

    @Test
    fun calculatesDurationMinutesAccurately() {
        val task = Task(
            id = 3,
            title = "Calculus Session",
            startTime = "09:00",
            endTime = "10:30",
            date = "2026-09-25",
            createdAt = now,
            updatedAt = now,
        )
        assertEquals(90, task.durationMinutes)

        val task2 = task.copy(startTime = "14:15", endTime = "16:45")
        assertEquals(150, task2.durationMinutes)
    }

    @Test
    fun detectsStatusHelpersCorrectly() {
        val upcoming = Task(
            title = "Task A",
            startTime = "10:00",
            endTime = "11:00",
            date = "2026-09-25",
            status = "Upcoming",
            priority = "Critical",
            createdAt = now,
            updatedAt = now,
        )
        assertTrue(upcoming.isUpcoming)
        assertFalse(upcoming.isCompleted)
        assertTrue(upcoming.isCritical)

        val completed = upcoming.copy(status = "Completed")
        assertTrue(completed.isCompleted)
        assertFalse(completed.isUpcoming)

        val running = upcoming.copy(status = "Running")
        assertTrue(running.isRunning)

        val missed = upcoming.copy(status = "Missed")
        assertTrue(missed.isMissed)
    }

    @Test
    fun detectsTaskOverlapsOnSameDay() {
        val task1 = Task(
            id = 1,
            title = "Task 1",
            startTime = "10:00",
            endTime = "12:00",
            date = "2026-09-25",
            createdAt = now,
            updatedAt = now,
        )
        val overlapping = Task(
            id = 2,
            title = "Task 2",
            startTime = "11:30",
            endTime = "13:00",
            date = "2026-09-25",
            createdAt = now,
            updatedAt = now,
        )
        val nonOverlapping = Task(
            id = 3,
            title = "Task 3",
            startTime = "12:00",
            endTime = "13:00",
            date = "2026-09-25",
            createdAt = now,
            updatedAt = now,
        )
        val differentDay = Task(
            id = 4,
            title = "Task 4",
            startTime = "10:30",
            endTime = "11:30",
            date = "2026-09-26",
            createdAt = now,
            updatedAt = now,
        )

        assertTrue(task1.overlapsWith(overlapping))
        assertFalse(task1.overlapsWith(nonOverlapping))
        assertFalse(task1.overlapsWith(differentDay))
    }

    @Test
    fun serializesAndDeserializesEnableStudyLock() {
        val taskWithLock = Task(
            title = "Deep Physics Study",
            startTime = "14:00",
            endTime = "15:30",
            date = "2026-10-14",
            enableStudyLock = true,
            createdAt = now,
            updatedAt = now,
        )

        val map = taskWithLock.toMap()
        assertEquals(1, map["enable_study_lock"])

        val deserialized = Task.fromMap(map)
        assertTrue(deserialized.enableStudyLock)

        val disabled = deserialized.copy(enableStudyLock = false)
        assertFalse(disabled.enableStudyLock)
        assertEquals(0, disabled.toMap()["enable_study_lock"])
    }
}
