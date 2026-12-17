package com.flowra.flowra

import com.flowra.flowra.domain.model.Expense
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class ExpenseModelTest {
    private val now = LocalDateTime.now().toString()

    @Test
    fun serializesToAndFromMap() {
        val expense = Expense(
            id = 10,
            amount = 250.75,
            category = "Food",
            note = "College Canteen Lunch",
            paymentMethod = "UPI",
            date = "2026-09-25",
            createdAt = now,
            updatedAt = now,
        )

        val map = expense.toMap()
        assertEquals(10, map["id"])
        assertEquals(250.75, map["amount"] as Double, 0.001)
        assertEquals("Food", map["category"])
        assertEquals("College Canteen Lunch", map["note"])
        assertEquals("UPI", map["payment_method"])
        assertEquals("2026-09-25", map["date"])

        val deserialized = Expense.fromMap(map)
        assertEquals(10, deserialized.id)
        assertEquals(250.75, deserialized.amount, 0.001)
        assertEquals("Food", deserialized.category)
        assertEquals("College Canteen Lunch", deserialized.note)
        assertEquals("UPI", deserialized.paymentMethod)
        assertEquals("2026-09-25", deserialized.date)
    }

    @Test
    fun copyUpdatesSpecifiedFieldsOnly() {
        val original = Expense(
            id = 1,
            amount = 100.0,
            category = "Travel",
            date = "2026-09-25",
            createdAt = now,
            updatedAt = now,
        )

        val updated = original.copy(amount = 150.0, note = "Metro card reload")
        assertEquals(original.id, updated.id)
        assertEquals(150.0, updated.amount, 0.001)
        assertEquals("Travel", updated.category)
        assertEquals("Metro card reload", updated.note)
        assertEquals("2026-09-25", updated.date)
    }
}
