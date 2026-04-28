package com.example.moveonbuddy

import android.os.Bundle
import android.widget.Toast
import androidx.cardview.widget.CardView
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.moveonbuddy.base.BaseActivity
import com.example.moveonbuddy.database.AppDatabase
import com.example.moveonbuddy.database.Task
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class TaskActivity : BaseActivity() {
    private lateinit var btnBack: CardView
    private lateinit var etTaskTitle: TextInputEditText
    private lateinit var etTaskDescription: TextInputEditText
    private lateinit var btnSave: MaterialButton
    private lateinit var rvTasks: RecyclerView
    private lateinit var taskAdapter: TaskAdapter
    
    private val database by lazy { AppDatabase.getDatabase(applicationContext) }
    private val taskDao by lazy { database.taskDao() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_task)

        initializeViews()
        setupClickListeners()
        setupRecyclerView()
        loadTasks()
    }

    private fun loadTasks() {
        lifecycleScope.launch {
            try {
                taskDao.getAllTasks().collectLatest { tasks ->
                    taskAdapter.updateTasks(tasks)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this@TaskActivity, "Error loading tasks: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun initializeViews() {
        btnBack = findViewById(R.id.btnBack)
        etTaskTitle = findViewById(R.id.etTaskTitle)
        etTaskDescription = findViewById(R.id.etTaskDescription)
        btnSave = findViewById(R.id.btnSave)
        rvTasks = findViewById(R.id.rvTasks)
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            finish()
        }

        btnSave.setOnClickListener {
            saveTask()
        }
    }

    private fun setupRecyclerView() {
        taskAdapter = TaskAdapter(
            onCompleteClick = { task ->
                lifecycleScope.launch {
                    try {
                        taskDao.updateTaskCompletion(task.id, !task.isCompleted)
                    } catch (e: Exception) {
                        e.printStackTrace()
                        Toast.makeText(this@TaskActivity, "Error updating task: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onDeleteClick = { task ->
                lifecycleScope.launch {
                    try {
                        taskDao.deleteTask(task)
                        Toast.makeText(this@TaskActivity, "Task deleted", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        e.printStackTrace()
                        Toast.makeText(this@TaskActivity, "Error deleting task: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
        
        rvTasks.layoutManager = LinearLayoutManager(this)
        rvTasks.adapter = taskAdapter
    }

    private fun saveTask() {
        val title = etTaskTitle.text?.toString()?.trim() ?: ""
        val description = etTaskDescription.text?.toString()?.trim() ?: ""

        if (title.isEmpty()) {
            Toast.makeText(this, "Please enter a task title", Toast.LENGTH_SHORT).show()
            return
        }

        val formattedDate = try {
            SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(Date())
        } catch (e: Exception) {
            e.printStackTrace()
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        }

        val task = Task(
            title = title,
            description = description,
            date = formattedDate
        )

        lifecycleScope.launch {
            try {
                taskDao.insertTask(task)
                etTaskTitle.text?.clear()
                etTaskDescription.text?.clear()
                Toast.makeText(this@TaskActivity, "Task saved", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this@TaskActivity, "Error saving task: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
} 