package io.hometaskreminder.data

import kotlinx.coroutines.flow.Flow

class TaskRepository(private val taskDao: TaskDao) {
    val allTasks: Flow<List<Task>> = taskDao.getAllTasks()

    suspend fun insert(task: Task): Long {
        return taskDao.insert(task)
    }

    suspend fun update(task: Task) {
        taskDao.update(task)
    }

    suspend fun delete(task: Task) {
        taskDao.delete(task)
    }

    suspend fun getTaskById(id: Long): Task? {
        return taskDao.getTaskById(id)
    }

    suspend fun getUpcomingTasks(currentTime: Long, yesterdayTime: Long): List<Task> {
        return taskDao.getUpcomingTasks(currentTime, yesterdayTime)
    }

    suspend fun getTasksToNotify(dueTime: Long, currentTime: Long): List<Task> {
        return taskDao.getTasksToNotify(dueTime, currentTime)
    }

    suspend fun completeTask(id: Long) {
        taskDao.completeTask(id, System.currentTimeMillis())
    }

    suspend fun snoozeTask(id: Long, snoozeTime: Long) {
        taskDao.snoozeTask(id, snoozeTime)
    }

    suspend fun updateSnoozeUntil(id: Long, snoozeUntil: Long) {
        taskDao.updateSnoozeUntil(id, snoozeUntil)
    }

    suspend fun clearSnoozeUntil(id: Long) {
        taskDao.clearSnoozeUntil(id)
    }

    suspend fun updateLastExecutedAt(id: Long, executedTime: Long) {
        taskDao.updateLastExecutedAt(id, executedTime)
    }

    suspend fun updateRecurringTaskNextOccurrence(id: Long, nextDueDate: Long, executedTime: Long) {
        taskDao.updateRecurringTaskNextOccurrence(id, nextDueDate, executedTime)
    }
}
