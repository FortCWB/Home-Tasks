package io.hometaskreminder.worker

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import io.hometaskreminder.data.TaskDatabase
import io.hometaskreminder.utils.AppConfig
import io.hometaskreminder.utils.DateTimeUtils
import io.hometaskreminder.utils.NotificationUtils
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

            Log.d("TaskCheckWorker", "=== PERIODIC TASK CHECK ===")
            Log.d("TaskCheckWorker", "Current DateTime: $currentLocalDateTime")
            Log.d("TaskCheckWorker", "Current Date: $currentLocalDate")
            Log.d("TaskCheckWorker", "Current Time: ${String.format("%02d:%02d", currentTimeOfDay.hour, currentTimeOfDay.minute)}")

            // Check permission first
            val hasNotificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ActivityCompat.checkSelfPermission(
                    applicationContext,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            } else {
                true // Pre-Android 13 doesn't need runtime permission
            }

            if (!hasNotificationPermission) {
                Log.w("TaskCheckWorker", "⚠ POST_NOTIFICATIONS permission NOT granted")
            } else {
                Log.d("TaskCheckWorker", "✓ POST_NOTIFICATIONS permission granted")
            }

            // Get all tasks that haven't been completed
            val allTasks = taskDao.getAllTasks().first()
            Log.d("TaskCheckWorker", "Total tasks in database: ${allTasks.size}")

            var notificationCount = 0
            
            for (task in allTasks) {
                // Skip if task is completed
                if (task.isCompleted) {
                    Log.d("TaskCheckWorker", "Task ${task.id} - SKIPPED (completed)")
                    continue
                }

                // Skip if snoozed until future time
                if (task.snoozeUntil > currentTime) {
                    Log.d("TaskCheckWorker", "Task ${task.id} - SKIPPED (snoozed)")
                    continue
                }

                val taskLocalDate = LocalDateTime.ofInstant(
                    java.time.Instant.ofEpochMilli(task.dueDate),
                    ZoneId.systemDefault()
                ).toLocalDate()

                Log.d("TaskCheckWorker", "Task ${task.id}: ${task.title}, DueDate: $taskLocalDate")

                // Skip if the task's due date is in the future (not yet due)
                if (taskLocalDate > currentLocalDate) {
                    Log.d("TaskCheckWorker", "  → Due date in future, skipping")
                    continue
                }

                // Skip if the task's due date is way in the past (and already notified)
                if (taskLocalDate < currentLocalDate) {
                    // Check if we've already notified for this task
                    val taskLastNotifiedDate = if (task.lastNotified > 0) {
                        LocalDateTime.ofInstant(
                            java.time.Instant.ofEpochMilli(task.lastNotified),
                            ZoneId.systemDefault()
                        ).toLocalDate()
                    } else {
                        null
                    }
                    
                    if (taskLastNotifiedDate != null && taskLastNotifiedDate >= taskLocalDate) {
                        Log.d("TaskCheckWorker", "  → Already notified for past due date, skipping")
                        continue
                    }
                }

                // Task is due today, check if notification time has come
                if (taskLocalDate == currentLocalDate) {
                    val notificationTimeMillis = DateTimeUtils.applyNotificationTime(task.dueDate, task.notificationTime)
                    val notificationWindowEnd = notificationTimeMillis + AppConfig.NOTIFICATION_FALLBACK_GRACE_MINUTES * 60 * 1000

                    Log.d("TaskCheckWorker", "  → Due today at ${DateTimeUtils.formatDateTime(notificationTimeMillis)}")

                    if (currentTime < notificationTimeMillis) {
                        Log.d("TaskCheckWorker", "    → Notification time hasn't arrived yet (waiting)")
                        continue
                    }

                    if (currentTime > notificationWindowEnd) {
                        Log.d("TaskCheckWorker", "    → Too late to notify for exact alarm time, skipping")
                        continue
                    }

                    // Check if we've already notified today
                    val taskLastNotifiedDate = if (task.lastNotified > 0) {
                        LocalDateTime.ofInstant(
                            java.time.Instant.ofEpochMilli(task.lastNotified),
                            ZoneId.systemDefault()
                        ).toLocalDate()
                    } else {
                        null
                    }

                    if (taskLastNotifiedDate != null && taskLastNotifiedDate >= currentLocalDate) {
                        Log.d("TaskCheckWorker", "    → Already notified today, skipping")
                        continue
                    }
                    
                    Log.d("TaskCheckWorker", "    → READY TO NOTIFY")
                }

                // Time to notify
                Log.d("TaskCheckWorker", "  ✓ NOTIFYING task ${task.id}: ${task.title}")
                
                if (hasNotificationPermission) {
                    try {
                        NotificationUtils.showNotification(
                            applicationContext,
                            task.id,
                            task.title,
                            task.description.ifEmpty { "Time to complete this task!" }
                        )
                        taskDao.updateLastNotified(task.id, currentTime)
                        Log.d("TaskCheckWorker", "  ✓ Notification sent successfully")
                        notificationCount++
                    } catch (e: SecurityException) {
                        Log.e("TaskCheckWorker", "  ✗ Permission denied showing notification: ${e.message}", e)
                    } catch (e: Exception) {
                        Log.e("TaskCheckWorker", "  ✗ Error showing notification: ${e.message}", e)
                    }
                } else {
                    Log.w("TaskCheckWorker", "  ✗ Cannot notify: POST_NOTIFICATIONS permission not granted")
                }
            }

            Log.d("TaskCheckWorker", "=== CHECK COMPLETE ===")
            Log.d("TaskCheckWorker", "Notifications sent: $notificationCount")
            Result.success()
        } catch (e: IllegalStateException) {
            Log.e("TaskCheckWorker", "Database error checking tasks: ${e.message}", e)
            Result.retry()
        } catch (e: SecurityException) {
            Log.e("TaskCheckWorker", "Permission denied checking tasks: ${e.message}", e)
            Result.retry()
        } catch (e: Exception) {
            Log.e("TaskCheckWorker", "Unexpected error checking tasks: ${e.message}", e)
            Result.retry()
        }
    }
}
