# Home Task Reminder - Development Setup Guide

## Project Architecture

This project follows the **MVVM (Model-View-ViewModel)** architecture pattern with modern Android best practices.

```
┌─────────────────────────────────────────────────────┐
│                   UI Layer (View)                    │
│  Activities & Fragments (XML Layouts & Adapters)    │
└──────────────────┬──────────────────────────────────┘
                   │ Observes
┌──────────────────▼──────────────────────────────────┐
│              ViewModel Layer                         │
│  TaskViewModel (Manages UI State & Logic)           │
└──────────────────┬──────────────────────────────────┘
                   │ Uses
┌──────────────────▼──────────────────────────────────┐
│          Repository Layer (Data Abstraction)         │
│  TaskRepository (Abstracts data sources)            │
└──────────────────┬──────────────────────────────────┘
                   │ Accesses
┌──────────────────▼──────────────────────────────────┐
│          Data Layer (Local Database)                 │
│  Room Database (Task, TaskDao, TaskDatabase)        │
└─────────────────────────────────────────────────────┘
```

### Layer Responsibilities

**UI Layer**
- Displays tasks to users
- Handles user interactions
- Observes ViewModel state changes
- No direct database access

**ViewModel Layer**
- Manages UI state
- Handles lifecycle-aware operations
- Survives configuration changes
- Uses coroutines for async operations

**Repository Layer**
- Abstracts data source (local database)
- Single source of truth for data
- Provides Flow/Coroutines for reactive updates

**Data Layer**
- Room Database for persistence
- DAOs (Data Access Objects) for queries
- Entities (data models)

## Key Technologies

### Database - Room
- Type-safe SQLite wrapper
- Compile-time verification
- Coroutine & Flow support
- Auto-migration (future enhancement)

### Asynchronous Processing
- **Coroutines**: For database & UI operations
- **Flow**: For reactive data streams
- **WorkManager**: For background task checking

### UI Framework
- **Material Components 3**: Modern UI elements
- **AndroidX**: Latest libraries and APIs
- **RecyclerView**: Efficient list rendering

## File Organization

### Data Layer (`data/`)
```
data/
├── Task.kt              # Entity model
├── TaskDao.kt          # Database queries
├── TaskDatabase.kt     # Room database
└── TaskRepository.kt   # Data abstraction
```

### UI Layer (`ui/`)
```
ui/
├── AddTaskActivity.kt  # Add task screen
├── EditTaskActivity.kt # Edit task screen
└── TaskAdapter.kt      # RecyclerView adapter
```

### ViewModel Layer (`viewmodel/`)
```
viewmodel/
└── TaskViewModel.kt    # UI state management
```

### Utilities (`utils/`)
```
utils/
├── DateTimeUtils.kt       # Date/time helpers
├── NotificationUtils.kt   # Notification management
└── RecurringTaskUtils.kt  # Recurring logic
```

### Background Processing (`worker/`)
```
worker/
├── TaskCheckWorker.kt         # Periodic notification check
└── TaskNotificationReceiver.kt # Boot completion handler
```

### Resources (`res/`)
```
res/
├── layout/          # XML layouts for UI
├── values/          # Strings, colors, dimensions
├── drawable/        # Vector drawable icons
├── menu/            # Menu resources
└── xml/             # PreferenceScreen (future)
```

## Data Model

### Task Entity
```kotlin
@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,                          // Task name
    val description: String = "",               // Optional details
    val dueDate: Long,                          // When to do it (milliseconds)
    val isRecurring: Boolean = false,           // Is it recurring?
    val recurringFrequency: Int = 0,            // Every N units
    val recurringUnit: String = "DAYS",         // DAYS, WEEKS, MONTHS, YEARS
    val recurringEndDate: Long? = null,         // When to stop (null = indefinite)
    val isCompleted: Boolean = false,           // Task done?
    val createdAt: Long = System.currentTimeMillis(),
    val lastNotified: Long = 0,                 // Last notification timestamp
    val snoozeUntil: Long = 0                   // Snooze until timestamp
)
```

## Notification System

### How It Works
1. **WorkManager** schedules periodic checks every 15 minutes
2. **TaskCheckWorker** queries for due tasks
3. **NotificationUtils** creates and displays notifications
4. Users can **Snooze** (15 min postponement) or **Complete** tasks

### Notification Flow
```
TaskReminderApp.onCreate()
  └─> scheduleTaskChecker()
      └─> PeriodicWorkRequest (15 min interval)
          └─> TaskCheckWorker
              └─> Query database for due tasks
                  └─> NotificationUtils.showNotification()
```

## Recurring Task Logic

### How Recurring Tasks Work
1. User sets frequency (e.g., 3 months starting 2026-02-13)
2. System calculates next occurrence using `RecurringTaskUtils`
3. When task is completed, `calculateNextDueDate()` computes the next one
4. Optional end date prevents scheduling past the deadline

### Example
- Task: "Change HVAC filter"
- Starting: 2026-02-13
- Frequency: Every 3 months
- End date: 2027-02-13
- Occurrences: Feb 13, May 13, Aug 13, Nov 13 (then stops)

## Asynchronous Operations

### Coroutines Usage
```kotlin
// ViewModel uses viewModelScope
fun insertTask(task: Task) = viewModelScope.launch {
    repository.insert(task)
}

// Activities/Fragments use lifecycleScope
lifecycleScope.launch {
    viewModel.allTasks.collect { tasks ->
        taskAdapter.submitList(tasks)
    }
}
```

### Flow Usage
```kotlin
// Repository exposes Flow
val allTasks: Flow<List<Task>> = taskDao.getAllTasks()

// UI observes with collect
taskViewModel.allTasks.collect { tasks ->
    // Update UI
}
```

## Building & Running

### Prerequisites
- Android Studio Flamingo or newer
- Android SDK 26+ (API level 26)
- Gradle 8.0+
- Kotlin 1.9+

### Build Steps
1. Clone repository
2. Open in Android Studio
3. Android Studio will sync Gradle automatically
4. Click **Run** (Shift+F10) to build and run

### Gradle Build System
- **app/build.gradle** defines dependencies and build configuration
- Includes Room, WorkManager, Coroutines, Material Components
- Kotlin plugin with kapt (annotation processor)
- Data binding support for XML layouts

## Testing (Future Enhancement)

### Planned Tests
- Unit tests for DateTimeUtils, RecurringTaskUtils
- ViewModel tests with test doubles
- Database tests with Room Test Helpers
- Integration tests for notification flow

### Current Test Structure
```
androidTest/          # Instrumentation tests (device/emulator)
test/                 # Unit tests (JVM local)
```

## Future Enhancements

### Features
- [ ] Task priorities (low, medium, high, urgent)
- [ ] Task categories/tags
- [ ] Completion statistics and charts
- [ ] Cloud backup and sync
- [ ] Dark mode UI refinements
- [ ] Custom snooze durations
- [ ] Rich notifications with action buttons

### Technical
- [ ] Unit and integration tests
- [ ] View model state restoration
- [ ] Database migrations
- [ ] App widgets
- [ ] Notification sounds/vibrations customization
- [ ] Accessibility improvements

## Performance Considerations

### Database Optimization
- Indexed queries on dueDate for notifications
- Paging for large task lists (future)
- Efficient DAO operations

### Memory Management
- ViewModels survive config changes
- Proper coroutine cancellation
- RecyclerView with DiffUtil for efficient updates

### Battery Optimization
- 15-minute WorkManager interval (adjustable)
- Coalesced work requests to reduce wake-ups
- No long-running operations on main thread

## Debugging Tips

### Enable Logging
```kotlin
Log.d("TAG", "Debug message")
Log.e("TAG", "Error message", exception)
```

### Database Inspection
- Use Android Studio's Database Inspector
- Path: View > Tool Windows > Database Inspector
- Query and browse Room database in real-time

### Workflow Inspection
- Use Logcat to view WorkManager logs
- Tag filter: "WM"

## Code Style

### Kotlin Best Practices
- Use val over var when possible
- Extension functions for utilities
- Data classes for models
- Sealed classes for type-safe operations

### Naming Conventions
- Classes: PascalCase
- Functions/variables: camelCase
- Constants: UPPER_SNAKE_CASE
- Resources: lowercase_with_underscores

## Resources

### Documentation
- [Room Persistence Library](https://developer.android.com/training/data-storage/room)
- [WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager)
- [Kotlin Coroutines](https://kotlinlang.org/docs/coroutines-overview.html)
- [Material Design 3](https://m3.material.io/)

### Dependencies
- See `app/build.gradle` for full dependency list
- Latest versions as of Feb 2026

---

**Last Updated**: February 2026  
**Project Version**: 1.0
