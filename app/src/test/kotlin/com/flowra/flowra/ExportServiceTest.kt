package com.flowra.flowra

import com.flowra.flowra.domain.model.Expense
import com.flowra.flowra.domain.model.Task
import com.flowra.flowra.platform.export.ExportService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportServiceTest {

    @Test
    fun convertsExpenseListToCsvTableAndUsesFlowraaFilename() {
        val expenses = listOf(
            Expense(
                id = 1,
                amount = 150.0,
                category = "Food",
                note = "Canteen, Lunch",
                paymentMethod = "UPI",
                date = "2026-09-25",
                createdAt = "2026-09-25T12:00:00",
                updatedAt = "2026-09-25T12:00:00",
            ),
        )

        val csv = ExportService.buildExpensesCsv(expenses)
        assertTrue(csv.contains("Date,Amount,Category,Note,Payment Method"))
        assertTrue(csv.contains("2026-09-25,150.0,Food,\"Canteen, Lunch\",UPI"))
        assertEquals("flowraa_expenses_October_2026.csv", ExportService.expensesFileName("October 2026"))
    }

    @Test
    fun convertsTaskListToCsvTableAndUsesFlowraaFilename() {
        val tasks = listOf(
            Task(
                id = 1,
                title = "Mathematics Study",
                subject = "Study",
                startTime = "09:00",
                endTime = "10:30",
                date = "2026-09-25",
                priority = "Critical",
                status = "Upcoming",
                repeatType = "Daily",
                notes = "Integration by parts",
                createdAt = "2026-09-25T08:00:00",
                updatedAt = "2026-09-25T08:00:00",
            ),
        )

        val csv = ExportService.buildTasksCsv(tasks)
        assertTrue(csv.contains("Date,Title,Subject,Start Time,End Time,Priority,Status,Repeat,Notes"))
        assertTrue(
            csv.contains(
                "2026-09-25,Mathematics Study,Study,09:00,10:30,Critical,Upcoming,Daily,Integration by parts",
            ),
        )
        assertEquals("flowraa_tasks_Term_1.csv", ExportService.tasksFileName("Term 1"))
    }
}
