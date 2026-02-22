package io.hometaskreminder

import android.app.Application
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import io.hometaskreminder.data.TaskDatabase
import io.hometaskreminder.utils.AlarmScheduler
import io.hometaskreminder.utils.NotificationUtils
import io.hometaskreminder.worker.TaskCheckWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class TaskReminderApp : Application() {
    override fun onCreate() {
        super.onCreate()

        Log.d("TaskReminderApp", "App onCreate called")

        // Create notification channels
        NotificationUtils.createNotificationChannel(this)

        // Schedule periodic task checker
        scheduleTaskChecker()

        // Reschedule all alarms on app startup
        rescheduleAllAlarms()
    }

    private fun scheduleTaskChecker() {
        val taskCheckRequest = PeriodicWorkRequestBuilder<TaskCheckWorker>(
            15, TimeUnit.MINUTES
        ).setBackoffCriteria(
            BackoffPolicy.EXPONENTIAL,
            15,
            TimeUnit.MINUTES
        ).build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "check_tasks_periodic",
            androidx.work.ExistingPeriodicWorkPolicy.KEEP,
            taskCheckRequest
        )
        Log.d("TaskReminderApp", "Periodic task checker scheduled (every 15 minutes)")
    }

    private fun rescheduleAllAlarms() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Log.d("TaskReminderApp", "rescheduleAllAlarms: Starting alarm reschedule on app launch")
                val database = TaskDatabase.getDatabase(this@TaskReminderApp)
                val allTasks = database.taskDao().getAllTasks()
                allTasks.collect { tasks ->
                    Log.d("TaskReminderApp", "Found ${tasks.size} tasks, processing for alarm scheduling")
                    tasks.forEach { task ->
                        Log.d("TaskReminderApp", "Task: ${task.id} - ${task.title}, Completed: ${task.isCompleted}, DueDate: ${task.dueDate}")
                        if (!task.isCompleted) {
                            val isInPast = io.hometaskreminder.utils.DateTimeUtils.isInPast(task.dueDate, task.notificationTime)
                            Log.d("TaskReminderApp", "Task ${task.id}: isInPast=$isInPast")
                            if (!isInPast) {
                                AlarmScheduler.scheduleTaskNotification(this@TaskReminderApp, task)
                                Log.d("TaskReminderApp", "✓ Scheduled alarm for task ${task.id}: ${task.title}")
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("TaskReminderApp", "Error rescheduling alarms", e)
                e.printStackTrace()
            }
        }
    }
}
