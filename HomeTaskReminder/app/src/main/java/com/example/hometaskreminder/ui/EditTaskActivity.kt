package io.hometaskreminder.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import io.hometaskreminder.R
import io.hometaskreminder.data.Task
import io.hometaskreminder.utils.AlarmScheduler
import io.hometaskreminder.utils.DateTimeUtils
import io.hometaskreminder.utils.RecurringTaskUtils
import io.hometaskreminder.viewmodel.TaskViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

class EditTaskActivity : AppCompatActivity() {
    private val viewModel: TaskViewModel by viewModels()
    private lateinit var titleEditText: EditText
    private lateinit var descriptionEditText: EditText
    private lateinit var dateButton: Button
    private lateinit var timeButton: Button
    private lateinit var recurringCheckBox: CheckBox
    private lateinit var frequencySpinner: Spinner
    private lateinit var frequencyUnitSpinner: Spinner
    private lateinit var endDateButton: Button
    private lateinit var endDateContainer: LinearLayout
    private lateinit var indefiniteCheckBox: CheckBox
    private lateinit var recurringOptionsContainer: LinearLayout
    private lateinit var saveButton: Button
    private lateinit var deleteButton: Button
    private lateinit var cancelButton: Button

    private var taskId: Long = -1
    private var selectedDate: Long = System.currentTimeMillis()
    private var notificationTime: Int = 540 // minutes since midnight, default 9:00 AM
    private var selectedEndDate: Long? = null
    private var isRecurring = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_task)

        taskId = intent.getLongExtra("TASK_ID", -1)

        titleEditText = findViewById(R.id.titleEditText)
        descriptionEditText = findViewById(R.id.descriptionEditText)
        dateButton = findViewById(R.id.dateButton)
        timeButton = findViewById(R.id.timeButton)
        recurringCheckBox = findViewById(R.id.recurringCheckBox)
        frequencySpinner = findViewById(R.id.frequencySpinner)
        frequencyUnitSpinner = findViewById(R.id.frequencyUnitSpinner)
        endDateButton = findViewById(R.id.endDateButton)
        endDateContainer = findViewById(R.id.endDateContainer)
        indefiniteCheckBox = findViewById(R.id.indefiniteCheckBox)
        recurringOptionsContainer = findViewById(R.id.recurringOptionsContainer)
        saveButton = findViewById(R.id.saveButton)
        deleteButton = findViewById(R.id.deleteButton)
        cancelButton = findViewById(R.id.cancelButton)

        if (taskId != -1L) {
            lifecycleScope.launch {
                loadTask()
            }
        } else {
            Toast.makeText(this, "Error loading task", Toast.LENGTH_SHORT).show()
            finish()
        }

        dateButton.setOnClickListener { showDatePicker(true) }
        timeButton.setOnClickListener { showTimePicker() }
        endDateButton.setOnClickListener { showDatePicker(false) }

        recurringCheckBox.setOnCheckedChangeListener { _, isChecked ->
            isRecurring = isChecked
            recurringOptionsContainer.visibility = if (isChecked) LinearLayout.VISIBLE else LinearLayout.GONE
        }

        indefiniteCheckBox.setOnCheckedChangeListener { _, isChecked ->
            updateEndDateButtonState(isChecked)
            if (isChecked) {
                selectedEndDate = null
                endDateButton.text = getString(R.string.no_end_date)
            }
        }

        saveButton.setOnClickListener { saveTask() }
        deleteButton.setOnClickListener { deleteTask() }
        cancelButton.setOnClickListener { finish() }
    }

    private suspend fun loadTask() {
        val task = viewModel.getTaskById(taskId) ?: return
        selectedDate = task.dueDate
        notificationTime = task.notificationTime
        isRecurring = task.isRecurring
        selectedEndDate = task.recurringEndDate

        titleEditText.setText(task.title)
        descriptionEditText.setText(task.description)
        updateDateButtonText()
        updateTimeButtonText()

        if (isRecurring) {
            recurringCheckBox.isChecked = true
            recurringOptionsContainer.visibility = LinearLayout.VISIBLE
            
            val freqAdapter = frequencySpinner.adapter as? ArrayAdapter<String>
            freqAdapter?.let {
                val pos = it.getPosition(task.recurringFrequency.toString())
                if (pos >= 0) frequencySpinner.setSelection(pos)
            }

            val unitAdapter = frequencyUnitSpinner.adapter as? ArrayAdapter<String>
            unitAdapter?.let {
                val pos = it.getPosition(task.recurringUnit)
                if (pos >= 0) frequencyUnitSpinner.setSelection(pos)
            }

            if (task.recurringEndDate != null) {
                indefiniteCheckBox.isChecked = false
                updateEndDateButtonState(false)
                endDateButton.text = DateTimeUtils.formatDate(task.recurringEndDate!!)
            } else {
                indefiniteCheckBox.isChecked = true
                updateEndDateButtonState(true)
            }
        }
    }

    private fun showDatePicker(isStartDate: Boolean) {
        val initial = if (isStartDate) {
            DateTimeUtils.toLocalDate(selectedDate)
        } else {
            selectedEndDate?.let { DateTimeUtils.toLocalDate(it) } ?: LocalDate.now()
        }
        val dialog = DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                val selectedMillis = DateTimeUtils.toMillis(year, month + 1, dayOfMonth)
                if (isStartDate) {
                    selectedDate = selectedMillis
                    updateDateButtonText()
                } else {
                    selectedEndDate = selectedMillis
                    endDateButton.text = DateTimeUtils.formatDate(selectedMillis)
                }
            },
            initial.year,
            initial.monthValue - 1,
            initial.dayOfMonth
        )
        dialog.show()
    }

    private fun updateEndDateButtonState(isIndefinite: Boolean) {
        endDateContainer.visibility = if (isIndefinite) LinearLayout.GONE else LinearLayout.VISIBLE
        endDateButton.isEnabled = !isIndefinite
        endDateButton.isClickable = !isIndefinite
        endDateButton.isFocusable = !isIndefinite
        endDateButton.alpha = if (isIndefinite) 0.5f else 1.0f
    }

    private fun updateDateButtonText() {
        dateButton.text = DateTimeUtils.formatDate(selectedDate)
    }

    private fun updateTimeButtonText() {
        val hours = notificationTime / 60
        val minutes = notificationTime % 60
        timeButton.text = String.format("%02d:%02d", hours, minutes)
    }

    private fun showTimePicker() {
        val hours = notificationTime / 60
        val minutes = notificationTime % 60
        
        val dialog = TimePickerDialog(
            this,
            { _, hourOfDay, minute ->
                notificationTime = hourOfDay * 60 + minute
                updateTimeButtonText()
            },
            hours,
            minutes,
            true
        )
        dialog.show()
    }

    private fun saveTask() {
        var title = titleEditText.text.toString().trim()
        var description = descriptionEditText.text.toString().trim()

        if (title.isEmpty()) {
            titleEditText.error = "Task title is required"
            return
        }

        if (title.length > 100) {
            titleEditText.error = "Title must be 100 characters or less"
            return
        }

        if (description.length > 500) {
            descriptionEditText.error = "Description must be 500 characters or less"
            return
        }

        val selectedEndDateValue = selectedEndDate
        if (selectedEndDateValue != null) {
            val startDateOnly = DateTimeUtils.toLocalDate(selectedDate)
            val endDateOnly = DateTimeUtils.toLocalDate(selectedEndDateValue)
            if (endDateOnly < startDateOnly) {
                Toast.makeText(this, "End date must be on or after start date", Toast.LENGTH_SHORT).show()
                return
            }
        }

        val frequency = frequencySpinner.selectedItem?.toString()?.toIntOrNull() ?: 1
        if (frequency <= 0 || frequency > 999) {
            Toast.makeText(this, "Invalid frequency", Toast.LENGTH_SHORT).show()
            return
        }

        if (notificationTime < 0 || notificationTime >= 1440) {
            Toast.makeText(this, "Invalid notification time", Toast.LENGTH_SHORT).show()
            return
        }

        // Capitalize first letter
        title = title.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
        if (description.isNotEmpty()) {
            description = description.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
        }

        val frequencyUnit = frequencyUnitSpinner.selectedItem?.toString() ?: "Days"
        val endDate = if (isRecurring && !indefiniteCheckBox.isChecked) selectedEndDate else null

        // Get the original task to preserve state
        lifecycleScope.launch {
            val originalTask = viewModel.getTaskById(taskId)

            // Determine if the due date changed
            val dueDateChanged = originalTask?.dueDate != selectedDate

            // Determine if any recurring settings changed
            val recurringSettingsChanged = originalTask?.isRecurring != isRecurring ||
                originalTask?.recurringFrequency != frequency ||
                originalTask?.recurringUnit != frequencyUnit ||
                originalTask?.recurringEndDate != endDate

            // Determine if the notification time changed
            val notificationTimeChanged = originalTask?.notificationTime != notificationTime

            // If scheduling changed, reset execution tracking so recurrence is recalculated
            // from the new dueDate rather than stale lastExecutedAt
            val schedulingChanged = dueDateChanged || recurringSettingsChanged || notificationTimeChanged

            // When only recurring settings change (not the due date), recalculate next occurrence
            // from today using the new frequency
            val finalDueDate = if (recurringSettingsChanged && !dueDateChanged && isRecurring) {
                val today = LocalDate.now()
                val todayMillis = DateTimeUtils.toMillis(today.year, today.monthValue, today.dayOfMonth)
                RecurringTaskUtils.calculateNextDueDate(
                    todayMillis,
                    frequency,
                    frequencyUnit,
                    endDate
                ) ?: selectedDate  // Fallback to selectedDate if calculation returns null
            } else {
                selectedDate
            }

            val task = Task(
                id = taskId,
                title = title,
                description = description,
                dueDate = finalDueDate,
                notificationTime = notificationTime,
                isRecurring = isRecurring,
                recurringFrequency = frequency,
                recurringUnit = frequencyUnit,
                recurringEndDate = endDate,
                // Reset completion so a rescheduled task becomes active again
                isCompleted = if (schedulingChanged) false else (originalTask?.isCompleted ?: false),
                // Only reset lastExecutedAt if the dueDate itself changed, not just recurring settings
                // This preserves the execution history when only updating frequency or other settings
                lastExecutedAt = if (dueDateChanged) 0 else (originalTask?.lastExecutedAt ?: 0),
                // Reset lastNotified so a fresh notification fires on the new schedule
                lastNotified = if (schedulingChanged) 0 else (originalTask?.lastNotified ?: 0),
                snoozeUntil = 0, // Always reset snooze status
                createdAt = originalTask?.createdAt ?: System.currentTimeMillis()
            )

            // Cancel old alarm and schedule new one only if date/time is in the future
            AlarmScheduler.cancelTaskNotification(this@EditTaskActivity, taskId)
            if (!task.isCompleted && !DateTimeUtils.isInPast(task.dueDate, task.notificationTime)) {
                AlarmScheduler.scheduleTaskNotification(this@EditTaskActivity, task)
            }

            viewModel.updateTask(task)
            finish()
        }
    }

    private fun deleteTask() {
        val buttonLayout = android.widget.LinearLayout(this).apply {
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            )
            orientation = android.widget.LinearLayout.HORIZONTAL
            setPadding(16, 8, 16, 8)
        }

        val confirmButton = android.widget.Button(this).apply {
            text = "Confirm"
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val spacer = android.view.View(this).apply {
            layoutParams = android.widget.LinearLayout.LayoutParams(
                0,
                0,
                1.0f
            )
        }

        val cancelButton = android.widget.Button(this).apply {
            text = "Cancel"
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        buttonLayout.addView(confirmButton)
        buttonLayout.addView(spacer)
        buttonLayout.addView(cancelButton)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Delete Task")
            .setMessage("Are you sure you want to delete this task?")
            .setView(buttonLayout)
            .create()

        confirmButton.setOnClickListener {
            lifecycleScope.launch {
                val task = viewModel.getTaskById(taskId)
                if (task != null) {
                    AlarmScheduler.cancelTaskNotification(this@EditTaskActivity, taskId)
                    viewModel.deleteTask(task)
                    finish()
                }
            }
            dialog.dismiss()
        }

        cancelButton.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }
}
