package com.example.hometaskreminder.utils

import android.util.Log
import com.example.hometaskreminder.data.Task
import java.time.LocalDateTime
import java.time.ZoneId

object DebugHelper {
    private const val TAG = "DebugHelper"

    fun logTaskNotificationTiming(task: Task) {
        val currentTime = System.currentTimeMillis()
        val currentDateTime = LocalDateTime.now()
        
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

        val timeDifference = notificationTimeMillis - currentTime
        val minutesDifference = timeDifference / (1000 * 60)
        
        Log.d(TAG, "=== TASK NOTIFICATION DEBUG ===")
        Log.d(TAG, "Task ID: ${task.id}")
        Log.d(TAG, "Task: ${task.title}")
        Log.d(TAG, "Current Time: $currentDateTime")
        Log.d(TAG, "Task Due Date: $taskLocalDate")
        Log.d(TAG, "Notification Time: ${String.format("%02d:%02d", hours, minutes)}")
        Log.d(TAG, "Expected Notification: $notificationDateTime")
        Log.d(TAG, "Current Epoch: $currentTime")
        Log.d(TAG, "Notification Epoch: $notificationTimeMillis")
        Log.d(TAG, "Time until notification: $minutesDifference minutes")
        
        if (timeDifference > 0) {
            Log.d(TAG, "Status: SCHEDULED for future")
        } else {
            Log.d(TAG, "Status: SHOULD SHOW IMMEDIATELY")
        }
        Log.d(TAG, "==============================")
    }
}
