# Recurring Task Notification Issues - Fixed

## Issues Found

### 1. **Primary Issue: Missing Next Occurrence Calculation**
When a recurring task was executed/marked as complete, the system only updated `lastExecutedAt` timestamp but **did not update the `dueDate` to the next occurrence**. This caused the TaskCheckWorker to skip the task on subsequent days.

**Before:**
```
Day 1 (Feb 13): Task notified ✓, marked complete → lastExecutedAt = Feb 13
Day 2 (Feb 14): TaskCheckWorker checks → taskLocalDate (Feb 13) < currentLocalDate (Feb 14) → SKIP
Day 3 (Feb 15): Same issue → SKIP
Result: Task never notifies again ❌
```

**After:**
```
Day 1 (Feb 13): Task notified ✓, marked complete → dueDate = Feb 14, lastNotified = 0
Day 2 (Feb 14): TaskCheckWorker checks → taskLocalDate (Feb 14) == currentLocalDate (Feb 14) → NOTIFY ✓
Day 3 (Feb 14): TaskCheckWorker checks → taskLocalDate (Feb 15) (updated), lastNotified = 0 → NOTIFY at correct time
```

### 2. **Issue: Reset of Notification Flag**
The `lastNotified` timestamp was not being cleared when updating to the next occurrence, which could prevent notifications on the new due date.

### 3. **Issue Affects All Recurring Frequencies**
The bug wasn't specific to 1-day recurrence - it affected **all recurring frequencies** (DAYS, WEEKS, MONTHS, YEARS) when using any frequency value (1, 2, 3, etc.).

## Root Cause Analysis

The issue was in the task completion flow:

1. **TaskCheckWorker** properly notified tasks
2. **TaskNotificationReceiver** (when marking complete) or **MainActivity** (when executing) only called:
   ```kotlin
   repository.updateLastExecutedAt(id, System.currentTimeMillis())
   ```
3. This update did NOT calculate or set the next due date
4. The task's `dueDate` remained at the original date
5. On the next check, the task was skipped due to the past-date check

## Fixes Applied

### Fix 1: TaskDao.kt
Added a new method to update recurring task to its next occurrence:
```kotlin
@Query("UPDATE tasks SET dueDate = :nextDueDate, lastNotified = 0, lastExecutedAt = :executedTime WHERE id = :id")
suspend fun updateRecurringTaskNextOccurrence(id: Long, nextDueDate: Long, executedTime: Long)
```

**What it does:**
- Updates `dueDate` to the next occurrence
- Resets `lastNotified` to 0 (allows notification on new date)
- Records the execution time

### Fix 2: TaskRepository.kt
Added delegating method:
```kotlin
suspend fun updateRecurringTaskNextOccurrence(id: Long, nextDueDate: Long, executedTime: Long) {
    taskDao.updateRecurringTaskNextOccurrence(id, nextDueDate, executedTime)
}
```

### Fix 3: TaskViewModel.kt
Enhanced `executeRecurringTask()` to calculate and update next occurrence:
```kotlin
fun executeRecurringTask(id: Long) = viewModelScope.launch {
    try {
        val task = repository.getTaskById(id) ?: return@launch
        val currentTime = System.currentTimeMillis()
        
        // Calculate next due date using RecurringTaskUtils
        val nextDueDate = RecurringTaskUtils.calculateNextDueDate(
            task.dueDate,
            task.recurringFrequency,
            task.recurringUnit,
            task.recurringEndDate
        )
        
        if (nextDueDate != null) {
            // Update with next occurrence and reset lastNotified
            repository.updateRecurringTaskNextOccurrence(id, nextDueDate, currentTime)
            Log.d("TaskViewModel", "Task $id updated with next occurrence: $nextDueDate")
        } else {
            // End date reached, just update last executed time
            repository.updateLastExecutedAt(id, currentTime)
            Log.d("TaskViewModel", "Task $id recurring end date reached")
        }
    } catch (e: Exception) {
        Log.e("TaskViewModel", "Error executing recurring task", e)
    }
}
```

### Fix 4: TaskNotificationReceiver.kt
Updated the COMPLETE_TASK action handler to use the same logic:
```kotlin
if (task.isRecurring) {
    // For recurring tasks, calculate next occurrence
    val currentTime = System.currentTimeMillis()
    val nextDueDate = RecurringTaskUtils.calculateNextDueDate(
        task.dueDate,
        task.recurringFrequency,
        task.recurringUnit,
        task.recurringEndDate
    )
    
    if (nextDueDate != null) {
        // Update task with next occurrence and reset lastNotified
        database.taskDao().updateRecurringTaskNextOccurrence(taskId, nextDueDate, currentTime)
        Log.d("TaskNotificationReceiver", "Task $taskId updated with next occurrence: $nextDueDate")
    } else {
        // End date reached
        database.taskDao().updateLastExecutedAt(taskId, currentTime)
        Log.d("TaskNotificationReceiver", "Task $taskId recurring end date reached")
    }
}
```

## Affected Frequencies

The fixes address recurring tasks with **all frequency units:**
- ✅ **DAYS** (1, 2, 3, etc.) - Primary issue reported
- ✅ **WEEKS** (1, 2, 3, etc.)
- ✅ **MONTHS** (1, 2, 3, etc.)
- ✅ **YEARS** (1, 2, 3, etc.)

## Edge Cases Handled

### 1. **End Date Reached**
When a recurring task's next occurrence would exceed the `recurringEndDate`:
```kotlin
if (nextDueDate != null) {
    // Normal: update to next occurrence
} else {
    // End date reached: just record execution, don't create new occurrence
    repository.updateLastExecutedAt(id, currentTime)
}
```

### 2. **Notification Timing**
The `lastNotified` field is properly reset to 0, ensuring:
- TaskCheckWorker will notify when the new due date arrives
- Notifications respect the individual task's `notificationTime` setting
- No duplicate notifications on the same due date

### 3. **Both Completion Paths**
Fixes apply when task is completed via:
- ✅ **Notification UI** (TaskNotificationReceiver)
- ✅ **Direct execution** (MainActivity/TaskViewModel)

## Testing Recommendations

Test the following scenarios to verify the fixes:

### Test 1: 1-Day Recurring Task (Original Bug Report)
1. Create task: "Daily task" → Every 1 day, indefinitely
2. Day 1: Verify notification arrives ✓
3. Complete the task ✓
4. Day 2: Verify notification arrives at the scheduled time ✓
5. Repeat for 5+ days to ensure pattern holds ✓

### Test 2: 2-Week Recurring Task
1. Create task for today
2. Complete it
3. Verify next notification in 14 days ✓

### Test 3: 3-Month Task with End Date
1. Create task: starts today, every 3 months, ends in 12 months
2. Complete occurrence 1 → next due: +3 months ✓
3. Complete occurrence 2 → next due: +3 months ✓
4. Complete occurrence 3 → next due: +3 months ✓
5. Complete occurrence 4 → next due: +3 months (equals end date)
6. Complete final occurrence → no new occurrence created ✓

### Test 4: Weekly Task
1. Create task: every 7 days
2. Complete multiple times
3. Verify weekly notifications continue indefinitely ✓

## Files Modified

1. **TaskDao.kt** - Added `updateRecurringTaskNextOccurrence()` method
2. **TaskRepository.kt** - Added delegating method
3. **TaskViewModel.kt** - Enhanced `executeRecurringTask()` logic
4. **TaskNotificationReceiver.kt** - Updated COMPLETE_TASK handler

## Backward Compatibility

✅ **Fully backward compatible** - no database schema changes or breaking API changes
- Existing tasks are unaffected
- New behavior only applies when executing recurring tasks
- All existing code paths continue to work
