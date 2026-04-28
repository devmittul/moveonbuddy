package com.example.moveonbuddy

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.AnimatedVectorDrawable
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import android.view.MotionEvent
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.AccelerateInterpolator
import android.view.animation.AnticipateInterpolator
import android.view.animation.BounceInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.airbnb.lottie.LottieAnimationView
import com.airbnb.lottie.LottieListener
import com.example.moveonbuddy.base.BaseActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class LetsFightActivity : BaseActivity() {
    private val TAG = "LetsFightActivity"
    
    // Game state
    private var bakchodiPoints = 0
    private var hitCount = 0
    
    // UI Elements
    private lateinit var tvPoints: TextView
    private lateinit var btnHit: MaterialButton
    private lateinit var animatedCharacter: LottieAnimationView
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        try {
            setContentView(R.layout.activity_lets_fight)
            
            // Initialize views
            initializeViews()
            
            // Set up button click listener
            setupButtonListener()
            
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing activity", e)
            Toast.makeText(this, "Error loading game. Please try again.", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
    
    private fun initializeViews() {
        // Find all view elements
        tvPoints = findViewById(R.id.tvPoints)
        btnHit = findViewById(R.id.btnHit)
        animatedCharacter = findViewById(R.id.animatedCharacter)
        
        // Set initial points
        updatePoints()
        
        // Set up the animation
        setupAnimation()
    }
    
    private fun setupAnimation() {
        // Set the animation file
        animatedCharacter.setAnimation(R.raw.fight_animation)
        animatedCharacter.loop(false) // Don't loop automatically
        animatedCharacter.repeatCount = 0 // Play only once
        animatedCharacter.addAnimatorUpdateListener { animation ->
            // Animation is playing
        }
    }
    
    private fun setupButtonListener() {
        btnHit.setOnClickListener {
            // Reset animation to start
            animatedCharacter.progress = 0f
            // Play the animation
            animatedCharacter.playAnimation()
            
            // Animate the character
            animateCharacter()
            
            // Increase hit count and points
            hitCount++
            bakchodiPoints += hitCount
            
            // Update points display
            updatePoints()
            
            // Reset hit count if it reaches 5
            if (hitCount >= 5) {
                hitCount = 0
            }
        }
    }
    
    private fun animateCharacter() {
        // Create a bounce animation
        val bounceAnim = ObjectAnimator.ofPropertyValuesHolder(
            animatedCharacter,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.2f, 1f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.2f, 1f)
        )
        bounceAnim.duration = 300
        bounceAnim.interpolator = BounceInterpolator()
        bounceAnim.start()
    }
    
    private fun updatePoints() {
        tvPoints.text = "Bakchodi Points: $bakchodiPoints"
    }
}
