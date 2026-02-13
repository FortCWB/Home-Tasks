# Project Structure - Home Task Reminder

## Complete Directory Tree

```
HomeTaskReminder/
├── .gitignore                           # Git ignore patterns
├── .idea/
│   └── misc.xml                         # IDE configuration
├── build.gradle                         # Root build configuration
├── gradle.properties                    # Gradle properties
├── settings.gradle                      # Gradle settings
├── local.properties.example             # Example local properties
├── README.md                            # Main documentation
├── QUICK_START.md                       # Quick start guide
├── ARCHITECTURE.md                      # Architecture documentation
└── app/
    ├── build.gradle                     # App-level build configuration
    ├── proguard-rules.pro               # ProGuard rules
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml      # App manifest with permissions
        │   ├── java/com/example/hometaskreminder/
        │   │   ├── MainActivity.kt      # Main activity with task list
        │   │   ├── TaskReminderApp.kt   # Application class
        │   │   ├── data/
        │   │   │   ├── Task.kt          # Task entity model
        │   │   │   ├── TaskDao.kt       # Database access object
        │   │   │   ├── TaskDatabase.kt  # Room database
        │   │   │   └── TaskRepository.kt # Data repository layer
        │   │   ├── ui/
        │   │   │   ├── AddTaskActivity.kt    # Add task screen
        │   │   │   ├── EditTaskActivity.kt   # Edit task screen
        │   │   │   └── TaskAdapter.kt        # RecyclerView adapter
        │   │   ├── viewmodel/
        │   │   │   └── TaskViewModel.kt      # UI state management
        │   │   ├── worker/
        │   │   │   ├── TaskCheckWorker.kt    # Background notification check
        │   │   │   └── TaskNotificationReceiver.kt # Boot receiver
        │   │   └── utils/
        │   │       ├── DateTimeUtils.kt      # Date/time helpers
        │   │       ├── NotificationUtils.kt  # Notification helpers
        │   │       └── RecurringTaskUtils.kt # Recurring task logic
        │   └── res/
        │       ├── layout/
        │       │   ├── activity_main.xml         # Main screen layout
        │       │   ├── activity_add_task.xml     # Add task screen layout
        │       │   ├── activity_edit_task.xml    # Edit task screen layout
        │       │   └── item_task.xml             # Task list item layout
        │       ├── values/
        │       │   ├── colors.xml                # Color definitions
        │       │   ├── strings.xml               # String resources
        │       │   ├── themes.xml                # Theme definitions
        │       │   ├── arrays.xml                # Array resources
        │       │   └── styles.xml                # Style definitions
        │       ├── drawable/
        │       │   ├── edit_text_background.xml  # EditText styling
        │       │   ├── container_background.xml  # Container styling
        │       │   ├── ic_add.xml                # Add icon
        │       │   ├── ic_edit.xml               # Edit icon
        │       │   ├── ic_delete.xml             # Delete icon
        │       │   ├── ic_check.xml              # Check icon
        │       │   ├── ic_notification.xml       # Notification icon
        │       │   └── ic_app.xml                # App launcher icon
        │       ├── menu/
        │       │   └── menu_main.xml             # Main menu
        │       └── xml/
        │           └── preferences.xml           # Preferences (future)
        ├── test/
        │   └── java/com/example/hometaskreminder/
        │       └── utils/
        │           ├── DateTimeUtilsTest.kt      # Date utility tests
        │           └── RecurringTaskUtilsTest.kt # Recurring logic tests
        └── androidTest/
            └── java/com/example/hometaskreminder/
                └── [Instrumentation tests]
```

## File Categories

### Core Application Files
- `TaskReminderApp.kt` - Application entry point, initializes services
- `MainActivity.kt` - Main screen showing task list

### Activities (UI Screens)
- `AddTaskActivity.kt` - Screen for creating new tasks
- `EditTaskActivity.kt` - Screen for modifying existing tasks

### Data Layer
- `Task.kt` - Data model with Room annotations
- `TaskDao.kt` - Database queries
- `TaskDatabase.kt` - Room database instance
- `TaskRepository.kt` - Abstraction layer for data access

### UI Components
- `TaskAdapter.kt` - RecyclerView adapter for displaying tasks
- Various layout files (`.xml`) - UI definitions

### Business Logic
- `TaskViewModel.kt` - Manages UI state and operations
- `DateTimeUtils.kt` - Date/time conversions and utilities
- `NotificationUtils.kt` - Notification creation and management
- `RecurringTaskUtils.kt` - Recurring task calculations

### Background Processing
- `TaskCheckWorker.kt` - WorkManager job that checks for due tasks
- `TaskNotificationReceiver.kt` - Receiver for boot completion

### Resources
- `colors.xml` - Color palette (green theme)
- `strings.xml` - Text strings for UI
- `themes.xml` - Application theme definition
- `styles.xml` - Component-specific styles
- `arrays.xml` - Array resources for spinners
- Drawable files - Vector icons for UI elements

### Configuration
- `build.gradle` - Dependency management
- `AndroidManifest.xml` - App permissions and components
- `gradle.properties` - Build properties

### Documentation
- `README.md` - Comprehensive project documentation
- `QUICK_START.md` - User guide for basic usage
- `ARCHITECTURE.md` - Technical architecture details

### Tests
- Test files in `test/` - Unit tests
- Test files in `androidTest/` - Instrumentation tests

## Key Features by File

### Task Management
- **Create**: `AddTaskActivity` → `TaskViewModel.insertTask()` → `TaskRepository` → `Room`
- **Read**: `TaskViewModel.allTasks` → `Room.Flow` → `MainUI`
- **Update**: `EditTaskActivity` → `TaskViewModel.updateTask()` → `Room`
- **Delete**: Task card → `TaskViewModel.deleteTask()` → `Room`

### Scheduling
- **One-time**: Set dueDate in Task entity
- **Recurring**: Use `isRecurring`, `recurringFrequency`, `recurringUnit`, `recurringEndDate`
- **Calculation**: `RecurringTaskUtils.calculateNextDueDate()`

### Notifications
- **Checking**: `TaskCheckWorker` runs every 15 minutes via `WorkManager`
- **Sending**: `NotificationUtils.showNotification()`
- **Snoozing**: `TaskViewModel.snoozeTask()` updates `snoozeUntil`
- **Completing**: `TaskViewModel.completeTask()` sets `isCompleted = true`

## Dependencies (from build.gradle)

### Core Android
- androidx.core:core-ktx
- androidx.appcompat:appcompat
- com.google.android.material:material (Material Components 3)
- androidx.constraintlayout:constraintlayout

### Architecture
- androidx.lifecycle:lifecycle-viewmodel-ktx
- androidx.lifecycle:lifecycle-runtime-ktx
- androidx.activity:activity-ktx
- androidx.fragment:fragment-ktx

### Database
- androidx.room:room-runtime
- androidx.room:room-ktx

### Background Jobs
- androidx.work:work-runtime-ktx

### Async
- org.jetbrains.kotlinx:kotlinx-coroutines-core
- org.jetbrains.kotlinx:kotlinx-coroutines-android

### UI
- androidx.recyclerview:recyclerview
- androidx.navigation:navigation-fragment-ktx
- androidx.navigation:navigation-ui-ktx

## Quick Navigation Guide

**Want to...** → **Go to file:**
- Add a new screen → Create new Activity in `ui/`
- Add a database field → Modify `Task.kt` and `TaskDao.kt`
- Change colors → Edit `colors.xml`
- Add UI strings → Edit `strings.xml`
- Modify task list appearance → Edit `item_task.xml`
- Change notification behavior → Edit `NotificationUtils.kt`
- Adjust recurring logic → Edit `RecurringTaskUtils.kt`
- Add app icon → Replace `ic_app.xml` in `drawable/`

## Total File Count

- **Kotlin Source Files**: 15
- **XML Layout Files**: 4
- **XML Resource Files**: 7
- **XML Drawable Files**: 8
- **Documentation Files**: 3
- **Configuration Files**: 5
- **Test Files**: 2
- **Total**: ~44 files

---

**Generated**: February 13, 2026
