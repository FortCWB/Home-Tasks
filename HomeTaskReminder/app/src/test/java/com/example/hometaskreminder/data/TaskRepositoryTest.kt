package io.hometaskreminder.data

import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import kotlinx.coroutines.flow.flowOf

class TaskRepositoryTest {
    @Mock
    private lateinit var taskDao: TaskDao

    private lateinit var repository: TaskRepository

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        repository = TaskRepository(taskDao)
    }

    @Test
    fun testInsertTask() = runTest {
        // Arrange
        val task = Task(
            id = 0,
            title = "Test Task",
            description = "Test Description",
            dueDate = System.currentTimeMillis(),
            notificationTime = 540
        )
        whenever(taskDao.insert(task)).thenReturn(1L)

        // Act
        val result = repository.insert(task)

        // Assert
        assertEquals(1L, result)
        verify(taskDao).insert(task)
    }

    @Test
    fun testUpdateTask() = runTest {
        // Arrange
        val task = Task(
            id = 1,
            title = "Updated Task",
            description = "Updated Description",
            dueDate = System.currentTimeMillis()
        )

        // Act
        repository.update(task)

        // Assert
        verify(taskDao).update(task)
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
        repository.delete(task)

        // Assert
        verify(taskDao).delete(task)
    }

    @Test
    fun testGetTaskById() = runTest {
        // Arrange
        val task = Task(
            id = 1,
            title = "Found Task",
            dueDate = System.currentTimeMillis()
        )
        whenever(taskDao.getTaskById(1)).thenReturn(task)

        // Act
        val result = repository.getTaskById(1)

        // Assert
        assertEquals(task, result)
        verify(taskDao).getTaskById(1)
    }

    @Test
    fun testGetTaskByIdNotFound() = runTest {
        // Arrange
        whenever(taskDao.getTaskById(999)).thenReturn(null)

        // Act
        val result = repository.getTaskById(999)

        // Assert
        assertNull(result)
    }

    @Test
    fun testCompleteTask() = runTest {
        // Arrange
        val taskId = 1L
        val expectedTime = System.currentTimeMillis()

        // Act
        repository.completeTask(taskId)

        // Assert
        verify(taskDao).completeTask(taskId, expectedTime)
    }

    @Test
    fun testSnoozeTask() = runTest {
        // Arrange
        val taskId = 1L
        val snoozeTime = 900000L // 15 minutes

        // Act
        repository.snoozeTask(taskId, snoozeTime)

        // Assert
        verify(taskDao).snoozeTask(taskId, snoozeTime)
    }

    @Test
    fun testUpdateSnoozeUntil() = runTest {
        // Arrange
        val taskId = 1L
        val snoozeUntil = System.currentTimeMillis() + 900000L

        // Act
        repository.updateSnoozeUntil(taskId, snoozeUntil)

        // Assert
        verify(taskDao).updateSnoozeUntil(taskId, snoozeUntil)
    }

    @Test
    fun testClearSnoozeUntil() = runTest {
        // Arrange
        val taskId = 1L

        // Act
        repository.clearSnoozeUntil(taskId)

        // Assert
        verify(taskDao).clearSnoozeUntil(taskId)
    }

    @Test
    fun testUpdateLastExecutedAt() = runTest {
        // Arrange
        val taskId = 1L
        val executedTime = System.currentTimeMillis()

        // Act
        repository.updateLastExecutedAt(taskId, executedTime)

        // Assert
        verify(taskDao).updateLastExecutedAt(taskId, executedTime)
    }

    @Test
    fun testUpdateRecurringTaskNextOccurrence() = runTest {
        // Arrange
        val taskId = 1L
        val nextDueDate = System.currentTimeMillis() + 86400000L // 1 day from now
        val executedTime = System.currentTimeMillis()

        // Act
        repository.updateRecurringTaskNextOccurrence(taskId, nextDueDate, executedTime)

        // Assert
        verify(taskDao).updateRecurringTaskNextOccurrence(taskId, nextDueDate, executedTime)
    }

    @Test
    fun testGetUpcomingTasks() = runTest {
        // Arrange
        val currentTime = System.currentTimeMillis()
        val yesterdayTime = currentTime - 86400000L
        val tasks = listOf(
            Task(id = 1, title = "Task 1", dueDate = currentTime + 3600000L),
            Task(id = 2, title = "Task 2", dueDate = currentTime + 7200000L)
        )
        whenever(taskDao.getUpcomingTasks(currentTime, yesterdayTime)).thenReturn(tasks)

        // Act
        val result = repository.getUpcomingTasks(currentTime, yesterdayTime)

        // Assert
        assertEquals(2, result.size)
        assertEquals(tasks, result)
    }

    @Test
    fun testGetTasksToNotify() = runTest {
        // Arrange
        val dueTime = System.currentTimeMillis()
        val currentTime = System.currentTimeMillis() - 3600000L
        val tasks = listOf(
            Task(id = 1, title = "Notify Task 1", dueDate = dueTime),
            Task(id = 2, title = "Notify Task 2", dueDate = dueTime - 1800000L)
        )
        whenever(taskDao.getTasksToNotify(dueTime, currentTime)).thenReturn(tasks)

        // Act
        val result = repository.getTasksToNotify(dueTime, currentTime)

        // Assert
        assertEquals(2, result.size)
        assertEquals(tasks, result)
    }
}
