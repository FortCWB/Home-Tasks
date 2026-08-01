package io.hometaskreminder.utils

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

object RecurringTaskUtils {
    /**
     * Calculates the next due date for a recurring task.
     *
     * @param currentDueDate Current due date in milliseconds since epoch
     * @param frequency How many units between occurrences (must be positive)
     * @param unit Time unit between occurrences: "Hours", "Days", "Weeks", "Months", or "Years"
     * @param endDate Optional end date in milliseconds; if next date exceeds this, returns null
     * @return Next due date in milliseconds since epoch, or null if recurring should end or unit is invalid
     * @throws IllegalArgumentException if frequency is invalid or unit is unknown
     */
    fun calculateNextDueDate(
        currentDueDate: Long,
        frequency: Int,
        unit: String,
        endDate: Long?
    ): Long? {
        val normalizedUnit = normalizeRecurringUnit(unit) ?: return null
        val nextDate = when (normalizedUnit) {
            "Hours" -> addHours(currentDueDate, frequency)
            "Days" -> addDays(currentDueDate, frequency)
            "Weeks" -> addDays(currentDueDate, frequency * 7)
            "Months" -> DateTimeUtils.addRecurringMonths(currentDueDate, frequency)
            "Years" -> DateTimeUtils.addRecurringMonths(currentDueDate, frequency * 12)
            else -> return null
        }

        // Check if next date is beyond end date
        return if (endDate != null && nextDate > endDate) null else nextDate
    }

    private fun addHours(millis: Long, hours: Int): Long {
        val instant = Instant.ofEpochMilli(millis)
        return instant.plus(hours.toLong(), ChronoUnit.HOURS).toEpochMilli()
    }

    private fun addDays(millis: Long, days: Int): Long {
        // Preserve the time of day from the original date
        val originalDateTime = DateTimeUtils.toLocalDateTime(millis)
        val hour = originalDateTime.hour
        val minute = originalDateTime.minute
        val second = originalDateTime.second
        
        val date = originalDateTime.toLocalDate()
        val newDate = date.plusDays(days.toLong())
        
        // Create new date with same time of day
        return newDate.atTime(hour, minute, second)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }

    /**
     * Determines if a task is due for notification.
     *
     * A task is due for notification when:
     * - The current time has passed the task's due date
     * - The snooze period (if any) has expired
     * - The task has not been completed
     *
     * @param task The task to check
     * @return true if the task should trigger a notification, false otherwise
     */
    fun isDueForNotification(task: io.hometaskreminder.data.Task): Boolean {
        val now = System.currentTimeMillis()
        return task.dueDate <= now && task.snoozeUntil <= now && !task.isCompleted
    }

    /**
     * Gets the next occurrence date for a recurring task.
     *
     * @param task The task to get the next occurrence for
     * @return Next occurrence date in milliseconds since epoch, or null if the task is not recurring or recurrence has ended
     */
    fun getNextOccurrenceDate(task: io.hometaskreminder.data.Task): Long? {
        if (!task.isRecurring) return null
        return calculateNextDueDate(task.dueDate, task.recurringFrequency, task.recurringUnit, task.recurringEndDate)
    }

    /**
     * Generates a human-readable description of a recurring task's frequency.
     *
     * @param frequency How many units between occurrences
     * @param unit Time unit: "Hours", "Days", "Weeks", "Months", or "Years"
     * @return User-friendly description, e.g., "Every 3 weeks" or "Every 1 day"
     */
    fun getRecurringDescription(frequency: Int, unit: String): String {
        val normalizedUnit = normalizeRecurringUnit(unit)
        val unitName = when (normalizedUnit) {
            "Hours" -> if (frequency == 1) "hour" else "hours"
            "Days" -> if (frequency == 1) "day" else "days"
            "Weeks" -> if (frequency == 1) "week" else "weeks"
            "Months" -> if (frequency == 1) "month" else "months"
            "Years" -> if (frequency == 1) "year" else "years"
            else -> "time"
        }
        return "Every $frequency $unitName"
    }

    private fun normalizeRecurringUnit(unit: String): String? {
        return when (unit.trim().lowercase()) {
            "hours", "hour" -> "Hours"
            "days", "day" -> "Days"
            "weeks", "week" -> "Weeks"
            "months", "month" -> "Months"
            "years", "year" -> "Years"
            else -> null
        }
    }
}
