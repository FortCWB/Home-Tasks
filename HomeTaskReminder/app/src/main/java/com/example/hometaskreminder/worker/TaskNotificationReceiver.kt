package io.hometaskreminder.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import io.hometaskreminder.data.TaskDatabase
import io.hometaskreminder.utils.AlarmScheduler
import io.hometaskreminder.utils.AppConfig
import io.hometaskreminder.utils.NotificationUtils
import io.hometaskreminder.utils.RecurringTaskUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class TaskNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        Log.d("TaskNotificationReceiver", "Received intent: ${intent?.action}")
        
        // Handle BOOT_COMPLETED to reschedule alarms after device reboot
        if (intent?.action == "android.intent.action.BOOT_COMPLETED") {
            Log.d("TaskNotificationReceiver", "Device boot completed, rescheduling alarms")
            if (context != null) {
                val result = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val database = TaskDatabase.getDatabase(context)
                        val allTasks = database.taskDao().getAllTasks()
                        allTasks.collect { tasks ->
                            Log.d("TaskNotificationReceiver", "Found ${tasks.size} tasks to reschedule after boot")
                            tasks.forEach { task ->
                                if (!task.isCompleted && !io.hometaskreminder.utils.DateTimeUtils.isInPast(task.dueDate, task.notificationTime)) {
                                    AlarmScheduler.scheduleTaskNotification(context, task)
                                    Log.d("TaskNotificationReceiver", "Rescheduled alarm for task: ${task.title}")
                                }
                            }
                        }
                    } catch (e: IllegalStateException) {
                        Log.e("TaskNotificationReceiver", "Database error rescheduling alarms after boot", e)
                    } catch (e: SecurityException) {
                        Log.e("TaskNotificationReceiver", "Permission denied rescheduling alarms after boot", e)
                    } catch (e: Exception) {
                        Log.e("TaskNotificationReceiver", "Unexpected error rescheduling alarms after boot", e)
                    } finally {
                        result.finish()
                    }
                }
            }
            return
        }
        
        // Handle snooze action from notification
        if (intent?.action == AppConfig.ACTION_SNOOZE_TASK) {
            val taskId = intent.getLongExtra("TASK_ID", -1)
            if (taskId > 0) {
                context?.let {
                    // Dismiss the notification
                    val notificationManager = it.getSystemService(android.app.NotificationManager::class.java)
                    notificationManager?.cancel(taskId.toInt())
                    Log.d("TaskNotificationReceiver", "Dismissed notification for task $taskId")
                    
                    CoroutineScope(Dispatchers.IO).launch {
                        val database = TaskDatabase.getDatabase(it)
                        val snoozeTime = System.currentTimeMillis() + (15 * 60 * 1000) // 15 minutes
                        database.taskDao().snoozeTask(taskId, snoozeTime)
                        Log.d("TaskNotificationReceiver", "Snoozed task $taskId until $snoozeTime")
                        
                        // Schedule a new alarm for after the snooze expires
                        AlarmScheduler.scheduleSnoozeAlarm(it, taskId, snoozeTime)
                    }
                }
            }
            return
        }

        // Handle complete action from notification
        if (intent?.action == AppConfig.ACTION_COMPLETE_TASK) {
            val taskId = intent.getLongExtra("TASK_ID", -1)
            if (taskId > 0) {
                context?.let {
                    // Dismiss the notification
                    val notificationManager = it.getSystemService(android.app.NotificationManager::class.java)
                    notificationManager?.cancel(taskId.toInt())
                    Log.d("TaskNotificationReceiver", "Dismissed notification for task $taskId")
                    
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val database = TaskDatabase.getDatabase(it)
                            val task = database.taskDao().getTaskById(taskId)
                            
                            if (task != null) {
                                if (task.isRecurring) {
                                    // For recurring tasks, calculate next occurrence
                                    val currentTime = System.currentTimeMillis()
                                    val nextDueDate = RecurringTaskUtils.calculateNextDueDate(
                                        task.dueDate,
                                        task.recurringFrequency,
                                        task.recurringUnit,
                                        task.recurringEndDate
                                    )
                                    
                                    if (nextDueDate != null) {
                                        // Update task with next occurrence and reset lastNotified
                                        database.taskDao().updateRecurringTaskNextOccurrence(taskId, nextDueDate, currentTime)
                                        
                                        // Create updated task object with new dueDate without re-reading from DB.
                                        // This avoids race condition where getTaskById() would read before write is committed.
                                        val updatedTask = task.copy(
                                            dueDate = nextDueDate,
                                            lastExecutedAt = currentTime,
                                            lastNotified = 0,
                                            snoozeUntil = 0
                                        )
                                        AlarmScheduler.scheduleTaskNotification(it, updatedTask)
                                        Log.d("TaskNotificationReceiver", "Task $taskId updated with next occurrence: $nextDueDate")
                                    } else {
                                        // End date reached, just update last executed time
                                        database.taskDao().updateLastExecutedAt(taskId, currentTime)
                                        Log.d("TaskNotificationReceiver", "Task $taskId recurring end date reached")
                                    }
                                } else {
                                    // For non-recurring tasks, mark as complete
                                    database.taskDao().completeTask(taskId)
                                    // Cancel the alarm for this task
                                    AlarmScheduler.cancelTaskNotification(it, taskId)
                                    Log.d("TaskNotificationReceiver", "Task $taskId marked as completed and alarm cancelled")
                                }
                            } else {
                                Log.w("TaskNotificationReceiver", "Task $taskId not found in database")
                            }
                        } catch (e: IllegalStateException) {
                            Log.e("TaskNotificationReceiver", "Database error handling COMPLETE_TASK for task $taskId", e)
                        } catch (e: SecurityException) {
                            Log.e("TaskNotificationReceiver", "Permission denied handling COMPLETE_TASK for task $taskId", e)
                        } catch (e: Exception) {
                            Log.e("TaskNotificationReceiver", "Unexpected error handling COMPLETE_TASK for task $taskId", e)
                        }
                    }
                }
            }
            return
        }

        // Handle cancel action from notification
        if (intent?.action == AppConfig.ACTION_CANCEL_TASK) {
            val taskId = intent.getLongExtra("TASK_ID", -1)
            if (taskId > 0) {
                context?.let {
                    // Dismiss the notification
                    val notificationManager = it.getSystemService(android.app.NotificationManager::class.java)
                    notificationManager?.cancel(taskId.toInt())
                    Log.d("TaskNotificationReceiver", "Dismissed notification for task $taskId (cancelled)")
                }
            }
            return
        }

        // Handle alarm-based notification
        if (intent?.action == AppConfig.ACTION_NOTIFY_TASK) {
            val taskId = intent.getLongExtra("TASK_ID", -1)
            Log.d("TaskNotificationReceiver", "NOTIFY_TASK intent received for task $taskId")
            if (taskId > 0 && context != null) {
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val database = TaskDatabase.getDatabase(context)
                        val task = database.taskDao().getTaskById(taskId)
                        if (task != null && !task.isCompleted) {
                            Log.d("TaskNotificationReceiver", "Task $taskId found: ${task.title}, isCompleted: ${task.isCompleted}")
                            val currentTime = System.currentTimeMillis()
                            
                            // Clean up expired snooze if present
                            if (task.snoozeUntil > 0 && task.snoozeUntil <= currentTime) {
                                database.taskDao().clearSnoozeUntil(taskId)
                                Log.d("TaskNotificationReceiver", "  → Cleared expired snooze for task $taskId")
                            }
                            
                            // Check if task is currently snoozed
                            if (task.snoozeUntil > currentTime) {
                                Log.d("TaskNotificationReceiver", "  → Task is snoozed until ${task.snoozeUntil}")
                                return@launch
                            }
                            
                            Log.d("TaskNotificationReceiver", "  ✓ Showing notification for task $taskId")
                            try {
                                NotificationUtils.showNotification(
                                    context,
                                    task.id,
                                    task.title,
                                    task.description.ifEmpty { "Time to complete this task!" }
                                )
                                database.taskDao().updateLastNotified(task.id, currentTime)
                                Log.d("TaskNotificationReceiver", "  ✓ Notification shown for task: ${task.title}")

                                // For recurring tasks, pre-schedule the next occurrence alarm
                                // immediately. This guarantees the next day fires at the exact
                                // scheduled time even if the user dismisses this notification
                                // without tapping Complete.
                                if (task.isRecurring) {
                                    val nextDueDate = RecurringTaskUtils.calculateNextDueDate(
                                        task.dueDate,
                                        task.recurringFrequency,
                                        task.recurringUnit,
                                        task.recurringEndDate
                                    )
                                    if (nextDueDate != null) {
                                        AlarmScheduler.scheduleTaskNotification(context, task.copy(dueDate = nextDueDate))
                                        Log.d("TaskNotificationReceiver", "  ✓ Pre-scheduled next occurrence alarm for recurring task $taskId")
                                    }
                                }
                            } catch (e: SecurityException) {
                                Log.e("TaskNotificationReceiver", "  ✗ Permission denied showing notification for task ${task.id}: ${e.message}", e)
                                // Permission missing, logging for diagnostics
                            } catch (e: Exception) {
                                Log.e("TaskNotificationReceiver", "  ✗ Failed to show notification for task ${task.id}: ${e.message}", e)
                                // The TaskReminderApp will handle requesting permission on next startup
                            }
                        } else {
                            if (task == null) {
                                Log.w("TaskNotificationReceiver", "Task $taskId not found in database")
                            } else {
                                Log.d("TaskNotificationReceiver", "Task $taskId is already completed")
                            }
                        }
                    } catch (e: IllegalStateException) {
                        Log.e("TaskNotificationReceiver", "Database error handling NOTIFY_TASK for task $taskId", e)
                    } catch (e: SecurityException) {
                        Log.e("TaskNotificationReceiver", "Permission denied handling NOTIFY_TASK for task $taskId", e)
                    } catch (e: Exception) {
                        Log.e("TaskNotificationReceiver", "Unexpected error handling NOTIFY_TASK for task $taskId", e)
                    }
                }
            }
            return
        }

        // Handle periodic work triggering (if needed)
        context?.let {
            val workRequest = OneTimeWorkRequestBuilder<TaskCheckWorker>()
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(it).enqueueUniqueWork(
                "check_tasks",
                androidx.work.ExistingWorkPolicy.KEEP,
                workRequest
            )
            Log.d("TaskNotificationReceiver", "Enqueued TaskCheckWorker")
        }
    }
}
