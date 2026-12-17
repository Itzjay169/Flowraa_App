package com.flowra.flowra

import com.flowra.flowra.core.constants.AppConstants
import com.flowra.flowra.core.util.CurrencyHelper
import com.flowra.flowra.core.util.DateTimeHelper
import com.flowra.flowra.core.util.ExpenseGrouper
import com.flowra.flowra.core.util.StudyStreakCalculator
import com.flowra.flowra.core.util.TaskRecurrenceHelper
import com.flowra.flowra.core.util.ValidationHelper
import com.flowra.flowra.domain.model.Expense
import com.flowra.flowra.domain.model.ExpenseGroupBy
import com.flowra.flowra.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

class HelpersAndRecurrenceTest {

    @Test
    fun formatDateAndParseDateFromDbRoundtrip() {
        val date = LocalDate.of(2026, 9, 25)
        val dbStr = DateTimeHelper.formatDateForDb(date)
        assertEquals("2026-09-25", dbStr)

        val parsed = DateTimeHelper.parseDateFromDb(dbStr)
        assertEquals(2026, parsed.year)
        assertEquals(9, parsed.monthValue)
        assertEquals(25, parsed.dayOfMonth)
    }

    @Test
    fun parseTimeFromDbWithDate() {
        val date = LocalDate.of(2026, 9, 25)
        val dt = DateTimeHelper.parseTimeFromDb("14:30", date)
        assertEquals(2026, dt.year)
        assertEquals(9, dt.monthValue)
        assertEquals(25, dt.dayOfMonth)
        assertEquals(14, dt.hour)
        assertEquals(30, dt.minute)
    }

    @Test
    fun startOfDayAndEndOfDay() {
        val dateTime = LocalDateTime.of(2026, 9, 25, 15, 30, 45)
        val start = DateTimeHelper.startOfDay(dateTime)
        assertEquals(0, start.hour)
        assertEquals(0, start.minute)
        assertEquals(0, start.second)

        val end = DateTimeHelper.endOfDay(dateTime)
        assertEquals(23, end.hour)
        assertEquals(59, end.minute)
        assertEquals(59, end.second)
    }

    @Test
    fun getDaysInWeekReturnsSevenDaysMondayToSunday() {
        val friday = LocalDate.of(2026, 9, 25)
        val days = DateTimeHelper.getDaysInWeek(friday)
        assertEquals(7, days.size)
        assertEquals(DayOfWeek.MONDAY, days.first().dayOfWeek)
        assertEquals(DayOfWeek.SUNDAY, days.last().dayOfWeek)
    }

    @Test
    fun currencyHelperFormatsStandardAndCompact() {
        assertEquals("₹1,250.50", CurrencyHelper.format(1250.50, "₹"))
        assertEquals("$0.00", CurrencyHelper.format(0.0, "$"))

        assertEquals("₹1.5L", CurrencyHelper.formatCompact(150000.0, "₹"))
        assertEquals("₹2.5K", CurrencyHelper.formatCompact(2500.0, "₹"))
        assertEquals("₹500", CurrencyHelper.formatCompact(500.0, "₹"))
    }

    @Test
    fun validationHelperValidatesRequiredAndAmount() {
        assertEquals("Title is required", ValidationHelper.validateRequired(null, "Title"))
        assertEquals("Title is required", ValidationHelper.validateRequired("", "Title"))
        assertEquals("Title is required", ValidationHelper.validateRequired("   ", "Title"))
        assertNull(ValidationHelper.validateRequired("Valid Title", "Title"))

        assertEquals("Amount is required", ValidationHelper.validateAmount(null))
        assertEquals("Amount is required", ValidationHelper.validateAmount(""))
        assertEquals("Enter a valid amount", ValidationHelper.validateAmount("abc"))
        assertEquals("Enter a valid amount", ValidationHelper.validateAmount("-10"))
        assertEquals("Enter a valid amount", ValidationHelper.validateAmount("0"))
        assertNull(ValidationHelper.validateAmount("150.50"))
    }

    @Test
    fun appConstantsAndRoleAdaptiveSubjectsMatchParity() {
        assertEquals("Flowraa", AppConstants.APP_NAME)
        assertEquals("₹", AppConstants.DEFAULT_CURRENCY)
        assertEquals("INR", AppConstants.DEFAULT_CURRENCY_CODE)
        assertEquals("study_alerts_v2", AppConstants.STUDY_ALERT_CHANNEL_ID)
        assertEquals(8, AppConstants.expenseCategories.size)
        assertEquals(4, AppConstants.paymentMethods.size)
        assertEquals(10, AppConstants.defaultBlockedApps.size)

        val student = AppConstants.getTaskSubjectsForRole(AppConstants.ROLE_STUDENT)
        assertEquals("Study", student.first())
        assertEquals(AppConstants.taskSubjects.size, student.size)

        val pro = AppConstants.getTaskSubjectsForRole(AppConstants.ROLE_PROFESSIONAL)
        assertEquals("Work", pro.first())
        assertEquals(AppConstants.taskSubjects.size, pro.size)
    }

    @Test
    fun taskRecurrenceGeneratesInstancesCorrectly() {
        val nowIso = "2026-10-01T08:00:00"
        val mondayBase = Task(
            id = 1,
            title = "Algo Practice",
            startTime = "09:00",
            endTime = "10:00",
            date = "2026-10-05", // Monday
            repeatType = "Daily",
            createdAt = nowIso,
            updatedAt = nowIso,
        )

        val dailyInstances = TaskRecurrenceHelper.generateRecurringInstances(mondayBase, 30, nowIso)
        assertEquals(30, dailyInstances.size)
        assertTrue(dailyInstances.all { it.repeatType == "Once" && it.id == null })

        val weekdaysInstances = TaskRecurrenceHelper.generateRecurringInstances(
            mondayBase.copy(repeatType = "Weekdays"),
            7,
            nowIso,
        )
        assertEquals(5, weekdaysInstances.size)

        val weeklyInstances = TaskRecurrenceHelper.generateRecurringInstances(
            mondayBase.copy(repeatType = "Weekly"),
            21,
            nowIso,
        )
        assertEquals(3, weeklyInstances.size)
        assertEquals(listOf("2026-10-12", "2026-10-19", "2026-10-26"), weeklyInstances.map { it.date })

        val customInstances = TaskRecurrenceHelper.generateRecurringInstances(
            mondayBase.copy(repeatType = "Custom", repeatDays = "3,6"),
            7,
            nowIso,
        )
        assertEquals(listOf("2026-10-07", "2026-10-10"), customInstances.map { it.date })
    }

    @Test
    fun studyStreakCalculatorComputesCurrentAndBestStreaks() {
        val today = LocalDate.of(2026, 10, 15)
        val completedTasks = listOf(
            Task(title = "T1", startTime = "09:00", endTime = "10:00", date = "2026-10-15", status = "Completed", createdAt = "", updatedAt = ""),
            Task(title = "T2", startTime = "09:00", endTime = "10:30", date = "2026-10-14", status = "Completed", createdAt = "", updatedAt = ""),
            Task(title = "T3", startTime = "09:00", endTime = "10:00", date = "2026-10-10", status = "Completed", createdAt = "", updatedAt = ""),
            Task(title = "T4", startTime = "09:00", endTime = "10:00", date = "2026-10-09", status = "Completed", createdAt = "", updatedAt = ""),
            Task(title = "T5", startTime = "09:00", endTime = "10:00", date = "2026-10-08", status = "Completed", createdAt = "", updatedAt = ""),
        )
        val distinctDates = listOf("2026-10-15", "2026-10-14", "2026-10-10", "2026-10-09", "2026-10-08")

        val stats = StudyStreakCalculator.calculate(distinctDates, completedTasks, today)
        assertEquals(2, stats.currentStreak)
        assertEquals(3, stats.bestStreak)
        assertEquals(5, stats.totalCompleted)
        assertEquals(330, stats.totalStudyMinutes)
    }

    @Test
    fun expenseGrouperGroupsByDayWeekAndMonth() {
        val today = LocalDate.of(2026, 10, 15)
        val expenses = listOf(
            Expense(id = 1, amount = 100.0, category = "Food", date = "2026-10-15", createdAt = "", updatedAt = ""),
            Expense(id = 2, amount = 50.0, category = "Travel", date = "2026-10-14", createdAt = "", updatedAt = ""),
            Expense(id = 3, amount = 200.0, category = "Shopping", date = "2026-10-01", createdAt = "", updatedAt = ""),
        )

        val dayGroups = ExpenseGrouper.groupExpenses(expenses, ExpenseGroupBy.DAY, today)
        assertEquals(3, dayGroups.size)
        assertTrue(dayGroups[0].title.startsWith("Today •"))
        assertTrue(dayGroups[1].title.startsWith("Yesterday •"))

        val weekGroups = ExpenseGrouper.groupExpenses(expenses, ExpenseGroupBy.WEEK, today)
        assertEquals(2, weekGroups.size)
        assertTrue(weekGroups[0].title.startsWith("This Week •"))
        assertEquals(150.0, weekGroups[0].total, 0.001)

        val monthGroups = ExpenseGrouper.groupExpenses(expenses, ExpenseGroupBy.MONTH, today)
        assertEquals(1, monthGroups.size)
        assertEquals(350.0, monthGroups[0].total, 0.001)
    }
}
