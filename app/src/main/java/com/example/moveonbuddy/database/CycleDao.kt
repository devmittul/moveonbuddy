package com.example.moveonbuddy.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import java.util.Date

@Dao
interface CycleDao {
    @Insert
    suspend fun insertCycleEntry(entry: CycleEntry): Long
    
    @Update
    suspend fun updateCycleEntry(entry: CycleEntry)
    
    @Delete
    suspend fun deleteCycleEntry(entry: CycleEntry)
    
    @Query("SELECT * FROM cycle_entries ORDER BY startDate DESC")
    fun getAllCycleEntries(): Flow<List<CycleEntry>>
    
    @Query("SELECT * FROM cycle_entries WHERE startDate >= :startDate AND startDate <= :endDate ORDER BY startDate ASC")
    fun getCycleEntriesInRange(startDate: Date, endDate: Date): Flow<List<CycleEntry>>
    
    @Query("SELECT * FROM cycle_entries ORDER BY startDate DESC LIMIT 1")
    fun getLatestCycleEntry(): Flow<CycleEntry?>
    
    @Insert
    suspend fun insertSymptom(symptom: CycleSymptom)
    
    @Query("SELECT * FROM cycle_symptoms ORDER BY category, name")
    fun getAllSymptoms(): Flow<List<CycleSymptom>>
} 