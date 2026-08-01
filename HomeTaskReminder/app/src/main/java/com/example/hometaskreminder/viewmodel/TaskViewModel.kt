package io.hometaskreminder.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.hometaskreminder.data.Task
import io.hometaskreminder.data.TaskDatabase
import io.hometaskreminder.data.TaskRepository
import io.hometaskreminder.utils.AlarmScheduler
import io.hometaskreminder.utils.RecurringTaskUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TaskViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: TaskRepository
    val allTasks: Flow<List<Task>>

    // Error event channel for communicating errors to the UI
    private val _errorEvent = Channel<String>()
    val errorEvent: Flow<String> = _errorEvent.receiveAsFlow()

    init {
        val taskDao = TaskDatabase.getDatabase(application).taskDao()
        repository = TaskRepository(taskDao)
        allTasks = repository.allTasks
    }

    fun insertTask(task: Task, onComplete: ((Long) -> Unit)? = null) = viewModelScope.launch {
        val id = withContext(Dispatchers.IO) {
            repository.insert(task)
        }
        onComplete?.invoke(id)
    }

    fun updateTask(task: Task) = viewModelScope.launch {
        withContext(Dispatchers.IO) {
            repository.update(task)
        }
    }

    fun deleteTask(task: Task) = viewModelScope.launch {
        withContext(Dispatchers.IO) {
            repository.delete(task)
        }
    }

    suspend fun getTaskById(id: Long): Task? {
        return repository.getTaskById(id)
    }

    fun completeTask(id: Long) = viewModelScope.launch {
        try {
            withContext(Dispatchers.IO) {
                repository.completeTask(id)
            }
        } catch (e: Exception) {
            _errorEvent.send("Failed to complete task: ${e.message}")
            Log.e("TaskViewModel", "Error completing task $id", e)
        }
    }

    fun snoozeTask(id: Long, snoozeTime: Long) = viewModelScope.launch {
        withContext(Dispatchers.IO) {
            repository.snoozeTask(id, snoozeTime)
        }
    }

    fun completeTaskFromMainScreen(id: Long) = viewModelScope.launch {
        try {
            withContext(Dispatchers.IO) {
                val currentTime = System.currentTimeMillis()
                // Only update lastExecutedAt when clicking COMPLETE NOW on main screen
                // Do NOT recalculate next due date - it should remain unchanged
                repository.updateLastExecutedAt(id, currentTime)
                Log.d("TaskViewModel", "Task $id marked as executed from main screen, lastExecutedAt: $currentTime")
            }
        } catch (e: IllegalStateException) {
            _errorEvent.send("Database error marking task as executed: ${e.message}")
            Log.e("TaskViewModel", "Database error marking task as executed", e)
        } catch (e: Exception) {
            _errorEvent.send("Unexpected error marking task as executed: ${e.message}")
            Log.e("TaskViewModel", "Unexpected error marking task as executed", e)
        }
    }

    fun executeRecurringTask(id: Long) = viewModelScope.launch {
        try {
            withContext(Dispatchers.IO) {
                val task = repository.getTaskById(id) ?: return@withContext
                val currentTime = System.currentTimeMillis()
                
                // Calculate the next due date from the current scheduled occurrence.
                // This ensures the first execute-now confirmation advances the task on the
                // same pass instead of relying on a stale or previously executed timestamp.
                val baseDate = task.dueDate
                val nextDueDate = RecurringTaskUtils.calculateNextDueDate(
                    baseDate,
                    task.recurringFrequency,
                    task.recurringUnit,
                    task.recurringEndDate
                )
                
                if (nextDueDate != null) {
                    // Update task with next occurrence when completing from notification
                    repository.updateRecurringTaskNextOccurrence(id, nextDueDate, currentTime)
                    
                    // Create updated task object with new dueDate without re-reading from DB.
                    // This avoids race condition where getTaskById() would read before write is committed.
                    // We already have the task and the new dueDate, so we can create an updated copy.
                    val updatedTask = task.copy(
                        dueDate = nextDueDate,
                        lastExecutedAt = currentTime,
                        lastNotified = 0,
                        snoozeUntil = 0
                    )
                    AlarmScheduler.scheduleTaskNotification(getApplication(), updatedTask)
                    Log.d("TaskViewModel", "Task $id updated with next occurrence from notification: $nextDueDate, lastExecutedAt: $currentTime")
                } else {
                    // End date reached, just update last executed time
                    repository.updateLastExecutedAt(id, currentTime)
                    Log.d("TaskViewModel", "Task $id recurring end date reached, lastExecutedAt: $currentTime")
                }
            }
        } catch (e: IllegalStateException) {
            _errorEvent.send("Database error executing recurring task: ${e.message}")
            Log.e("TaskViewModel", "Database error executing recurring task", e)
        } catch (e: Exception) {
            _errorEvent.send("Unexpected error executing recurring task: ${e.message}")
            Log.e("TaskViewModel", "Unexpected error executing recurring task", e)
        }
    }
}
