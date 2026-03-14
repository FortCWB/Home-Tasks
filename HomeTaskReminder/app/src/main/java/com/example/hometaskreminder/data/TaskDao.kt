package io.hometaskreminder.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Insert
    suspend fun insert(task: Task): Long

    @Update
    suspend fun update(task: Task)

    @Delete
    suspend fun delete(task: Task)

    @Query("SELECT * FROM tasks ORDER BY dueDate ASC")
    fun getAllTasks(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskById(id: Long): Task?

    @Query("SELECT * FROM tasks WHERE dueDate <= :currentTime AND dueDate > :yesterdayTime AND isCompleted = 0")
    suspend fun getUpcomingTasks(currentTime: Long, yesterdayTime: Long): List<Task>

    @Query("SELECT * FROM tasks WHERE dueDate <= :dueTime AND snoozeUntil <= :currentTime AND isCompleted = 0")
    suspend fun getTasksToNotify(dueTime: Long, currentTime: Long): List<Task>

    @Query("UPDATE tasks SET isCompleted = 1, lastExecutedAt = :currentTime WHERE id = :id")
    suspend fun completeTask(id: Long, currentTime: Long = System.currentTimeMillis())

    @Query("UPDATE tasks SET snoozeUntil = :snoozeTime WHERE id = :id")
    suspend fun snoozeTask(id: Long, snoozeTime: Long)

    @Query("UPDATE tasks SET snoozeUntil = :snoozeUntil WHERE id = :id")
    suspend fun updateSnoozeUntil(id: Long, snoozeUntil: Long)

    @Query("UPDATE tasks SET snoozeUntil = 0 WHERE id = :id")
    suspend fun clearSnoozeUntil(id: Long)

    @Query("UPDATE tasks SET lastNotified = :notifiedTime WHERE id = :id")
    suspend fun updateLastNotified(id: Long, notifiedTime: Long)

    @Query("UPDATE tasks SET lastExecutedAt = :executedTime WHERE id = :id")
    suspend fun updateLastExecutedAt(id: Long, executedTime: Long)

    @Query("UPDATE tasks SET dueDate = :nextDueDate, lastNotified = 0, lastExecutedAt = :executedTime, snoozeUntil = 0 WHERE id = :id")
    suspend fun updateRecurringTaskNextOccurrence(id: Long, nextDueDate: Long, executedTime: Long)
}
