package com.example.hometaskreminder.utils

import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object RecurringTaskUtils {
    fun calculateNextDueDate(
        currentDueDate: Long,
        frequency: Int,
        unit: String,
        endDate: Long?
    ): Long? {
        val nextDate = when (unit) {
            "DAYS" -> addDays(currentDueDate, frequency)
            "WEEKS" -> addDays(currentDueDate, frequency * 7)
            "MONTHS" -> DateTimeUtils.addRecurringMonths(currentDueDate, frequency)
            "YEARS" -> DateTimeUtils.addRecurringMonths(currentDueDate, frequency * 12)
            else -> return null
        }

        // Check if next date is beyond end date
        return if (endDate != null && nextDate > endDate) null else nextDate
    }

    private fun addDays(millis: Long, days: Int): Long {
        val date = DateTimeUtils.toLocalDate(millis)
        val newDate = date.plusDays(days.toLong())
        return DateTimeUtils.toMillis(
            newDate.year,
            newDate.monthValue,
            newDate.dayOfMonth
        )
    }

    fun isDueForNotification(task: com.example.hometaskreminder.data.Task): Boolean {
        val now = System.currentTimeMillis()
        return task.dueDate <= now && task.snoozeUntil <= now && !task.isCompleted
    }

    fun getNextOccurrenceDate(task: com.example.hometaskreminder.data.Task): Long? {
        if (!task.isRecurring) return null
        return calculateNextDueDate(task.dueDate, task.recurringFrequency, task.recurringUnit, task.recurringEndDate)
    }

    fun getRecurringDescription(frequency: Int, unit: String): String {
        val unitName = when (unit) {
            "DAYS" -> if (frequency == 1) "day" else "days"
            "WEEKS" -> if (frequency == 1) "week" else "weeks"
            "MONTHS" -> if (frequency == 1) "month" else "months"
            "YEARS" -> if (frequency == 1) "year" else "years"
            else -> "time"
        }
        return "Every $frequency $unitName"
    }
}
