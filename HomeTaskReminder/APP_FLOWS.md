# Home Task Reminder - Application Flow & Diagrams

## 📊 Main App Flow Diagram

```
┌─────────────────────────────────────────────────────────────────┐
│                    TASK REMINDER APP FLOW                        │
└─────────────────────────────────────────────────────────────────┘

                          APP START
                             ↓
                    TaskReminderApp.onCreate()
                             ↓
              ┌──────────────────────────────┐
              │ Initialize Components:       │
              │ • Notification Channels      │
              │ • WorkManager Periodic Job   │
              │ • Database Connection        │
              └──────────────────────────────┘
                             ↓
                    MainActivity Loaded
                             ↓
              ┌──────────────────────────────┐
              │ Display Task List (Empty)    │
              │ From Room Database           │
              └──────────────────────────────┘
                             ↓
              ┌──────────────────────────────┐
              │ Background Jobs Running:     │
              │ • WorkManager every 15 min   │
              │ • Tasks checked for due date │
              │ • Notifications sent         │
              └──────────────────────────────┘
```

## 🔄 Task Creation Flow

```
┌──────────────────────────────────────────┐
│ User taps FAB (+) button                 │
└──────────────────────────────────────────┘
         ↓
┌──────────────────────────────────────────┐
│ AddTaskActivity opens                    │
│ • Empty form displayed                   │
│ • DatePicker ready                       │
└──────────────────────────────────────────┘
         ↓
┌──────────────────────────────────────────┐
│ User enters task details:                │
│ • Title (required)                       │
│ • Description (optional)                 │
│ • Due Date (via DatePicker)              │
└──────────────────────────────────────────┘
         ↓
┌──────────────────────────────────────────┐
│ User optionally enables recurring        │
│ • Checks "Make recurring" checkbox       │
│ • Sets frequency (1-12)                  │
│ • Selects unit (D/W/M/Y)                 │
│ • Chooses end date or indefinite         │
└──────────────────────────────────────────┘
         ↓
┌──────────────────────────────────────────┐
│ User clicks SAVE button                  │
└──────────────────────────────────────────┘
         ↓
┌──────────────────────────────────────────┐
│ Data Validation in Activity              │
│ • Title not empty? ✓                     │
│ • Valid dates? ✓                         │
└──────────────────────────────────────────┘
         ↓
┌──────────────────────────────────────────┐
│ TaskViewModel.insertTask(task)           │
│ (coroutine scope)                        │
└──────────────────────────────────────────┘
         ↓
┌──────────────────────────────────────────┐
│ TaskRepository.insert(task)              │
│ (repository pattern)                     │
└──────────────────────────────────────────┘
         ↓
┌──────────────────────────────────────────┐
│ TaskDao.insert(task)                     │
│ (DAO handles DB operations)              │
└──────────────────────────────────────────┘
         ↓
┌──────────────────────────────────────────┐
│ Room Database                            │
│ • Inserts Task entity into SQLite        │
│ • Auto-generates ID                      │
│ • Returns insertion result                │
└──────────────────────────────────────────┘
         ↓
┌──────────────────────────────────────────┐
│ Update UI Observable (Flow)              │
│ • Database emits new list                │
│ • MainActivity receives update           │
│ • RecyclerView refreshes                 │
└──────────────────────────────────────────┘
         ↓
┌──────────────────────────────────────────┐
│ AddTaskActivity finishes                 │
│ Returns to MainActivity                  │
│ New task visible in list!                │
└──────────────────────────────────────────┘
```

## 🔔 Notification Flow

```
┌──────────────────────────────────────────┐
│ Task Created with due date               │
│ Example: 2026-02-13 10:00 AM            │
└──────────────────────────────────────────┘
         ↓
┌──────────────────────────────────────────┐
│ WorkManager Periodic Job triggered       │
│ Every 15 minutes                         │
└──────────────────────────────────────────┘
         ↓
┌──────────────────────────────────────────┐
│ TaskCheckWorker.doWork() runs            │
│ (Background coroutine)                   │
└──────────────────────────────────────────┘
         ↓
┌──────────────────────────────────────────┐
│ Query database:                          │
│ SELECT * FROM tasks WHERE:               │
│ • dueDate <= currentTime                 │
│ • snoozeUntil <= currentTime             │
│ • isCompleted = false                    │
└──────────────────────────────────────────┘
         ↓
┌──────────────────────────────────────────┐
│ Found matching tasks?                    │
├──────────────┬──────────────────────────┤
│     YES      │         NO               │
└──────┬───────┴──────────────────────────┘
       ↓                        ↓
  ┌────────────┐        ┌──────────────┐
  │ For each   │        │ Quit job     │
  │ found task │        │ Retry later  │
  └────┬───────┘        └──────────────┘
       ↓
  ┌──────────────────────────────────────┐
  │ Call NotificationUtils.showNotif()   │
  └──────────────────────────────────────┘
       ↓
  ┌──────────────────────────────────────┐
  │ Create notification:                 │
  │ • Title: Task name                   │
  │ • Message: Description               │
  │ • Channel: "Task Reminders"          │
  │ • Icon: ic_notification              │
  │ • Priority: HIGH                     │
  └──────────────────────────────────────┘
       ↓
  ┌──────────────────────────────────────┐
  │ Send to NotificationManager          │
  └──────────────────────────────────────┘
       ↓
  ┌──────────────────────────────────────┐
  │ System notifies user:                │
  │ • Heads-up notification (if active)  │
  │ • Lock screen notification           │
  │ • Status bar icon                    │
  └──────────────────────────────────────┘
       ↓
  ┌──────────────────────────────────────┐
  │ User interaction:                    │
  ├────────────┬────────────┬────────────┤
  │  TAP       │  SNOOZE    │  DISMISS   │
  └────┬───────┴────┬───────┴────┬───────┘
       ↓            ↓            ↓
    Opens app   Postpone 15 min  Nothing
       ↓            ↓            ↓
    MainActivity  snoozeTask()   (logged)
                 in ViewModel
```

## 📱 Recurring Task Calculation Flow

```
┌─────────────────────────────────────────┐
│ User creates recurring task:            │
│ • Title: "HVAC Filter Change"          │
│ • Start: 2026-02-13                    │
│ • Frequency: 3                         │
│ • Unit: MONTHS                         │
│ • End: 2027-02-13 (optional)           │
└────────────────────────┬────────────────┘
                         ↓
        ┌────────────────────────────────┐
        │ Task saved:                    │
        │ • dueDate: 2026-02-13          │
        │ • isRecurring: true            │
        │ • recurringFrequency: 3        │
        │ • recurringUnit: "MONTHS"      │
        │ • recurringEndDate: 2027-02-13 │
        └────────────┬───────────────────┘
                     ↓
        ┌────────────────────────────────┐
        │ Task #1 Due: Feb 13, 2026      │
        │ -> User completes task         │
        │ -> markComplete() called        │
        └────────────┬───────────────────┘
                     ↓
        ┌────────────────────────────────┐
        │ RecurringTaskUtils.calculate   │
        │ NextDueDate():                 │
        │                                │
        │ Input:                         │
        │ • Current date: 2026-02-13     │
        │ • Frequency: 3                 │
        │ • Unit: MONTHS                 │
        │ • End date: 2027-02-13         │
        │                                │
        │ Calculation:                   │
        │ 2026-02-13 + 3 MONTHS          │
        │ = 2026-05-13                   │
        │                                │
        │ Check end date:                │
        │ 2026-05-13 <= 2027-02-13 ✓     │
        │ (within bounds)                │
        │                                │
        │ Output:                        │
        │ Next due date: 2026-05-13      │
        └────────────┬───────────────────┘
                     ↓
        ┌────────────────────────────────┐
        │ Task #2 Created:               │
        │ • dueDate: 2026-05-13          │
        │ • All recurrence settings same │
        │ • isCompleted: false           │
        │ • Now shows on task list       │
        └────────────┬───────────────────┘
                     ↓
        ┌────────────────────────────────┐
        │ Cycle repeats:                 │
        │ • 2026-05-13 (complete)        │
        │ • 2026-08-13 (create next)     │
        │ • 2026-11-13 (create next)     │
        │ • 2027-02-13 (create next)     │
        │ • 2027-05-13 (END DATE!        │
        │   ...stopped here)             │
        └────────────────────────────────┘
```

## 🎯 Edit Task Flow

```
     User taps Edit icon on task
              ↓
     EditTaskActivity.onCreate()
              ↓
     Load task data from ViewModel
     await task.getTaskById(id)
              ↓
     Populate all form fields with
     existing task data:
     • Title field prefilled
     • Description prefilled
     • Date button updated
     • Recurring checkbox checked
     • Frequency spinner set
     • Unit spinner set
     • End date button updated
              ↓
     User modifies fields
     (same form as add task)
              ↓
     User clicks SAVE
              ↓
     Validate data
              ↓
     Create updated Task object
     with original ID
              ↓
     viewModel.updateTask(task)
              ↓
     TaskRepository.update(task)
              ↓
     TaskDao.update(task)
              ↓
     Room updates existing row
     in database
              ↓
     Flow emits updated list
              ↓
     MainActivity RV updates
              ↓
     Back to MainActivity
     with changes visible
```

## ✅ Complete Task Flow

```
     User taps "Complete" button
              ↓
     Button click listener triggered
              ↓
     completeTask(task.id) method
     called in MainActivity
              ↓
     viewModel.completeTask(id)
              ↓
     Repository passes to DAO
              ↓
     UPDATE tasks SET isCompleted = 1
     WHERE id = :id
              ↓
     Database updated
              ↓
     Flow emits new list
     (same task, isCompleted = true)
              ↓
     TaskAdapter refreshes item
              ↓
     Visual changes on task card:
     • Text becomes strike-through
     • Complete button disabled
     • "Completed" text shown
```

## 🔄 Data Update Pattern

```
┌────────────────────────────────────────┐
│ USER ACTION (Add/Edit/Delete)         │
└──────────────┬───────────────────────┘
               ↓
    ┌──────────────────────────┐
    │ Activity/Fragment        │
    │ (UI Layer)               │
    └──────────┬───────────────┘
               ↓ calls method
    ┌──────────────────────────┐
    │ ViewModel                │
    │ (manages state)          │
    │ viewModelScope.launch    │
    └──────────┬───────────────┘
               ↓ launches coroutine
    ┌──────────────────────────┐
    │ Repository               │
    │ (abstracts data source)  │
    └──────────┬───────────────┘
               ↓ calls suspend fun
    ┌──────────────────────────┐
    │ DAO                      │
    │ (database access)        │
    └──────────┬───────────────┘
               ↓ executes SQL
    ┌──────────────────────────┐
    │ Room Database            │
    │ (SQLite)                 │
    └──────────┬───────────────┘
               ↓
    ┌──────────────────────────┐
    │ Emit changes via Flow    │
    └──────────┬───────────────┘
               ↓ collect changes
    ┌──────────────────────────┐
    │ Activity observes Flow   │
    │ lifecycleScope.launch    │
    └──────────┬───────────────┘
               ↓
    ┌──────────────────────────┐
    │ Update UI                │
    │ • Adapter.submitList()   │
    │ • RecyclerView redraws   │
    │ • DiffUtil calculates    │
    │   differences            │
    │ • Animate changes        │
    └──────────────────────────┘
```

## 📊 Database Schema

```
┌───────────────────────────────────────┐
│          TASKS TABLE                   │
├───────────────────────────────────────┤
│ id (PK) ......................... INT  │
│ title (NOT NULL) ........... VARCHAR  │
│ description ................. VARCHAR  │
│ dueDate (NOT NULL) .......... LONG    │
│ isRecurring ................. BOOL    │
│ recurringFrequency ........... INT    │
│ recurringUnit ............. VARCHAR   │
│ recurringEndDate ............ LONG    │
│ isCompleted ................. BOOL    │
│ createdAt ................... LONG    │
│ lastNotified ................ LONG    │
│ snoozeUntil ................. LONG    │
├───────────────────────────────────────┤
│ Indices:                               │
│ • dueDate (optimized for queries)     │
│ • isCompleted (filter queries)        │
└───────────────────────────────────────┘
```

---

This document provides visual representations of how the app works internally. Use these diagrams as reference when understanding or extending the application.
