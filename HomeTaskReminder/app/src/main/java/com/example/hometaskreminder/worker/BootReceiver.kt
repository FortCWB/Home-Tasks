package io.hometaskreminder.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import io.hometaskreminder.data.TaskDatabase
import io.hometaskreminder.utils.AlarmScheduler
import io.hometaskreminder.utils.DateTimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null) return
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return

        Log.d("BootReceiver", "Device boot completed, rescheduling alarms")
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val database = TaskDatabase.getDatabase(context)
                val tasks = database.taskDao().getAllTasks().first()
                Log.d("BootReceiver", "Found ${tasks.size} tasks to reschedule after boot")
                tasks.forEach { task ->
                    if (!task.isCompleted && !DateTimeUtils.isInPast(task.dueDate, task.notificationTime)) {
                        AlarmScheduler.scheduleTaskNotification(context, task)
                        Log.d("BootReceiver", "Rescheduled alarm for task: ${task.title}")
                    }
                }
            } catch (e: Exception) {
                Log.e("BootReceiver", "Unexpected error rescheduling alarms after boot", e)
            } finally {
                result.finish()
            }
        }
    }
}
