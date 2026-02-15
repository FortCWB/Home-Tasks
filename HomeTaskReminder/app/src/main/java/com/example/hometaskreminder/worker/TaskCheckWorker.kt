package com.example.hometaskreminder.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.hometaskreminder.data.TaskDatabase
import com.example.hometaskreminder.utils.DateTimeUtils
import com.example.hometaskreminder.utils.NotificationUtils
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class TaskCheckWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val database = TaskDatabase.getDatabase(applicationContext)
            val taskDao = database.taskDao()

            val currentTime = System.currentTimeMillis()
            val currentLocalDateTime = LocalDateTime.now()
            val currentLocalDate = currentLocalDateTime.toLocalDate()
            val currentTimeOfDay = currentLocalDateTime.toLocalTime()
            val currentMinutesSinceMidnight = currentTimeOfDay.hour * 60 + currentTimeOfDay.minute

            // Get all tasks that haven't been completed
            val allTasks = taskDao.getAllTasks().first()

            for (task in allTasks) {
                // Skip if task is completed
                if (task.isCompleted) continue

                // Skip if snoozed until future time
                if (task.snoozeUntil > currentTime) continue

                val taskLocalDate = LocalDateTime.ofInstant(
                    java.time.Instant.ofEpochMilli(task.dueDate),
                    ZoneId.systemDefault()
                ).toLocalDate()

                // Skip if the task's due date is in the past (only notify on or after the due date)
                if (taskLocalDate < currentLocalDate) {
                    Log.d("TaskCheckWorker", "Task ${task.id} due date is in the past, skipping")
                    continue
                }

                // Check if due date has passed and it's time to notify
                if (taskLocalDate <= currentLocalDate) {
                    // If it's today, check if the notification time has passed
                    if (taskLocalDate == currentLocalDate && currentMinutesSinceMidnight < task.notificationTime) {
                        continue // Not time yet today
                    }

                    // Check if we've already notified today
                    val taskLastNotifiedDate = LocalDateTime.ofInstant(
                        java.time.Instant.ofEpochMilli(task.lastNotified),
                        ZoneId.systemDefault()
                    ).toLocalDate()

                    // Only notify once per due date cycle
                    if (task.lastNotified == 0L || taskLastNotifiedDate < taskLocalDate) {
                        NotificationUtils.showNotification(
                            applicationContext,
                            task.id,
                            task.title,
                            task.description.ifEmpty { "Time to complete this task!" }
                        )
                        taskDao.updateLastNotified(task.id, currentTime)
                        Log.d("TaskCheckWorker", "Notified for task: ${task.title}")
                    }
                }
            }

            Log.d("TaskCheckWorker", "Task check completed")
            Result.success()
        } catch (e: Exception) {
            Log.e("TaskCheckWorker", "Error checking tasks", e)
            Result.retry()
        }
    }
}
