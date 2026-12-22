package com.flowra.flowra

import org.junit.Assert.assertEquals
import org.junit.Test

class SkeletonSanityTest {
    @Test
    fun appMetadata_matchesUpgradeSpec() {
        assertEquals("com.flowra.flowra", BuildConfig.APPLICATION_ID)
        assertEquals("1.0.1", BuildConfig.VERSION_NAME)
        assertEquals(5, BuildConfig.VERSION_CODE)
    }
}
