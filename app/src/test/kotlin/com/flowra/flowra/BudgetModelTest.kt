package com.flowra.flowra

import com.flowra.flowra.domain.model.Budget
import org.junit.Assert.assertEquals
import org.junit.Test

class BudgetModelTest {
    @Test
    fun serializesToAndFromMap() {
        val budget = Budget(
            id = 5,
            category = "Food",
            monthlyLimit = 3000.0,
            month = "2026-09",
        )

        val map = budget.toMap()
        assertEquals(5, map["id"])
        assertEquals("Food", map["category"])
        assertEquals(3000.0, map["monthly_limit"] as Double, 0.001)
        assertEquals("2026-09", map["month"])

        val deserialized = Budget.fromMap(map)
        assertEquals(5, deserialized.id)
        assertEquals("Food", deserialized.category)
        assertEquals(3000.0, deserialized.monthlyLimit, 0.001)
        assertEquals("2026-09", deserialized.month)
    }

    @Test
    fun copyAllowsOverridingProperties() {
        val budget = Budget(
            id = 1,
            category = "Overall",
            monthlyLimit = 5000.0,
            month = "2026-09",
        )

        val updated = budget.copy(monthlyLimit = 6000.0)
        assertEquals(1, updated.id)
        assertEquals("Overall", updated.category)
        assertEquals(6000.0, updated.monthlyLimit, 0.001)
        assertEquals("2026-09", updated.month)
    }
}
