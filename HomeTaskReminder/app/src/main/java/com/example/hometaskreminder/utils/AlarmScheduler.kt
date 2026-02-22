package io.hometaskreminder.utils

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import io.hometaskreminder.data.Task
import io.hometaskreminder.worker.TaskNotificationReceiver
import java.time.LocalDateTime
import java.time.ZoneId

object AlarmScheduler {
    private const val TAG = "AlarmScheduler"

    fun scheduleTaskNotification(context: Context, task: Task) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Log debug information
        DebugHelper.logTaskNotificationTiming(task)

        // Calculate the exact time for notification
        val taskLocalDate = LocalDateTime.ofInstant(
            java.time.Instant.ofEpochMilli(task.dueDate),
            ZoneId.systemDefault()
        ).toLocalDate()

        val hours = task.notificationTime / 60
        val minutes = task.notificationTime % 60
        
        val notificationDateTime = taskLocalDate.atTime(hours, minutes)
        val notificationTimeMillis = notificationDateTime
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val intent = Intent(context, TaskNotificationReceiver::class.java).apply {
            action = "io.hometaskreminder.NOTIFY_TASK"
            putExtra("TASK_ID", task.id)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            task.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            val currentTime = System.currentTimeMillis()
            val minutesUntilNotification = (notificationTimeMillis - currentTime) / (1000 * 60)
            
            Log.d(TAG, "====== SCHEDULING ALARM ======")
            Log.d(TAG, "Task ID: ${task.id}")
            Log.d(TAG, "Task Title: ${task.title}")
            Log.d(TAG, "Current Time: $currentTime")
            Log.d(TAG, "Notification Time: $notificationTimeMillis")
            Log.d(TAG, "Notification DateTime: $notificationDateTime")
            Log.d(TAG, "Minutes Until: $minutesUntilNotification")
            
            if (notificationTimeMillis > currentTime) {
                // Schedule alarm for future time only
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    notificationTimeMillis,
                    pendingIntent
                )
                Log.d(TAG, "✓ ALARM SET - Task ${task.id} will notify in $minutesUntilNotification minutes")
                Log.d(TAG, "==============================")
            } else {
                // Notification time is in the past, do not schedule
                Log.w(TAG, "✗ PAST TIME - Task ${task.id} notification was ${Math.abs(minutesUntilNotification)} minutes ago")
                Log.d(TAG, "==============================")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error scheduling alarm for task ${task.id}: ${e.message}", e)
        }
    }

    fun cancelTaskNotification(context: Context, taskId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val intent = Intent(context, TaskNotificationReceiver::class.java).apply {
            action = "io.hometaskreminder.NOTIFY_TASK"
            putExtra("TASK_ID", taskId)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            alarmManager.cancel(pendingIntent)
            Log.d(TAG, "Cancelled notification for task $taskId")
        } catch (e: Exception) {
            Log.e(TAG, "Error cancelling alarm for task $taskId", e)
        }
    }

    fun scheduleSnoozeAlarm(context: Context, taskId: Long, snoozeUntilMillis: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val intent = Intent(context, TaskNotificationReceiver::class.java).apply {
            action = "io.hometaskreminder.NOTIFY_TASK"
            putExtra("TASK_ID", taskId)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                snoozeUntilMillis,
                pendingIntent
            )
            val snoozeDateTime = LocalDateTime.ofInstant(
                java.time.Instant.ofEpochMilli(snoozeUntilMillis),
                ZoneId.systemDefault()
            )
            Log.d(TAG, "Scheduled snooze alarm for task $taskId until $snoozeDateTime")
        } catch (e: Exception) {
            Log.e(TAG, "Error scheduling snooze alarm for task $taskId", e)
        }
    }
}
