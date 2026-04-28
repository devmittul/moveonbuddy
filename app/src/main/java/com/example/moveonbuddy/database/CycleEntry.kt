package com.example.moveonbuddy.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import java.util.Date

@Entity(tableName = "cycle_entries")
data class CycleEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val startDate: Date,
    val endDate: Date? = null,
    val cycleLength: Int? = null,
    val periodLength: Int? = null,
    val symptoms: List<String> = emptyList(),
    val notes: String = "",
    val moodRating: Int? = null,
    val painLevel: Int? = null,
    val flowIntensity: Int? = null, // 1-Light, 2-Medium, 3-Heavy
    val createdAt: Date = Date()
)

@Entity(tableName = "cycle_symptoms")
data class CycleSymptom(
    @PrimaryKey
    val name: String,
    val category: String // Physical, Emotional, etc.
) 