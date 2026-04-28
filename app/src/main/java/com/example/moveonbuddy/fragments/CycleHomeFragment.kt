package com.example.moveonbuddy.fragments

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
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.util.*
import kotlin.math.abs

class CycleHomeFragment : Fragment() {
    private lateinit var tvCycleStatus: TextView
    private lateinit var tvDaysInfo: TextView
    private lateinit var tvCyclePhase: TextView
    private lateinit var tvCyclePhaseDesc: TextView
    private lateinit var tvPredictedDate: TextView
    private lateinit var btnLogPeriod: MaterialButton
    private lateinit var btnViewHistory: MaterialButton
    private lateinit var cardSymptoms: CardView
    private lateinit var cardWellness: CardView
    private lateinit var cardAnalytics: CardView
    private lateinit var cardGoals: CardView
    
    private lateinit var cycleDao: CycleDao
    private var latestEntry: CycleEntry? = null
    private var avgCycleLength = 28 // Default cycle length
    
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_cycle_home, container, false)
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
        tvCycleStatus = view.findViewById(R.id.tvCycleStatus)
        tvDaysInfo = view.findViewById(R.id.tvDaysInfo)
        tvCyclePhase = view.findViewById(R.id.tvCyclePhase)
        tvCyclePhaseDesc = view.findViewById(R.id.tvCyclePhaseDesc)
        tvPredictedDate = view.findViewById(R.id.tvPredictedDate)
        btnLogPeriod = view.findViewById(R.id.btnLogPeriod)
        btnViewHistory = view.findViewById(R.id.btnViewHistory)
        cardSymptoms = view.findViewById(R.id.cardSymptoms)
        cardWellness = view.findViewById(R.id.cardWellness)
        cardAnalytics = view.findViewById(R.id.cardAnalytics)
        cardGoals = view.findViewById(R.id.cardGoals)
    }
    
    private fun setupClickListeners() {
        btnLogPeriod.setOnClickListener {
            // Handle logging period start/end
            logPeriodAction()
        }
        
        btnViewHistory.setOnClickListener {
            // Navigate to calendar view
            navigateToCalendar()
        }
        
        cardSymptoms.setOnClickListener {
            // Navigate to symptoms logging
            navigateToSymptoms()
        }
        
        cardWellness.setOnClickListener {
            // Navigate to wellness recommendations
            navigateToWellness()
        }
        
        cardAnalytics.setOnClickListener {
            // Navigate to cycle analytics
            navigateToAnalytics()
        }
        
        cardGoals.setOnClickListener {
            // Navigate to wellness goals
            navigateToGoals()
        }
    }
    
    private fun loadCycleData() {
        viewLifecycleOwner.lifecycleScope.launch {
            cycleDao.getLatestCycleEntry().collect { entry ->
                latestEntry = entry
                updateUI()
            }
        }
    }
    
    private fun updateUI() {
        val today = Date()
        val latestEntry = this.latestEntry
        
        if (latestEntry == null) {
            // No period logged yet
            setupInitialState()
            return
        }
        
        if (latestEntry.endDate == null) {
            // Period is ongoing
            val daysDiff = getDaysBetween(latestEntry.startDate, today)
            tvCycleStatus.text = "Period ongoing"
            tvDaysInfo.text = "Day $daysDiff of your period"
            tvCyclePhase.text = "Menstrual Phase"
            tvCyclePhaseDesc.text = "During your period, focus on rest and self-care. Your energy may be lower than usual."
            btnLogPeriod.text = "End Period"
        } else {
            // Period has ended
            val nextPeriodDate = calculateNextPeriodDate(latestEntry)
            val daysDiff = getDaysBetween(today, nextPeriodDate)
            
            if (daysDiff <= 0) {
                // Period is expected to start today or is late
                tvCycleStatus.text = if (daysDiff == 0) "Period expected today" else "Period is ${abs(daysDiff)} days late"
                tvDaysInfo.text = "Your cycle is ${avgCycleLength} days on average"
            } else {
                // Days until next period
                tvCycleStatus.text = "$daysDiff days until next period"
                tvDaysInfo.text = "Your cycle is ${avgCycleLength} days on average"
            }
            
            updateCyclePhaseInfo(daysDiff)
            btnLogPeriod.text = "Start Period"
        }
        
        // Update predicted date
        val nextPeriodDate = calculateNextPeriodDate(latestEntry)
        tvPredictedDate.text = "Next period: ${DateUtils.formatDate(nextPeriodDate, "MMM dd")}"
    }
    
    private fun updateCyclePhaseInfo(daysUntilNextPeriod: Int) {
        when {
            daysUntilNextPeriod <= 0 -> {
                tvCyclePhase.text = "Pre-Menstrual Phase"
                tvCyclePhaseDesc.text = "You may experience PMS symptoms. Practice self-care and be gentle with yourself."
            }
            daysUntilNextPeriod <= 7 -> {
                tvCyclePhase.text = "Luteal Phase"
                tvCyclePhaseDesc.text = "Energy may start to decline. Focus on completing projects and preparation."
            }
            daysUntilNextPeriod <= 14 -> {
                tvCyclePhase.text = "Ovulatory Phase"
                tvCyclePhaseDesc.text = "You may have more energy and confidence. Great time for social activities and communication."
            }
            else -> {
                tvCyclePhase.text = "Follicular Phase"
                tvCyclePhaseDesc.text = "Energy is building. Good time for planning and starting new projects."
            }
        }
    }
    
    private fun setupInitialState() {
        tvCycleStatus.text = "Welcome to Cycle Buddy"
        tvDaysInfo.text = "Log your period to get personalized insights"
        tvCyclePhase.text = "No data yet"
        tvCyclePhaseDesc.text = "Start tracking your cycle to see phase information"
        tvPredictedDate.text = "Next period: --"
        btnLogPeriod.text = "Start Period"
    }
    
    private fun logPeriodAction() {
        val today = Date()
        
        viewLifecycleOwner.lifecycleScope.launch {
            if (latestEntry == null || latestEntry?.endDate != null) {
                // No previous entry or last period is complete - start a new period
                val newEntry = CycleEntry(
                    startDate = today,
                    createdAt = today
                )
                cycleDao.insertCycleEntry(newEntry)
            } else {
                // End current period
                latestEntry?.let { entry ->
                    val updatedEntry = entry.copy(
                        endDate = today,
                        periodLength = getDaysBetween(entry.startDate, today) + 1
                    )
                    cycleDao.updateCycleEntry(updatedEntry)
                }
            }
        }
    }
    
    private fun calculateNextPeriodDate(entry: CycleEntry): Date {
        val cycleLength = entry.cycleLength ?: avgCycleLength
        return DateUtils.addDays(entry.startDate, cycleLength)
    }
    
    private fun getDaysBetween(start: Date, end: Date): Int {
        val diff = end.time - start.time
        return (diff / (1000 * 60 * 60 * 24)).toInt()
    }
    
    private fun navigateToCalendar() {
        // Navigate to Calendar tab
        (requireActivity() as? NavigationHost)?.navigateTo(1)
    }
    
    private fun navigateToSymptoms() {
        // Navigate to Symptoms tab
        (requireActivity() as? NavigationHost)?.navigateTo(2)
    }
    
    private fun navigateToWellness() {
        // Open wellness screen or fragment
    }
    
    private fun navigateToAnalytics() {
        // Navigate to Insights tab
        (requireActivity() as? NavigationHost)?.navigateTo(3)
    }
    
    private fun navigateToGoals() {
        // Open goals screen or fragment
    }
    
    interface NavigationHost {
        fun navigateTo(position: Int)
    }
} 