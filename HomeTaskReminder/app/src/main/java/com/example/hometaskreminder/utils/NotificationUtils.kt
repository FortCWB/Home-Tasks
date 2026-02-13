package com.example.hometaskreminder.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import com.example.hometaskreminder.MainActivity
import com.example.hometaskreminder.R
import com.example.hometaskreminder.worker.TaskNotificationReceiver

object NotificationUtils {
    private const val CHANNEL_ID = "task_reminder"
    private const val CHANNEL_NAME = "Task Reminders"
    private const val SNOOZE_ACTION = "com.example.hometaskreminder.SNOOZE_TASK"
    private const val COMPLETE_ACTION = "com.example.hometaskreminder.COMPLETE_TASK"
    private const val CANCEL_ACTION = "com.example.hometaskreminder.CANCEL_TASK"
    private const val TAG = "NotificationUtils"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance)
            channel.description = "Notifications for home task reminders"
            val notificationManager = context.getSystemService(NotificationManager::class.java)
            notificationManager?.createNotificationChannel(channel)
            Log.d(TAG, "Notification channel created")
        }
    }

    fun showNotification(context: Context, taskId: Long, title: String, description: String) {
        try {
            val mainIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }

            val mainPendingIntent = PendingIntent.getActivity(
                context,
                taskId.toInt(),
                mainIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Snooze action intent
            val snoozeIntent = Intent(context, TaskNotificationReceiver::class.java).apply {
                action = SNOOZE_ACTION
                putExtra("TASK_ID", taskId)
            }

            val snoozePendingIntent = PendingIntent.getBroadcast(
                context,
                taskId.toInt() + 1000, // Different ID to avoid conflicts
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Complete action intent
            val completeIntent = Intent(context, TaskNotificationReceiver::class.java).apply {
                action = COMPLETE_ACTION
                putExtra("TASK_ID", taskId)
            }

            val completePendingIntent = PendingIntent.getBroadcast(
                context,
                taskId.toInt() + 2000, // Different ID to avoid conflicts
                completeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Cancel action intent
            val cancelIntent = Intent(context, TaskNotificationReceiver::class.java).apply {
                action = CANCEL_ACTION
                putExtra("TASK_ID", taskId)
            }

            val cancelPendingIntent = PendingIntent.getBroadcast(
                context,
                taskId.toInt() + 3000, // Different ID to avoid conflicts
                cancelIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(description)
                .setAutoCancel(true)
                .setContentIntent(mainPendingIntent)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .addAction(R.drawable.ic_notification, "Snooze 15m", snoozePendingIntent)
                .addAction(R.drawable.ic_notification, "Finalized", completePendingIntent)
                .addAction(R.drawable.ic_notification, "Cancel", cancelPendingIntent)
                .build()

            val notificationManager = context.getSystemService(NotificationManager::class.java)
            
            // Check permission on Android 13+
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ActivityCompat.checkSelfPermission(
                        context,
                        android.Manifest.permission.POST_NOTIFICATIONS
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                ) {
                    notificationManager?.notify(taskId.toInt(), notification)
                    Log.d(TAG, "Notification shown for task $taskId: $title")
                } else {
                    Log.w(TAG, "POST_NOTIFICATIONS permission not granted for task $taskId")
                }
            } else {
                notificationManager?.notify(taskId.toInt(), notification)
                Log.d(TAG, "Notification shown for task $taskId: $title")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error showing notification for task $taskId", e)
        }
    }
}
