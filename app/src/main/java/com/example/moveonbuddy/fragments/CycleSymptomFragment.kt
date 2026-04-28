package com.example.moveonbuddy.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.moveonbuddy.R
import com.example.moveonbuddy.database.AppDatabase
import com.example.moveonbuddy.database.CycleDao
import com.example.moveonbuddy.database.CycleEntry
import com.example.moveonbuddy.database.CycleSymptom
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.*

class CycleSymptomFragment : Fragment() {
    private lateinit var tvCurrentDate: TextView
    private lateinit var chipGroupPhysical: ChipGroup
    private lateinit var chipGroupEmotional: ChipGroup
    private lateinit var rvCommonSymptoms: RecyclerView
    private lateinit var btnSave: MaterialButton
    private lateinit var symptomsAdapter: SymptomAdapter
    
    private lateinit var cycleDao: CycleDao
    private val selectedSymptoms = mutableListOf<String>()
    private var currentEntry: CycleEntry? = null
    
    // Lists of common symptoms by category
    private val physicalSymptoms = listOf(
        "Cramps", "Headache", "Backache", "Fatigue", 
        "Bloating", "Breast tenderness", "Acne"
    )
    
    private val emotionalSymptoms = listOf(
        "Mood swings", "Irritability", "Anxiety", 
        "Depression", "Food cravings", "Insomnia"
    )
    
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_cycle_symptom, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // Initialize database
        val db = AppDatabase.getDatabase(requireContext())
        cycleDao = db.cycleDao()
        
        initViews(view)
        setupSymptomChips()
        loadCurrentEntry()
        setupClickListeners()
    }
    
    private fun initViews(view: View) {
        tvCurrentDate = view.findViewById(R.id.tvCurrentDate)
        chipGroupPhysical = view.findViewById(R.id.chipGroupPhysical)
        chipGroupEmotional = view.findViewById(R.id.chipGroupEmotional)
        rvCommonSymptoms = view.findViewById(R.id.rvCommonSymptoms)
        btnSave = view.findViewById(R.id.btnSave)
        
        // Set current date
        tvCurrentDate.text = "Today, ${java.text.SimpleDateFormat("MMM dd", Locale.getDefault()).format(Date())}"
    }
    
    private fun setupSymptomChips() {
        // Add physical symptom chips
        for (symptom in physicalSymptoms) {
            addChip(chipGroupPhysical, symptom)
        }
        
        // Add emotional symptom chips
        for (symptom in emotionalSymptoms) {
            addChip(chipGroupEmotional, symptom)
        }
    }
    
    private fun addChip(chipGroup: ChipGroup, symptom: String) {
        val chip = layoutInflater.inflate(
            R.layout.item_chip_symptom, chipGroup, false
        ) as Chip
        
        chip.text = symptom
        chip.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                if (!selectedSymptoms.contains(symptom)) {
                    selectedSymptoms.add(symptom)
                }
            } else {
                selectedSymptoms.remove(symptom)
            }
        }
        
        chipGroup.addView(chip)
    }
    
    private fun loadCurrentEntry() {
        viewLifecycleOwner.lifecycleScope.launch {
            val latestEntry = cycleDao.getLatestCycleEntry().first()
            currentEntry = latestEntry
            
            // If latest entry has an end date, it's not active, so symptoms
            // will be for a new entry. If it has no end date, it's active
            // and we can edit its symptoms.
            if (latestEntry != null && latestEntry.endDate == null) {
                // Set previously selected symptoms
                for (symptom in latestEntry.symptoms) {
                    selectedSymptoms.add(symptom)
                    setChipChecked(symptom)
                }
            }
        }
    }
    
    private fun setChipChecked(symptom: String) {
        // Check the physical symptoms
        for (i in 0 until chipGroupPhysical.childCount) {
            val chip = chipGroupPhysical.getChildAt(i) as? Chip
            if (chip?.text == symptom) {
                chip.isChecked = true
                return
            }
        }
        
        // Check the emotional symptoms
        for (i in 0 until chipGroupEmotional.childCount) {
            val chip = chipGroupEmotional.getChildAt(i) as? Chip
            if (chip?.text == symptom) {
                chip.isChecked = true
                return
            }
        }
    }
    
    private fun setupClickListeners() {
        btnSave.setOnClickListener {
            saveSymptoms()
        }
    }
    
    private fun saveSymptoms() {
        if (selectedSymptoms.isEmpty()) {
            // Nothing to save
            return
        }
        
        viewLifecycleOwner.lifecycleScope.launch {
            if (currentEntry != null && currentEntry?.endDate == null) {
                // Update existing entry
                val updatedEntry = currentEntry!!.copy(
                    symptoms = selectedSymptoms
                )
                cycleDao.updateCycleEntry(updatedEntry)
            } else {
                // Create a new entry or log with current date and symptoms
                // For simplicity, in a real app you might want to have a separate
                // symptoms log rather than creating a new cycle entry
            }
            
            // Show confirmation to user
            btnSave.text = "Saved!"
            btnSave.isEnabled = false
            
            // Reset after a delay
            val handler = android.os.Handler(android.os.Looper.getMainLooper())
            handler.postDelayed({
                btnSave.text = "Save Symptoms"
                btnSave.isEnabled = true
            }, 2000)
        }
    }
    
    class SymptomAdapter(
        private val symptoms: List<String>,
        private val onSymptomSelected: (String, Boolean) -> Unit
    ) : RecyclerView.Adapter<SymptomAdapter.ViewHolder>() {
        
        private val selectedSymptoms = mutableSetOf<String>()
        
        inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val chipSymptom: Chip = itemView.findViewById(R.id.chipSymptom)
            
            fun bind(symptom: String) {
                chipSymptom.text = symptom
                chipSymptom.isChecked = selectedSymptoms.contains(symptom)
                
                chipSymptom.setOnCheckedChangeListener { _, isChecked ->
                    if (isChecked) {
                        selectedSymptoms.add(symptom)
                    } else {
                        selectedSymptoms.remove(symptom)
                    }
                    onSymptomSelected(symptom, isChecked)
                }
            }
        }
        
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_symptom, parent, false)
            return ViewHolder(view)
        }
        
        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            holder.bind(symptoms[position])
        }
        
        override fun getItemCount() = symptoms.size
        
        fun setSelected(symptom: String, isSelected: Boolean) {
            if (isSelected) {
                selectedSymptoms.add(symptom)
            } else {
                selectedSymptoms.remove(symptom)
            }
            notifyDataSetChanged()
        }
    }
} 