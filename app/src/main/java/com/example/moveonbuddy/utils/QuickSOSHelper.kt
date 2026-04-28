package com.example.moveonbuddy.utils

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.Location
import android.os.Looper
import android.telephony.SmsManager
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.Toast
import androidx.cardview.widget.CardView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleCoroutineScope
import com.example.moveonbuddy.R
import com.example.moveonbuddy.SOSActivity
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

/**
 * Helper class to provide quick SOS access from any screen via long press
 */
class QuickSOSHelper {
    companion object {
        // Constants
        private const val LONG_PRESS_DURATION = 2000L // 2 seconds
        private const val LOCATION_TIMEOUT = 10000L // 10 seconds timeout for location
        private const val LOCATION_PERMISSION_REQUEST = 102
        private const val SMS_PERMISSION_REQUEST = 103
        private const val PREFS_NAME = "sos_preferences"
        private const val KEY_EMERGENCY_NUMBER = "emergency_contact_number"
        private const val KEY_EMERGENCY_MESSAGE = "emergency_message"
        
        // Properties
        private var sosButton: CardView? = null
        private var sosButtonImage: ImageView? = null
        private var contextRef: WeakReference<Activity>? = null
        private var rootView: ViewGroup? = null
        private var snackbar: Snackbar? = null
        private var sosCoroutineJob: Job? = null
        private var fusedLocationClient: FusedLocationProviderClient? = null
        private var locationCallback: LocationCallback? = null
        
        // Default emergency settings (can be overridden by saved preferences)
        private const val DEFAULT_EMERGENCY_NUMBER = "9468735471" // Replace with appropriate default
        private const val DEFAULT_EMERGENCY_MESSAGE = "SOS Urgent Emergency"
        
        /**
         * Sets up the Quick SOS access button on the screen.
         * @param activity The activity context
         * @param lifecycleScope The lifecycle scope for coroutines
         */
        fun setup(activity: Activity, lifecycleScope: LifecycleCoroutineScope) {
            // Store a weak reference to avoid memory leaks
            contextRef = WeakReference(activity)
            
            // Initialize the FusedLocationClient
            fusedLocationClient = LocationServices.getFusedLocationProviderClient(activity)
            
            // Inflate the SOS button
            val inflater = LayoutInflater.from(activity)
            val sosView = inflater.inflate(R.layout.view_quick_sos, null)
            
            // Get references to views
            sosButton = sosView.findViewById(R.id.sosButton)
            sosButtonImage = sosView.findViewById(R.id.sosButtonImage)
            
            // Create layout params for the button
            val params = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = activity.resources.getDimensionPixelSize(R.dimen.quick_sos_margin)
                rightMargin = activity.resources.getDimensionPixelSize(R.dimen.quick_sos_margin)
                gravity = android.view.Gravity.BOTTOM or android.view.Gravity.END
            }
            
            // Find the root view of the activity
            rootView = activity.findViewById(android.R.id.content)
            
            // Add SOS button to the root view
            rootView?.addView(sosView, params)
            
            // Set up touch listener for long press
            sosButton?.setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        // Start the countdown when button is pressed
                        startSOSCountdown(lifecycleScope)
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        // Cancel countdown when button is released
                        cancelSOSCountdown()
                        true
                    }
                    else -> false
                }
            }
            
            // Check and request permissions if needed
            val context = activity
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                    context,
                    arrayOf(
                        Manifest.permission.SEND_SMS,
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ),
                    SMS_PERMISSION_REQUEST
                )
            }
        }
        
        /**
         * Cleans up resources when activity is paused/destroyed
         */
        fun cleanup() {
            cancelSOSCountdown()
            sosButton?.setOnTouchListener(null)
            rootView?.removeView(sosButton?.parent as? ViewGroup)
            sosButton = null
            sosButtonImage = null
            
            // Remove location callback if active
            locationCallback?.let {
                fusedLocationClient?.removeLocationUpdates(it)
            }
            
            fusedLocationClient = null
            locationCallback = null
            contextRef = null
            rootView = null
        }
        
        /**
         * Starts the SOS countdown when button is long-pressed
         */
        private fun startSOSCountdown(lifecycleScope: LifecycleCoroutineScope) {
            val context = contextRef?.get() ?: return

            // Show a Snackbar to indicate long press is active
            rootView?.let {
                snackbar = Snackbar.make(
                    it,
                    "Hold for ${LONG_PRESS_DURATION/1000} seconds to send SOS message",
                    Snackbar.LENGTH_INDEFINITE
                )
                snackbar?.show()
            }
            
            // Change button color to indicate active press
            sosButton?.setCardBackgroundColor(Color.RED)
            sosButton?.startAnimation(android.view.animation.AnimationUtils.loadAnimation(context, android.R.anim.fade_in))
            
            // Start coroutine for countdown
            sosCoroutineJob = lifecycleScope.launch {
                delay(LONG_PRESS_DURATION)
                
                // After delay completes, add haptic feedback
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                    context.getSystemService(android.os.Vibrator::class.java)?.vibrate(
                        android.os.VibrationEffect.createOneShot(200, android.os.VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(android.os.Vibrator::class.java)?.vibrate(200)
                }
                
                // Send SOS message with location
                sendSOSWithLocation(context)
            }
        }
        
        /**
         * Get the saved emergency contact number or use default
         */
        private fun getEmergencyNumber(context: Context): String {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getString(KEY_EMERGENCY_NUMBER, DEFAULT_EMERGENCY_NUMBER) ?: DEFAULT_EMERGENCY_NUMBER
        }
        
        /**
         * Get the saved emergency message or use default
         */
        private fun getEmergencyMessage(context: Context): String {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getString(KEY_EMERGENCY_MESSAGE, DEFAULT_EMERGENCY_MESSAGE) ?: DEFAULT_EMERGENCY_MESSAGE
        }
        
        /**
         * Set the emergency contact number
         */
        fun setEmergencyNumber(context: Context, number: String) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_EMERGENCY_NUMBER, number).apply()
        }
        
        /**
         * Set the emergency message
         */
        fun setEmergencyMessage(context: Context, message: String) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_EMERGENCY_MESSAGE, message).apply()
        }
        
        /**
         * Sends SOS message with current location
         */
        private fun sendSOSWithLocation(context: Context) {
            // Check for permissions
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                
                Toast.makeText(context, "SMS or Location permission denied", Toast.LENGTH_LONG).show()
                
                // Request permissions again
                ActivityCompat.requestPermissions(
                    context as Activity,
                    arrayOf(
                        Manifest.permission.SEND_SMS,
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ),
                    SMS_PERMISSION_REQUEST
                )
                return
            }
            
            // Show a loading toast
            Toast.makeText(context, "Getting your location for emergency message...", Toast.LENGTH_SHORT).show()
            
            // First try to get the last known location
            fusedLocationClient?.lastLocation?.addOnSuccessListener { location ->
                if (location != null) {
                    // If we have a last known location, use it
                    sendSMSWithLocation(context, location)
                } else {
                    // If no last location, request a new location update
                    requestLocationUpdates(context)
                }
            }?.addOnFailureListener {
                // If getting last location fails, try to get a fresh location
                requestLocationUpdates(context)
            }
        }
        
        /**
         * Request a fresh location update
         */
        private fun requestLocationUpdates(context: Context) {
            // Create location request
            val locationRequest = LocationRequest.create().apply {
                priority = Priority.PRIORITY_HIGH_ACCURACY
                interval = 5000 // 5 seconds
                fastestInterval = 2000 // 2 seconds
            }
            
            // Define callback to handle location updates
            locationCallback = object : LocationCallback() {
                override fun onLocationResult(locationResult: LocationResult) {
                    super.onLocationResult(locationResult)
                    
                    // Get the latest location
                    val location = locationResult.lastLocation
                    
                    // Remove location updates to save battery
                    fusedLocationClient?.removeLocationUpdates(this)
                    
                    // Send SMS with location
                    if (location != null) {
                        sendSMSWithLocation(context, location)
                    } else {
                        // If location is still null, send SMS without location
                        sendSOSMessage(context, null)
                    }
                }
            }
            
            // Check permission again before requesting updates
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                fusedLocationClient?.requestLocationUpdates(
                    locationRequest,
                    locationCallback as LocationCallback,
                    Looper.getMainLooper()
                )
                
                // Set a timeout to ensure we don't wait forever for location
                (context as Activity).mainExecutor.execute {
                    android.os.Handler(Looper.getMainLooper()).postDelayed({
                        // If locationCallback is still registered, we didn't get a location in time
                        if (locationCallback != null) {
                            locationCallback?.let { callback ->
                                fusedLocationClient?.removeLocationUpdates(callback)
                            }
                            // Send SMS without location
                            sendSOSMessage(context, null)
                        }
                    }, LOCATION_TIMEOUT) // 10-second timeout
                }
            } else {
                // If permission is still denied, send SMS without location
                sendSOSMessage(context, null)
            }
        }
        
        /**
         * Send SMS with location information
         */
        private fun sendSMSWithLocation(context: Context, location: Location) {
            val latitude = location.latitude
            val longitude = location.longitude
            
            // Create a Google Maps link with the location
            val mapsLink = "https://maps.google.com/?q=$latitude,$longitude"
            
            // Build the message with the location link
            val baseMessage = getEmergencyMessage(context)
            val messageWithLocation = "$baseMessage\nMy current location: $mapsLink"
            
            // Send the SMS
            sendSOSMessage(context, messageWithLocation)
        }
        
        /**
         * Send the actual SMS message
         */
        private fun sendSOSMessage(context: Context, message: String?) {
            try {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) 
                        == PackageManager.PERMISSION_GRANTED) {
                    val smsManager = SmsManager.getDefault()
                    val baseMessage = getEmergencyMessage(context)
                    val finalMessage = message ?: baseMessage
                    val phoneNumber = getEmergencyNumber(context)
                    
                    // Handle long messages by dividing them
                    if (finalMessage.length > 160) {
                        val messageParts = smsManager.divideMessage(finalMessage)
                        smsManager.sendMultipartTextMessage(phoneNumber, null, messageParts, null, null)
                    } else {
                        smsManager.sendTextMessage(phoneNumber, null, finalMessage, null, null)
                    }
                    
                    // Show confirmation toast
                    Toast.makeText(context, "Emergency message sent to $phoneNumber!", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(context, "SMS permission denied", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to send emergency message: ${e.message}", Toast.LENGTH_LONG).show()
            }
            
            // Also open the SOSActivity
            try {
                val intent = Intent(context, SOSActivity::class.java)
                context.startActivity(intent)
            } catch (e: Exception) {
                // Handle any issues with starting the activity
            }
        }
        
        /**
         * Cancels the SOS countdown if button is released early
         */
        private fun cancelSOSCountdown() {
            // Cancel the coroutine job
            sosCoroutineJob?.cancel()
            sosCoroutineJob = null
            
            // Reset button color
            contextRef?.get()?.let { context ->
                sosButton?.setCardBackgroundColor(
                    ContextCompat.getColor(context, R.color.quick_sos_color)
                )
            }
            
            // Dismiss the Snackbar
            snackbar?.dismiss()
            snackbar = null
        }
    }
} 