package com.example.moveonbuddy

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import java.text.SimpleDateFormat
import java.util.Locale

class HistoryAdapter(
    private var historyList: MutableList<Task>,
    private val onDeleteItem: (Task) -> Unit
) : RecyclerView.Adapter<HistoryAdapter.HistoryViewHolder>() {

    class HistoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val historyCard: MaterialCardView = itemView.findViewById(R.id.historyCard)
        val historyTitle: TextView = itemView.findViewById(R.id.historyTitle)
        val historyType: TextView = itemView.findViewById(R.id.historyType)
        val historyCompletionDate: TextView = itemView.findViewById(R.id.historyCompletionDate)
        val typeIndicator: View = itemView.findViewById(R.id.typeIndicator)
        val deleteHistoryButton: MaterialButton = itemView.findViewById(R.id.deleteHistoryButton)
        val historyStatus: TextView = itemView.findViewById(R.id.historyStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_history, parent, false)
        return HistoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        val historyItem = historyList[position]
        
        // Set history item data
        holder.historyTitle.text = historyItem.title
        
        // Set type (Task or Note)
        val type = if (historyItem.isNote) "Note" else "Task"
        holder.historyType.text = type
        
        // Set color based on type
        val typeColor = if (historyItem.isNote) 0xFFBB86FC.toInt() else 0xFFFFC107.toInt()
        holder.historyType.setTextColor(typeColor)
        holder.typeIndicator.setBackgroundColor(typeColor)
        
        // Only show status for Tasks, hide for Notes
        if (historyItem.isNote) {
            holder.historyStatus.visibility = View.GONE
        } else {
            // Set status (Completed or Not Completed)
            val status = if (historyItem.isCompleted) "Completed" else "Not Completed"
            holder.historyStatus.text = status
            holder.historyStatus.visibility = View.VISIBLE
        }
        
        // Set completion date
        if (historyItem.completedAt != null) {
            val dateFormat = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
            holder.historyCompletionDate.text = "Date: ${dateFormat.format(historyItem.completedAt)}"
        } else {
            holder.historyCompletionDate.text = "Date: Unknown"
        }
        
        // Set delete button click listener
        holder.deleteHistoryButton.setOnClickListener {
            onDeleteItem(historyItem)
        }
    }

    override fun getItemCount(): Int = historyList.size

    fun updateList(newList: MutableList<Task>) {
        historyList = newList
        notifyDataSetChanged()
    }
} 