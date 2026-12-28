package com.flowra.flowra

import androidx.test.core.app.ApplicationProvider
import com.flowra.flowra.data.local.dao.BlockedAppDao
import com.flowra.flowra.data.local.dao.StudyLockAttemptDao
import com.flowra.flowra.data.local.dao.StudyLockSessionDao
import com.flowra.flowra.data.repository.StudyLockRepository
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class StudyLockRepositoryTest {

    @Test
    fun constructorAndCheckPermissions_initializeWithoutNullPointer() {
        val repo = StudyLockRepository(
            context = ApplicationProvider.getApplicationContext(),
            blockedAppDao = mockk<BlockedAppDao>(relaxed = true),
            sessionDao = mockk<StudyLockSessionDao>(relaxed = true),
            attemptDao = mockk<StudyLockAttemptDao>(relaxed = true),
        )

        val initial = repo.permissions.value
        assertNotNull(initial)

        val refreshed = repo.checkPermissions()
        assertEquals(refreshed, repo.permissions.value)
    }
}
