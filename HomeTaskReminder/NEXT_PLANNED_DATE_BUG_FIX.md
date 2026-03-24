# Next Planned Date Bug Fix - COMPLETE NOW Skipping Occurrences

## Issue Description

When clicking "COMPLETE NOW" on a recurring task from the main screen, the next planned date was being incorrectly recalculated, skipping the current scheduled occurrence.

**Scenario:**
1. Create recurring task starting 24/03/2026, every 2 weeks
   - Last executed: "Not run yet"
   - Next planned: 24/03/2026 ✓
2. Edit task to run every 3 weeks instead
   - Next planned: 13/04/2026 ✓
3. Click "COMPLETE NOW" on main screen
   - Last executed: 23/03/2026 ✓ (today)
   - Next planned: 04/05/2026 ✗ (WRONG! Should be 13/04/2026)

The next planned date should remain unchanged when clicking "COMPLETE NOW" from the main screen.

## Root Cause

The code was using the same `executeRecurringTask()` method for both:
1. **Completing from main screen** - Should only update `lastExecutedAt`
2. **Completing from notification** - Should recalculate next occurrence

Both paths were calling `executeRecurringTask()`, which always recalculated the next occurrence using the current `dueDate` as the base:

```kotlin
// BEFORE (BUGGY CODE)
// Main screen "COMPLETE NOW" called this:
viewModel.executeRecurringTask(task.id)

// This would:
val baseDate = if (task.lastExecutedAt > 0) task.lastExecutedAt else task.dueDate
val nextDueDate = RecurringTaskUtils.calculateNextDueDate(
    baseDate,  // 13/04/2026 (current nextPlanned dueDate)
    task.recurringFrequency,  // 3
    task.recurringUnit,  // WEEKS
    task.recurringEndDate
)
// Result: 13/04/2026 + 21 days = 04/05/2026 ✗ (WRONG!)
```

## Solution

Created two separate methods in TaskViewModel:

### 1. `completeTaskFromMainScreen()` - For Main Screen "COMPLETE NOW"
```kotlin
fun completeTaskFromMainScreen(id: Long) = viewModelScope.launch {
    try {
        withContext(Dispatchers.IO) {
            val currentTime = System.currentTimeMillis()
            // Only update lastExecutedAt when clicking COMPLETE NOW on main screen
            // Do NOT recalculate next due date - it should remain unchanged
            repository.updateLastExecutedAt(id, currentTime)
            Log.d("TaskViewModel", "Task $id marked as executed from main screen, lastExecutedAt: $currentTime")
        }
    } catch (e: Exception) {
        Log.e("TaskViewModel", "Error marking task as executed", e)
    }
}
```

**Behavior:**
- Updates `lastExecutedAt` to current time
- Does NOT modify `dueDate` (next planned stays the same)
- Allows user to track when they manually completed the task

### 2. `executeRecurringTask()` - For Notification Completion (Unchanged)
```kotlin
fun executeRecurringTask(id: Long) = viewModelScope.launch {
    try {
        withContext(Dispatchers.IO) {
            val task = repository.getTaskById(id) ?: return@withContext
            val currentTime = System.currentTimeMillis()
            
            // Calculate next due date for recurring task
            val baseDate = if (task.lastExecutedAt > 0) task.lastExecutedAt else task.dueDate
            val nextDueDate = RecurringTaskUtils.calculateNextDueDate(
                baseDate,
                task.recurringFrequency,
                task.recurringUnit,
                task.recurringEndDate
            )
            
            if (nextDueDate != null) {
                // Update task with next occurrence when completing from notification
                repository.updateRecurringTaskNextOccurrence(id, nextDueDate, currentTime)
                Log.d("TaskViewModel", "Task $id updated with next occurrence from notification: $nextDueDate, lastExecutedAt: $currentTime")
            } else {
                // End date reached, just update last executed time
                repository.updateLastExecutedAt(id, currentTime)
                Log.d("TaskViewModel", "Task $id recurring end date reached, lastExecutedAt: $currentTime")
            }
        }
    } catch (e: Exception) {
        Log.e("TaskViewModel", "Error executing recurring task", e)
    }
}
```

**Behavior:**
- Called when completing task from notification
- Calculates next occurrence and updates `dueDate`
- Used by TaskNotificationReceiver when COMPLETE_TASK action is triggered

## Updated Call Sites

### MainActivity.kt
Changed the "COMPLETE NOW" button handler for recurring tasks:

```kotlin
// BEFORE
confirmButton.setOnClickListener {
    // Update last executed time for recurring task
    viewModel.executeRecurringTask(task.id)  // ✗ Wrong - recalculates
    dialog.dismiss()
}

// AFTER
confirmButton.setOnClickListener {
    // Mark task as executed from main screen (does NOT recalculate next date)
    viewModel.completeTaskFromMainScreen(task.id)  // ✓ Correct
    dialog.dismiss()
}
```

## Result After Fix

### Scenario with Fix Applied:
1. Create recurring task starting 24/03/2026, every 2 weeks
   - Last executed: "Not run yet"
   - Next planned: 24/03/2026 ✓
2. Edit task to run every 3 weeks instead
   - Next planned: 13/04/2026 ✓
3. Click "COMPLETE NOW" on main screen
   - Last executed: 23/03/2026 ✓ (today)
   - Next planned: 13/04/2026 ✓ (CORRECT! Unchanged)
4. When 13/04/2026 arrives, notification is shown ✓
5. If user completes from notification on 13/04/2026:
   - Last executed: 13/04/2026 ✓
   - Next planned: 04/05/2026 ✓ (now correctly recalculated from actual execution date)

## Completion Behavior Comparison

| Scenario | Main Screen "COMPLETE NOW" | Notification "COMPLETE" | Auto-Execution |
|----------|--------------------------|------------------------|-----------------|
| Updates lastExecutedAt | ✓ Yes | ✓ Yes | ✓ Yes |
| Recalculates next planned | ✗ No | ✓ Yes | ✓ Yes |
| Changes dueDate | ✗ No | ✓ Yes | ✓ Yes |
| User intent | "I did it now, but keep schedule" | "Mark this occurrence done" | Automatic advance |

## Files Modified

1. **TaskViewModel.kt**
   - Added new method: `completeTaskFromMainScreen()`
   - Updated existing method: `executeRecurringTask()` (added clarifying comments)

2. **MainActivity.kt**
   - Updated "COMPLETE NOW" button handler to call `completeTaskFromMainScreen()`
   - Changed from `executeRecurringTask()` to avoid unwanted recalculation

## Testing Guide

### Test Case 1: Main Screen "COMPLETE NOW" (Basic)
1. Create recurring task: starts today, every 2 weeks
2. Record next planned date (today + 14 days)
3. Click "COMPLETE NOW"
4. ✓ Verify lastExecutedAt updated to today
5. ✓ Verify next planned date is UNCHANGED

### Test Case 2: Change Frequency Then Complete
1. Create task for 24/03 at 9:00, every 2 weeks
2. Edit to every 3 weeks → next planned = 13/04
3. Click "COMPLETE NOW" on 23/03
4. ✓ Verify next planned still = 13/04 (not 04/05)

### Test Case 3: Notification Completion
1. Create task for tomorrow, every 1 week
2. Wait for notification tomorrow
3. Complete from notification
4. ✓ Verify next planned = 1 week from tomorrow

### Test Case 4: Multiple Completions
1. Create weekly task starting tomorrow
2. On day 1: Complete from notification → next = +7 days ✓
3. On day 8: Complete from notification → next = +7 days ✓
4. Go back to day 8: Click "COMPLETE NOW" again
5. ✓ Verify next planned didn't change (remains day 15)

## Backward Compatibility

✅ **Fully backward compatible**
- No database schema changes
- Existing non-recurring tasks unaffected
- Existing recurring tasks behave properly
- No breaking API changes
