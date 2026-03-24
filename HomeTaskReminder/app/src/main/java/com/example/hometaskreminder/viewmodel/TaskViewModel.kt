package io.hometaskreminder.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.hometaskreminder.data.Task
import io.hometaskreminder.data.TaskDatabase
import io.hometaskreminder.data.TaskRepository
import io.hometaskreminder.utils.RecurringTaskUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TaskViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: TaskRepository
    val allTasks: Flow<List<Task>>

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
        withContext(Dispatchers.IO) {
            repository.completeTask(id)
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
        } catch (e: Exception) {
            Log.e("TaskViewModel", "Error marking task as executed", e)
        }
    }

    fun executeRecurringTask(id: Long) = viewModelScope.launch {
        try {
            withContext(Dispatchers.IO) {
                val task = repository.getTaskById(id) ?: return@withContext
                val currentTime = System.currentTimeMillis()
                
                // Calculate next due date for recurring task
                // Use lastExecutedAt if available to avoid skipping occurrences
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
}
