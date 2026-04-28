package com.example.moveonbuddy.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters

@Entity(tableName = "journal_entries")
@TypeConverters(Converters::class)
data class JournalEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val emoji: String,
    val entry: String,
    val audioPath: String?,
    val triggers: List<String>,
    val date: String
) 