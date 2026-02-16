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
        Log.d("TaskReminderApp", "Periodic task checker scheduled")
    }

    private fun rescheduleAllAlarms() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val database = TaskDatabase.getDatabase(this@TaskReminderApp)
                val allTasks = database.taskDao().getAllTasks()
                allTasks.collect { tasks ->
                    Log.d("TaskReminderApp", "Found ${tasks.size} tasks, rescheduling alarms")
                    tasks.forEach { task ->
                        if (!task.isCompleted && !io.hometaskreminder.utils.DateTimeUtils.isInPast(task.dueDate, task.notificationTime)) {
                            AlarmScheduler.scheduleTaskNotification(this@TaskReminderApp, task)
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
