package io.hometaskreminder

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import io.hometaskreminder.data.Task
import io.hometaskreminder.ui.AddTaskActivity
import io.hometaskreminder.ui.TaskAdapter
import io.hometaskreminder.utils.AlarmScheduler
import io.hometaskreminder.utils.NotificationUtils
import io.hometaskreminder.viewmodel.TaskViewModel
import com.google.android.material.floatingactionbutton.FloatingActionButton
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private val viewModel: TaskViewModel by viewModels()
    private lateinit var taskAdapter: TaskAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var fab: FloatingActionButton

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            android.util.Log.d("MainActivity", "✓ POST_NOTIFICATIONS permission GRANTED")
        } else {
            android.util.Log.w("MainActivity", "✗ POST_NOTIFICATIONS permission DENIED - notifications will not be shown")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        NotificationUtils.createNotificationChannel(this)
        requestNotificationPermission()
        requestExactAlarmPermissionIfNeeded()

        recyclerView = findViewById(R.id.recyclerView)
        fab = findViewById(R.id.fab)

        taskAdapter = TaskAdapter(
            onTaskClick = { task -> editTask(task) },
            onTaskDelete = { task -> deleteTask(task) },
            onTaskComplete = { task -> completeTask(task) }
        )

        recyclerView.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = taskAdapter
        }

        fab.setOnClickListener {
            startActivity(Intent(this, AddTaskActivity::class.java))
        }

        lifecycleScope.launch {
            viewModel.allTasks.collect { tasks ->
                taskAdapter.submitList(tasks)
            }
        }

        observeErrors()
    }

    private fun observeErrors() {
        lifecycleScope.launch {
            viewModel.errorEvent.collect { error ->
                Toast.makeText(this@MainActivity, error, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun editTask(task: Task) {
        val intent = Intent(this, io.hometaskreminder.ui.EditTaskActivity::class.java)
        intent.putExtra("TASK_ID", task.id)
        startActivity(intent)
    }

    private fun deleteTask(task: Task) {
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
            // Cancel alarm when deleting task
            AlarmScheduler.cancelTaskNotification(this, task.id)
            viewModel.deleteTask(task)
            dialog.dismiss()
        }

        cancelButton.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun completeTask(task: Task) {
        if (task.isRecurring) {
            // Show confirmation dialog for recurring task execution with 3 options
            val buttonLayout = android.widget.LinearLayout(this).apply {
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
                )
                orientation = android.widget.LinearLayout.HORIZONTAL
                setPadding(16, 8, 16, 8)
            }

            val yesButton = android.widget.Button(this).apply {
                text = "YES"
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }

            val noButton = android.widget.Button(this).apply {
                text = "NO"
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
                text = "CANCEL"
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }

            buttonLayout.addView(yesButton)
            buttonLayout.addView(noButton)
            buttonLayout.addView(spacer)
            buttonLayout.addView(cancelButton)

            val dialog = AlertDialog.Builder(this)
                .setTitle("Complete Task")
                .setMessage("Update the next planned execution according to the current frequency?")
                .setView(buttonLayout)
                .create()

            yesButton.setOnClickListener {
                // YES: Update next planned and last executed according to frequency
                NotificationUtils.dismissTaskNotification(this@MainActivity, task.id)
                viewModel.executeRecurringTask(task.id)
                dialog.dismiss()
            }

            noButton.setOnClickListener {
                // NO: Update last executed but keep next planned unchanged
                NotificationUtils.dismissTaskNotification(this@MainActivity, task.id)
                viewModel.completeTaskFromMainScreen(task.id)
                dialog.dismiss()
            }

            cancelButton.setOnClickListener {
                // CANCEL: Close dialog without any changes
                dialog.dismiss()
            }

            dialog.show()
        } else {
            // Non-recurring task: skip dialog and complete immediately
            AlarmScheduler.cancelTaskNotification(this, task.id)
            viewModel.completeTask(task.id)
        }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_clear_completed -> {
                // Will implement clearing completed tasks
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            
            if (!hasPermission) {
                android.util.Log.w("MainActivity", "POST_NOTIFICATIONS permission not yet granted, requesting now...")
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                android.util.Log.d("MainActivity", "✓ POST_NOTIFICATIONS permission already granted")
            }
        } else {
            android.util.Log.d("MainActivity", "Android < 13 (TIRAMISU), notification permission not required")
        }
    }

    private fun requestExactAlarmPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(AlarmManager::class.java)
            if (alarmManager != null && !alarmManager.canScheduleExactAlarms()) {
                android.util.Log.w("MainActivity", "Exact alarm permission not granted; requesting schedule exact alarm access")
                try {
                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                        .setData(Uri.parse("package:$packageName"))
                    startActivity(intent)
                } catch (e: Exception) {
                    android.util.Log.e("MainActivity", "Unable to open exact alarm settings: ${e.message}", e)
                }
            } else {
                android.util.Log.d("MainActivity", "✓ Exact alarm permission already granted or not required")
            }
        }
    }
}
