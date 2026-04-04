package io.hometaskreminder.data

import kotlinx.coroutines.flow.Flow

open class TaskRepository(private val taskDao: TaskDao) {
    val allTasks: Flow<List<Task>> = taskDao.getAllTasks()

    open suspend fun insert(task: Task): Long {
        return taskDao.insert(task)
    }

    open suspend fun update(task: Task) {
        taskDao.update(task)
    }

    open suspend fun delete(task: Task) {
        taskDao.delete(task)
    }

    open suspend fun getTaskById(id: Long): Task? {
        return taskDao.getTaskById(id)
    }

    open suspend fun getUpcomingTasks(currentTime: Long, yesterdayTime: Long): List<Task> {
        return taskDao.getUpcomingTasks(currentTime, yesterdayTime)
    }

    open suspend fun getTasksToNotify(dueTime: Long, currentTime: Long): List<Task> {
        return taskDao.getTasksToNotify(dueTime, currentTime)
    }

    open suspend fun completeTask(id: Long) {
        taskDao.completeTask(id, System.currentTimeMillis())
    }

    open suspend fun snoozeTask(id: Long, snoozeTime: Long) {
        taskDao.snoozeTask(id, snoozeTime)
    }

    open suspend fun updateSnoozeUntil(id: Long, snoozeUntil: Long) {
        taskDao.updateSnoozeUntil(id, snoozeUntil)
    }

    open suspend fun clearSnoozeUntil(id: Long) {
        taskDao.clearSnoozeUntil(id)
    }

    open suspend fun updateLastExecutedAt(id: Long, executedTime: Long) {
        taskDao.updateLastExecutedAt(id, executedTime)
    }

    open suspend fun updateRecurringTaskNextOccurrence(id: Long, nextDueDate: Long, executedTime: Long) {
        taskDao.updateRecurringTaskNextOccurrence(id, nextDueDate, executedTime)
    }
}
