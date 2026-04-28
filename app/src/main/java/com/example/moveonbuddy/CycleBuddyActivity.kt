package com.example.moveonbuddy

import android.os.Bundle
import android.widget.ImageView
import androidx.cardview.widget.CardView
import androidx.fragment.app.Fragment
import com.example.moveonbuddy.base.BaseActivity
import com.example.moveonbuddy.fragments.CycleCalendarFragment
import com.example.moveonbuddy.fragments.CycleHomeFragment
import com.example.moveonbuddy.fragments.CycleInsightsFragment
import com.example.moveonbuddy.fragments.CycleSymptomFragment
import com.example.moveonbuddy.fragments.CycleHomeFragment.NavigationHost
import com.google.android.material.bottomnavigation.BottomNavigationView

class CycleBuddyActivity : BaseActivity(), NavigationHost {
    private lateinit var btnBack: CardView
    private lateinit var bottomNav: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cycle_buddy)

        initializeViews()
        setupClickListeners()
        setupBottomNavigation()

        // Start with the home fragment
        loadFragment(CycleHomeFragment())
    }

    private fun initializeViews() {
        btnBack = findViewById(R.id.btnBack)
        bottomNav = findViewById(R.id.bottomNavigation)
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            finish()
        }
    }

    private fun setupBottomNavigation() {
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> loadFragment(CycleHomeFragment())
                R.id.nav_calendar -> loadFragment(CycleCalendarFragment())
                R.id.nav_symptoms -> loadFragment(CycleSymptomFragment())
                R.id.nav_insights -> loadFragment(CycleInsightsFragment())
                else -> false
            }
        }
    }

    private fun loadFragment(fragment: Fragment): Boolean {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
        return true
    }
    
    override fun navigateTo(position: Int) {
        bottomNav.selectedItemId = when(position) {
            0 -> R.id.nav_home
            1 -> R.id.nav_calendar
            2 -> R.id.nav_symptoms
            3 -> R.id.nav_insights
            else -> R.id.nav_home
        }
    }
} 