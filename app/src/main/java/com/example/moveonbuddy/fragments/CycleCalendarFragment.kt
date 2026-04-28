package com.example.moveonbuddy.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CalendarView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.moveonbuddy.R
import com.example.moveonbuddy.database.AppDatabase
import com.example.moveonbuddy.database.CycleDao
import com.example.moveonbuddy.database.CycleEntry
import com.example.moveonbuddy.utils.DateUtils
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.*

class CycleCalendarFragment : Fragment() {
    private lateinit var calendarView: CalendarView
    private lateinit var tvSelectedDate: TextView
    private lateinit var tvCycleInfo: TextView
    private lateinit var rvHistory: RecyclerView
    private var cycleHistoryAdapter: CycleHistoryAdapter? = null
    
    private lateinit var cycleDao: CycleDao
    private val cycleEntries = mutableListOf<CycleEntry>()
    private var selectedDate = Date()
    
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_cycle_calendar, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // Initialize database
        val db = AppDatabase.getDatabase(requireContext())
        cycleDao = db.cycleDao()
        
        initViews(view)
        setupCalendar()
        setupRecyclerView()
        loadCycleData()
    }
    
    private fun initViews(view: View) {
        calendarView = view.findViewById(R.id.calendarView)
        tvSelectedDate = view.findViewById(R.id.tvSelectedDate)
        tvCycleInfo = view.findViewById(R.id.tvCycleInfo)
        rvHistory = view.findViewById(R.id.rvHistory)
    }
    
    private fun setupCalendar() {
        calendarView.setOnDateChangeListener { _, year, month, dayOfMonth ->
            val calendar = Calendar.getInstance()
            calendar.set(year, month, dayOfMonth)
            selectedDate = calendar.time
            
            tvSelectedDate.text = DateUtils.formatDate(selectedDate)
            updateSelectedDateInfo()
        }
        
        // Set initial selected date
        tvSelectedDate.text = DateUtils.formatDate(Date())
    }
    
    private fun setupRecyclerView() {
        rvHistory.layoutManager = LinearLayoutManager(context)
        cycleHistoryAdapter = CycleHistoryAdapter(cycleEntries)
        rvHistory.adapter = cycleHistoryAdapter
        
        // Set fixed size to improve performance since we know the RecyclerView has a fixed height
        rvHistory.setHasFixedSize(true)
    }
    
    private fun loadCycleData() {
        viewLifecycleOwner.lifecycleScope.launch {
            // Set date range for 12 months before and after today for more history
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.MONTH, -12)
            val startDate = calendar.time
            
            calendar.add(Calendar.MONTH, 24)
            val endDate = calendar.time
            
            cycleDao.getCycleEntriesInRange(startDate, endDate).collect { entries ->
                cycleEntries.clear()
                cycleEntries.addAll(entries)
                
                // Make sure the adapter updates the view
                cycleHistoryAdapter?.notifyDataSetChanged()
                
                highlightPeriodDays()
                updateSelectedDateInfo()
            }
        }
    }
    
    private fun highlightPeriodDays() {
        // For a real implementation, you would need to use a custom calendar view
        // or a third-party library to highlight dates. This is just a placeholder.
        // Consider using libraries like MaterialCalendarView
    }
    
    private fun updateSelectedDateInfo() {
        // Find if the selected date falls within any period
        var isPeriodDay = false
        var isFertileDay = false
        var isOvulationDay = false
        
        viewLifecycleOwner.lifecycleScope.launch {
            val entries = cycleEntries.toList()
            
            for (entry in entries) {
                if (entry.endDate == null) {
                    // Ongoing period
                    if (!DateUtils.areSameDay(selectedDate, entry.startDate) && 
                        selectedDate.after(entry.startDate)) {
                        isPeriodDay = true
                        break
                    }
                } else {
                    // Completed period
                    if ((DateUtils.areSameDay(selectedDate, entry.startDate) || 
                         selectedDate.after(entry.startDate)) && 
                        (DateUtils.areSameDay(selectedDate, entry.endDate) || 
                         selectedDate.before(entry.endDate))) {
                        isPeriodDay = true
                        break
                    }
                }
                
                // Check for ovulation (approximately 14 days before next period)
                val avgCycleLength = 28 // Default or calculate from history
                val ovulationDate = DateUtils.addDays(entry.startDate, avgCycleLength - 14)
                
                if (DateUtils.areSameDay(selectedDate, ovulationDate)) {
                    isOvulationDay = true
                }
                
                // Check for fertile window (5 days before and 1 day after ovulation)
                val fertileStartDate = DateUtils.addDays(ovulationDate, -5)
                val fertileEndDate = DateUtils.addDays(ovulationDate, 1)
                
                if ((DateUtils.areSameDay(selectedDate, fertileStartDate) || 
                     selectedDate.after(fertileStartDate)) && 
                    (DateUtils.areSameDay(selectedDate, fertileEndDate) || 
                     selectedDate.before(fertileEndDate))) {
                    isFertileDay = true
                }
            }
            
            updateInfoText(isPeriodDay, isFertileDay, isOvulationDay)
        }
    }
    
    private fun updateInfoText(isPeriodDay: Boolean, isFertileDay: Boolean, isOvulationDay: Boolean) {
        when {
            isPeriodDay -> {
                tvCycleInfo.text = "Period day"
                tvCycleInfo.setTextColor(resources.getColor(R.color.colorPeriod, null))
            }
            isOvulationDay -> {
                tvCycleInfo.text = "Ovulation day"
                tvCycleInfo.setTextColor(resources.getColor(R.color.colorOvulation, null))
            }
            isFertileDay -> {
                tvCycleInfo.text = "Fertile day"
                tvCycleInfo.setTextColor(resources.getColor(R.color.colorFertile, null))
            }
            else -> {
                tvCycleInfo.text = "Regular day"
                tvCycleInfo.setTextColor(resources.getColor(R.color.colorRegular, null))
            }
        }
    }
    
    inner class CycleHistoryAdapter(private val entries: List<CycleEntry>) : 
        RecyclerView.Adapter<CycleHistoryAdapter.ViewHolder>() {
        
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_cycle_history, parent, false)
            return ViewHolder(view)
        }
        
        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val entry = entries[position]
            holder.bind(entry)
        }
        
        override fun getItemCount(): Int = entries.size
        
        inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val tvDate: TextView = itemView.findViewById(R.id.tvDate)
            private val tvPeriodLength: TextView = itemView.findViewById(R.id.tvPeriodLength)
            private val tvSymptoms: TextView = itemView.findViewById(R.id.tvSymptoms)
            
            fun bind(entry: CycleEntry) {
                val startDateText = DateUtils.formatDate(entry.startDate, "MMM dd, yyyy")
                val endDateText = if (entry.endDate != null) {
                    DateUtils.formatDate(entry.endDate!!, "MMM dd, yyyy")
                } else {
                    "Ongoing"
                }
                
                tvDate.text = "$startDateText - $endDateText"
                
                val periodLength = entry.periodLength ?: if (entry.endDate != null) {
                    DateUtils.getDaysBetween(entry.startDate, entry.endDate!!) + 1
                } else {
                    DateUtils.getDaysBetween(entry.startDate, Date()) + 1
                }
                
                tvPeriodLength.text = "Duration: $periodLength days"
                
                val symptoms = if (entry.symptoms.isEmpty()) "No symptoms recorded" 
                               else entry.symptoms.joinToString(", ")
                tvSymptoms.text = "Symptoms: $symptoms"
            }
        }
    }
} 