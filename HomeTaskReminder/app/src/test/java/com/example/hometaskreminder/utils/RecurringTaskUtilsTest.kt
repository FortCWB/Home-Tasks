package io.hometaskreminder.utils

import io.hometaskreminder.data.Task
import org.junit.Test
import org.junit.Assert.*

class RecurringTaskUtilsTest {
    @Test
    fun testCalculateNextRecurringDays() {
        val baseDate = DateTimeUtils.toMillis(2026, 2, 13)
        
        val nextDate = RecurringTaskUtils.calculateNextDueDate(
            baseDate, 
            3, 
            "Days", 
            null
        )
        
        assertNotNull(nextDate)
        val daysAdded = DateTimeUtils.getDaysFromNow(baseDate)
        val nextDays = DateTimeUtils.getDaysFromNow(nextDate!!)
        assertEquals(3, nextDays - daysAdded)
    }

    @Test
    fun testRecurringTaskRespectsEndDate() {
        val baseDate = DateTimeUtils.toMillis(2026, 2, 13)
        val endDate = DateTimeUtils.toMillis(2026, 2, 18)  // Feb 18
        
        // Next date is 3 days later (2026-02-16) which is before end date
        val nextDate = RecurringTaskUtils.calculateNextDueDate(
            baseDate, 
            3, 
            "Days", 
            endDate
        )
        assertNotNull(nextDate)  // Feb 13 + 3 = Feb 16 < Feb 18 → not null
        
        // Adding 3 more days from Feb 16 gives Feb 19, which exceeds the end date Feb 18
        val thenDate = RecurringTaskUtils.calculateNextDueDate(
            nextDate!!, 
            3, 
            "Days", 
            endDate
        )
        assertNull(thenDate)  // Feb 16 + 3 = Feb 19 > Feb 18 → should be null
    }

    @Test
    fun testRecurringDescription() {
        val desc3Days = RecurringTaskUtils.getRecurringDescription(3, "Days")
        assertEquals("Every 3 days", desc3Days)
        
        val desc1Month = RecurringTaskUtils.getRecurringDescription(1, "Months")
        assertEquals("Every 1 month", desc1Month)
    }

    // ========== EDGE CASE TESTS ==========

    @Test
    fun testMonthlyBoundaryCaseJanuary31() {
        // January 31 + 1 month should handle Feb 28/29 appropriately
        val jan31 = DateTimeUtils.toMillis(2026, 1, 31)
        
        val nextDate = RecurringTaskUtils.calculateNextDueDate(
            jan31,
            1,
            "Months",
            null
        )
        
        assertNotNull(nextDate)
        // Java's LocalDate.plusMonths handles month-end dates by adjusting to valid date
        // Jan 31 + 1 month = Feb 28 (2026 is not a leap year)
        val resultDate = DateTimeUtils.toLocalDate(nextDate!!)
        assertTrue("Result should be in February", resultDate.monthValue == 2)
    }

    @Test
    fun testMonthlyBoundaryCaseLeapYear() {
        // Jan 31 in leap year (2024) + 1 month should give Feb 29
        val jan31_2024 = DateTimeUtils.toMillis(2024, 1, 31)
        
        val nextDate = RecurringTaskUtils.calculateNextDueDate(
            jan31_2024,
            1,
            "Months",
            null
        )
        
        assertNotNull(nextDate)
        val resultDate = DateTimeUtils.toLocalDate(nextDate!!)
        assertEquals("Should be February in leap year", 2, resultDate.monthValue)
        assertEquals("Should be 29th in leap year", 29, resultDate.dayOfMonth)
    }

    @Test
    fun testMonthlyBoundaryCaseThreeMonths() {
        // Jan 31 + 3 months should give Apr 30 (April has 30 days)
        val jan31 = DateTimeUtils.toMillis(2026, 1, 31)
        
        val nextDate = RecurringTaskUtils.calculateNextDueDate(
            jan31,
            3,
            "Months",
            null
        )
        
        assertNotNull(nextDate)
        val resultDate = DateTimeUtils.toLocalDate(nextDate!!)
        assertEquals("Should be April", 4, resultDate.monthValue)
    }

    @Test
    fun testInvalidFrequencyZero() {
        val baseDate = DateTimeUtils.toMillis(2026, 2, 13)
        
        // Frequency of 0 should still calculate (adding 0 days)
        val nextDate = RecurringTaskUtils.calculateNextDueDate(
            baseDate,
            0,
            "Days",
            null
        )
        
        // Result should be the same date (adding 0 days)
        assertNotNull(nextDate)
        assertEquals(baseDate, nextDate)
    }

    @Test
    fun testInvalidFrequencyNegative() {
        val baseDate = DateTimeUtils.toMillis(2026, 2, 13)
        
        // Negative frequency should subtract days
        val nextDate = RecurringTaskUtils.calculateNextDueDate(
            baseDate,
            -5,
            "Days",
            null
        )
        
        // Result should be 5 days in the past
        assertNotNull(nextDate)
        assertTrue("Negative frequency should go backwards", nextDate!! < baseDate)
    }

    @Test
    fun testLargeFrequency() {
        val baseDate = DateTimeUtils.toMillis(2026, 2, 13)
        
        // Very large frequency (999 days)
        val nextDate = RecurringTaskUtils.calculateNextDueDate(
            baseDate,
            999,
            "Days",
            null
        )
        
        assertNotNull(nextDate)
        val daysDiff = DateTimeUtils.getDaysFromNow(nextDate!!) - DateTimeUtils.getDaysFromNow(baseDate)
        assertEquals(999, daysDiff)
    }

    @Test
    fun testInvalidUnitString() {
        val baseDate = DateTimeUtils.toMillis(2026, 2, 13)
        
        // Invalid unit string should return null
        val nextDate = RecurringTaskUtils.calculateNextDueDate(
            baseDate,
            1,
            "INVALID_UNIT",
            null
        )
        
        assertNull("Invalid unit should return null", nextDate)
    }

    @Test
    fun testLegacyUnitStringsAreSupported() {
        val baseDate = DateTimeUtils.toMillis(2026, 2, 13)

        val nextDate = RecurringTaskUtils.calculateNextDueDate(
            baseDate,
            1,
            "DAYS",
            null
        )

        assertNotNull("Legacy uppercase unit should still advance the due date", nextDate)
        assertTrue("Next due date should be after the current date", nextDate!! > baseDate)
    }

    @Test
    fun testInvalidUnitStringCaseSensitive() {
        val baseDate = DateTimeUtils.toMillis(2026, 2, 13)
        
        // Invalid unit string should return null
        val nextDate = RecurringTaskUtils.calculateNextDueDate(
            baseDate,
            1,
            "invalid_unit",
            null
        )
        
        assertNull("Unknown unit should return null", nextDate)
    }

    @Test
    fun testLeapYearDayAfterLeapDay() {
        // Feb 28 in leap year (2024) + 1 day = Feb 29 (leap day)
        val feb28_2024 = DateTimeUtils.toMillis(2024, 2, 28)
        
        val nextDate = RecurringTaskUtils.calculateNextDueDate(
            feb28_2024,
            1,
            "Days",
            null
        )
        
        assertNotNull(nextDate)
        val resultDate = DateTimeUtils.toLocalDate(nextDate!!)
        assertEquals("Should be February 29 in leap year", 29, resultDate.dayOfMonth)
        assertEquals("Should be 2024", 2024, resultDate.year)
    }

    @Test
    fun testNonLeapYearFeb28Recurring() {
        // Feb 28 in non-leap year (2026) + 365 days should skip across non-leap year
        val feb28_2026 = DateTimeUtils.toMillis(2026, 2, 28)
        
        val nextYear = RecurringTaskUtils.calculateNextDueDate(
            feb28_2026,
            365,
            "Days",
            null
        )
        
        assertNotNull(nextYear)
        val resultDate = DateTimeUtils.toLocalDate(nextYear!!)
        // Adding 365 days to Feb 28, 2026 should give us Feb 28, 2027
        assertEquals("Should wrap to Feb 28 of next year", 28, resultDate.dayOfMonth)
        assertEquals("Should be in 2027", 2027, resultDate.year)
    }

    @Test
    fun testWeeklyRecurrence() {
        val baseDate = DateTimeUtils.toMillis(2026, 2, 13)  // A Friday
        
        val nextDate = RecurringTaskUtils.calculateNextDueDate(
            baseDate,
            2,
            "Weeks",
            null
        )
        
        assertNotNull(nextDate)
        val daysDiff = DateTimeUtils.getDaysFromNow(nextDate!!) - DateTimeUtils.getDaysFromNow(baseDate)
        assertEquals("2 weeks = 14 days", 14, daysDiff)
    }

    @Test
    fun testYearlyRecurrence() {
        val baseDate = DateTimeUtils.toMillis(2024, 2, 29)  // Leap day
        
        val nextYear = RecurringTaskUtils.calculateNextDueDate(
            baseDate,
            1,
            "Years",
            null
        )
        
        assertNotNull(nextYear)
        val resultDate = DateTimeUtils.toLocalDate(nextYear!!)
        // Leap day (Feb 29) + 1 year on non-leap year should become Feb 28
        assertEquals("Should handle leap year transition", 2, resultDate.monthValue)
        assertEquals("Should be 2025", 2025, resultDate.year)
    }
}
