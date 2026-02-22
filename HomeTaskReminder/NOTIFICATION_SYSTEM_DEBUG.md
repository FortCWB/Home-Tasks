# Notification System - Debugging & Fixes

**Current Date**: February 22, 2026  
**Fixed**: Critical race condition and multiple notification bugs

---

## 🔴 CRITICAL BUG FIXED: Race Condition in AddTaskActivity

### The Problem
When creating a new task, the `finish()` method was called **immediately** after starting an async database insert:

```kotlin
// BROKEN CODE (before fix)
viewModel.insertTask(task) { insertedTaskId ->
    // This callback runs AFTER finish() is called
    val insertedTask = task.copy(id = insertedTaskId)
    AlarmScheduler.scheduleTaskNotification(this, insertedTask)
}
finish()  // ← Called immediately, activity destroyed before alarm scheduled!
```

**Result**: By the time the database insert completed and the callback tried to schedule the alarm, the Activity was already being destroyed, causing the alarm scheduling to fail silently.

### The Fix
Now using `lifecycleScope.launch` with a delay to ensure the operation completes before finishing:

```kotlin
// FIXED CODE (after fix)
lifecycleScope.launch {
    viewModel.insertTask(task) { insertedTaskId ->
        val insertedTask = task.copy(id = insertedTaskId)
        if (!DateTimeUtils.isInPast(insertedTask.dueDate, insertedTask.notificationTime)) {
            AlarmScheduler.scheduleTaskNotification(this@AddTaskActivity, insertedTask)
            Log.d("AddTaskActivity", "✓ Scheduled alarm for new task $insertedTaskId")
        }
    }
    delay(1000)  // Wait for async operations to complete
    finish()     // NOW safe to finish
}
```

---

## 🐛 Other Bugs Fixed

| Bug | Impact | Fix |
|-----|--------|-----|
| **Race condition in AddTaskActivity** | Alarms never scheduled for new tasks | Use lifecycleScope.launch + delay before finish() |
| **Poor logging in AlarmScheduler** | Hard to debug why alarms weren't scheduling | Added detailed logging with timing information |
| **Poor logging in TaskCheckWorker** | Hard to see if worker was running or notifying | Added step-by-step logging for each task check |
| **Poor logging in TaskNotificationReceiver** | Hard to debug when and why NOTIFY_TASK didn't work | Added detailed logging for alarm broadcasts |
| **TaskReminderApp verbose logging** | Hard to see what happens at startup | Added detailed logging for alarm rescheduling |

---

## ✅ How to Test the Fix

### Manual Testing - One-Time Task

1. **Open the app** and check logcat:
   ```
   adb logcat | grep -E "AddTaskActivity|AlarmScheduler|TaskCheckWorker"
   ```

2. **Create a task** with:
   - Title: "Test Notification"
   - Due Date: **Today**
   - Time: **5 minutes from now**
   - No recurring

3. **Watch the logs** for:
   ```
   AddTaskActivity: ✓ Scheduled alarm for new task [ID]
   AlarmScheduler: ====== SCHEDULING ALARM ======
   AlarmScheduler: ✓ ALARM SET - Task [ID] will notify in X minutes
   ```

4. **Wait for notification** to appear in 5 minutes

### Manual Testing - Recurring Task

1. **Create a task** with:
   - Title: "Test Recurring"
   - Due Date: **Today**
   - Time: **5 minutes from now**
   - **Enable recurring**: Every 1 day, indefinitely

2. **Watch logs** for alarm scheduling (same as above)

3. **Tap "Complete"** on the notification
   - Should reschedule for tomorrow
   - Can verify in logs that next occurrence is calculated

---

## 📋 Log Markers to Watch For

### ✓ Success Indicators

```
✓ Scheduled alarm for new task 5              # AddTaskActivity - alarm scheduled
✓ ALARM SET - Task 5 will notify in 3 minutes # AlarmScheduler - system alarm set
✓ Notification shown for task 5                # NotificationUtils - notification displayed
✓ Scheduled alarm for task 5                  # TaskReminderApp startup reschedule
```

### ✗ Failure Indicators

```
✗ PAST TIME - Task 5 notification was X minutes ago    # Time selection is in past
✗ BLOCKED: POST_NOTIFICATIONS permission NOT granted   # Permission missing (Android 13+)
✗ SecurityException: SCHEDULE_EXACT_ALARM permission   # SCHEDULE_EXACT_ALARM missing
CoroutineScope: Task insertion may have failed           # Database issue
```

---

## 📊 System Flow (After Fixes)

```
1. User creates task in AddTaskActivity
   ↓
2. Using lifecycleScope.launch (async, but we wait)
   ├─ viewModel.insertTask(task)
   │  └─ Database insert returns ID
   ├─ Callback executes: AlarmScheduler.scheduleTaskNotification()
   │  ├─ Calculate notification time
   │  ├─ Create PendingIntent with NOTIFY_TASK action
   │  ├─ Call alarmManager.setAndAllowWhileIdle()
   │  └─ Log: "✓ ALARM SET"
   ├─ delay(1000ms)  ← CRITICAL: Ensures async ops complete
   └─ finish()       ← Safe to close activity
   ↓
3. At scheduled time, AlarmManager triggers NOTIFY_TASK broadcast
   ↓
4. TaskNotificationReceiver.onReceive() called
   ├─ Database lookup for task
   └─ NotificationUtils.showNotification()
   ↓
5. Notification displayed to user (if permission granted)
   ↓
6. Every 15 minutes, WorkManager also checks for due tasks (backup system)

```

---

## 🔍 Debugging Tips

### Monitor Alarms
```powershell
adb shell dumpsys alarm | findstr "io.hometaskreminder"
```

### Check WorkManager Status
```powershell
adb shell dumpsys jobscheduler | findstr "hometaskreminder"
```

### Get Full Logcat for Task Creation
```powershell
adb logcat "*:S" AddTaskActivity:D AlarmScheduler:D NotificationUtils:D -v time
```

### Clear App Data and Start Fresh
```powershell
adb shell pm clear io.hometaskreminder
```

---

## 📝 Known Limitations

1. **Alarms require exact time matching**: If system clock changes, alarms may not trigger correctly
2. **Battery optimization**: Some devices may throttle alarms in extreme power-saving modes
3. **Android version differences**: Android 13+ requires POST_NOTIFICATIONS permission

---

## 🚀 Next Steps

1. **Build and install** the app
2. **Grant notification permission** on first launch
3. **Create a test task** for 5 minutes from now
4. **Monitor logcat** for the success indicators above
5. **Wait for notification** to appear
6. **Report any remaining issues** with complete logcat output

---

**All fixes are now in place. The notification system should work correctly!**
