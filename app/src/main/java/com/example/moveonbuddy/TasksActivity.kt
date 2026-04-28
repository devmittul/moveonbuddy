package com.example.moveonbuddy

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.moveonbuddy.base.BaseActivity
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.tabs.TabLayout
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class TasksActivity : BaseActivity(), TabLayout.OnTabSelectedListener {
    private lateinit var tasksRecyclerView: RecyclerView
    private lateinit var searchTasks: EditText
    private lateinit var addTaskButton: FloatingActionButton
    private lateinit var tabLayout: TabLayout
    private lateinit var emptyStateContainer: LinearLayout
    private lateinit var clearHistoryButton: MaterialButton
    
    private val tasksList = mutableListOf<Task>()
    private val notesList = mutableListOf<Task>() // We'll use Task for notes too, with isNote=true
    private val completedTasks = mutableListOf<Task>()
    private lateinit var tasksAdapter: TasksAdapter
    private lateinit var historyAdapter: HistoryAdapter
    
    private val gson = Gson()
    private val PREFS_NAME = "tasks_prefs"
    private val KEY_TASKS = "tasks"
    private val KEY_NOTES = "notes"
    private val KEY_COMPLETED = "completed_tasks"
    
    // Current tab position - default to tasks tab (0)
    private var currentTab = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tasks)

        // Initialize UI components
        tasksRecyclerView = findViewById(R.id.tasksRecyclerView)
        searchTasks = findViewById(R.id.searchTasks)
        addTaskButton = findViewById(R.id.addTaskButton)
        tabLayout = findViewById(R.id.tabLayout)
        emptyStateContainer = findViewById(R.id.emptyStateContainer)
        clearHistoryButton = findViewById(R.id.clearHistoryButton)
        
        // Load saved data
        loadData()

        // Setup adapters
        tasksAdapter = TasksAdapter(
            tasksList,
            { task -> onTaskClicked(task) },
            { task -> markTaskCompleted(task) },
            { task -> deleteTask(task) }
        )
        
        historyAdapter = HistoryAdapter(
            mutableListOf(),
            { task -> deleteHistoryItem(task) }
        )
        
        tasksRecyclerView.layoutManager = LinearLayoutManager(this)
        tasksRecyclerView.adapter = tasksAdapter

        // Setup FAB
        addTaskButton.setOnClickListener { showAddBottomSheet() }

        // Setup Search
        searchTasks.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { filterTasks(s.toString()) }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
        
        // Setup tabs with simpler implementation
        setupSimpleTabs()
        
        // Setup Clear History button
        clearHistoryButton.setOnClickListener { clearHistory() }
        
        // Check if tasks are empty to show the empty state
        updateEmptyState()
    }
    
    // Tab selection listener implementation
    override fun onTabSelected(tab: TabLayout.Tab) {
        currentTab = tab.position
        when (currentTab) {
            0 -> { // Tasks tab
                tasksAdapter.updateList(tasksList)
                tasksAdapter.currentTab = 0
                tasksRecyclerView.adapter = tasksAdapter
                searchTasks.hint = "Search tasks..."
                addTaskButton.setImageResource(android.R.drawable.ic_input_add)
                addTaskButton.visibility = View.VISIBLE
                clearHistoryButton.visibility = View.GONE
            }
            1 -> { // Notes tab
                tasksAdapter.updateList(notesList)
                tasksAdapter.currentTab = 1
                tasksRecyclerView.adapter = tasksAdapter
                searchTasks.hint = "Search notes..."
                addTaskButton.setImageResource(android.R.drawable.ic_menu_edit)
                addTaskButton.visibility = View.VISIBLE
                clearHistoryButton.visibility = View.GONE
            }
            2 -> { // History tab
                val historyList = completedTasks.filter { it.isInHistory() }.toMutableList()
                historyAdapter.updateList(historyList)
                tasksRecyclerView.adapter = historyAdapter
                searchTasks.hint = "Search history..."
                addTaskButton.visibility = View.GONE
                clearHistoryButton.visibility = if (historyList.isNotEmpty()) View.VISIBLE else View.GONE
            }
        }
        updateEmptyState()
    }
    
    override fun onTabUnselected(tab: TabLayout.Tab) {
        // Not needed
    }
    
    override fun onTabReselected(tab: TabLayout.Tab) {
        // Not needed
    }
    
    // Simplified tab setup
    private fun setupSimpleTabs() {
        // Add tabs manually
        tabLayout.addTab(tabLayout.newTab().setText("Tasks"))
        tabLayout.addTab(tabLayout.newTab().setText("Notes"))
        tabLayout.addTab(tabLayout.newTab().setText("History"))
        
        // Set this activity as the tab selection listener
        tabLayout.addOnTabSelectedListener(this)
        
        // Set initial tab
        tabLayout.selectTab(tabLayout.getTabAt(0))
    }
    
    private fun getCurrentList(): MutableList<Task> {
        return when (currentTab) {
            0 -> tasksList
            1 -> notesList
            2 -> completedTasks.filter { it.isInHistory() }.toMutableList()
            else -> tasksList
        }
    }
    
    private fun updateEmptyState() {
        val currentList = getCurrentList()
        if (currentList.isEmpty()) {
            emptyStateContainer.visibility = View.VISIBLE
            tasksRecyclerView.visibility = View.GONE
        } else {
            emptyStateContainer.visibility = View.GONE
            tasksRecyclerView.visibility = View.VISIBLE
        }
    }

    private fun markTaskCompleted(task: Task) {
        val currentList = getCurrentList()
        
        // Create a completed version of the task
        val completedTask = task.copy(
            isCompleted = true,
            completedAt = Date(),
            isNote = currentTab == 1
        )
        
        // Add to completed tasks and remove from current list
        completedTasks.add(completedTask)
        currentList.remove(task)
        
        // Update the adapter with the current list
        tasksAdapter.updateList(currentList)
        
        val message = if (currentTab == 0) "Task Completed!" else "Note Completed!"
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        
        saveData()
        updateEmptyState()
    }

    private fun deleteTask(task: Task) {
        val currentList = getCurrentList()
        
        if (currentTab == 2) { // History tab
            // Remove from completed tasks list
            completedTasks.remove(task)
            // Update the adapter with filtered history
            val historyList = completedTasks.filter { it.isInHistory() }.toMutableList()
            historyAdapter.updateList(historyList)
        } else {
            // Create a not completed version for history
            val deletedTask = task.copy(
                isCompleted = false,
                completedAt = Date(),
                isNote = currentTab == 1
            )
            
            // Add to completed tasks and remove from current list
            completedTasks.add(deletedTask)
            currentList.remove(task)
            
            // Update the adapter with the current list
            tasksAdapter.updateList(currentList)
        }
        
        val message = when (currentTab) {
            0 -> "Task moved to history!"
            1 -> "Note moved to history!"
            else -> "Item removed from history!"
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        
        saveData()
        updateEmptyState()
    }
    
    private fun onTaskClicked(task: Task) {
        // Show task or note details
        if (currentTab == 0) { // Task
            showTaskDetails(task)
        } else { // Note
            showEditNoteDialog(task)
        }
    }
    
    private fun showTaskDetails(task: Task) {
        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.dialog_task_detail, null)
        
        // Initialize views
        val titleView = view.findViewById<TextView>(R.id.taskDetailTitle)
        val notesView = view.findViewById<TextView>(R.id.taskDetailNotes)
        val dueDateView = view.findViewById<TextView>(R.id.taskDetailDueDate)
        val priorityView = view.findViewById<View>(R.id.priorityIndicator)
        val completeButton = view.findViewById<MaterialButton>(R.id.btnCompleteTask)
        val editButton = view.findViewById<MaterialButton>(R.id.btnEditTask)
        val deleteButton = view.findViewById<MaterialButton>(R.id.btnDeleteTask)
        
        // Set data
        titleView.text = task.title
        notesView.text = if (task.notes.isNotEmpty()) task.notes else "No notes added"
        
        // Format and display due date if it exists
        if (task.dueDate != null) {
            val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            dueDateView.text = "Due: ${dateFormat.format(task.dueDate)}"
            dueDateView.visibility = View.VISIBLE
        } else {
            dueDateView.visibility = View.GONE
        }
        
        // Set priority indicator color
        priorityView.setBackgroundColor(task.priority.color)
        
        // Set button click listeners
        completeButton.setOnClickListener {
            markTaskCompleted(task)
            dialog.dismiss()
        }
        
        editButton.setOnClickListener {
            dialog.dismiss()
            showEditTaskDialog(task)
        }
        
        deleteButton.setOnClickListener {
            deleteTask(task)
            dialog.dismiss()
        }
        
        dialog.setContentView(view)
        dialog.show()
    }

    private fun showAddBottomSheet() {
        val isNotesTab = currentTab == 1
        
        if (isNotesTab) {
            // Show add note dialog directly
            showAddNoteDialog()
        } else {
            // Show add task dialog
            showAddTaskDialog()
        }
    }
    
    private fun showAddNoteDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_note, null)
        val titleInput = dialogView.findViewById<EditText>(R.id.noteTitle)
        val contentInput = dialogView.findViewById<EditText>(R.id.noteContent)

        AlertDialog.Builder(this)
            .setTitle("New Note")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val title = titleInput.text.toString()
                val content = contentInput.text.toString()
                
                if (title.isNotEmpty() || content.isNotEmpty()) {
                    val note = Task(
                        title = title.ifEmpty { "Untitled Note" },
                        notes = content
                    )
                    notesList.add(note)
                    
                    // If we're on the Notes tab, update the adapter
                    if (currentTab == 1) {
                        tasksAdapter.updateList(notesList)
                    }
                    
                    Toast.makeText(this, "Note saved!", Toast.LENGTH_SHORT).show()
                    saveData()
                    updateEmptyState()
                } else {
                    Toast.makeText(this, "Note cannot be empty", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun showEditNoteDialog(note: Task) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_note, null)
        val titleInput = dialogView.findViewById<EditText>(R.id.noteTitle)
        val contentInput = dialogView.findViewById<EditText>(R.id.noteContent)
        
        // Pre-fill with existing data
        titleInput.setText(note.title)
        contentInput.setText(note.notes)
        
        AlertDialog.Builder(this)
            .setTitle("Edit Note")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val title = titleInput.text.toString()
                val content = contentInput.text.toString()
                
                if (title.isNotEmpty() || content.isNotEmpty()) {
                    val index = notesList.indexOf(note)
                    if (index != -1) {
                        val updatedNote = note.copy(
                            title = title.ifEmpty { "Untitled Note" },
                            notes = content
                        )
                        notesList[index] = updatedNote
                        
                        // If we're on the Notes tab, update the adapter
                        if (currentTab == 1) {
                            tasksAdapter.updateList(notesList)
                        }
                        
                        Toast.makeText(this, "Note updated!", Toast.LENGTH_SHORT).show()
                        saveData()
                    }
                } else {
                    Toast.makeText(this, "Note cannot be empty", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .setNeutralButton("Delete") { _, _ ->
                deleteTask(note)
            }
            .show()
    }

    private fun showAddTaskDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_task, null)
        val titleInput = dialogView.findViewById<EditText>(R.id.taskTitle)
        val notesInput = dialogView.findViewById<EditText>(R.id.taskNotes)
        val dueDateButton = dialogView.findViewById<MaterialButton>(R.id.btnSetDueDate)
        val priorityLowButton = dialogView.findViewById<MaterialButton>(R.id.btnPriorityLow)
        val priorityNormalButton = dialogView.findViewById<MaterialButton>(R.id.btnPriorityNormal)
        val priorityHighButton = dialogView.findViewById<MaterialButton>(R.id.btnPriorityHigh)
        
        var selectedDueDate: Date? = null
        var selectedPriority = Task.Priority.NORMAL
        
        // Priority button click handlers
        priorityLowButton.setOnClickListener {
            selectedPriority = Task.Priority.LOW
            priorityLowButton.setStrokeColorResource(android.R.color.holo_green_light)
            priorityNormalButton.setStrokeColorResource(android.R.color.darker_gray)
            priorityHighButton.setStrokeColorResource(android.R.color.darker_gray)
        }
        
        priorityNormalButton.setOnClickListener {
            selectedPriority = Task.Priority.NORMAL
            priorityLowButton.setStrokeColorResource(android.R.color.darker_gray)
            priorityNormalButton.setStrokeColorResource(android.R.color.holo_orange_light)
            priorityHighButton.setStrokeColorResource(android.R.color.darker_gray)
        }
        
        priorityHighButton.setOnClickListener {
            selectedPriority = Task.Priority.HIGH
            priorityLowButton.setStrokeColorResource(android.R.color.darker_gray)
            priorityNormalButton.setStrokeColorResource(android.R.color.darker_gray)
            priorityHighButton.setStrokeColorResource(android.R.color.holo_red_light)
        }
        
        // Due date button click handler
        dueDateButton.setOnClickListener {
            val calendar = Calendar.getInstance()
            
            DatePickerDialog(
                this,
                { _, year, month, dayOfMonth ->
                    calendar.set(year, month, dayOfMonth)
                    selectedDueDate = calendar.time
                    
                    // Update button text
                    val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                    dueDateButton.text = dateFormat.format(selectedDueDate!!)
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        AlertDialog.Builder(this)
            .setTitle("New Task")
            .setView(dialogView)
            .setPositiveButton("Add") { _, _ ->
                val taskTitle = titleInput.text.toString()
                val taskNotes = notesInput.text.toString()
                
                if (taskTitle.isNotEmpty()) {
                    val task = Task(
                        title = taskTitle,
                        notes = taskNotes,
                        priority = selectedPriority,
                        dueDate = selectedDueDate
                    )
                    
                    tasksList.add(task)
                    
                    // If we're on the Tasks tab, update the adapter
                    if (currentTab == 0) {
                        tasksAdapter.updateList(tasksList)
                    }
                    
                    Toast.makeText(this, "Task Added!", Toast.LENGTH_SHORT).show()
                    saveData()
                    updateEmptyState()
                } else {
                    Toast.makeText(this, "Task title cannot be empty", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun showEditTaskDialog(task: Task) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_task, null)
        val titleInput = dialogView.findViewById<EditText>(R.id.taskTitle)
        val notesInput = dialogView.findViewById<EditText>(R.id.taskNotes)
        val dueDateButton = dialogView.findViewById<MaterialButton>(R.id.btnSetDueDate)
        val priorityLowButton = dialogView.findViewById<MaterialButton>(R.id.btnPriorityLow)
        val priorityNormalButton = dialogView.findViewById<MaterialButton>(R.id.btnPriorityNormal)
        val priorityHighButton = dialogView.findViewById<MaterialButton>(R.id.btnPriorityHigh)
        
        // Pre-fill with existing data
        titleInput.setText(task.title)
        notesInput.setText(task.notes)
        
        var selectedDueDate = task.dueDate
        var selectedPriority = task.priority
        
        // Update due date button text if needed
        if (selectedDueDate != null) {
            val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            dueDateButton.text = dateFormat.format(selectedDueDate)
        }
        
        // Set selected priority button appearance
        when (selectedPriority) {
            Task.Priority.LOW -> {
                priorityLowButton.setStrokeColorResource(android.R.color.holo_green_light)
            }
            Task.Priority.NORMAL -> {
                priorityNormalButton.setStrokeColorResource(android.R.color.holo_orange_light)
            }
            Task.Priority.HIGH -> {
                priorityHighButton.setStrokeColorResource(android.R.color.holo_red_light)
            }
        }
        
        // Priority button click handlers
        priorityLowButton.setOnClickListener {
            selectedPriority = Task.Priority.LOW
            priorityLowButton.setStrokeColorResource(android.R.color.holo_green_light)
            priorityNormalButton.setStrokeColorResource(android.R.color.darker_gray)
            priorityHighButton.setStrokeColorResource(android.R.color.darker_gray)
        }
        
        priorityNormalButton.setOnClickListener {
            selectedPriority = Task.Priority.NORMAL
            priorityLowButton.setStrokeColorResource(android.R.color.darker_gray)
            priorityNormalButton.setStrokeColorResource(android.R.color.holo_orange_light)
            priorityHighButton.setStrokeColorResource(android.R.color.darker_gray)
        }
        
        priorityHighButton.setOnClickListener {
            selectedPriority = Task.Priority.HIGH
            priorityLowButton.setStrokeColorResource(android.R.color.darker_gray)
            priorityNormalButton.setStrokeColorResource(android.R.color.darker_gray)
            priorityHighButton.setStrokeColorResource(android.R.color.holo_red_light)
        }
        
        // Due date button click handler
        dueDateButton.setOnClickListener {
            val calendar = Calendar.getInstance()
            if (selectedDueDate != null) {
                calendar.time = selectedDueDate
            }
            
            DatePickerDialog(
                this,
                { _, year, month, dayOfMonth ->
                    calendar.set(year, month, dayOfMonth)
                    selectedDueDate = calendar.time
                    
                    // Update button text
                    val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                    dueDateButton.text = dateFormat.format(selectedDueDate!!)
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        AlertDialog.Builder(this)
            .setTitle("Edit Task")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val taskTitle = titleInput.text.toString()
                val taskNotes = notesInput.text.toString()
                
                if (taskTitle.isNotEmpty()) {
                    val index = tasksList.indexOf(task)
                    if (index != -1) {
                        val updatedTask = task.copy(
                            title = taskTitle,
                            notes = taskNotes,
                            priority = selectedPriority,
                            dueDate = selectedDueDate
                        )
                        tasksList[index] = updatedTask
                        
                        // If we're on the Tasks tab, update the adapter
                        if (currentTab == 0) {
                            tasksAdapter.updateList(tasksList)
                        }
                        
                        Toast.makeText(this, "Task updated!", Toast.LENGTH_SHORT).show()
                        saveData()
                    }
                } else {
                    Toast.makeText(this, "Task title cannot be empty", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .setNeutralButton("Delete") { _, _ ->
                deleteTask(task)
            }
            .show()
    }

    private fun filterTasks(query: String) {
        if (currentTab == 2) {
            // Filter history items
            val historyList = completedTasks.filter { it.isInHistory() }.toMutableList()
            
            val filteredList = if (query.isEmpty()) {
                historyList
            } else {
                historyList.filter {
                    it.title.contains(query, ignoreCase = true) || 
                    it.notes.contains(query, ignoreCase = true)
                }
            }
            
            historyAdapter.updateList(filteredList.toMutableList())
        } else {
            // Filter tasks or notes
            val currentList = if (currentTab == 0) tasksList else notesList
            
            val filteredList = if (query.isEmpty()) {
                currentList
            } else {
                currentList.filter {
                    it.title.contains(query, ignoreCase = true) || 
                    it.notes.contains(query, ignoreCase = true)
                }
            }
            
            tasksAdapter.updateList(filteredList.toMutableList())
        }
        
        // Don't show empty state during active search
        if (query.isEmpty()) {
            updateEmptyState()
        } else {
            emptyStateContainer.visibility = View.GONE
            tasksRecyclerView.visibility = View.VISIBLE
        }
    }
    
    private fun loadData() {
        val sharedPrefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        
        // Load tasks
        val tasksJson = sharedPrefs.getString(KEY_TASKS, null)
        if (tasksJson != null) {
            val type = object : TypeToken<List<Task>>() {}.type
            val loadedTasks: List<Task> = gson.fromJson(tasksJson, type)
            tasksList.clear()
            tasksList.addAll(loadedTasks)
        }
        
        // Load notes
        val notesJson = sharedPrefs.getString(KEY_NOTES, null)
        if (notesJson != null) {
            val type = object : TypeToken<List<Task>>() {}.type
            val loadedNotes: List<Task> = gson.fromJson(notesJson, type)
            notesList.clear()
            notesList.addAll(loadedNotes)
        }
        
        // Load completed tasks
        val completedJson = sharedPrefs.getString(KEY_COMPLETED, null)
        if (completedJson != null) {
            val type = object : TypeToken<List<Task>>() {}.type
            val loadedCompleted: List<Task> = gson.fromJson(completedJson, type)
            completedTasks.clear()
            completedTasks.addAll(loadedCompleted)
        }
    }
    
    private fun saveData() {
        val sharedPrefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val editor = sharedPrefs.edit()
        
        // Save tasks
        val tasksJson = gson.toJson(tasksList)
        editor.putString(KEY_TASKS, tasksJson)
        
        // Save notes
        val notesJson = gson.toJson(notesList)
        editor.putString(KEY_NOTES, notesJson)
        
        // Save completed tasks
        val completedJson = gson.toJson(completedTasks)
        editor.putString(KEY_COMPLETED, completedJson)
        
        editor.apply()
    }
    
    private fun deleteHistoryItem(task: Task) {
        // Remove from completed tasks list
        completedTasks.remove(task)
        
        // Update the adapter with filtered history
        val historyList = completedTasks.filter { it.isInHistory() }.toMutableList()
        historyAdapter.updateList(historyList)
        
        Toast.makeText(this, "Item removed from history!", Toast.LENGTH_SHORT).show()
        
        saveData()
        updateEmptyState()
    }
    
    private fun clearHistory() {
        if (completedTasks.isEmpty()) {
            Toast.makeText(this, "History is already empty", Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Clear History")
            .setMessage("Are you sure you want to clear all history? This action cannot be undone.")
            .setPositiveButton("Clear") { _, _ ->
                completedTasks.clear()
                if (currentTab == 2) {
                    historyAdapter.updateList(mutableListOf())
                }
                saveData()
                updateEmptyState()
                Toast.makeText(this, "History cleared", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    override fun onPause() {
        super.onPause()
        saveData()
    }
}
