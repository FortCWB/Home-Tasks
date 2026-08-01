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
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.ArgumentCaptor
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

        // Assert - Verify that updateLastExecutedAt is called with any timestamp
        // (exact timestamp cannot be matched since it's captured inside the coroutine)
        verify(repository).updateLastExecutedAt(eq(taskId), any())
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
            recurringUnit = "Days",
            lastExecutedAt = 0
        )
        whenever(repository.getTaskById(taskId)).thenReturn(task)

        // Act
        viewModel.executeRecurringTask(taskId)

        // Assert - repository fetched to read task, then updateRecurringTaskNextOccurrence called
        verify(repository, org.mockito.Mockito.atLeastOnce()).getTaskById(taskId)
        verify(repository).updateRecurringTaskNextOccurrence(eq(taskId), any(), any())
    }

    @Test
    fun testExecuteRecurringTaskFetchesUpdatedTaskAfterUpdate() = runTest {
        // Arrange
        val taskId = 1L
        val task = Task(
            id = taskId,
            title = "Recurring Task",
            dueDate = System.currentTimeMillis(),
            isRecurring = true,
            recurringFrequency = 1,
            recurringUnit = "Days",
            lastExecutedAt = 0
        )
        whenever(repository.getTaskById(taskId)).thenReturn(task)

        // Act
        viewModel.executeRecurringTask(taskId)

        // Assert - getTaskById called twice: first to read the task, second to fetch the
        // updated task after DB write so the alarm can be scheduled for the next occurrence.
        verify(repository, org.mockito.Mockito.times(2)).getTaskById(taskId)
    }

    @Test
    fun testExecuteRecurringTaskUsesScheduledDueDateAsBaseForFirstExecution() = runTest {
        val taskId = 1L
        val scheduledDueDate = 1_700_000_000_000L
        val lastExecutedAt = scheduledDueDate + 86_400_000L
        val task = Task(
            id = taskId,
            title = "Recurring Task",
            dueDate = scheduledDueDate,
            isRecurring = true,
            recurringFrequency = 1,
            recurringUnit = "Days",
            lastExecutedAt = lastExecutedAt
        )
        whenever(repository.getTaskById(taskId)).thenReturn(task)

        viewModel.executeRecurringTask(taskId)

        val captor = ArgumentCaptor.forClass(Long::class.java)
        verify(repository).updateRecurringTaskNextOccurrence(eq(taskId), captor.capture(), any())
        assertEquals(scheduledDueDate + 86_400_000L, captor.value)
    }
}

// Helper class for testing - allows dependency injection
class TaskViewModelForTesting(
    application: Application,
    private val injectedRepository: TaskRepository
) : androidx.lifecycle.ViewModel() {
    val allTasks = injectedRepository.allTasks
    private val repository: TaskRepository = injectedRepository

    // Use Dispatchers.Unconfined so coroutines run eagerly (synchronously) in tests,
    // avoiding race conditions when verifying mock interactions.
    private val testScope = kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.Dispatchers.Unconfined + kotlinx.coroutines.SupervisorJob()
    )

    // Error event channel
    private val _errorEvent = Channel<String>()
    val errorEvent = _errorEvent.receiveAsFlow()

    fun insertTask(task: Task, onComplete: ((Long) -> Unit)? = null) =
        testScope.launch {
            val id = repository.insert(task)
            onComplete?.invoke(id)
        }

    fun updateTask(task: Task) = testScope.launch {
        repository.update(task)
    }

    fun deleteTask(task: Task) = testScope.launch {
        repository.delete(task)
    }

    suspend fun getTaskById(id: Long): Task? {
        return repository.getTaskById(id)
    }

    fun completeTask(id: Long) = testScope.launch {
        try {
            repository.completeTask(id)
        } catch (e: Exception) {
            _errorEvent.send("Failed to complete task: ${e.message}")
        }
    }

    fun snoozeTask(id: Long, snoozeTime: Long) = testScope.launch {
        repository.snoozeTask(id, snoozeTime)
    }

    fun completeTaskFromMainScreen(id: Long) = testScope.launch {
        try {
            val currentTime = System.currentTimeMillis()
            repository.updateLastExecutedAt(id, currentTime)
        } catch (e: Exception) {
            _errorEvent.send("Database error marking task as executed: ${e.message}")
        }
    }

    fun executeRecurringTask(id: Long) = testScope.launch {
        try {
            val task = repository.getTaskById(id) ?: return@launch
            val currentTime = System.currentTimeMillis()
            val baseDate = task.dueDate
            val nextDueDate = io.hometaskreminder.utils.RecurringTaskUtils.calculateNextDueDate(
                baseDate,
                task.recurringFrequency,
                task.recurringUnit,
                task.recurringEndDate
            )

            if (nextDueDate != null) {
                repository.updateRecurringTaskNextOccurrence(id, nextDueDate, currentTime)
                // Fetch updated task for alarm scheduling (mirroring production behavior)
                repository.getTaskById(id)
            } else {
                repository.updateLastExecutedAt(id, currentTime)
            }
        } catch (e: Exception) {
            _errorEvent.send("Error executing recurring task: ${e.message}")
        }
    }
}
