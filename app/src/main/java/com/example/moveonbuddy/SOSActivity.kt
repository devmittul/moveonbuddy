package com.example.moveonbuddy

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Bundle
import android.telephony.SmsManager
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.moveonbuddy.base.BaseActivity
import java.util.Random
import androidx.cardview.widget.CardView

class SOSActivity : BaseActivity() {
    
    private val TAG = "SOSActivity"
    private val SMS_PERMISSION_REQUEST = 101
    private lateinit var sharedPreferences: SharedPreferences
    
    // Default phone number - fixed and not editable by user
    private val DEFAULT_PHONE_NUMBER = "9468735471"
    
    // Fun pre-defined messages
    private val funMessages = arrayOf(
        "Help! I'm stuck in a meeting that won't end.",
        "SOS: My Netflix show ended. Need recommendations!",
        "URGENT: Pizza or burger for dinner?",
        "Mh Rusedi Hu 😏",
        "Code Red: Too many unmatched socks!",
        "My phone battery is at 5% and I forgot my charger!",
        "Mayday! I'm bored. Entertain me!",
        "Alert! I'm about to impulse shop online."
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fun_sos)
        
        Log.d(TAG, "Fun SOS Activity onCreate starting")
        
        // Initialize SharedPreferences
        sharedPreferences = getSharedPreferences("fun_sos_preferences", Context.MODE_PRIVATE)
        
        try {
            // Set up template buttons to send messages immediately
            setupDirectSendButtons()
            
            // Set up back button
            findViewById<CardView>(R.id.btnBack).setOnClickListener {
                finish()
            }
            
            // Request SMS permission if needed
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) 
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                    this, 
                    arrayOf(Manifest.permission.SEND_SMS),
                    SMS_PERMISSION_REQUEST
                )
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set up Fun Message screen", e)
            showErrorMessage("Failed to initialize screen: ${e.message}")
            finish()
        }
    }
    
    private fun setupDirectSendButtons() {
        // Template buttons for direct sending
        val btnTemplate1 = findViewById<CardView>(R.id.btnTemplate1)
        val btnTemplate2 = findViewById<CardView>(R.id.btnTemplate2)
        val btnTemplate3 = findViewById<CardView>(R.id.btnTemplate3)
        val btnTemplate4 = findViewById<CardView>(R.id.btnTemplate4)

        val btnBack = findViewById<CardView>(R.id.btnBack)

        // Set click listeners for template buttons
        btnTemplate1.setOnClickListener {
            sendFunMessage("DND Emergency")
        }

        btnTemplate2.setOnClickListener {
            sendFunMessage("Mh rusedi tu teru😏😏😒")
        }

        btnTemplate3.setOnClickListener {
            sendFunMessage("boor hova yrr")
        }
        
        btnTemplate4.setOnClickListener {
            sendFunMessage("bhukh lag ri hai yrr")
        }
    }
    
    private fun sendFunMessage(message: String) {
        try {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) 
                    == PackageManager.PERMISSION_GRANTED) {
                val smsManager = SmsManager.getDefault()
                
                // Handle long messages by dividing them
                if (message.length > 160) {
                    val messageParts = smsManager.divideMessage(message)
                    smsManager.sendMultipartTextMessage(DEFAULT_PHONE_NUMBER, null, messageParts, null, null)
                } else {
                    smsManager.sendTextMessage(DEFAULT_PHONE_NUMBER, null, message, null, null)
                }
                
                showToast("Message sent!")
            } else {
                ActivityCompat.requestPermissions(
                    this, 
                    arrayOf(Manifest.permission.SEND_SMS),
                    SMS_PERMISSION_REQUEST
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send SMS", e)
            showToast("Failed to send message")
        }
    }
    
    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
    
    private fun showErrorMessage(message: String) {
        try {
            val intent = Intent(this, MainActivity::class.java)
            intent.putExtra("ERROR_MESSAGE", message)
            startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to show error message", e)
        }
    }
    
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        if (requestCode == SMS_PERMISSION_REQUEST) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                showToast("SMS permission granted")
            } else {
                showToast("SMS permission denied - Cannot send messages")
            }
        }
    }
}
