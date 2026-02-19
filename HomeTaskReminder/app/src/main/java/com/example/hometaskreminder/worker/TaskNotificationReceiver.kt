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
import io.hometaskreminder.utils.NotificationUtils
import io.hometaskreminder.utils.RecurringTaskUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class TaskNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        Log.d("TaskNotificationReceiver", "Received intent: ${intent?.action}")
        
        // Handle snooze action from notification
        if (intent?.action == "io.hometaskreminder.SNOOZE_TASK") {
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
        if (intent?.action == "io.hometaskreminder.COMPLETE_TASK") {
            val taskId = intent.getLongExtra("TASK_ID", -1)
            if (taskId > 0) {
                context?.let {
                    // Dismiss the notification
                    val notificationManager = it.getSystemService(android.app.NotificationManager::class.java)
                    notificationManager?.cancel(taskId.toInt())
                    Log.d("TaskNotificationReceiver", "Dismissed notification for task $taskId")
                    
                    CoroutineScope(Dispatchers.IO).launch {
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
                                    Log.d("TaskNotificationReceiver", "Task $taskId updated with next occurrence: $nextDueDate")
                                } else {
                                    // End date reached, just update last executed time
                                    database.taskDao().updateLastExecutedAt(taskId, currentTime)
                                    Log.d("TaskNotificationReceiver", "Task $taskId recurring end date reached")
                                }
                            } else {
                                // For non-recurring tasks, mark as complete
                                database.taskDao().completeTask(taskId)
                                Log.d("TaskNotificationReceiver", "Task $taskId marked as completed")
                            }
                        }
                    }
                }
            }
            return
        }

        // Handle cancel action from notification
        if (intent?.action == "io.hometaskreminder.CANCEL_TASK") {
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
        if (intent?.action == "io.hometaskreminder.NOTIFY_TASK") {
            val taskId = intent.getLongExtra("TASK_ID", -1)
            if (taskId > 0 && context != null) {
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val database = TaskDatabase.getDatabase(context)
                        val task = database.taskDao().getTaskById(taskId)
                        if (task != null && !task.isCompleted) {
                            val currentTime = System.currentTimeMillis()
                            // Check if task is snoozed
                            if (task.snoozeUntil > currentTime) {
                                Log.d("TaskNotificationReceiver", "Task $taskId is snoozed until ${task.snoozeUntil}")
                                return@launch
                            }
                            
                            // Verify the task due date is not in the past before showing notification
                            if (io.hometaskreminder.utils.DateTimeUtils.isInPast(task.dueDate, task.notificationTime)) {
                                Log.d("TaskNotificationReceiver", "Task $taskId due date is in the past, not showing notification")
                                return@launch
                            }
                            
                            NotificationUtils.showNotification(
                                context,
                                task.id,
                                task.title,
                                task.description.ifEmpty { "Time to complete this task!" }
                            )
                            database.taskDao().updateLastNotified(task.id, currentTime)
                            Log.d("TaskNotificationReceiver", "Showed notification for task: ${task.title}")
                        }
                    } catch (e: Exception) {
                        Log.e("TaskNotificationReceiver", "Error showing notification", e)
                    }
                }
            }
            return
        }

        // Handle periodic work triggering
        context?.let {
            val workRequest = OneTimeWorkRequestBuilder<TaskCheckWorker>()
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(it).enqueueUniqueWork(
                "check_tasks",
                androidx.work.ExistingWorkPolicy.KEEP,
                workRequest
            )
        }
    }
}
