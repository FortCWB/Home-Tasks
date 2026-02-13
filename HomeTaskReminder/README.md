# Home Task Reminder - Android App

A modern, user-friendly Android application for managing and receiving reminders about home maintenance tasks.

## Features

- ✅ **Add Tasks**: Create home maintenance tasks with descriptions
- 📅 **Flexible Scheduling**: 
  - One-time tasks with specific dates
  - Recurring tasks (daily, weekly, monthly, yearly)
  - Set start date and optional end date
  - Run indefinitely option for recurring tasks
- 📝 **Task Management**:
  - View all tasks in a beautiful list
  - Edit existing tasks
  - Delete tasks
  - Mark tasks as complete
- 🔔 **Notifications**:
  - Receive reminders when tasks are due
  - Snooze notifications for 15 minutes
- 🎨 **Modern UI**:
  - Material Design 3 components
  - Pleasing green color scheme
  - Intuitive navigation

## Technology Stack

- **Language**: Kotlin
- **Architecture**: MVVM (Model-View-ViewModel)
- **Database**: Room (SQLite)
- **Background Tasks**: WorkManager
- **UI**: AndroidX with Material Components
- **Async**: Coroutines & Flow

## Installation

### Prerequisites
- Android Studio (latest version)
- Android SDK 26 or higher
- Gradle 8.0+

### Building

1. Clone the repository:
   ```bash
   git clone <repository-url>
   ```

2. Open in Android Studio

3. Sync Gradle files

4. Build and run on an emulator or physical device

## Project Structure

```
app/
├── src/main/java/com/example/hometaskreminder/
│   ├── MainActivity.kt              # Main activity with task list
│   ├── ui/
│   │   ├── AddTaskActivity.kt       # Add new task screen
│   │   ├── EditTaskActivity.kt      # Edit existing task
│   │   └── TaskAdapter.kt           # RecyclerView adapter
│   ├── data/
│   │   ├── Task.kt                  # Data model
│   │   ├── TaskDao.kt               # Database access
│   │   ├── TaskDatabase.kt          # Room database
│   │   └── TaskRepository.kt        # Data layer abstraction
│   ├── viewmodel/
│   │   └── TaskViewModel.kt         # ViewModel for UI layer
│   ├── worker/
│   │   ├── TaskCheckWorker.kt       # Background task for notifications
│   │   └── TaskNotificationReceiver.kt
│   └── utils/
│       ├── DateTimeUtils.kt         # Date/time utilities
│       └── NotificationUtils.kt     # Notification management
└── src/main/res/
    ├── layout/                       # XML layouts
    ├── values/                       # Colors, strings, styles
    ├── drawable/                     # Icons
    └── menu/                         # Menu resources
```

## Usage

### Adding a Task
1. Tap the **+** button to create a new task
2. Enter task title and optional description
3. Select the due date
4. (Optional) Enable recurring and set frequency
5. Tap Save

### Managing Tasks
- **Edit**: Tap the edit icon on any task
- **Delete**: Tap the delete icon to remove a task
- **Complete**: Mark tasks as done with the Complete button
- **Snooze**: Postpone notifications by 15 minutes

### Notifications
- Get notified when tasks are due
- Dismiss or snooze notifications
- Tapping a notification opens the app

## Future Enhancements

- [ ] Task priorities
- [ ] Custom snooze durations
- [ ] Recurring task pattern options (every nth month, etc.)
- [ ] Backup and sync to cloud
- [ ] Dark mode enhancements
- [ ] Task categories/tags
- [ ] Statistics and completion tracking

## Permissions

The app requires the following permissions:
- `POST_NOTIFICATIONS`: For sending task reminders
- `SCHEDULE_EXACT_ALARM`: For precise task scheduling

## License

MIT License - feel free to use and modify for personal or commercial projects.

## Support

For issues, feature requests, or suggestions, please open an issue in the repository.

---

**Version**: 1.0  
**Last Updated**: February 2026
