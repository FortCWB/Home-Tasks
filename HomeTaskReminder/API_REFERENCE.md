# Home Task Reminder - API Reference & Developer Guide

## Public API Reference

### TaskViewModel

```kotlin
class TaskViewModel(application: Application) : AndroidViewModel(application)
```

#### Properties
```kotlin
val allTasks: Flow<List<Task>>  // Observable flow of all tasks
```

#### Methods

**Insert Task**
```kotlin
fun insertTask(task: Task) = viewModelScope.launch { ... }
// Adds a new task to database
// Returns immediately, inserts async
// Triggers allTasks flow update
```

**Update Task**
```kotlin
fun updateTask(task: Task) = viewModelScope.launch { ... }
// Updates existing task with same ID
// Modifies all fields from Task object
// Triggers allTasks flow update
```

**Delete Task**
```kotlin
fun deleteTask(task: Task) = viewModelScope.launch { ... }
// Removes task from database
// Task disappears from list immediately
// Cannot be undone (consider soft delete in future)
```

**Get Task by ID**
```kotlin
suspend fun getTaskById(id: Long): Task?
// Returns specific task or null
// Must call from coroutine
// Used in EditTaskActivity
```

**Complete Task**
```kotlin
fun completeTask(id: Long) = viewModelScope.launch { ... }
// Marks task as completed (isCompleted = true)
// Visual: strike-through text, disabled button
// Does not delete; keeps history
```

**Snooze Task**
```kotlin
fun snoozeTask(id: Long, snoozeTime: Long) = viewModelScope.launch { ... }
// Sets snoozeUntil timestamp
// Prevents notifications for 15 minutes
// snoozeTime = System.currentTimeMillis() + duration
```

### TaskRepository

```kotlin
class TaskRepository(private val taskDao: TaskDao)
```

#### Usage Pattern
```kotlin
// In ViewModel
private val repository: TaskRepository
val allTasks: Flow<List<Task>> = repository.allTasks

// All repository methods are suspend functions
// Must be called from coroutine scope
```

#### Methods
- `suspend fun insert(task: Task): Long` - Returns insertion ID
- `suspend fun update(task: Task): Unit` - Updates row
- `suspend fun delete(task: Task): Unit` - Removes row
- `suspend fun getTaskById(id: Long): Task?` - Get by ID
- `suspend fun getUpcomingTasks(...): List<Task>` - Filter upcoming
- `suspend fun getTasksToNotify(...): List<Task>` - Filter for notification
- `suspend fun completeTask(id: Long): Unit` - Mark complete
- `suspend fun snoozeTask(id: Long, snoozeTime: Long): Unit` - Add snooze

### DateTimeUtils

```kotlin
object DateTimeUtils
```

#### Methods

**Convert to milliseconds**
```kotlin
fun toMillis(year: Int, month: Int, dayOfMonth: Int): Long
// Returns milliseconds since epoch for midnight of that date
DateTimeUtils.toMillis(2026, 2, 13)  // -> 1739395200000L
```

**Convert from milliseconds**
```kotlin
fun toLocalDate(millis: Long): LocalDate
fun toLocalDateTime(millis: Long): LocalDateTime
```

**Format dates**
```kotlin
fun formatDate(millis: Long): String      // "13/02/2026"
fun formatDateTime(millis: Long): String  // "13/02/2026 10:30"
```

**Date predicates**
```kotlin
fun isToday(millis: Long): Boolean
fun isTomorrow(millis: Long): Boolean
fun isUpcoming(millis: Long): Boolean  // Within next 7 days
```

**Date arithmetic**
```kotlin
fun addRecurringDays(millis: Long, days: Int): Long
fun addRecurringMonths(millis: Long, months: Int): Long
fun getDaysFromNow(millis: Long): Int
```

### RecurringTaskUtils

```kotlin
object RecurringTaskUtils
```

#### Methods

**Calculate next due date**
```kotlin
fun calculateNextDueDate(
    currentDueDate: Long,
    frequency: Int,
    unit: String,                  // "DAYS", "WEEKS", "MONTHS", "YEARS"
    endDate: Long?                 // null = indefinite
): Long?
// Returns next occurrence timestamp
// Returns null if past end date
```

**Check if due for notification**
```kotlin
fun isDueForNotification(task: Task): Boolean
// True if: dueDate <= now AND snoozeUntil <= now AND not completed
```

**Get next occurrence**
```kotlin
fun getNextOccurrenceDate(task: Task): Long?
// Convenience method: calls calculateNextDueDate with task params
```

**Get human-readable description**
```kotlin
fun getRecurringDescription(frequency: Int, unit: String): String
// "Every 3 months"
// "Every 1 week"
```

### NotificationUtils

```kotlin
object NotificationUtils
```

#### Methods

**Create notification channel**
```kotlin
fun createNotificationChannel(context: Context)
// Call once in Application.onCreate()
// Required for Android 8+
```

**Show notification**
```kotlin
fun showNotification(
    context: Context,
    taskId: Long,           // Unique ID for notification
    title: String,          // Task title
    description: String     // Task description or message
)
// Creates and displays Material notification
// Auto-dismisses on tap
// Opens app when tapped
```

### Task Entity

```kotlin
@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val dueDate: Long,
    val isRecurring: Boolean = false,
    val recurringFrequency: Int = 0,
    val recurringUnit: String = "DAYS",
    val recurringEndDate: Long? = null,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val lastNotified: Long = 0,
    val snoozeUntil: Long = 0
)
```

#### Field Descriptions
| Field | Type | Description |
|-------|------|-------------|
| id | Long | Auto-generated primary key |
| title | String | Task name (required) |
| description | String | Optional details |
| dueDate | Long | When task is due (milliseconds) |
| isRecurring | Boolean | Is this a recurring task? |
| recurringFrequency | Int | Every N units (1-12) |
| recurringUnit | String | DAYS, WEEKS, MONTHS, or YEARS |
| recurringEndDate | Long? | When recurring ends (null = indefinite) |
| isCompleted | Boolean | Has task been completed? |
| createdAt | Long | When task was created |
| lastNotified | Long | Timestamp of last notification |
| snoozeUntil | Long | Don't notify until this time |

## Integration Examples

### Adding a New Activity

```kotlin
// 1. Create activity
class MyNewActivity : AppCompatActivity() {
    private val viewModel: TaskViewModel by viewModels()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_new)
        
        // 2. Access ViewModel
        lifecycleScope.launch {
            viewModel.allTasks.collect { tasks ->
                // Update UI with tasks
            }
        }
    }
}

// 3. Register in AndroidManifest.xml
<activity android:name=".ui.MyNewActivity" android:exported="false" />

// 4. Navigate from another activity
startActivity(Intent(this, MyNewActivity::class.java))
```

### Adding a Database Query

```kotlin
// In TaskDao.kt
@Query("SELECT * FROM tasks WHERE isCompleted = 0 ORDER BY dueDate ASC")
fun getIncompleteTasks(): Flow<List<Task>>

// In TaskRepository.kt
fun getIncompleteTasks(): Flow<List<Task>> = taskDao.getIncompleteTasks()

// In ViewModel.kt
private val incompleteTasks = repository.getIncompleteTasks()

// In Activity/Fragment
lifecycleScope.launch {
    viewModel.incompleteTasks.collect { tasks ->
        // Use tasks
    }
}
```

### Extending Task Model

```kotlin
// Add new field to Task.kt
@Entity(tableName = "tasks")
data class Task(
    // ... existing fields ...
    val priority: Int = 0,  // 0=Low, 1=Medium, 2=High, 3=Urgent
    val category: String = "General"
)

// Update database version in TaskDatabase.kt
@Database(entities = [Task::class], version = 2)  // Increment version

// Create migration if data exists
// Or delete and recreate database in development
```

### Creating a Background Job

```kotlin
// Create new Worker
class MyCustomWorker(context: Context, params: WorkerParameters) 
    : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        val database = TaskDatabase.getDatabase(applicationContext)
        // Do work...
        Result.success()
    } catch (e: Exception) {
        Result.retry()
    }
}

// Schedule in Application
val request = PeriodicWorkRequestBuilder<MyCustomWorker>(
    60, TimeUnit.MINUTES
).build()

WorkManager.getInstance(this).enqueueUniquePeriodicWork(
    "my_work",
    ExistingPeriodicWorkPolicy.KEEP,
    request
)
```

## Event Patterns

### Observing Flow in Activity

```kotlin
// Best practice for collecting
lifecycleScope.launch {
    viewModel.allTasks
        .flowWithLifecycle(lifecycle, Lifecycle.State.STARTED)
        .collect { tasks ->
            // Update UI
        }
}
// Automatically stops collecting when paused
```

### Coroutine Scope Usage

```kotlin
// ViewModel
fun insertTask(task: Task) = viewModelScope.launch {
    repository.insert(task)
}
// Auto-cancelled when ViewModel cleared

// Activity/Fragment
lifecycleScope.launch {
    // Auto-cancelled on destroy
}

// Custom scope
CoroutineScope(Dispatchers.Main + job).launch {
    // Don't forget to cancel!
    job.cancel()
}
```

## Resource Access

### Getting Application Context

```kotlin
// In ViewModel
class TaskViewModel(application: Application) : AndroidViewModel(application) {
    fun doSomething() {
        val context = getApplication<TaskReminderApp>()
        // Use context...
    }
}

// In Activity
val context = this
val context = applicationContext
```

### Accessing Resources

```kotlin
// Strings
getString(R.string.app_name)

// Colors
getColor(R.color.primary)

// Dimensions
resources.getDimension(R.dimen.spacing_large)

// Arrays
resources.getStringArray(R.array.frequency_options)
```

## Error Handling

### Database Errors

```kotlin
lifecycleScope.launch {
    try {
        val task = viewModel.getTaskById(taskId)
        if (task == null) {
            Toast.makeText(this, "Task not found", Toast.LENGTH_SHORT).show()
        }
    } catch (e: Exception) {
        Log.e("TaskActivity", "Error loading task", e)
        Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}
```

### Coroutine Cancellation

```kotlin
lifecycleScope.launch {
    try {
        val result = withTimeoutOrNull(5000L) {
            // Long operation
        }
        if (result == null) {
            // Timed out
        }
    } catch (e: CancellationException) {
        Log.d("Task", "Operation cancelled")
    }
}
```

## Debugging Tips

### Enable Logging

```kotlin
// In AppConfig.kt set:
object Debug {
    const val ENABLE_LOGGING = true
}

// In code:
if (Debug.ENABLE_LOGGING) {
    Log.d("TAG", "Debug message: $variable")
}
```

### Inspect Database

```kotlin
// In Android Studio:
View → Tool Windows → App Inspection
→ Select Device & App
→ Explore Database tab
```

### View WorkManager Status

```bash
# In Logcat, filter for "WM" tag
# Or check scheduled work:
./gradlew -Dorg.gradle.workers.max=1 build
```

## Performance Considerations

### Query Optimization
- Use indexed fields (dueDate, isCompleted)
- Avoid N+1 queries
- Use Paging for large lists (future)

### Memory Management
- ViewModels don't leak (tied to Activity lifecycle)
- Coroutines cancel with ViewModel
- RecyclerView uses DiffUtil efficiently

### Battery
- WorkManager batches jobs
- 15-minute intervals (adjust if needed)
- No frequent wake-ups

## Best Practices

1. **Always use suspend functions in coroutines**
   ```kotlin
   lifecycleScope.launch {
       taskViewModel.getTaskById(id)  // Runs on DefaultDispatcher
   }
   ```

2. **Collect Flow with proper lifecycle**
   ```kotlin
   lifecycleScope.launch {
       viewModel.allTasks.flowWithLifecycle(...).collect { ... }
   }
   ```

3. **Validate input before insert**
   ```kotlin
   if (title.isEmpty()) {
       titleField.error = "Title required"
       return
   }
   ```

4. **Handle null safely**
   ```kotlin
   val task = viewModel.getTaskById(id)
   task?.let { /* Use task */ } ?: run { /* Handle null */ }
   ```

5. **Use constants for magic numbers**
   ```kotlin
   const val SNOOZE_DURATION = 15 * 60 * 1000  // ms
   ```

---

**Last Updated**: February 13, 2026  
For more details, see ARCHITECTURE.md
