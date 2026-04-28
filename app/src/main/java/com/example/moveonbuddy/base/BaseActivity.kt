package com.example.moveonbuddy.base

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

/**
 * Base activity that implements app lock functionality
 * All activities should extend this class to enable app lock
 */
abstract class BaseActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    override fun onPause() {
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
    }
} 