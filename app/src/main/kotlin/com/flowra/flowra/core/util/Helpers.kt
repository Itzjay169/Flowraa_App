package com.flowra.flowra.core.util

import com.flowra.flowra.core.constants.AppConstants
import com.flowra.flowra.domain.model.Expense
import com.flowra.flowra.domain.model.ExpenseGroup
import com.flowra.flowra.domain.model.ExpenseGroupBy
import com.flowra.flowra.domain.model.StudyStreakStats
import com.flowra.flowra.domain.model.Task
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/**
 * Offline java.time formatting and date calculation utilities matching the original helpers.
 */
object DateTimeHelper {
    private val dateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)
    private val dateShortFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.US)
    private val dbDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)
    private val time12Formatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    private val time24Formatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)
    private val monthShortFormatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.US)
    private val dbMonthFormatter = DateTimeFormatter.ofPattern("yyyy-MM", Locale.US)
    private val dayOfWeekFormatter = DateTimeFormatter.ofPattern("EEEE", Locale.US)
    private val dayOfWeekShortFormatter = DateTimeFormatter.ofPattern("EEE", Locale.US)
    private val dateTimeDotFormatter = DateTimeFormatter.ofPattern("d MMM yyyy · h:mm a", Locale.US)
    private val fullDateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.US)
    private val sessionHistoryFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy • h:mm a", Locale.US)

    fun formatDate(date: LocalDate): String = date.format(dateFormatter)
    fun formatDate(dateTime: LocalDateTime): String = dateTime.toLocalDate().format(dateFormatter)

    fun formatDateShort(date: LocalDate): String = date.format(dateShortFormatter)
    fun formatDateShort(dateTime: LocalDateTime): String = dateTime.toLocalDate().format(dateShortFormatter)

    fun formatDateForDb(date: LocalDate): String = date.format(dbDateFormatter)
    fun formatDateForDb(dateTime: LocalDateTime): String = dateTime.toLocalDate().format(dbDateFormatter)

    fun parseDateFromDb(date: String): LocalDate = LocalDate.parse(date, dbDateFormatter)

    fun formatTime(time: LocalTime): String = time.format(time12Formatter)
    fun formatTime(dateTime: LocalDateTime): String = dateTime.format(time12Formatter)

    fun formatTime24(time: LocalTime): String = time.format(time24Formatter)
    fun formatTime24(dateTime: LocalDateTime): String = dateTime.format(time24Formatter)

    fun formatTimeForDb(time: LocalTime): String = time.format(time24Formatter)
    fun formatTimeForDb(dateTime: LocalDateTime): String = dateTime.format(time24Formatter)

    fun parseTimeFromDb(time: String, date: LocalDate): LocalDateTime {
        val parts = time.split(":")
        val hour = parts[0].toInt()
        val minute = parts[1].toInt()
        return LocalDateTime.of(date, LocalTime.of(hour, minute))
    }

    fun formatMonth(date: LocalDate): String = date.format(monthFormatter)
    fun formatMonthShort(date: LocalDate): String = date.format(monthShortFormatter)
    fun formatMonthForDb(date: LocalDate): String = date.format(dbMonthFormatter)

    fun formatDayOfWeek(date: LocalDate): String = date.format(dayOfWeekFormatter)
    fun formatDayOfWeekShort(date: LocalDate): String = date.format(dayOfWeekShortFormatter)

    fun formatDateTime(date: LocalDate, time: String? = null): String {
        if (!time.isNullOrEmpty()) {
            runCatching { parseTimeFromDb(time, date) }
                .getOrNull()
                ?.let { return it.format(dateTimeDotFormatter) }
        }
        return LocalDateTime.of(date, LocalTime.MIDNIGHT).format(dateTimeDotFormatter)
    }

    fun formatDateTime(dateTime: LocalDateTime, time: String? = null): String {
        if (!time.isNullOrEmpty()) {
            runCatching { parseTimeFromDb(time, dateTime.toLocalDate()) }
                .getOrNull()
                ?.let { return it.format(dateTimeDotFormatter) }
        }
        return dateTime.format(dateTimeDotFormatter)
    }

    fun formatFullDateTime(dateTime: LocalDateTime): String = dateTime.format(fullDateTimeFormatter)

    fun formatSessionTimestamp(isoString: String): String {
        return runCatching { LocalDateTime.parse(isoString).format(sessionHistoryFormatter) }
            .getOrElse { isoString }
    }

    fun getGreeting(name: String? = null, now: LocalDateTime = LocalDateTime.now()): String {
        val hour = now.hour
        val base = when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
        return if (!name.isNullOrEmpty()) "$base, $name 👋" else base
    }

    fun getRelativeTime(dateTime: LocalDateTime, now: LocalDateTime = LocalDateTime.now()): String {
        val diff = Duration.between(now, dateTime)
        if (diff.isNegative) {
            val absMin = kotlin.math.abs(diff.toMinutes())
            val absHours = kotlin.math.abs(diff.toHours())
            val absDays = kotlin.math.abs(diff.toDays())
            return when {
                absMin < 1 -> "Just now"
                absMin < 60 -> "${absMin}m ago"
                absHours < 24 -> "${absHours}h ago"
                else -> "${absDays}d ago"
            }
        }
        val mins = diff.toMinutes()
        val hours = diff.toHours()
        val days = diff.toDays()
        return when {
            mins < 1 -> "Now"
            mins < 60 -> "In ${mins}m"
            hours < 24 -> "In ${hours}h"
            else -> "In ${days}d"
        }
    }

    fun getCountdown(target: LocalDateTime, now: LocalDateTime = LocalDateTime.now()): String {
        val diff = Duration.between(now, target)
        if (diff.isNegative) return "Past due"

        val totalSeconds = diff.seconds
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60

        return when {
            hours > 0 -> "${hours}h ${minutes}m"
            minutes > 0 -> "${minutes}m ${seconds}s"
            else -> "${seconds}s"
        }
    }

    fun isToday(date: LocalDate, today: LocalDate = LocalDate.now()): Boolean = date == today

    fun isThisWeek(date: LocalDate, today: LocalDate = LocalDate.now()): Boolean {
        val startOfWeek = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val endOfWeek = startOfWeek.plusDays(6)
        return !date.isBefore(startOfWeek) && !date.isAfter(endOfWeek)
    }

    fun isThisMonth(date: LocalDate, today: LocalDate = LocalDate.now()): Boolean =
        date.year == today.year && date.month == today.month

    fun startOfDay(date: LocalDate): LocalDateTime = date.atStartOfDay()
    fun startOfDay(dateTime: LocalDateTime): LocalDateTime = dateTime.toLocalDate().atStartOfDay()

    fun endOfDay(date: LocalDate): LocalDateTime = date.atTime(23, 59, 59)
    fun endOfDay(dateTime: LocalDateTime): LocalDateTime = dateTime.toLocalDate().atTime(23, 59, 59)

    fun startOfMonth(date: LocalDate): LocalDateTime = date.withDayOfMonth(1).atStartOfDay()

    fun endOfMonth(date: LocalDate): LocalDateTime =
        YearMonth.from(date).atEndOfMonth().atTime(23, 59, 59)

    fun getDaysInWeek(date: LocalDate): List<LocalDate> {
        val startOfWeek = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return (0L until 7L).map { startOfWeek.plusDays(it) }
    }
}

object CurrencyHelper {
    private val decimalSymbols = DecimalFormatSymbols(Locale.US)

    fun format(amount: Double, symbol: String): String {
        val formatter = DecimalFormat("#,##0.00", decimalSymbols)
        return "$symbol${formatter.format(amount)}"
    }

    fun formatCompact(amount: Double, symbol: String): String {
        return when {
            amount >= 100000 -> "$symbol${String.format(Locale.US, "%.1f", amount / 100000)}L"
            amount >= 1000 -> "$symbol${String.format(Locale.US, "%.1f", amount / 1000)}K"
            else -> "$symbol${String.format(Locale.US, "%.0f", amount)}"
        }
    }
}

object ValidationHelper {
    fun validateRequired(value: String?, fieldName: String): String? {
        return if (value == null || value.trim().isEmpty()) {
            "$fieldName is required"
        } else {
            null
        }
    }

    fun validateAmount(value: String?): String? {
        if (value == null || value.trim().isEmpty()) {
            return "Amount is required"
        }
        val amount = value.toDoubleOrNull()
        if (amount == null || amount <= 0.0) {
            return "Enter a valid amount"
        }
        return null
    }

    fun validateTimeRange(start: LocalDateTime?, end: LocalDateTime?): String? {
        if (start == null || end == null) return "Select start and end time"
        if (!end.isAfter(start)) {
            return "End time must be after start time"
        }
        return null
    }
}

/**
 * Computes future recurring task instances up to [daysAhead] days matching Dart behavior.
 */
object TaskRecurrenceHelper {
    fun shouldCreateForDate(baseTask: Task, targetDate: LocalDate): Boolean {
        return when (baseTask.repeatType) {
            "Daily" -> true
            "Weekdays" -> targetDate.dayOfWeek.value in 1..5
            "Weekly" -> {
                val baseDate = DateTimeHelper.parseDateFromDb(baseTask.date)
                targetDate.dayOfWeek == baseDate.dayOfWeek
            }

            "Custom" -> {
                val days = baseTask.repeatDays
                    ?.split(",")
                    ?.mapNotNull { it.trim().toIntOrNull() }
                    ?.toSet()
                    ?: return false
                targetDate.dayOfWeek.value in days
            }

            else -> false
        }
    }

    fun generateRecurringInstances(
        baseTask: Task,
        daysAhead: Int = 30,
        nowIso: String = LocalDateTime.now().toString(),
    ): List<Task> {
        if (baseTask.repeatType == "Once") return emptyList()

        val startDate = DateTimeHelper.parseDateFromDb(baseTask.date)
        return (1..daysAhead).mapNotNull { offset ->
            val futureDate = startDate.plusDays(offset.toLong())
            if (shouldCreateForDate(baseTask, futureDate)) {
                baseTask.copy(
                    id = null,
                    date = DateTimeHelper.formatDateForDb(futureDate),
                    status = AppConstants.STATUS_UPCOMING,
                    repeatType = "Once",
                    createdAt = nowIso,
                    updatedAt = nowIso,
                )
            } else {
                null
            }
        }
    }
}

/**
 * Computes study streaks and total completed study minutes identically to DatabaseService.
 */
object StudyStreakCalculator {
    fun calculate(
        distinctCompletedDatesDesc: List<String>,
        completedTasks: List<Task>,
        today: LocalDate = LocalDate.now(),
    ): StudyStreakStats {
        if (distinctCompletedDatesDesc.isEmpty()) {
            return StudyStreakStats(
                currentStreak = 0,
                bestStreak = 0,
                totalCompleted = 0,
                totalStudyMinutes = 0,
            )
        }

        val dates = distinctCompletedDatesDesc.mapNotNull { raw ->
            runCatching { DateTimeHelper.parseDateFromDb(raw) }.getOrNull()
        }

        val yesterday = today.minusDays(1)
        var currentStreak = 0
        if (dates.isNotEmpty()) {
            val mostRecent = dates.first()
            if (mostRecent == today || mostRecent == yesterday) {
                currentStreak = 1
                var checkDate = mostRecent
                for (i in 1 until dates.size) {
                    val prevDate = dates[i]
                    val diff = java.time.temporal.ChronoUnit.DAYS.between(prevDate, checkDate).toInt()
                    when {
                        diff == 1 -> {
                            currentStreak++
                            checkDate = prevDate
                        }

                        diff == 0 -> continue
                        else -> break
                    }
                }
            }
        }

        var bestStreak = currentStreak
        var tempStreak = 1
        for (i in 0 until dates.size - 1) {
            val d1 = dates[i]
            val d2 = dates[i + 1]
            val diff = java.time.temporal.ChronoUnit.DAYS.between(d2, d1).toInt()
            if (diff == 1) {
                tempStreak++
                if (tempStreak > bestStreak) bestStreak = tempStreak
            } else if (diff > 1) {
                tempStreak = 1
            }
        }
        if (tempStreak > bestStreak) bestStreak = tempStreak

        val totalMinutes = completedTasks.sumOf { it.durationMinutes }

        return StudyStreakStats(
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            totalCompleted = completedTasks.size,
            totalStudyMinutes = totalMinutes,
        )
    }
}

/**
 * Groups expenses by Day, Week, or Month with exact original labels and descending date order.
 */
object ExpenseGrouper {
    fun groupExpenses(
        expenses: List<Expense>,
        groupBy: ExpenseGroupBy,
        today: LocalDate = LocalDate.now(),
    ): List<ExpenseGroup> {
        if (expenses.isEmpty()) return emptyList()

        val grouped = linkedMapOf<String, MutableList<Expense>>()
        val titles = mutableMapOf<String, String>()
        val yesterday = today.minusDays(1)
        val currentWeekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val lastWeekStart = currentWeekStart.minusDays(7)

        for (expense in expenses) {
            val parsedDate = runCatching { DateTimeHelper.parseDateFromDb(expense.date) }.getOrNull()
            if (parsedDate == null) {
                grouped.getOrPut(expense.date) { mutableListOf() }.add(expense)
                titles[expense.date] = expense.date
                continue
            }

            val key: String
            val title: String
            when (groupBy) {
                ExpenseGroupBy.DAY -> {
                    key = expense.date
                    title = when (parsedDate) {
                        today -> "Today • ${DateTimeHelper.formatDateShort(parsedDate)}"
                        yesterday -> "Yesterday • ${DateTimeHelper.formatDateShort(parsedDate)}"
                        else -> DateTimeHelper.formatDate(parsedDate)
                    }
                }

                ExpenseGroupBy.WEEK -> {
                    val weekStart = parsedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                    val weekEnd = weekStart.plusDays(6)
                    key = DateTimeHelper.formatDateForDb(weekStart)
                    title = when (weekStart) {
                        currentWeekStart ->
                            "This Week • ${DateTimeHelper.formatDateShort(weekStart)} – ${DateTimeHelper.formatDateShort(weekEnd)}"

                        lastWeekStart ->
                            "Last Week • ${DateTimeHelper.formatDateShort(weekStart)} – ${DateTimeHelper.formatDateShort(weekEnd)}"

                        else ->
                            "${DateTimeHelper.formatDateShort(weekStart)} – ${DateTimeHelper.formatDateShort(weekEnd)}"
                    }
                }

                ExpenseGroupBy.MONTH -> {
                    key = DateTimeHelper.formatMonthForDb(parsedDate)
                    title = DateTimeHelper.formatMonth(parsedDate)
                }
            }

            grouped.getOrPut(key) { mutableListOf() }.add(expense)
            titles[key] = title
        }

        return grouped.keys
            .sortedByDescending { it }
            .map { key ->
                val list = grouped.getValue(key)
                ExpenseGroup(
                    title = titles[key] ?: key,
                    total = list.sumOf { it.amount },
                    expenses = list,
                )
            }
    }
}
