package com.example.moveonbuddy

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.cardview.widget.CardView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.moveonbuddy.base.BaseActivity
import com.example.moveonbuddy.utils.QuickSOSHelper
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability

class MainActivity : BaseActivity() {
    private lateinit var btnAskMe: CardView
    private lateinit var btnLetsFight: CardView
    private lateinit var btnSOS: CardView
    private lateinit var btnTasks: CardView
    private lateinit var btnMoodPredictor: CardView
    private lateinit var btnMoodJournal: CardView

    companion object {
        private const val PERMISSIONS_REQUEST_CODE = 100
        private val REQUIRED_PERMISSIONS = arrayOf(
            Manifest.permission.CAMERA,
            Manifest.permission.SEND_SMS,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    }

    // Add test URLs
    private val TEST_URLS = listOf(
        "https://copilot.microsoft.com/chats/bKbCh69kqUwvPthhVAnGq",
        "https://www.google.com",
        "https://www.wikipedia.org",
        "https://www.github.com"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        // Ensure the window background is set immediately to prevent any default splash
        window.setBackgroundDrawableResource(R.color.colorBackground)
        
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        if (!checkGooglePlayServices()) {
            Toast.makeText(this, "Google Play Services is required", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        initializeViews()
        setupClickListeners()
        checkAndRequestPermissions()
    }

    override fun onResume() {
        super.onResume()
        try {
            // Setup Quick SOS button only in MainActivity
            if (!isFinishing && !isDestroyed) {
                QuickSOSHelper.setup(this, lifecycleScope)
                // Update points if needed
                updatePoints()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error setting up Quick SOS", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onPause() {
        super.onPause()
        try {
            // Cleanup Quick SOS button when leaving MainActivity
            QuickSOSHelper.cleanup()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onDestroy() {
        try {
            QuickSOSHelper.cleanup()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        super.onDestroy()
    }

    private fun initializeViews() {
        try {
            // Initialize main card views
            btnAskMe = findViewById(R.id.btnAskMe) ?: throw NullPointerException("btnAskMe not found")
            btnLetsFight = findViewById(R.id.btnLetsFight) ?: throw NullPointerException("btnLetsFight not found")
            btnSOS = findViewById(R.id.btnSOS) ?: throw NullPointerException("btnSOS not found")
            btnTasks = findViewById(R.id.btnTasks) ?: throw NullPointerException("btnTasks not found")
            btnMoodPredictor = findViewById(R.id.btnMoodPredictor) ?: throw NullPointerException("btnMoodPredictor not found")
            btnMoodJournal = findViewById(R.id.btnMoodJournal) ?: throw NullPointerException("btnMoodJournal not found")
            
        } catch (e: Exception) {
            e.printStackTrace()
            // Show a more helpful error message
            val errorMsg = "Error initializing views: ${e.message}"
            Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show()
            
            // Log the error
            android.util.Log.e("MainActivity", errorMsg, e)
            
            // Don't finish the activity immediately to allow seeing the error message
            // Instead, disable functionality that might crash
            Handler(mainLooper).postDelayed({ finish() }, 3000)
        }
    }

    private fun setupClickListeners() {
        try {
            // AskMe button - should launch AskMeActivity
            btnAskMe.setOnClickListener {
                val intent = Intent(this, AskMeActivity::class.java)
                intent.putExtra("url", "https://www.bing.com/chat")
                startActivity(intent)
            }
            
            // Let's Fight button - should launch LetsFightActivity
            btnLetsFight.setOnClickListener {
                startActivity(Intent(this, LetsFightActivity::class.java))
            }
            
            // SOS button - should launch SOSActivity
            btnSOS.setOnClickListener {
                startActivity(Intent(this, SOSActivity::class.java))
            }
            
            // Tasks button - should launch TasksActivity
            btnTasks.setOnClickListener {
                startActivity(Intent(this, TasksActivity::class.java))
            }

            // Mood Predictor button - should launch MoodPredictorActivity
            btnMoodPredictor.setOnClickListener {
                startActivity(Intent(this, MoodPredictorActivity::class.java))
            }

            // Mood Journal button - should launch MoodJournalActivity
            btnMoodJournal.setOnClickListener {
                startActivity(Intent(this, MoodJournalActivity::class.java))
            }
            
            // Cycle Buddy button - should launch CycleBuddyActivity
            findViewById<CardView>(R.id.btnCycleBuddy)?.setOnClickListener {
                startActivity(Intent(this, CycleBuddyActivity::class.java))
            }
            
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error setting up click listeners: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun launchWebView(url: String) {
        try {
            val intent = Intent(this, WebViewActivity::class.java)
            intent.putExtra("url", url)
            startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error launching WebView: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updatePoints() {
        try {
            // Remove the code to update points since tvPoints doesn't exist
            // tvPoints.text = "0" // Replace with actual points from your data source
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun checkGooglePlayServices(): Boolean {
        val googleApiAvailability = GoogleApiAvailability.getInstance()
        val resultCode = googleApiAvailability.isGooglePlayServicesAvailable(this)
        if (resultCode != ConnectionResult.SUCCESS) {
            if (googleApiAvailability.isUserResolvableError(resultCode)) {
                googleApiAvailability.getErrorDialog(this, resultCode, 2404)?.show()
            }
            return false
        }
        return true
    }

    private fun checkAndRequestPermissions() {
        val permissionsToRequest = mutableListOf<String>()
        
        for (permission in REQUIRED_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(permission)
            }
        }
        
        if (permissionsToRequest.isNotEmpty()) {
            ActivityCompat.requestPermissions(
                this,
                permissionsToRequest.toTypedArray(),
                PERMISSIONS_REQUEST_CODE
            )
        }
    }

    private fun checkCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestCameraPermission() {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.CAMERA),
            PERMISSIONS_REQUEST_CODE
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSIONS_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                // All permissions granted
                Toast.makeText(this, "All permissions granted", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Some permissions were denied", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
