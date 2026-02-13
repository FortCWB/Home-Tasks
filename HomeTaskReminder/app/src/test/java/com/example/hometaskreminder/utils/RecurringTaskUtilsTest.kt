package com.example.hometaskreminder.utils

import com.example.hometaskreminder.data.Task
import org.junit.Test
import org.junit.Assert.*

class RecurringTaskUtilsTest {
    @Test
    fun testCalculateNextRecurringDays() {
        val baseDate = DateTimeUtils.toMillis(2026, 2, 13)
        
        val nextDate = RecurringTaskUtils.calculateNextDueDate(
            baseDate, 
            3, 
            "DAYS", 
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
        val endDate = DateTimeUtils.toMillis(2026, 2, 20)
        
        // Next date is 3 days later (2026-02-16) which is before end date
        val nextDate = RecurringTaskUtils.calculateNextDueDate(
            baseDate, 
            3, 
            "DAYS", 
            endDate
        )
        assertNotNull(nextDate)
        
        // Trying to add 3 more days would exceed end date
        val thenDate = RecurringTaskUtils.calculateNextDueDate(
            nextDate!!, 
            3, 
            "DAYS", 
            endDate
        )
        assertNull(thenDate)  // Should be null because it exceeds end date
    }

    @Test
    fun testRecurringDescription() {
        val desc3Days = RecurringTaskUtils.getRecurringDescription(3, "DAYS")
        assertEquals("Every 3 days", desc3Days)
        
        val desc1Month = RecurringTaskUtils.getRecurringDescription(1, "MONTHS")
        assertEquals("Every 1 month", desc1Month)
    }
}
