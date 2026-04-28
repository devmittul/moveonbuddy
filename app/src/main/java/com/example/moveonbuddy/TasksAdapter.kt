package com.example.moveonbuddy

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Locale

class TasksAdapter(
    private var tasksList: MutableList<Task>,
    private val onTaskClick: (Task) -> Unit,
    private val markCompleted: (Task) -> Unit,
    private val deleteTask: (Task) -> Unit,
    var currentTab: Int = 0
) : RecyclerView.Adapter<TasksAdapter.TaskViewHolder>() {

    class TaskViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        // Common views
        val taskTitle: TextView = itemView.findViewById(R.id.tvTaskTitle)
        val taskNotes: TextView = itemView.findViewById(R.id.tvTaskDescription)
        val dueDate: TextView = itemView.findViewById(R.id.tvTaskDate)
        val completeButton: MaterialButton = itemView.findViewById(R.id.btnComplete)
        val deleteButton: MaterialButton = itemView.findViewById(R.id.btnDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_task, parent, false)
        return TaskViewHolder(view)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        val task = tasksList[position]
        
        // Set basic task info
        holder.taskTitle.text = task.title
        
        // Handle notes
        if (task.notes.isNotEmpty()) {
            holder.taskNotes.text = task.notes
            holder.taskNotes.visibility = View.VISIBLE
        } else {
            holder.taskNotes.visibility = View.GONE
        }
        
        // Handle due date
        if (task.dueDate != null) {
            val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            holder.dueDate.text = "Due: ${dateFormat.format(task.dueDate)}"
            holder.dueDate.visibility = View.VISIBLE
        } else {
            holder.dueDate.visibility = View.GONE
        }
        
        // Set up click listeners
        holder.itemView.setOnClickListener { onTaskClick(task) }
        holder.completeButton.setOnClickListener { markCompleted(task) }
        holder.deleteButton.setOnClickListener { deleteTask(task) }

        // Handle button visibility based on current tab
        when (currentTab) {
            0 -> { // Tasks tab
                holder.completeButton.visibility = View.VISIBLE
                holder.deleteButton.visibility = View.VISIBLE
            }
            1 -> { // Notes tab
                holder.completeButton.visibility = View.GONE
                holder.deleteButton.visibility = View.VISIBLE
            }
        }
    }

    override fun getItemCount(): Int = tasksList.size

    fun updateList(newList: MutableList<Task>) {
        tasksList = newList
        notifyDataSetChanged()
    }
} 