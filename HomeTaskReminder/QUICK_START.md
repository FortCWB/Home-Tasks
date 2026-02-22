# Quick Start Guide - Home Task Reminder

## Getting Started

### 1. First Launch
When you open the app for the first time, you'll be asked to grant notification permission. **You must grant this permission for the app to send task reminders.**

On Android 13+, if you dismiss or deny the permission request:
- The app will work, but notifications won't be shown
- To enable notifications later, go to **Settings > Apps > Home Task Reminder > Notifications** and toggle it On

### 2. Create Your First Task

1. Tap the green **+** (Add) button in the bottom right
2. Enter a task title (e.g., "Clean pool", "Change light bulb")
3. Optionally add a description with more details
4. Tap "Select Date" and choose when the task should be done
5. Set a notification time (what time of day to be reminded)
6. Tap "Save" to create the task

**The app will schedule a notification for the task's date and time, AND will check every 15 minutes for any due tasks.**

### 3. Set Up Recurring Tasks

1. Create a task as above
2. Check the "Make this a recurring task" checkbox
3. Set the frequency (e.g., "3" for every 3 months)
4. Choose the frequency unit (Days, Weeks, Months, or Years)
5. Either:
   - Check "Run indefinitely" for endless repeating tasks
   - Uncheck it and set an end date for tasks with a fixed duration
6. Save the task

**When you complete a recurring task, the app automatically schedules the next occurrence.**

### 4. View Your Tasks

- Tasks appear in a list with their title, description, and due date
- You can edit or delete any task by tapping the icons
- Mark tasks as complete when done

### 5. Get Notified

**TWO notification systems are active:**

1. **Scheduled Notifications** (AlarmManager):
   - Triggers at the exact date/time you set
   - Very reliable, even if app is not running
   
2. **Periodic Checks** (WorkManager):
   - Runs every 15 minutes
   - Catches any tasks you might have missed
   - Works even if the app is closed

When you receive a notification:
- **Tap it** to open the app and view the task
- **"Snooze 15m"** - Postpone the reminder for 15 minutes
- **"Complete"** - Mark the task as done (or schedule next occurrence for recurring tasks)
- **"Cancel"** - Dismiss the notification without completing the task

### Permission Requirements (Android 13+)

**POST_NOTIFICATIONS Permission:**
- Required for notifications to work
- Requested when you open the app for the first time
- **MUST be granted for reminders to function**

If you denied it initially:
- Go to **Settings > Apps > Home Task Reminder > Permissions > Notifications**
- Toggle it **ON**
- Restart the app

**BOOT_COMPLETED Permission:**
- Allows the app to reschedule tasks after device restart
- Automatically granted from manifest

## Troubleshooting Notifications

### No notifications are showing

**Check 1: Is the notification permission granted?**
- Go to Settings > Apps > Home Task Reminder > Notifications
- It should show "Allowed" or "On"

**Check 2: Are your tasks in the future?**
- Create a test task for today with a notification time within the next 5 minutes
- You should see a notification within 15 minutes at the latest

**Check 3: Are notifications enabled in system settings?**
- Go to Settings > Notifications
- Make sure "Home Task Reminder" is not silenced or blocked

**Check 4: Check the logs**
Open Android Studio and view the logcat output while testing:
```
adb logcat | grep -E "TaskNotificationReceiver|TaskCheckWorker|NotificationUtils|MainActivity"
```

Look for messages like:
- `✓ Notification shown for task X` - Notification was successful
- `✗ BLOCKED: POST_NOTIFICATIONS permission` - Permission is missing
- `Ready to notify task X` - Task is due and ready to notify

### Notifications work sometimes but not always

This is usually due to:
1. **Device battery optimization** - Android may restrict background work
   - Go to Settings > Battery and disable battery optimization for the app
   
2. **Notification permission revoked after update** - Grant it again in app settings

3. **Task date/time is in the past** - Create tasks with future dates/times

## Tips & Tricks

### Examples of Common Tasks

- **Pool cleaning**: Every 3 months starting in spring
- **HVAC filter changes**: Every 3 months
- **Sump pump maintenance**: Every 6 months
- **Fire alarm testing**: Every 12 months
- **Gutter cleaning**: Every 6 months (spring and fall)

### Setting Dates

- Tap on due date buttons to open a calendar picker
- For one-time tasks, don't enable recurring
- For seasonal tasks, set an end date
- Set notification times for when you want to be reminded

### Managing Notifications

- Snooze 15 minutes to postpone without dismissing the task
- Complete immediately when you finish
- Snoozed notifications won't repeat until the snooze expires

## Features Overview

✅ **Add & Manage Tasks** - Create, edit, delete tasks easily  
✅ **Recurring Tasks** - Set up patterns for regular maintenance  
📅 **Flexible Scheduling** - One-time or repeating with custom patterns  
🔔 **Dual Notifications** - Scheduled alarms + periodic checks  
⏸️ **Snooze Option** - Postpone notifications for 15 minutes  
✅ **Complete & Continue** - Mark done or schedule next occurrence  
📱 **Simple UI** - Clean, intuitive design with Material Design 3  
💾 **Persistent Storage** - Tasks saved locally on your device  
🔄 **Auto-Reschedule** - Alarms restored after device reboot  

## Need More Help?

- All data is stored locally on your device
- The app works offline (but needs internet briefly for initial sync if needed)
- Permission grants persist after app updates
- Long-press items for additional options (coming soon)

---

Enjoy keeping your home maintained with ease!

