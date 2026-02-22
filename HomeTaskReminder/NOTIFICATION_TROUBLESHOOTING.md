# Notification Troubleshooting Guide

## Overview

The Home Task Reminder uses **two notification systems** for reliability:

1. **AlarmManager (Scheduled Notifications)** - Triggers at exact task date/time
2. **WorkManager + TaskCheckWorker (Periodic Checks)** - Checks every 15 minutes

Both systems must be able to show notifications for the app to work properly.

## Notification Flow Diagram

```
Create Task
    ↓
AddTaskActivity.insertTask()
    ↓
AlarmScheduler.scheduleTaskNotification()
    ↓
Alarm triggers at task date/time
    ↓
TaskNotificationReceiver.onReceive()
    ↓
NotificationUtils.showNotification()
    ↓
[Permission Check]
    ├─ Android 13+ (TIRAMISU): POST_NOTIFICATIONS required
    └─ Android < 13: No permission needed
    ↓
NotificationManager.notify()
    ↓
Notification appears in system tray
```

## Permission Requirements

### Android 13+ (TIRAMISU)

**Required Permissions:**
- `android.permission.POST_NOTIFICATIONS` - **MUST be granted by user**
- `android.permission.SCHEDULE_EXACT_ALARM` - Auto-granted from manifest
- `android.permission.RECEIVE_BOOT_COMPLETED` - Auto-granted from manifest

**How the permission is requested:**
1. MainActivity.onCreate() calls requestNotificationPermission()
2. On first run, permission dialog is shown to user
3. User must tap "Allow" for notifications to work
4. If user taps "Deny", notifications are blocked (can be enabled in Settings later)

### Android 12 and Earlier

**Required Permissions:**
- No runtime notification permission required
- `android.permission.SCHEDULE_EXACT_ALARM` - Auto-granted
- `android.permission.RECEIVE_BOOT_COMPLETED` - Auto-granted

## Diagnostic Steps

### Step 1: Check Permission Status

**Device Settings:**
1. Go to Settings > Apps > Home Task Reminder
2. Tap Permissions
3. Check "Notifications" - should show "Allowed" or "On"

**In Logs (Android Studio):**
```bash
# Open Android logcat
adb logcat | grep MainActivity

# Look for:
# ✓ POST_NOTIFICATIONS permission GRANTED
# ✗ POST_NOTIFICATIONS permission DENIED - notifications will not be shown
```

### Step 2: Verify Task Creation

When you create a task, check that:
1. The date is in the future (not in the past)
2. The notification time is set
3. The alarm is scheduled

**In Logs:**
```bash
adb logcat | grep -E "AlarmScheduler|DebugHelper"

# Look for:
# === TASK NOTIFICATION DEBUG ===
# Task ID: X
# Task: [task name]
# Status: SCHEDULED for future
```

### Step 3: Monitor Notification Attempts

Create a test task for **today** with a notification time **5 minutes from now**.

**In Logs (watch in real-time):**
```bash
# Terminal 1: Watch logs
adb logcat | grep -E "NotificationUtils|TaskCheckWorker|TaskNotificationReceiver" | grep -v "DEBUG"

# You should see within 15 minutes:
# [TaskCheckWorker] Starting periodic task check
# [TaskCheckWorker] Ready to notify task X: [task name]
# [NotificationUtils] Attempting to show notification for task X
# [NotificationUtils] ✓ Notification shown for task X
```

### Step 4: Check for Blocking Errors

**Permission Blocked:**
```
[NotificationUtils] ✗ BLOCKED: POST_NOTIFICATIONS permission NOT granted for task X
[NotificationUtils] User must grant notification permission in app settings
```

**Action:** User must go to Settings > Apps > Home Task Reminder > Notifications > Allow

**Task in Past:**
```
[TaskCheckWorker] Task X due date is in the past, skipping
```

**Action:** Create task with future date/time

### Step 5: Verify Receiver Registration

The app's BroadcastReceiver might not be receiving broadcasts.

**Check Manifest:**
AndroidManifest.xml should have:
```xml
<receiver
    android:name=".worker.TaskNotificationReceiver"
    android:exported="true">
    <intent-filter>
        <action android:name="android.intent.action.BOOT_COMPLETED" />
        <action android:name="io.hometaskreminder.NOTIFY_TASK" />
        <action android:name="io.hometaskreminder.SNOOZE_TASK" />
        <action android:name="io.hometaskreminder.COMPLETE_TASK" />
        <action android:name="io.hometaskreminder.CANCEL_TASK" />
    </intent-filter>
</receiver>
```

**Check Logs for Boot:**
```bash
adb logcat | grep "BOOT_COMPLETED"

# Should see:
# [TaskNotificationReceiver] Device boot completed, rescheduling alarms
# [TaskNotificationReceiver] Rescheduled alarm for task: [task name]
```

## Common Issues and Solutions

### Issue: "No notifications at all"

**Most Likely Cause:** Permission not granted

**Verification:**
```bash
adb logcat | grep "POST_NOTIFICATIONS"
```

**Solution:**
1. Go to Settings > Apps > Home Task Reminder > Permissions
2. Tap Notifications
3. Select "Allow" or toggle it On
4. Reopen the app
5. Create a test task

### Issue: "Notifications work sometimes"

**Possible Causes:**
1. Battery optimization is restricting background work
2. App permissions were revoked after update
3. System disabled notifications temporarily

**Solutions:**
1. **Disable Battery Optimization:**
   - Settings > Battery > Battery Saver/Battery Optimization
   - Find "Home Task Reminder" and disable optimization

2. **Re-grant Permissions:**
   - Settings > Apps > Home Task Reminder > Permissions > Notifications > Allow

3. **Restart Device:**
   - Device restart can help restore background services

### Issue: "Only recurring tasks don't notify" or vice versa

**Verification:** Check logs for task type
```bash
adb logcat | grep "Task.*recurring\|Task.*not recurring"
```

**Possible Causes:**
1. Different date/time calculations for recurring vs one-time
2. lastNotified tracking preventing duplicate notifications
3. Recurring end date reached but task still active

**Solutions:**
1. Check task's due date and notification time
2. Verify lastNotified timestamp isn't blocking notifications
3. Check recurring end date hasn't been reached

## Advanced Debugging

### Enable Maximum Logging

Edit any file and rebuild:
- Add `Log.d("TRACE", "checkpoint X")` at key points
- Use full logcat output: `adb logcat > notifications.log 2>&1`

### Test Notification Manually (Android Studio)

Using ADB to send test broadcasts:
```bash
# Test NOTIFY_TASK broadcast
adb shell am broadcast -a io.hometaskreminder.NOTIFY_TASK \
    --ei TASK_ID 1 \
    com.example.hometaskreminder

# Should see notification appear if permission is granted
```

### Check Alarm Status

```bash
# View scheduled alarms
adb shell dumpsys alarm

# Look for com.example.hometaskreminder entries
# Should show scheduled alarms for your tasks
```

### Check WorkManager Status

```bash
# View WorkManager jobs
adb shell dumpsys jobscheduler

# Or within app, check WorkManager.getInstance().getWorkInfos()
```

## Log Messages Quick Reference

### Success Messages (✓)

```
✓ Notification shown for task X        - Notification was successfully displayed
✓ POST_NOTIFICATIONS permission GRANTED - Permission is available
✓ Rescheduled alarm for task: [name]   - Task alarm was scheduled
```

### Warning Messages (⚠)

```
⚠ POST_NOTIFICATIONS permission DENIED  - Permission was denied by user
⚠ Task in past, skipping                - Task date has already passed
⚠ Task already notified on this date    - Won't duplicate notification
```

### Error Messages (✗)

```
✗ BLOCKED: POST_NOTIFICATIONS not granted  - Notification is blocked by permission
✗ Error showing notification               - Exception occurred
✗ Failed to show notification              - Permission or system error
```

## Configuration File Checklist

### AndroidManifest.xml

- [ ] `<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />`
- [ ] `<uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" />`
- [ ] `<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />`
- [ ] TaskNotificationReceiver declared with android:exported="true"
- [ ] All intent actions in receiver intent-filter:
  - [ ] BOOT_COMPLETED
  - [ ] NOTIFY_TASK
  - [ ] SNOOZE_TASK
  - [ ] COMPLETE_TASK
  - [ ] CANCEL_TASK

### Code Files

- [ ] MainActivity - requestNotificationPermission() called in onCreate()
- [ ] TaskReminderApp - creates notification channel and schedules periodic checks
- [ ] AlarmScheduler - schedules alarms for each task
- [ ] TaskCheckWorker - runs every 15 minutes to check due tasks
- [ ] TaskNotificationReceiver - handles all notification intents
- [ ] NotificationUtils - shows notifications with permission checking

## Testing Checklist

- [ ] Create one-time task with future date/time → receives notification
- [ ] Create recurring task → receives notification and next occurrence scheduled
- [ ] Snooze notification → notification reappears in 15 minutes
- [ ] Complete task → task marked done, alarm cancelled
- [ ] Deny permission → notifications blocked with log message
- [ ] Grant permission → notifications shown immediately
- [ ] Reboot device → alarms rescheduled automatically
- [ ] Update app → notification permission status maintained

## When to Contact Support

If you've verified all of the above and notifications still don't work:

1. **Collect logs:**
   ```bash
   adb logcat -d > notification_debug.log
   ```

2. **Include in report:**
   - Device model and Android version
   - notification_debug.log file
   - Steps to reproduce
   - Expected vs actual behavior

3. **Share logs showing:**
   - Task creation (AlarmScheduler logs)
   - Permission status (MainActivity logs)
   - Notification attempt (NotificationUtils logs)
   - Any error messages

---

**Last Updated:** February 2026  
**App Version:** 1.14+
