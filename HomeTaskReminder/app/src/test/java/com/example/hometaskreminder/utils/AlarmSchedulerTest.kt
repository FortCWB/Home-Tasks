package io.hometaskreminder.utils

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import io.hometaskreminder.data.Task
import io.hometaskreminder.worker.TaskNotificationReceiver
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.mockito.kotlin.any
import java.time.LocalDateTime
import java.time.ZoneId

class AlarmSchedulerTest {
    @Mock
    private lateinit var context: Context

    @Mock
    private lateinit var alarmManager: AlarmManager

    @Mock
    private lateinit var pendingIntent: PendingIntent

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        whenever(context.getSystemService(Context.ALARM_SERVICE)).thenReturn(alarmManager)
    }

    @Test
    fun testScheduleTaskNotificationFutureTime() {
        // Arrange
        val tomorrow = System.currentTimeMillis() + 86400000L // 1 day from now
        val task = Task(
            id = 1,
            title = "Test Task",
            dueDate = tomorrow,
            notificationTime = 540 // 9:00 AM
        )

        // Act
        AlarmScheduler.scheduleTaskNotification(context, task)

        // Assert
        verify(context).getSystemService(Context.ALARM_SERVICE)
    }

    @Test
    fun testScheduleTaskNotificationWithDifferentNotificationTimes() {
        // Arrange
        val tomorrow = System.currentTimeMillis() + 86400000L
        
        // Test with different notification times
        val notificationTimes = listOf(
            0,      // 12:00 AM (midnight)
            360,    // 6:00 AM
            540,    // 9:00 AM
            840,    // 2:00 PM
            1200,   // 8:00 PM
            1439    // 11:59 PM
        )

        for (notificationTime in notificationTimes) {
            // Arrange
            val task = Task(
                id = 1,
                title = "Test Task",
                dueDate = tomorrow,
                notificationTime = notificationTime
            )

            // Act
            AlarmScheduler.scheduleTaskNotification(context, task)
        }

        // Assert - getSystemService called once per scheduleTaskNotification call
        verify(context, org.mockito.Mockito.times(notificationTimes.size)).getSystemService(Context.ALARM_SERVICE)
    }

    @Test
    fun testCancelTaskNotification() {
        // Arrange
        val task = Task(
            id = 1,
            title = "Test Task",
            dueDate = System.currentTimeMillis()
        )

        // Act
        AlarmScheduler.cancelTaskNotification(context, task.id)

        // Assert
        verify(context).getSystemService(Context.ALARM_SERVICE)
    }

    @Test
    fun testScheduleTaskNotificationEdgeCaseEarlyMorning() {
        // Arrange - notification time set to 12:30 AM
        val tomorrow = System.currentTimeMillis() + 86400000L
        val task = Task(
            id = 1,
            title = "Early Morning Task",
            dueDate = tomorrow,
            notificationTime = 30 // 12:30 AM
        )

        // Act
        AlarmScheduler.scheduleTaskNotification(context, task)

        // Assert
        verify(context).getSystemService(Context.ALARM_SERVICE)
    }

    @Test
    fun testScheduleTaskNotificationEdgeCaseLateNight() {
        // Arrange - notification time set to 11:45 PM
        val tomorrow = System.currentTimeMillis() + 86400000L
        val task = Task(
            id = 1,
            title = "Late Night Task",
            dueDate = tomorrow,
            notificationTime = 1425 // 11:45 PM
        )

        // Act
        AlarmScheduler.scheduleTaskNotification(context, task)

        // Assert
        verify(context).getSystemService(Context.ALARM_SERVICE)
    }

    @Test
    fun testScheduleTaskNotificationWithRecurringTask() {
        // Arrange
        val tomorrow = System.currentTimeMillis() + 86400000L
        val task = Task(
            id = 1,
            title = "Recurring Task",
            dueDate = tomorrow,
            notificationTime = 480, // 8:00 AM
            isRecurring = true,
            recurringFrequency = 7,
            recurringUnit = "DAYS"
        )

        // Act
        AlarmScheduler.scheduleTaskNotification(context, task)

        // Assert
        verify(context).getSystemService(Context.ALARM_SERVICE)
    }

    @Test
    fun testScheduleTaskNotificationMultipleTasks() {
        // Arrange
        val baseTime = System.currentTimeMillis()
        val tasks = (1..5).map { i ->
            Task(
                id = i.toLong(),
                title = "Task $i",
                dueDate = baseTime + (i * 86400000L),
                notificationTime = 540 + (i * 60)
            )
        }

        // Act
        for (task in tasks) {
            AlarmScheduler.scheduleTaskNotification(context, task)
        }

        // Assert
        verify(context, org.mockito.Mockito.times(5)).getSystemService(Context.ALARM_SERVICE)
    }

    @Test
    fun testScheduleTaskNotificationSameTaskIdOverwrite() {
        // Arrange - two tasks with same ID but different times
        val tomorrow = System.currentTimeMillis() + 86400000L
        val task1 = Task(
            id = 1,
            title = "Task",
            dueDate = tomorrow,
            notificationTime = 540
        )
        val task2 = Task(
            id = 1,
            title = "Task Updated",
            dueDate = tomorrow + 86400000L,
            notificationTime = 600
        )

        // Act
        AlarmScheduler.scheduleTaskNotification(context, task1)
        AlarmScheduler.scheduleTaskNotification(context, task2)

        // Assert - Should use FLAG_UPDATE_CURRENT which overwrites the previous alarm
        verify(context, org.mockito.Mockito.times(2)).getSystemService(Context.ALARM_SERVICE)
    }

    @Test
    fun testScheduleSnoozeAlarm() {
        // Arrange
        val taskId = 1L
        val snoozeUntilMillis = System.currentTimeMillis() + (15 * 60 * 1000L) // 15 minutes

        // Act
        AlarmScheduler.scheduleSnoozeAlarm(context, taskId, snoozeUntilMillis)

        // Assert
        verify(context).getSystemService(Context.ALARM_SERVICE)
    }

    @Test
    fun testScheduleSnoozeAlarmZeroDuration() {
        // Arrange - snooze until "now" (edge case)
        val taskId = 1L
        val snoozeUntilMillis = System.currentTimeMillis()

        // Act
        AlarmScheduler.scheduleSnoozeAlarm(context, taskId, snoozeUntilMillis)

        // Assert - should still attempt to access alarm service
        verify(context).getSystemService(Context.ALARM_SERVICE)
    }
}
