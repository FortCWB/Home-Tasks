package io.hometaskreminder.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import io.hometaskreminder.R
import io.hometaskreminder.data.Task
import io.hometaskreminder.utils.AlarmScheduler
import io.hometaskreminder.utils.DateTimeUtils
import io.hometaskreminder.viewmodel.TaskViewModel
import android.util.Log
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

class AddTaskActivity : AppCompatActivity() {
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
    private lateinit var cancelButton: Button

    private var selectedDate: Long = System.currentTimeMillis()
    private var notificationTime: Int = 540 // minutes since midnight, default 9:00 AM
    private var selectedEndDate: Long? = null
    private var isRecurring = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_task)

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
        cancelButton = findViewById(R.id.cancelButton)

        updateDateButtonText()
        updateTimeButtonText()
        endDateButton.text = getString(R.string.no_end_date)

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
        cancelButton.setOnClickListener { finish() }
    }

    private fun showDatePicker(isStartDate: Boolean) {
        val today = LocalDate.now()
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
            today.year,
            today.monthValue - 1,
            today.dayOfMonth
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

        val task = Task(
            title = title,
            description = description,
            dueDate = selectedDate,
            notificationTime = notificationTime,
            isRecurring = isRecurring,
            recurringFrequency = frequency,
            recurringUnit = frequencyUnit,
            recurringEndDate = endDate
        )

        // Use lifecycleScope to wait for the async task insertion and alarm scheduling
        lifecycleScope.launch {
            try {
                var taskScheduled = false
                viewModel.insertTask(task) { insertedTaskId ->
                    // Schedule alarm for the newly created task
                    val insertedTask = task.copy(id = insertedTaskId)
                    val isInPast = DateTimeUtils.isInPast(insertedTask.dueDate, insertedTask.notificationTime)
                    
                    Log.d("AddTaskActivity", "Task $insertedTaskId created: ${task.title}")
                    Log.d("AddTaskActivity", "Due date: ${DateTimeUtils.formatDate(insertedTask.dueDate)}, Time: ${String.format("%02d:%02d", insertedTask.notificationTime / 60, insertedTask.notificationTime % 60)}, IsInPast: $isInPast")
                    
                    if (!isInPast) {
                        AlarmScheduler.scheduleTaskNotification(this@AddTaskActivity, insertedTask)
                        Log.d("AddTaskActivity", "✓ Scheduled alarm for new task $insertedTaskId")
                    } else {
                        Log.d("AddTaskActivity", "Task $insertedTaskId due date/time is in the past, not scheduling alarm")
                    }
                    taskScheduled = true
                }
                // Small delay to ensure callback is called (but not 1 second)
                delay(100)
                finish()
            } catch (e: Exception) {
                Log.e("AddTaskActivity", "Error creating task", e)
                Toast.makeText(this@AddTaskActivity, "Error creating task: ${e.message}", Toast.LENGTH_SHORT).show()
                return@launch
            }
        }
    }
}
