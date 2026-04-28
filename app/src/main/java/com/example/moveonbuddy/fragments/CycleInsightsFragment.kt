package com.example.moveonbuddy.fragments

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.moveonbuddy.R
import com.example.moveonbuddy.database.AppDatabase
import com.example.moveonbuddy.database.CycleDao
import com.example.moveonbuddy.database.CycleEntry
import com.example.moveonbuddy.utils.DateUtils
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.util.*
import kotlin.math.min

class CycleInsightsFragment : Fragment() {
    private lateinit var tvAverageCycle: TextView
    private lateinit var tvAveragePeriod: TextView
    private lateinit var tvNextPredicted: TextView
    private lateinit var tvCommonSymptoms: TextView
    private lateinit var cardWellness: CardView
    private lateinit var cardNutrition: CardView
    private lateinit var cardExercise: CardView
    private lateinit var cardSleep: CardView
    
    private lateinit var cycleDao: CycleDao
    private val cycleEntries = mutableListOf<CycleEntry>()
    private val symptomFrequency = mutableMapOf<String, Int>()
    
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_cycle_insights, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // Initialize database
        val db = AppDatabase.getDatabase(requireContext())
        cycleDao = db.cycleDao()
        
        initViews(view)
        setupClickListeners()
        loadCycleData()
    }
    
    private fun initViews(view: View) {
        tvAverageCycle = view.findViewById(R.id.tvAverageCycle)
        tvAveragePeriod = view.findViewById(R.id.tvAveragePeriod)
        tvNextPredicted = view.findViewById(R.id.tvNextPredicted)
        tvCommonSymptoms = view.findViewById(R.id.tvCommonSymptoms)
        cardWellness = view.findViewById(R.id.cardWellness)
        cardNutrition = view.findViewById(R.id.cardNutrition)
        cardExercise = view.findViewById(R.id.cardExercise)
        cardSleep = view.findViewById(R.id.cardSleep)
    }
    
    private fun setupClickListeners() {
        cardWellness.setOnClickListener {
            // Navigate to wellness recommendations
        }
        
        cardNutrition.setOnClickListener {
            // Navigate to nutrition recommendations
        }
        
        cardExercise.setOnClickListener {
            // Navigate to exercise recommendations
        }
        
        cardSleep.setOnClickListener {
            // Navigate to sleep recommendations
        }
    }
    
    private fun loadCycleData() {
        viewLifecycleOwner.lifecycleScope.launch {
            // Get data from the last 6 months
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.MONTH, -6)
            val startDate = calendar.time
            
            calendar.add(Calendar.MONTH, 12)
            val endDate = calendar.time
            
            cycleDao.getCycleEntriesInRange(startDate, endDate).collect { entries ->
                cycleEntries.clear()
                cycleEntries.addAll(entries)
                
                calculateAnalytics()
                updateUI()
            }
        }
    }
    
    private fun calculateAnalytics() {
        // Reset calculations
        var totalCycleLength = 0
        var totalPeriodLength = 0
        var cycleCount = 0
        var periodCount = 0
        
        symptomFrequency.clear()
        
        // Sort entries by start date (oldest first)
        val sortedEntries = cycleEntries.sortedBy { it.startDate }
        
        for (i in 0 until sortedEntries.size - 1) {
            val current = sortedEntries[i]
            val next = sortedEntries[i + 1]
            
            // Calculate cycle length (start to start)
            val cycleDays = DateUtils.getDaysBetween(current.startDate, next.startDate)
            if (cycleDays in 15..45) { // Only count reasonable cycles
                totalCycleLength += cycleDays
                cycleCount++
            }
            
            // Calculate period length
            if (current.endDate != null) {
                val periodDays = DateUtils.getDaysBetween(current.startDate, current.endDate!!) + 1
                if (periodDays in 1..10) { // Only count reasonable periods
                    totalPeriodLength += periodDays
                    periodCount++
                }
            }
            
            // Count symptoms
            for (symptom in current.symptoms) {
                symptomFrequency[symptom] = (symptomFrequency[symptom] ?: 0) + 1
            }
        }
        
        // Process the last entry if it has an end date
        val lastEntry = sortedEntries.lastOrNull()
        if (lastEntry != null && lastEntry.endDate != null) {
            val periodDays = DateUtils.getDaysBetween(lastEntry.startDate, lastEntry.endDate!!) + 1
            if (periodDays in 1..10) {
                totalPeriodLength += periodDays
                periodCount++
            }
            
            // Count symptoms
            for (symptom in lastEntry.symptoms) {
                symptomFrequency[symptom] = (symptomFrequency[symptom] ?: 0) + 1
            }
        }
    }
    
    private fun updateUI() {
        // Calculate averages
        val avgCycleLength = if (cycleEntries.size > 1) {
            val totalCycleLength = cycleEntries.zipWithNext { a, b ->
                DateUtils.getDaysBetween(a.startDate, b.startDate)
            }.sum()
            totalCycleLength / (cycleEntries.size - 1)
        } else {
            28 // Default if not enough data
        }
        
        val avgPeriodLength = cycleEntries.mapNotNull { entry ->
            if (entry.endDate != null) {
                DateUtils.getDaysBetween(entry.startDate, entry.endDate!!) + 1
            } else {
                null
            }
        }.average().takeIf { !it.isNaN() } ?: 5.0 // Default if not enough data
        
        // Update UI with calculated values
        tvAverageCycle.text = "$avgCycleLength days"
        tvAveragePeriod.text = "${avgPeriodLength.toInt()} days"
        
        // Predict next period
        val lastEntry = cycleEntries.maxByOrNull { it.startDate }
        if (lastEntry != null) {
            val nextPeriodDate = DateUtils.addDays(lastEntry.startDate, avgCycleLength)
            tvNextPredicted.text = "Expected on ${DateUtils.formatDate(nextPeriodDate)}"
        } else {
            tvNextPredicted.text = "Insufficient data"
        }
        
        // Show most common symptoms
        val topSymptoms = symptomFrequency.entries
            .sortedByDescending { it.value }
            .take(3)
            .map { it.key }
            .joinToString(", ")
        
        tvCommonSymptoms.text = if (topSymptoms.isNotEmpty()) {
            topSymptoms
        } else {
            "No symptoms recorded"
        }
    }
} 