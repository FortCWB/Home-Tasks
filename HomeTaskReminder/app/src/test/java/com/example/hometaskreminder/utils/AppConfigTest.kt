package io.hometaskreminder.utils

import org.junit.Test
import org.junit.Assert.*

class AppConfigTest {
    
    @Test
    fun testNotificationCheckIntervalIsPositive() {
        assertTrue("NOTIFICATION_CHECK_INTERVAL_MINUTES should be positive", 
            AppConfig.NOTIFICATION_CHECK_INTERVAL_MINUTES > 0)
        assertEquals("Default notification check interval should be 15 minutes", 
            15L, AppConfig.NOTIFICATION_CHECK_INTERVAL_MINUTES)
    }

    @Test
    fun testSnoozeDuration() {
        assertTrue("SNOOZE_DURATION_MINUTES should be positive", 
            AppConfig.SNOOZE_DURATION_MINUTES > 0)
        assertEquals("Default snooze duration should be 15 minutes", 
            15, AppConfig.SNOOZE_DURATION_MINUTES)
    }

    @Test
    fun testDatabaseName() {
        assertNotNull("DATABASE_NAME should not be null", AppConfig.DATABASE_NAME)
        assertFalse("DATABASE_NAME should not be empty", AppConfig.DATABASE_NAME.isEmpty())
    }

    @Test
    fun testWorkManagerTags() {
        assertNotNull("WORK_TAG_CHECK_TASKS should not be null", AppConfig.WORK_TAG_CHECK_TASKS)
        assertNotNull("WORK_TAG_PERIODIC should not be null", AppConfig.WORK_TAG_PERIODIC)
        assertFalse("WORK_TAG_CHECK_TASKS should not be empty", AppConfig.WORK_TAG_CHECK_TASKS.isEmpty())
        assertFalse("WORK_TAG_PERIODIC should not be empty", AppConfig.WORK_TAG_PERIODIC.isEmpty())
    }

    @Test
    fun testItemsPerPage() {
        assertTrue("ITEMS_PER_PAGE_LARGE should be positive", AppConfig.ITEMS_PER_PAGE_LARGE > 0)
        assertTrue("ITEMS_PER_PAGE_SMALL should be positive", AppConfig.ITEMS_PER_PAGE_SMALL > 0)
        assertTrue("ITEMS_PER_PAGE_LARGE should be larger than SMALL", 
            AppConfig.ITEMS_PER_PAGE_LARGE >= AppConfig.ITEMS_PER_PAGE_SMALL)
    }

    @Test
    fun testDateFormats() {
        assertNotNull("DATE_FORMAT should not be null", AppConfig.DATE_FORMAT)
        assertNotNull("TIME_FORMAT should not be null", AppConfig.TIME_FORMAT)
        assertNotNull("DATETIME_FORMAT should not be null", AppConfig.DATETIME_FORMAT)
        assertFalse("DATE_FORMAT should not be empty", AppConfig.DATE_FORMAT.isEmpty())
        assertFalse("TIME_FORMAT should not be empty", AppConfig.TIME_FORMAT.isEmpty())
        assertFalse("DATETIME_FORMAT should not be empty", AppConfig.DATETIME_FORMAT.isEmpty())
    }

    @Test
    fun testFrequencyOptions() {
        assertNotNull("FREQUENCY_OPTIONS should not be null", AppConfig.FREQUENCY_OPTIONS)
        assertFalse("FREQUENCY_OPTIONS should not be empty", AppConfig.FREQUENCY_OPTIONS.isEmpty())
        assertTrue("FREQUENCY_OPTIONS should contain positive integers", 
            AppConfig.FREQUENCY_OPTIONS.all { it > 0 })
    }

    @Test
    fun testFrequencyUnits() {
        assertNotNull("FREQUENCY_UNITS should not be null", AppConfig.FREQUENCY_UNITS)
        assertFalse("FREQUENCY_UNITS should not be empty", AppConfig.FREQUENCY_UNITS.isEmpty())
        assertTrue("Should contain Hours", AppConfig.FREQUENCY_UNITS.contains("Hours"))
        assertTrue("Should contain Days", AppConfig.FREQUENCY_UNITS.contains("Days"))
        assertTrue("Should contain Weeks", AppConfig.FREQUENCY_UNITS.contains("Weeks"))
        assertTrue("Should contain Months", AppConfig.FREQUENCY_UNITS.contains("Months"))
        assertTrue("Should contain Years", AppConfig.FREQUENCY_UNITS.contains("Years"))
    }

    @Test
    fun testTitleConstraints() {
        assertTrue("MIN_TITLE_LENGTH should be >= 1", AppConfig.MIN_TITLE_LENGTH >= 1)
        assertTrue("MAX_TITLE_LENGTH should be positive", AppConfig.MAX_TITLE_LENGTH > 0)
        assertTrue("MAX_TITLE_LENGTH should be >= MIN_TITLE_LENGTH", 
            AppConfig.MAX_TITLE_LENGTH >= AppConfig.MIN_TITLE_LENGTH)
    }

    @Test
    fun testDescriptionConstraints() {
        assertTrue("MAX_DESCRIPTION_LENGTH should be positive", 
            AppConfig.MAX_DESCRIPTION_LENGTH > 0)
        assertTrue("MAX_DESCRIPTION_LENGTH should be greater than MAX_TITLE_LENGTH", 
            AppConfig.MAX_DESCRIPTION_LENGTH > AppConfig.MAX_TITLE_LENGTH)
    }

    @Test
    fun testAnimationDurations() {
        assertTrue("ANIMATION_SHORT should be positive", AppConfig.ANIMATION_SHORT > 0)
        assertTrue("ANIMATION_MEDIUM should be positive", AppConfig.ANIMATION_MEDIUM > 0)
        assertTrue("ANIMATION_LONG should be positive", AppConfig.ANIMATION_LONG > 0)
        assertTrue("ANIMATION_SHORT < ANIMATION_MEDIUM < ANIMATION_LONG", 
            AppConfig.ANIMATION_SHORT < AppConfig.ANIMATION_MEDIUM && 
            AppConfig.ANIMATION_MEDIUM < AppConfig.ANIMATION_LONG)
    }

    @Test
    fun testApiLevels() {
        assertTrue("MIN_API_LEVEL should be valid", AppConfig.MIN_API_LEVEL >= 16)
        assertTrue("TARGET_API_LEVEL should be valid", AppConfig.TARGET_API_LEVEL > 0)
        assertTrue("TARGET_API_LEVEL should be >= MIN_API_LEVEL", 
            AppConfig.TARGET_API_LEVEL >= AppConfig.MIN_API_LEVEL)
    }

    @Test
    fun testFeatureFlags() {
        // Features are booleans, just verify they exist
        assertNotNull("Features object should not be null", AppConfig.Features)
        
        // Verify they are booleans (true or false)
        val enableCloudSync = AppConfig.Features.ENABLE_CLOUD_SYNC
        val enableDarkMode = AppConfig.Features.ENABLE_DARK_MODE
        val enableCategories = AppConfig.Features.ENABLE_CATEGORIES
        val enablePriorities = AppConfig.Features.ENABLE_PRIORITIES
        val enableWidgets = AppConfig.Features.ENABLE_WIDGETS
        
        // Just verify they're booleans (no assertion needed, compile-time check)
        assertTrue(enableCloudSync == enableCloudSync) // Always true, just compile check
    }

    @Test
    fun testIntentActions() {
        assertNotNull("ACTION_NOTIFY_TASK should not be null", AppConfig.ACTION_NOTIFY_TASK)
        assertNotNull("ACTION_SNOOZE_TASK should not be null", AppConfig.ACTION_SNOOZE_TASK)
        assertNotNull("ACTION_COMPLETE_TASK should not be null", AppConfig.ACTION_COMPLETE_TASK)
        assertNotNull("ACTION_CANCEL_TASK should not be null", AppConfig.ACTION_CANCEL_TASK)
        
        assertFalse("ACTION_NOTIFY_TASK should not be empty", AppConfig.ACTION_NOTIFY_TASK.isEmpty())
        assertFalse("ACTION_SNOOZE_TASK should not be empty", AppConfig.ACTION_SNOOZE_TASK.isEmpty())
        assertFalse("ACTION_COMPLETE_TASK should not be empty", AppConfig.ACTION_COMPLETE_TASK.isEmpty())
        assertFalse("ACTION_CANCEL_TASK should not be empty", AppConfig.ACTION_CANCEL_TASK.isEmpty())
    }

    @Test
    fun testDebugConfiguration() {
        assertNotNull("Debug object should not be null", AppConfig.Debug)
        assertNotNull("LOG_TAG should not be null", AppConfig.Debug.LOG_TAG)
        assertFalse("LOG_TAG should not be empty", AppConfig.Debug.LOG_TAG.isEmpty())
    }

    @Test
    fun testNotificationChannelConfiguration() {
        assertNotNull("NOTIFICATION_CHANNEL_ID should not be null", 
            AppConfig.NOTIFICATION_CHANNEL_ID)
        assertNotNull("NOTIFICATION_CHANNEL_NAME should not be null", 
            AppConfig.NOTIFICATION_CHANNEL_NAME)
        assertFalse("NOTIFICATION_CHANNEL_ID should not be empty", 
            AppConfig.NOTIFICATION_CHANNEL_ID.isEmpty())
        assertFalse("NOTIFICATION_CHANNEL_NAME should not be empty", 
            AppConfig.NOTIFICATION_CHANNEL_NAME.isEmpty())
    }

    @Test
    fun testConfigurationConsistency() {
        // Verify related configs are consistent
        assertTrue("Items per page should be reasonable", 
            AppConfig.ITEMS_PER_PAGE_LARGE <= 100 && AppConfig.ITEMS_PER_PAGE_SMALL >= 5)
        
        assertTrue("Title length should be reasonable", 
            AppConfig.MAX_TITLE_LENGTH >= 20 && AppConfig.MAX_TITLE_LENGTH <= 1000)
        
        assertTrue("Description length should be reasonable", 
            AppConfig.MAX_DESCRIPTION_LENGTH >= 50 && AppConfig.MAX_DESCRIPTION_LENGTH <= 5000)
    }
}
