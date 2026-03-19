package io.hometaskreminder.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import io.hometaskreminder.R
import io.hometaskreminder.data.Task
import io.hometaskreminder.utils.DateTimeUtils
import io.hometaskreminder.utils.RecurringTaskUtils

class TaskAdapter(
    private val onTaskClick: (Task) -> Unit,
    private val onTaskDelete: (Task) -> Unit,
    private val onTaskComplete: (Task) -> Unit
) : ListAdapter<Task, TaskAdapter.TaskViewHolder>(TaskDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val itemView = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_task, parent, false)
        return TaskViewHolder(itemView, onTaskClick, onTaskDelete, onTaskComplete)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class TaskViewHolder(
        itemView: View,
        private val onTaskClick: (Task) -> Unit,
        private val onTaskDelete: (Task) -> Unit,
        private val onTaskComplete: (Task) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {
        private val titleTextView: TextView = itemView.findViewById(R.id.taskTitle)
        private val descriptionTextView: TextView = itemView.findViewById(R.id.taskDescription)
        private val dateTextView: TextView = itemView.findViewById(R.id.taskDate)
        private val createdTextView: TextView = itemView.findViewById(R.id.taskCreated)
        private val lastExecutedTextView: TextView = itemView.findViewById(R.id.taskLastExecuted)
        private val nextPlannedTextView: TextView = itemView.findViewById(R.id.taskNextPlanned)
        private val recurringTextView: TextView = itemView.findViewById(R.id.taskRecurring)
        private val editButton: ImageButton = itemView.findViewById(R.id.editButton)
        private val deleteButton: ImageButton = itemView.findViewById(R.id.deleteButton)
        private val completeButton: Button = itemView.findViewById(R.id.completeButton)

        fun bind(task: Task) {
            titleTextView.text = task.title
            titleTextView.paint.isStrikeThruText = task.isCompleted

            descriptionTextView.text = task.description
            descriptionTextView.visibility = if (task.description.isEmpty()) View.GONE else View.VISIBLE

            if (task.isRecurring) {
                // Hide the main date for recurring tasks
                dateTextView.visibility = View.GONE

                // Show created date for recurring tasks
                createdTextView.text = "Created: ${DateTimeUtils.formatDate(task.createdAt)}"
                createdTextView.visibility = View.VISIBLE

                // Show last execution time if available for recurring tasks
                if (task.lastExecutedAt > 0) {
                    lastExecutedTextView.text = "Last executed: ${DateTimeUtils.formatDateTime(task.lastExecutedAt)}"
                } else {
                    lastExecutedTextView.text = "Last executed: Not run yet"
                }
                lastExecutedTextView.visibility = View.VISIBLE

                // Show next planned occurrence - use dueDate directly as it's already the next occurrence
                // Calculate the actual notification time by adding notificationTime to the due date
                val notificationTimeMs = task.dueDate + (task.notificationTime * 60 * 1000L)
                nextPlannedTextView.text = "Next planned: ${DateTimeUtils.formatDateTime(notificationTimeMs)}"
                nextPlannedTextView.visibility = View.VISIBLE

                recurringTextView.text = "Recurring: Every ${task.recurringFrequency} ${task.recurringUnit.lowercase()}"
                recurringTextView.visibility = View.VISIBLE
            } else {
                // Show created date for non-recurring tasks
                createdTextView.text = "Created: ${DateTimeUtils.formatDate(task.createdAt)}"
                createdTextView.visibility = View.VISIBLE

                // Show planned/completed date for non-recurring tasks
                if (task.isCompleted && task.lastExecutedAt > 0) {
                    dateTextView.text = "Completed at: ${DateTimeUtils.formatDateTime(task.lastExecutedAt)}"
                } else {
                    // Calculate the notification time by adding notificationTime to the due date
                    val notificationTimeMs = task.dueDate + (task.notificationTime * 60 * 1000L)
                    dateTextView.text = "Scheduled: ${DateTimeUtils.formatDateTime(notificationTimeMs)}"
                }
                dateTextView.visibility = View.VISIBLE

                // Hide other info for non-recurring tasks
                lastExecutedTextView.visibility = View.GONE
                nextPlannedTextView.visibility = View.GONE

                recurringTextView.text = "Recurring: One-time task"
                recurringTextView.visibility = View.VISIBLE
            }

            itemView.setOnClickListener {
                onTaskClick(task)
            }

            editButton.setOnClickListener {
                onTaskClick(task)
            }

            deleteButton.setOnClickListener {
                onTaskDelete(task)
            }

            completeButton.setOnClickListener {
                onTaskComplete(task)
            }

            // For recurring tasks, button is always enabled
            // For non-recurring tasks, disable if completed
            if (task.isRecurring) {
                completeButton.isEnabled = true
                completeButton.text = "Complete Now"
                completeButton.alpha = 1.0f
            } else {
                completeButton.isEnabled = !task.isCompleted
                completeButton.text = if (task.isCompleted) "Completed" else "Complete"
                completeButton.alpha = if (task.isCompleted) 0.5f else 1.0f
            }
        }
    }

    class TaskDiffCallback : DiffUtil.ItemCallback<Task>() {
        override fun areItemsTheSame(oldItem: Task, newItem: Task) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Task, newItem: Task) = oldItem == newItem
    }
}
