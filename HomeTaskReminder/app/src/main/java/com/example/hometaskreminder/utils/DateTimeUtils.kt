package io.hometaskreminder.utils

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object DateTimeUtils {
    private val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun toMillis(year: Int, month: Int, dayOfMonth: Int): Long {
        return LocalDate.of(year, month, dayOfMonth)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }

    fun toLocalDate(millis: Long): LocalDate {
        return Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
    }

    fun toLocalDateTime(millis: Long): LocalDateTime {
        return Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
    }

    fun formatDate(millis: Long): String {
        return formatter.format(toLocalDate(millis))
    }

    fun formatDateTime(millis: Long): String {
        val date = formatter.format(toLocalDate(millis))
        val time = timeFormatter.format(toLocalDateTime(millis))
        return "$date $time"
    }

    fun isToday(millis: Long): Boolean {
        return toLocalDate(millis) == LocalDate.now()
    }

    fun isTomorrow(millis: Long): Boolean {
        return toLocalDate(millis) == LocalDate.now().plusDays(1)
    }

    fun isUpcoming(millis: Long): Boolean {
        val dueDate = toLocalDate(millis)
        val today = LocalDate.now()
        return dueDate in today..today.plusDays(6)
    }

    fun addRecurringDays(millis: Long, days: Int): Long {
        val dateTime = toLocalDateTime(millis)
        val newDateTime = dateTime.toLocalDate().plusDays(days.toLong())
            .atTime(dateTime.hour, dateTime.minute, dateTime.second)
        return newDateTime.atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }

    fun addRecurringMonths(millis: Long, months: Int): Long {
        val dateTime = toLocalDateTime(millis)
        val newDateTime = dateTime.toLocalDate().plusMonths(months.toLong())
            .atTime(dateTime.hour, dateTime.minute, dateTime.second)
        return newDateTime.atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }

    fun getDaysFromNow(millis: Long): Int {
        val dueDate = toLocalDate(millis)
        val today = LocalDate.now()
        return java.time.temporal.ChronoUnit.DAYS.between(today, dueDate).toInt()
    }

    fun isInPast(dateMillis: Long, notificationTimeMinutes: Int): Boolean {
        require(notificationTimeMinutes in 0..1439) {
            "Notification time must be 0-1439 minutes, got: $notificationTimeMinutes"
        }
        val localDate = toLocalDate(dateMillis)
        val hours = notificationTimeMinutes / 60
        val minutes = notificationTimeMinutes % 60
        val taskDateTime = localDate.atTime(hours, minutes)
        val now = LocalDateTime.now(ZoneId.systemDefault())
        return taskDateTime < now
    }

    fun applyNotificationTime(dateMillis: Long, notificationTimeMinutes: Int): Long {
        val localDate = toLocalDate(dateMillis)
        val hours = notificationTimeMinutes / 60
        val minutes = notificationTimeMinutes % 60
        return localDate.atTime(hours, minutes)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }
}