package io.hometaskreminder.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import io.hometaskreminder.MainActivity
import io.hometaskreminder.R
import io.hometaskreminder.utils.AppConfig
import io.hometaskreminder.worker.TaskNotificationReceiver

object NotificationUtils {
    private const val CHANNEL_ID = "task_reminder_v2"
    private const val CHANNEL_ID_LEGACY = "task_reminder"
    private const val CHANNEL_NAME = "Task Reminders"
    private const val TAG = "NotificationUtils"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(NotificationManager::class.java)

            // Delete legacy channel so its stale IMPORTANCE_DEFAULT settings don't linger
            notificationManager?.deleteNotificationChannel(CHANNEL_ID_LEGACY)

            // IMPORTANCE_HIGH is required for vibration to fire reliably.
            // The system automatically respects the device ringer mode
            // (sound / vibrate / silent) — no manual AudioManager checks needed.
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance)
            channel.description = "Notifications for home task reminders"

            channel.enableVibration(true)
            channel.vibrationPattern = longArrayOf(0, 250, 250, 250, 250, 500)

            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttr = android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
                .build()
            channel.setSound(soundUri, audioAttr)

            channel.enableLights(true)
            channel.lightColor = 0xFF00FF00.toInt() // Green

            notificationManager?.createNotificationChannel(channel)
            Log.d(TAG, "Notification channel created (IMPORTANCE_HIGH) — system handles sound/vibrate/silent automatically")
        }
    }

    fun showNotification(context: Context, taskId: Long, title: String, description: String) {
        try {
            Log.d(TAG, "Attempting to show notification for task $taskId: $title (Android API: ${Build.VERSION.SDK_INT})")
            
            // Check permission first on Android 13+
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val hasPermission = ActivityCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                
                if (!hasPermission) {
                    Log.e(TAG, "✗ BLOCKED: POST_NOTIFICATIONS permission NOT granted for task $taskId: $title")
                    Log.e(TAG, "User must grant notification permission in app settings for task reminders to work")
                    return // Don't try to show notification without permission
                }
            }
            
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
                action = AppConfig.ACTION_SNOOZE_TASK
                putExtra("TASK_ID", taskId)
            }

            val snoozePendingIntent = PendingIntent.getBroadcast(
                context,
                (taskId.toString() + "snooze").hashCode(), // Use unique hash
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Complete action intent
            val completeIntent = Intent(context, TaskNotificationReceiver::class.java).apply {
                action = AppConfig.ACTION_COMPLETE_TASK
                putExtra("TASK_ID", taskId)
            }

            val completePendingIntent = PendingIntent.getBroadcast(
                context,
                (taskId.toString() + "complete").hashCode(), // Use unique hash
                completeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Cancel action intent
            val cancelIntent = Intent(context, TaskNotificationReceiver::class.java).apply {
                action = AppConfig.ACTION_CANCEL_TASK
                putExtra("TASK_ID", taskId)
            }

            val cancelPendingIntent = PendingIntent.getBroadcast(
                context,
                (taskId.toString() + "cancel").hashCode(), // Use unique hash
                cancelIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // On API 26+, the notification channel owns sound/vibration — the system
            // automatically honours the device ringer mode (sound / vibrate / silent).
            // On pre-API 26, DEFAULT_ALL delegates the same decision to the system.
            // Never check AudioManager.ringerMode manually; doing so breaks ringer-mode
            // compliance (e.g. vibrate mode was silently suppressed by the old code).
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(description)
                .setAutoCancel(true)
                .setContentIntent(mainPendingIntent)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL) // pre-API 26 fallback
                .addAction(R.drawable.ic_notification, "Snooze 15m", snoozePendingIntent)
                .addAction(R.drawable.ic_notification, "Complete", completePendingIntent)
                .addAction(R.drawable.ic_notification, "Cancel", cancelPendingIntent)
                .build()

            val notificationManager = context.getSystemService(NotificationManager::class.java)
            
            // For Android 13+, we've already checked permission above, so just notify
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationManager?.notify(taskId.toInt(), notification)
                Log.d(TAG, "✓ Notification shown for task $taskId: $title (permission verified)")
            } else {
                // Pre-Android 13 - no permission check needed
                notificationManager?.notify(taskId.toInt(), notification)
                Log.d(TAG, "✓ Notification shown for task $taskId: $title (Android < 13)")
            }
        } catch (e: SecurityException) {
            try { Log.e(TAG, "SecurityException: Cannot show notification for task $taskId. POST_NOTIFICATIONS permission may not be granted.", e) } catch (_: Exception) {}
        } catch (e: Exception) {
            try { Log.e(TAG, "Error showing notification for task $taskId: ${e.message}", e) } catch (_: Exception) {}
        }
    }

    /**
     * Dismisses a previously shown task notification.
     *
     * Removes the notification from the notification bar. This should be called when a task
     * is completed to remove its notification from the user's notification drawer.
     *
     * @param context Android context for accessing the NotificationManager
     * @param taskId The ID of the task whose notification should be dismissed
     */
    fun dismissTaskNotification(context: Context, taskId: Long) {
        try {
            val notificationManager = context.getSystemService(NotificationManager::class.java)
            notificationManager?.cancel(taskId.toInt())
            Log.d(TAG, "✓ Dismissed notification for task $taskId")
        } catch (e: Exception) {
            try { Log.e(TAG, "Error dismissing notification for task $taskId: ${e.message}", e) } catch (_: Exception) {}
        }
    }
}
