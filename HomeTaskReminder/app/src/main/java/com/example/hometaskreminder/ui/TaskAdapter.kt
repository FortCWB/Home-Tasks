package com.example.hometaskreminder.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.hometaskreminder.R
import com.example.hometaskreminder.data.Task
import com.example.hometaskreminder.utils.DateTimeUtils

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
                recurringTextView.text = "Every ${task.recurringFrequency} ${task.recurringUnit.lowercase()}"
                recurringTextView.visibility = View.VISIBLE
            } else {
                recurringTextView.visibility = View.GONE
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

            completeButton.isEnabled = !task.isCompleted
            completeButton.text = if (task.isCompleted) "Completed" else "Complete"
            completeButton.alpha = if (task.isCompleted) 0.5f else 1.0f
        }
    }

    class TaskDiffCallback : DiffUtil.ItemCallback<Task>() {
        override fun areItemsTheSame(oldItem: Task, newItem: Task) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Task, newItem: Task) = oldItem == newItem
    }
}
