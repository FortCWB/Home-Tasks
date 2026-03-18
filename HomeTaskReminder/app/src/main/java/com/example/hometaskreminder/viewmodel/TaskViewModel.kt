package io.hometaskreminder.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.hometaskreminder.data.Task
import io.hometaskreminder.data.TaskDatabase
import io.hometaskreminder.data.TaskRepository
import io.hometaskreminder.utils.RecurringTaskUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class TaskViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: TaskRepository
    val allTasks: Flow<List<Task>>

    init {
        val taskDao = TaskDatabase.getDatabase(application).taskDao()
        repository = TaskRepository(taskDao)
        allTasks = repository.allTasks
    }

    fun insertTask(task: Task, onComplete: ((Long) -> Unit)? = null) = viewModelScope.launch {
        val id = repository.insert(task)
        onComplete?.invoke(id)
    }

    fun updateTask(task: Task) = viewModelScope.launch {
        repository.update(task)
    }

    fun deleteTask(task: Task) = viewModelScope.launch {
        repository.delete(task)
    }

    suspend fun getTaskById(id: Long): Task? {
        return repository.getTaskById(id)
    }

    fun completeTask(id: Long) = viewModelScope.launch {
        repository.completeTask(id)
    }

    fun snoozeTask(id: Long, snoozeTime: Long) = viewModelScope.launch {
        repository.snoozeTask(id, snoozeTime)
    }

    fun executeRecurringTask(id: Long) = viewModelScope.launch {
        try {
            val task = repository.getTaskById(id) ?: return@launch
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
                // Update task with next occurrence and reset lastNotified for new notification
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
}
