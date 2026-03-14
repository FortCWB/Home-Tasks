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
        private val lastExecutedTextView: TextView = itemView.findViewById(R.id.taskLastExecuted)
        private val nextExecutionTextView: TextView = itemView.findViewById(R.id.taskNextExecution)
        private val recurringTextView: TextView = itemView.findViewById(R.id.taskRecurring)
        private val editButton: ImageButton = itemView.findViewById(R.id.editButton)
        private val deleteButton: ImageButton = itemView.findViewById(R.id.deleteButton)
        private val completeButton: Button = itemView.findViewById(R.id.completeButton)

        fun bind(task: Task) {
            titleTextView.text = task.title
            titleTextView.paint.isStrikeThruText = task.isCompleted

            descriptionTextView.text = task.description
            descriptionTextView.visibility = if (task.description.isEmpty()) View.GONE else View.VISIBLE

            dateTextView.text = DateTimeUtils.formatDate(task.dueDate)

            if (task.isRecurring) {
                // Show last execution time if available for recurring tasks
                if (task.lastExecutedAt > 0) {
                    lastExecutedTextView.text = "Last executed: ${DateTimeUtils.formatDateTime(task.lastExecutedAt)}"
                } else {
                    lastExecutedTextView.text = "Last executed: Not run yet"
                }
                lastExecutedTextView.visibility = View.VISIBLE

                // Show next planned execution for recurring tasks
                val nextExecution = RecurringTaskUtils.getNextOccurrenceDate(task)
                if (nextExecution != null) {
                    val nextExecutionWithTime = DateTimeUtils.applyNotificationTime(nextExecution, task.notificationTime)
                    nextExecutionTextView.text = "Next planned: ${DateTimeUtils.formatDateTime(nextExecutionWithTime)}"
                    nextExecutionTextView.visibility = View.VISIBLE
                } else {
                    nextExecutionTextView.visibility = View.GONE
                }

                recurringTextView.text = "Recurring: Every ${task.recurringFrequency} ${task.recurringUnit.lowercase()}"
                recurringTextView.visibility = View.VISIBLE
            } else {
                // Show completion time for non-recurring tasks if completed
                if (task.isCompleted && task.lastExecutedAt > 0) {
                    lastExecutedTextView.text = "Completed at: ${DateTimeUtils.formatDateTime(task.lastExecutedAt)}"
                    lastExecutedTextView.visibility = View.VISIBLE
                } else {
                    lastExecutedTextView.visibility = View.GONE
                }

                nextExecutionTextView.visibility = View.GONE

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
