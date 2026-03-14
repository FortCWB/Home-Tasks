# Recurring Task Time Drift Issue - Root Cause Analysis

## Problem Summary
A recurring task scheduled for **21:00 daily** exhibited time drift:
- **Day 1:** 21:00 ✓ (correct)
- **Day 2:** 21:30 ✗ (30 min drift)
- **Day 3:** 22:19 ✗ (79 min drift)
- **Day 4:** 08:00 ✗ (11 hour drift)
- **Day 5+:** 21:00 ✓ (stabilized)

## Root Cause: Snooze State Pollution Across Recurring Task Cycles

### Issue #1: `snoozeUntil` Field Never Reset During Recurring Task Update

**Location:** [TaskDao.kt](app/src/main/java/com/example/hometaskreminder/data/TaskDao.kt#L41)

**Current Code:**
```kotlin
@Query("UPDATE tasks SET dueDate = :nextDueDate, lastNotified = 0, lastExecutedAt = :executedTime WHERE id = :id")
suspend fun updateRecurringTaskNextOccurrence(id: Long, nextDueDate: Long, executedTime: Long)
```

**Problem:**
- When completing a recurring task, the `snoozeUntil` field is NOT reset
- If a user snoozed the task multiple times before completing it, `snoozeUntil` retains its stale epoch timestamp from the previous cycle
- On the next occurrence, this creates inconsistent state

**Example Scenario:**
```
Day 1, 21:00 - Notification fires
21:05 - User snoozes → snoozeUntil = 1704114000000 (Day 1 21:20)
21:20 - Notification fires again
21:25 - User snoozes → snoozeUntil = 1704114300000 (Day 1 21:35)
21:50 - User completes task
  → dueDate = Day 2 midnight (updated ✓)
  → lastNotified = 0 (reset ✓)
  → snoozeUntil = 1704114300000 (STALE! still Day 1 21:35 ✗)

Day 2, 20:59:59 - Periodic check runs
  → snoozeUntil (past timestamp) might be evaluated incorrectly
  → Notification might fire at wrong time or trigger checks at wrong time
```

### Issue #2: Multiple Snoozes Create Residual State

**Location:** [TaskNotificationReceiver.kt](app/src/main/java/com/example/hometaskreminder/worker/TaskNotificationReceiver.kt#L72-L115)

**Current Code (SNOOZE_TASK handler):**
```kotlin
if (intent?.action == "io.hometaskreminder.SNOOZE_TASK") {
    val taskId = intent.getLongExtra("TASK_ID", -1)
    if (taskId > 0) {
        context?.let {
            val notificationManager = it.getSystemService(android.app.NotificationManager::class.java)
            notificationManager?.cancel(taskId.toInt())
            
            CoroutineScope(Dispatchers.IO).launch {
                val database = TaskDatabase.getDatabase(it)
                val snoozeTime = System.currentTimeMillis() + (15 * 60 * 1000)
                database.taskDao().snoozeTask(taskId, snoozeTime)  // ← Only sets snoozeUntil
                AlarmScheduler.scheduleSnoozeAlarm(it, taskId, snoozeTime)
            }
        }
    }
    return
}
```

**Problem:**
- Snooze is meant to be temporary, but `snoozeUntil` persists indefinitely
- No cleanup mechanism exists to clear `snoozeUntil` when user completes the task
- Stale `snoozeUntil` values can cause:
  - Periodic task check to skip notifications incorrectly
  - State confusion between snooze and recurring task advancement
  - Unpredictable notification timing on subsequent occurrences

### Issue #3: Incomplete State Reset During Recurring Task Completion

**Location 1:** [TaskNotificationReceiver.kt](app/src/main/java/com/example/hometaskreminder/worker/TaskNotificationReceiver.kt#L109-L135) (COMPLETE_TASK handler)

**Current Code:**
```kotlin
if (nextDueDate != null) {
    database.taskDao().updateRecurringTaskNextOccurrence(taskId, nextDueDate, currentTime)
    // ^ Only updates dueDate, lastNotified, lastExecutedAt
    // snoozeUntil is NOT reset!
```

**Location 2:** [TaskViewModel.kt](app/src/main/java/com/example/hometaskreminder/viewmodel/TaskViewModel.kt#L40-L55)

**Current Code:**
```kotlin
fun executeRecurringTask(id: Long) = viewModelScope.launch {
    try {
        val task = repository.getTaskById(id) ?: return@launch
        val currentTime = System.currentTimeMillis()
        
        val nextDueDate = RecurringTaskUtils.calculateNextDueDate(
            task.dueDate,
            task.recurringFrequency,
            task.recurringUnit,
            task.recurringEndDate
        )
        
        if (nextDueDate != null) {
            repository.updateRecurringTaskNextOccurrence(id, nextDueDate, currentTime)
            // ^ Again, snoozeUntil not reset
```

## Cumulative Effect: How This Causes Time Drift

1. **First occurrence (Day 1):** All clean state → 21:00 fires correctly ✓

2. **Second occurrence (Day 2):** 
   - Entry has stale `snoozeUntil` from Day 1
   - Periodic worker or alarm might interpret this differently
   - Slight timing deviation → fires at 21:30 ✗

3. **Third occurrence (Day 3):**
   - More accumulated state inconsistency
   - Greater drift → fires at 22:19 ✗

4. **Fourth occurrence (Day 4):**
   - Maximum accumulated timing errors
   - Large drift → fires at 08:00 ✗

5. **Fifth occurrence (Day 5):**
   - System eventually stabilizes as time calculations "reset" internally
   - Returns to correct time ✓

## Recommended Fixes

### Fix 1: Reset `snoozeUntil` in `updateRecurringTaskNextOccurrence`

**File:** [TaskDao.kt](app/src/main/java/com/example/hometaskreminder/data/TaskDao.kt#L41)

**Change from:**
```kotlin
@Query("UPDATE tasks SET dueDate = :nextDueDate, lastNotified = 0, lastExecutedAt = :executedTime WHERE id = :id")
suspend fun updateRecurringTaskNextOccurrence(id: Long, nextDueDate: Long, executedTime: Long)
```

**Change to:**
```kotlin
@Query("UPDATE tasks SET dueDate = :nextDueDate, lastNotified = 0, lastExecutedAt = :executedTime, snoozeUntil = 0 WHERE id = :id")
suspend fun updateRecurringTaskNextOccurrence(id: Long, nextDueDate: Long, executedTime: Long)
```

### Fix 2: Explicitly Reset `snoozeUntil` When Snooze Expires

**File:** [TaskNotificationReceiver.kt](app/src/main/java/com/example/hometaskreminder/worker/TaskNotificationReceiver.kt#L189-L220)

**In the NOTIFY_TASK handler, before showing notification:**
```kotlin
if (intent?.action == "io.hometaskreminder.NOTIFY_TASK") {
    val taskId = intent.getLongExtra("TASK_ID", -1)
    // ... existing code ...
    if (task != null && !task.isCompleted) {
        val currentTime = System.currentTimeMillis()
        
        // After snooze expires, clear the snoozeUntil field
        if (task.snoozeUntil > 0 && task.snoozeUntil <= currentTime) {
            database.taskDao().updateSnoozeUntil(taskId, 0)
            Log.d("TaskNotificationReceiver", "Cleared expired snooze for task $taskId")
        }
        
        // Check if task is currently snoozed
        if (task.snoozeUntil > currentTime) {
            Log.d("TaskNotificationReceiver", "  → Task is snoozed until ${task.snoozeUntil}")
            return@launch
        }
        // ... rest of code ...
    }
}
```

### Fix 3: Add New DAO Query to Update `snoozeUntil` Independently

**File:** [TaskDao.kt](app/src/main/java/com/example/hometaskreminder/data/TaskDao.kt)

**Add this query:**
```kotlin
@Query("UPDATE tasks SET snoozeUntil = :snoozeUntil WHERE id = :id")
suspend fun updateSnoozeUntil(id: Long, snoozeUntil: Long)
```

### Fix 4: Optional - Create a Cleanup Helper Method

**File:** [TaskDao.kt](app/src/main/java/com/example/hometaskreminder/data/TaskDao.kt)

**Add this for more explicit control:**
```kotlin
@Query("UPDATE tasks SET snoozeUntil = 0 WHERE id = :id")
suspend fun clearSnoozeUntil(id: Long)
```

## Prevention Strategies

1. **Always reset temporary state fields** when transitioning between recurring cycles
2. **Use database queries that are atomic and complete** (set all fields that should change in one query)
3. **Add defensive cleanup** when reading stale snooze values
4. **Test recurring tasks with multiple snoozes** before completion to catch edge cases
5. **Consider a database migration** to ensure all existing tasks have `snoozeUntil = 0`

## Testing Recommendations

After applying fixes:
```
1. Create a daily recurring task at 21:00
2. Trigger notification, then snooze (15 min)
3. Wait for snooze to expire, snooze again (15 min)
4. Complete the task before snooze expires
5. Observe timing on subsequent days - should be exactly 21:00
6. Repeat with edge cases:
   - Snooze multiple times (3-5 times)
   - Complete while snoozed
   - Check database values between cycles
```
