package com.flowra.flowra

import com.flowra.flowra.domain.model.BlockedApp
import com.flowra.flowra.domain.model.StudyLockAttempt
import com.flowra.flowra.domain.model.StudyLockSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyLockModelTest {
    private val nowIso = "2026-10-14T10:00:00"

    @Test
    fun blockedAppSerializesToAndFromMap() {
        val app = BlockedApp(
            id = 1,
            packageName = "com.instagram.android",
            appName = "Instagram",
            category = "Social",
            isBlocked = true,
            createdAt = nowIso,
        )

        val map = app.toMap()
        assertEquals(1, map["id"])
        assertEquals("com.instagram.android", map["package_name"])
        assertEquals("Instagram", map["app_name"])
        assertEquals("Social", map["category"])
        assertEquals(1, map["is_blocked"])
        assertEquals(nowIso, map["created_at"])

        val fromMap = BlockedApp.fromMap(map)
        assertEquals(1, fromMap.id)
        assertEquals("com.instagram.android", fromMap.packageName)
        assertEquals("Instagram", fromMap.appName)
        assertEquals("Social", fromMap.category)
        assertTrue(fromMap.isBlocked)
        assertEquals(nowIso, fromMap.createdAt)
    }

    @Test
    fun blockedAppCopyUpdatesSpecifiedFields() {
        val app = BlockedApp(
            packageName = "com.zhiliaoapp.musically",
            appName = "TikTok",
            category = "Social",
            isBlocked = true,
            createdAt = nowIso,
        )

        val toggled = app.copy(isBlocked = false)
        assertEquals("com.zhiliaoapp.musically", toggled.packageName)
        assertEquals("TikTok", toggled.appName)
        assertFalse(toggled.isBlocked)
    }

    @Test
    fun studyLockSessionSerializesToAndFromMap() {
        val session = StudyLockSession(
            id = 42,
            taskId = 10,
            taskTitle = "Discrete Math Revision",
            startTime = "2026-10-14T14:00:00",
            endTime = "2026-10-14T15:00:00",
            plannedDurationMinutes = 60,
            actualDurationMinutes = 55,
            blockedAttemptsCount = 3,
            status = "completed",
            createdAt = nowIso,
        )

        val map = session.toMap()
        assertEquals(42, map["id"])
        assertEquals(10, map["task_id"])
        assertEquals("Discrete Math Revision", map["task_title"])
        assertEquals(60, map["planned_duration_minutes"])
        assertEquals(55, map["actual_duration_minutes"])
        assertEquals(3, map["blocked_attempts_count"])
        assertEquals("completed", map["status"])

        val fromMap = StudyLockSession.fromMap(map)
        assertEquals(42, fromMap.id)
        assertEquals(10, fromMap.taskId)
        assertEquals("Discrete Math Revision", fromMap.taskTitle)
        assertEquals(60, fromMap.plannedDurationMinutes)
        assertEquals(55, fromMap.actualDurationMinutes)
        assertEquals(3, fromMap.blockedAttemptsCount)
        assertEquals("completed", fromMap.status)
        assertTrue(fromMap.isCompleted)
        assertFalse(fromMap.isActive)
    }

    @Test
    fun studyLockAttemptSerializesToAndFromMap() {
        val attempt = StudyLockAttempt(
            id = 7,
            sessionId = 42,
            packageName = "com.google.android.youtube",
            appName = "YouTube",
            timestamp = "2026-10-14T14:15:00",
        )

        val map = attempt.toMap()
        assertEquals(7, map["id"])
        assertEquals(42, map["session_id"])
        assertEquals("com.google.android.youtube", map["package_name"])
        assertEquals("YouTube", map["app_name"])
        assertEquals("2026-10-14T14:15:00", map["timestamp"])

        val fromMap = StudyLockAttempt.fromMap(map)
        assertEquals(7, fromMap.id)
        assertEquals(42, fromMap.sessionId)
        assertEquals("com.google.android.youtube", fromMap.packageName)
        assertEquals("YouTube", fromMap.appName)
        assertEquals("2026-10-14T14:15:00", fromMap.timestamp)
    }
}
