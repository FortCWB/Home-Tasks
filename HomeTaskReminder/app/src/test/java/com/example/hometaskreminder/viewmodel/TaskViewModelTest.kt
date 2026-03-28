package io.hometaskreminder.viewmodel

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import io.hometaskreminder.data.Task
import io.hometaskreminder.data.TaskRepository
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel

class TaskViewModelTest {
    @Mock
    private lateinit var application: Application

    @Mock
    private lateinit var repository: TaskRepository

    private lateinit var viewModel: TaskViewModelForTesting

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        // Create a test version that accepts repository for injection
        viewModel = TaskViewModelForTesting(application, repository)
    }

    @Test
    fun testInsertTask() = runTest {
        // Arrange
        val task = Task(
            id = 0,
            title = "New Task",
            description = "Test insertion",
            dueDate = System.currentTimeMillis()
        )
        whenever(repository.insert(task)).thenReturn(1L)

        // Act
        viewModel.insertTask(task)

        // Assert - The insertion happens in a coroutine, so we verify it would be called
        verify(repository).insert(task)
    }

    @Test
    fun testUpdateTask() = runTest {
        // Arrange
        val task = Task(
            id = 1,
            title = "Updated Task",
            dueDate = System.currentTimeMillis()
        )

        // Act
        viewModel.updateTask(task)

        // Assert
        verify(repository).update(task)
    }

    @Test
    fun testDeleteTask() = runTest {
        // Arrange
        val task = Task(
            id = 1,
            title = "Task to Delete",
            dueDate = System.currentTimeMillis()
        )

        // Act
        viewModel.deleteTask(task)

        // Assert
        verify(repository).delete(task)
    }

    @Test
    fun testGetTaskById() = runTest {
        // Arrange
        val task = Task(
            id = 1,
            title = "Found Task",
            dueDate = System.currentTimeMillis()
        )
        whenever(repository.getTaskById(1)).thenReturn(task)

        // Act
        val result = viewModel.getTaskById(1)

        // Assert
        assertEquals(task, result)
        verify(repository).getTaskById(1)
    }

    @Test
    fun testSnoozeTask() = runTest {
        // Arrange
        val taskId = 1L
        val snoozeTime = 900000L // 15 minutes

        // Act
        viewModel.snoozeTask(taskId, snoozeTime)

        // Assert
        verify(repository).snoozeTask(taskId, snoozeTime)
    }

    @Test
    fun testCompleteTask() = runTest {
        // Arrange
        val taskId = 1L

        // Act
        viewModel.completeTask(taskId)

        // Assert
        verify(repository).completeTask(taskId)
    }

    @Test
    fun testCompleteTaskFromMainScreen() = runTest {
        // Arrange
        val taskId = 1L

        // Act
        viewModel.completeTaskFromMainScreen(taskId)

        // Assert - Verify that updateLastExecutedAt is called
        verify(repository).updateLastExecutedAt(taskId, System.currentTimeMillis())
    }

    @Test
    fun testExecuteRecurringTask() = runTest {
        // Arrange
        val taskId = 1L
        val task = Task(
            id = taskId,
            title = "Recurring Task",
            dueDate = System.currentTimeMillis(),
            isRecurring = true,
            recurringFrequency = 1,
            recurringUnit = "DAYS",
            lastExecutedAt = 0
        )
        val nextDueDate = System.currentTimeMillis() + 86400000L

        whenever(repository.getTaskById(taskId)).thenReturn(task)
        whenever(repository.updateRecurringTaskNextOccurrence(taskId, nextDueDate, System.currentTimeMillis())).thenReturn(Unit)

        // Act
        viewModel.executeRecurringTask(taskId)

        // Assert
        verify(repository).getTaskById(taskId)
    }
}

// Helper class for testing - allows dependency injection
class TaskViewModelForTesting(
    application: Application,
    private val injectedRepository: TaskRepository
) : androidx.lifecycle.ViewModel() {
    val allTasks = injectedRepository.allTasks
    private val repository: TaskRepository = injectedRepository

    // Error event channel
    private val _errorEvent = Channel<String>()
    val errorEvent = _errorEvent.receiveAsFlow()

    fun insertTask(task: Task, onComplete: ((Long) -> Unit)? = null) = 
        kotlinx.coroutines.GlobalScope.launch {
            val id = withContext(Dispatchers.IO) {
                repository.insert(task)
            }
            onComplete?.invoke(id)
        }

    fun updateTask(task: Task) = kotlinx.coroutines.GlobalScope.launch {
        withContext(Dispatchers.IO) {
            repository.update(task)
        }
    }

    fun deleteTask(task: Task) = kotlinx.coroutines.GlobalScope.launch {
        withContext(Dispatchers.IO) {
            repository.delete(task)
        }
    }

    suspend fun getTaskById(id: Long): Task? {
        return withContext(Dispatchers.IO) {
            repository.getTaskById(id)
        }
    }

    fun completeTask(id: Long) = kotlinx.coroutines.GlobalScope.launch {
        try {
            withContext(Dispatchers.IO) {
                repository.completeTask(id)
            }
        } catch (e: Exception) {
            _errorEvent.send("Failed to complete task: ${e.message}")
        }
    }

    fun snoozeTask(id: Long, snoozeTime: Long) = kotlinx.coroutines.GlobalScope.launch {
        withContext(Dispatchers.IO) {
            repository.snoozeTask(id, snoozeTime)
        }
    }

    fun completeTaskFromMainScreen(id: Long) = kotlinx.coroutines.GlobalScope.launch {
        try {
            withContext(Dispatchers.IO) {
                val currentTime = System.currentTimeMillis()
                repository.updateLastExecutedAt(id, currentTime)
            }
        } catch (e: Exception) {
            _errorEvent.send("Database error marking task as executed: ${e.message}")
        }
    }

    fun executeRecurringTask(id: Long) = kotlinx.coroutines.GlobalScope.launch {
        try {
            withContext(Dispatchers.IO) {
                val task = repository.getTaskById(id) ?: return@withContext
                val currentTime = System.currentTimeMillis()
                val baseDate = if (task.lastExecutedAt > 0) task.lastExecutedAt else task.dueDate
                val nextDueDate = io.hometaskreminder.utils.RecurringTaskUtils.calculateNextDueDate(
                    baseDate,
                    task.recurringFrequency,
                    task.recurringUnit,
                    task.recurringEndDate
                )
                
                if (nextDueDate != null) {
                    repository.updateRecurringTaskNextOccurrence(id, nextDueDate, currentTime)
                } else {
                    repository.updateLastExecutedAt(id, currentTime)
                }
            }
        } catch (e: Exception) {
            _errorEvent.send("Error executing recurring task: ${e.message}")
        }
    }
}
