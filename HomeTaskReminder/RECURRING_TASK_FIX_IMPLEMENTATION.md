# Recurring Task Time Drift Fix - Implementation Summary

## Changes Applied

### 1. ✅ TaskDao.kt - Added Snooze Cleanup Methods

**Added three new queries:**

```kotlin
@Query("UPDATE tasks SET snoozeUntil = :snoozeUntil WHERE id = :id")
suspend fun updateSnoozeUntil(id: Long, snoozeUntil: Long)

@Query("UPDATE tasks SET snoozeUntil = 0 WHERE id = :id")
suspend fun clearSnoozeUntil(id: Long)
```

**Modified existing query:**
```kotlin
// BEFORE:
@Query("UPDATE tasks SET dueDate = :nextDueDate, lastNotified = 0, lastExecutedAt = :executedTime WHERE id = :id")

// AFTER:
@Query("UPDATE tasks SET dueDate = :nextDueDate, lastNotified = 0, lastExecutedAt = :executedTime, snoozeUntil = 0 WHERE id = :id")
```

**Impact:** When a recurring task advances to the next occurrence, `snoozeUntil` is automatically reset to 0, preventing stale snooze state from polluting future cycles.

---

### 2. ✅ TaskNotificationReceiver.kt - Added Defensive Snooze Cleanup

**Added cleanup logic in NOTIFY_TASK handler:**

```kotlin
// Clean up expired snooze if present
if (task.snoozeUntil > 0 && task.snoozeUntil <= currentTime) {
    database.taskDao().clearSnoozeUntil(taskId)
    Log.d("TaskNotificationReceiver", "  → Cleared expired snooze for task $taskId")
}
```

**Impact:** When an alarm fires, any stale snooze values from previous cycles are automatically cleaned up, ensuring a clean notification state.

---

### 3. ✅ TaskRepository.kt - Exposed New Cleanup Methods

**Added wrapper methods:**

```kotlin
suspend fun updateSnoozeUntil(id: Long, snoozeUntil: Long) {
    taskDao.updateSnoozeUntil(id, snoozeUntil)
}

suspend fun clearSnoozeUntil(id: Long) {
    taskDao.clearSnoozeUntil(id)
}
```

**Impact:** New cleanup functionality is now accessible throughout the application via the repository layer.

---

## How This Fixes the Time Drift

### Before (Broken):
```
Day 1, 21:00  → Notification fires ✓
              → User snoozes multiple times
              → User completes task
              → snoozeUntil still = 1704114300000 (stale) ✗

Day 2, 21:00  → Database has inconsistent state
              → Notification may fire at wrong time ✗
              → Time drift accumulates
```

### After (Fixed):
```
Day 1, 21:00  → Notification fires ✓
              → User snoozes multiple times
              → User completes task
              → snoozeUntil automatically reset to 0 ✓

Day 2, 21:00  → Clean state for new cycle
              → Notification fires exactly at 21:00 ✓
              → No accumulated drift
```

---

## Verification Checklist

After deploying these changes, verify:

- [ ] **Compile successfully** - All changes are syntax-correct Kotlin
- [ ] **Daily recurring task test** - Create a 21:00 daily task
  - [ ] Day 1: Fires at 21:00
  - [ ] Day 1: Snooze it once, completes (snoozeUntil should be 0 after)
  - [ ] Day 2: Fires at exactly 21:00 (verify via logs)
  - [ ] Check database: `SELECT snoozeUntil FROM tasks WHERE id = X;` should be 0
  
- [ ] **Multiple snoozes test** - Create a 21:00 daily task
  - [ ] Receive notification and snooze 3+ times
  - [ ] Complete while snoozed
  - [ ] Day 2: Fires at exactly 21:00
  - [ ] Check database: `SELECT snoozeUntil FROM tasks WHERE id = X;` should be 0

- [ ] **Edge case: Snooze expires naturally** - Create a 21:00 daily task
  - [ ] Receive notification at 21:00
  - [ ] Snooze to 21:15
  - [ ] App is in background/sleeping
  - [ ] At 21:15: Snooze expires naturally
  - [ ] Device checks alarm at 21:16
  - [ ] Notification should show (snoozeUntil should have been cleared)

- [ ] **Monitor logs** - Enable debug logging and look for:
  - [ ] "Cleared expired snooze for task XXX" messages
  - [ ] Notification times should be exactly at the scheduled time
  - [ ] No "Task is snoozed until" messages for expired snoozes

---

## Database State Inspection

To manually verify the fix is working:

### Before Task Completion:
```sql
SELECT id, title, snoozeUntil, lastNotified, dueDate FROM tasks WHERE id = 1;
-- Result: snoozeUntil has some past timestamp
```

### After Applying Fix and Completing Task:
```sql
SELECT id, title, snoozeUntil, lastNotified, dueDate FROM tasks WHERE id = 1;
-- Result: snoozeUntil = 0 (reset), lastNotified = 0 (reset), dueDate = new date
```

### Next Day Before Notification:
```sql
SELECT id, title, snoozeUntil, lastNotified, dueDate FROM tasks WHERE id = 1;
-- Result: snoozeUntil = 0 (still clean), lastNotified = 0, dueDate = next day's midnight
```

---

## Why This Root Cause Was Tricky

1. **Hidden field** - `snoozeUntil` is a normal database field that doesn't appear in UI
2. **Stale timestamps** - Epoch millisecond values don't show what day they represent without conversion
3. **Intermittent nature** - Only manifests when same task is snoozed multiple times before completion
4. **Cumulative effect** - The bug's impact increases with each recurring cycle, making it seem like escalating corruption
5. **Self-healing** - Eventually system state stabilizes, making the issue appear "fixed" on its own

---

## Related Files Modified

- `app/src/main/java/com/example/hometaskreminder/data/TaskDao.kt` - Core fix
- `app/src/main/java/com/example/hometaskreminder/worker/TaskNotificationReceiver.kt` - Defensive cleanup
- `app/src/main/java/com/example/hometaskreminder/data/TaskRepository.kt` - Exposed methods

---

## Next Steps

1. **Rebuild and test** - Compile the app with these changes
2. **Deploy to device** - Install updated APK
3. **Create test recurring tasks** - Follow verification checklist above
4. **Monitor for 5-7 days** - Ensure consistency across multiple recurrence cycles
5. **Check logs** - Look for any remaining "Task is snoozed" warnings for expired snoozes

---

## Prevention for Future Development

When adding new features involving task state:
1. Always reset temporary/snooze fields when advancing to next cycle
2. Use single atomic database updates (set ALL state fields in one query)
3. Add defensive cleanup for stale state
4. Write tests that snooze multiple times before completing
5. Document the lifecycle of temporary fields clearly

---

Generated: Implementation of fixes for recurring task time drift issue
