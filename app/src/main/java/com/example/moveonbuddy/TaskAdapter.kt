package com.example.moveonbuddy

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.moveonbuddy.database.Task
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Locale

class TaskAdapter(
    private val onCompleteClick: (Task) -> Unit,
    private val onDeleteClick: (Task) -> Unit
) : RecyclerView.Adapter<TaskAdapter.TaskViewHolder>() {

    private var tasks: List<Task> = emptyList()

    fun updateTasks(newTasks: List<Task>) {
        tasks = newTasks
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_task, parent, false)
        return TaskViewHolder(view)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        val task = tasks[position]
        holder.bind(task)
    }

    override fun getItemCount(): Int = tasks.size

    inner class TaskViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTaskTitle: TextView = itemView.findViewById(R.id.tvTaskTitle)
        private val tvTaskDescription: TextView = itemView.findViewById(R.id.tvTaskDescription)
        private val tvTaskDate: TextView = itemView.findViewById(R.id.tvTaskDate)
        private val btnComplete: MaterialButton = itemView.findViewById(R.id.btnComplete)
        private val btnDelete: MaterialButton = itemView.findViewById(R.id.btnDelete)

        fun bind(task: Task) {
            tvTaskTitle.text = task.title
            tvTaskDescription.text = task.description
            tvTaskDate.text = task.date

            // Update complete button state
            btnComplete.text = if (task.isCompleted) "Completed" else "Complete"
            btnComplete.isEnabled = !task.isCompleted

            // Set click listeners
            btnComplete.setOnClickListener {
                onCompleteClick(task)
            }

            btnDelete.setOnClickListener {
                onDeleteClick(task)
            }
        }
    }
}
