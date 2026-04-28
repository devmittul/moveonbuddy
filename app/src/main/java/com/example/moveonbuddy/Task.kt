package com.example.moveonbuddy

import java.util.Date
import java.util.Calendar
import java.util.UUID

data class Task(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val notes: String = "",
    val priority: Priority = Priority.NORMAL,
    val isCompleted: Boolean = false,
    val completedAt: Date? = null,
    val createdAt: Date = Date(),
    val dueDate: Date? = null,
    val isNote: Boolean = false
) {
    enum class Priority(val color: Int) {
        LOW(0xFF8BC34A.toInt()),    // Green
        NORMAL(0xFFFFC107.toInt()), // Yellow
        HIGH(0xFFE91E63.toInt())    // Pink
    }
    
    fun isInHistory(): Boolean {
        // Include both completed and deleted tasks in history
        if (completedAt == null) return false
        
        val oneMonthAgo = Calendar.getInstance().apply {
            add(Calendar.MONTH, -1)
        }.time
        
        return completedAt.after(oneMonthAgo)
    }
    
    fun shouldDelete(): Boolean {
        if (completedAt == null) return false
        
        val oneMonthAgo = Calendar.getInstance().apply {
            add(Calendar.MONTH, -1)
        }.time
        return completedAt.before(oneMonthAgo)
    }
}
