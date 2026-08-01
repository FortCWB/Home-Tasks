package io.hometaskreminder.utils

/**
 * Configuration constants for the Home Task Reminder application
 */
object AppConfig {
    // Notification Configuration
    const val NOTIFICATION_CHECK_INTERVAL_MINUTES = 15L
    const val NOTIFICATION_FALLBACK_GRACE_MINUTES = 1
    const val NOTIFICATION_CHANNEL_ID = "task_reminder"
    const val NOTIFICATION_CHANNEL_NAME = "Task Reminders"
    const val SNOOZE_DURATION_MINUTES = 15

    // Database Configuration
    const val DATABASE_NAME = "task_database"

    // WorkManager Configuration
    const val WORK_TAG_CHECK_TASKS = "check_tasks"
    const val WORK_TAG_PERIODIC = "check_tasks_periodic"

    // UI Configuration
    const val ITEMS_PER_PAGE_LARGE = 50
    const val ITEMS_PER_PAGE_SMALL = 20

    // Date Format
    const val DATE_FORMAT = "dd/MM/yyyy"
    const val TIME_FORMAT = "HH:mm"
    const val DATETIME_FORMAT = "dd/MM/yyyy HH:mm"

    // Frequency Options
    val FREQUENCY_OPTIONS = listOf(1, 2, 3, 4, 6, 12)
    val FREQUENCY_UNITS = listOf("Hours", "Days", "Weeks", "Months", "Years")

    // Constraints
    const val MIN_TITLE_LENGTH = 1
    const val MAX_TITLE_LENGTH = 100
    const val MAX_DESCRIPTION_LENGTH = 500

    // Animation Durations (ms)
    const val ANIMATION_SHORT = 200L
    const val ANIMATION_MEDIUM = 300L
    const val ANIMATION_LONG = 500L

    // API Levels
    const val MIN_API_LEVEL = 26  // Android 8.0
    const val TARGET_API_LEVEL = 34

    // Features (for future use)
    object Features {
        const val ENABLE_CLOUD_SYNC = false  // Not yet implemented
        const val ENABLE_DARK_MODE = true    // Supported by Material 3
        const val ENABLE_CATEGORIES = false  // Planned feature
        const val ENABLE_PRIORITIES = false  // Planned feature
        const val ENABLE_WIDGETS = false     // Planned feature
    }

    // Intent Actions
    const val ACTION_NOTIFY_TASK = "io.hometaskreminder.NOTIFY_TASK"
    const val ACTION_SNOOZE_TASK = "io.hometaskreminder.SNOOZE_TASK"
    const val ACTION_COMPLETE_TASK = "io.hometaskreminder.COMPLETE_TASK"
    const val ACTION_CANCEL_TASK = "io.hometaskreminder.CANCEL_TASK"

    // Debug Configuration
    object Debug {
        const val ENABLE_LOGGING = true
        const val LOG_TAG = "TaskReminder"
        const val ENABLE_DATABASE_LOGGING = false
    }
}
