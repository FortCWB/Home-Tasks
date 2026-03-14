package io.hometaskreminder.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import io.hometaskreminder.MainActivity
import io.hometaskreminder.R
import io.hometaskreminder.worker.TaskNotificationReceiver

object NotificationUtils {
    private const val CHANNEL_ID = "task_reminder"
    private const val CHANNEL_NAME = "Task Reminders"
    private const val SNOOZE_ACTION = "io.hometaskreminder.SNOOZE_TASK"
    private const val COMPLETE_ACTION = "io.hometaskreminder.COMPLETE_TASK"
    private const val CANCEL_ACTION = "io.hometaskreminder.CANCEL_TASK"
    private const val TAG = "NotificationUtils"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance)
            channel.description = "Notifications for home task reminders"
            
            // Enable vibration for the notification channel
            channel.enableVibration(true)
            
            // Set vibration pattern: wait 250ms, vibrate 250ms, wait 250ms, vibrate 500ms
            channel.vibrationPattern = longArrayOf(0, 250, 250, 250, 250, 500)
            
            // Set notification sound
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttr = android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
                .build()
            channel.setSound(soundUri, audioAttr)
            
            // Enable lights on the notification channel
            channel.enableLights(true)
            channel.lightColor = 0xFF00FF00.toInt() // Green color
            
            val notificationManager = context.getSystemService(NotificationManager::class.java)
            notificationManager?.createNotificationChannel(channel)
            Log.d(TAG, "Notification channel created with sound and vibration support")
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
                action = SNOOZE_ACTION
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
                action = COMPLETE_ACTION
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
                action = CANCEL_ACTION
                putExtra("TASK_ID", taskId)
            }

            val cancelPendingIntent = PendingIntent.getBroadcast(
                context,
                (taskId.toString() + "cancel").hashCode(), // Use unique hash
                cancelIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Get device audio profile to determine if we should vibrate/sound
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val ringerMode = audioManager.ringerMode
            
            // Set vibration and sound based on device profile
            val vibrationPattern = when (ringerMode) {
                AudioManager.RINGER_MODE_SILENT -> {
                    Log.d(TAG, "Device in SILENT mode - no vibration/sound")
                    null  // No vibration in silent mode
                }
                AudioManager.RINGER_MODE_VIBRATE -> {
                    Log.d(TAG, "Device in VIBRATE mode - vibration only")
                    longArrayOf(0, 250, 250, 250, 250, 500)  // Vibrate pattern
                }
                AudioManager.RINGER_MODE_NORMAL -> {
                    Log.d(TAG, "Device in NORMAL mode - vibration + sound")
                    longArrayOf(0, 250, 250, 250, 250, 500)  // Vibrate pattern
                }
                else -> longArrayOf(0, 250, 250, 250, 250, 500)
            }
            
            val soundUri = when (ringerMode) {
                AudioManager.RINGER_MODE_SILENT -> null  // No sound in silent mode
                else -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)  // Notification sound
            }
            
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(description)
                .setAutoCancel(true)
                .setContentIntent(mainPendingIntent)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .addAction(R.drawable.ic_notification, "Snooze 15m", snoozePendingIntent)
                .addAction(R.drawable.ic_notification, "Complete", completePendingIntent)
                .addAction(R.drawable.ic_notification, "Cancel", cancelPendingIntent)
                .apply {
                    // Add vibration if not in silent mode
                    if (vibrationPattern != null) {
                        setVibrate(vibrationPattern)
                    }
                    // Add sound if not in silent mode
                    if (soundUri != null) {
                        setSound(soundUri, AudioManager.STREAM_NOTIFICATION)
                    }
                }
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
            Log.e(TAG, "SecurityException: Cannot show notification for task $taskId. POST_NOTIFICATIONS permission may not be granted.", e)
        } catch (e: Exception) {
            Log.e(TAG, "Error showing notification for task $taskId: ${e.message}", e)
        }
    }
}
