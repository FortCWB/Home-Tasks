package com.example.hometaskreminder.utils

import org.junit.Test
import org.junit.Assert.*
import java.time.LocalDate

class DateTimeUtilsTest {
    @Test
    fun testToMillisAndBack() {
        val year = 2026
        val month = 2
        val day = 13
        
        val millis = DateTimeUtils.toMillis(year, month, day)
        val date = DateTimeUtils.toLocalDate(millis)
        
        assertEquals(year, date.year)
        assertEquals(month, date.monthValue)
        assertEquals(day, date.dayOfMonth)
    }

    @Test
    fun testFormatDate() {
        val millis = DateTimeUtils.toMillis(2026, 2, 13)
        val formatted = DateTimeUtils.formatDate(millis)
        
        assertTrue(formatted.contains("13"))
        assertTrue(formatted.contains("02") || formatted.contains("2"))
        assertTrue(formatted.contains("2026"))
    }

    @Test
    fun testDaysFromNow() {
        val today = LocalDate.now()
        val nextWeek = DateTimeUtils.toMillis(
            today.plusDays(7).year,
            today.plusDays(7).monthValue,
            today.plusDays(7).dayOfMonth
        )
        
        val days = DateTimeUtils.getDaysFromNow(nextWeek)
        assertEquals(7, days)
    }
}
