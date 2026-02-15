package com.example.hometaskreminder.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDateTime

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val description: String = "",
    val dueDate: Long, // milliseconds since epoch
    val notificationTime: Int = 540, // minutes since midnight (0-1439), default 9:00 AM
    val isRecurring: Boolean = false,
    val recurringFrequency: Int = 0, // days, 0 means not recurring
    val recurringUnit: String = "DAYS", // DAYS, WEEKS, MONTHS, YEARS
    val recurringEndDate: Long? = null, // null means indefinite
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val lastNotified: Long = 0,
    val snoozeUntil: Long = 0,
    val lastExecutedAt: Long = 0 // timestamp of last execution for recurring tasks
)
