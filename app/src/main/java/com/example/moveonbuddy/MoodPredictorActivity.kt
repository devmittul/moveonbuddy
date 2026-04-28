package com.example.moveonbuddy

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Matrix
import android.graphics.RectF
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.cardview.widget.CardView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.moveonbuddy.base.BaseActivity
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit

class MoodPredictorActivity : BaseActivity() {
    private lateinit var btnBack: CardView
    private lateinit var tvMoodStatus: TextView
    private lateinit var tvMoodDescription: TextView
    private lateinit var tvMoodEmoji: TextView
    private lateinit var cameraPreview: TextureView
    private lateinit var rvMoodHistory: RecyclerView
    private lateinit var moodHistoryAdapter: MoodHistoryAdapter
    private val moodHistoryList = mutableListOf<MoodEntry>()

    private lateinit var cameraManager: CameraManager
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var backgroundHandler: Handler? = null
    private var backgroundThread: HandlerThread? = null
    private var isCameraReady = false
    private var faceDetectedTime: Long = 0
    private var isAnalyzing = false
    private val FACE_DETECTION_DURATION = 1000L // 1 second
    private var lastAnalysisTime: Long = 0
    private val ANALYSIS_COOLDOWN = 3000L // 3 seconds between analyses
    private var isActivityPaused = false
    private var isActivityDestroyed = false

    // Camera state management
    private val cameraOpenCloseLock = Semaphore(1)
    private val stateCallback = object : CameraDevice.StateCallback() {
        override fun onOpened(camera: CameraDevice) {
            cameraOpenCloseLock.release()
            if (!isActivityDestroyed && !isActivityPaused) {
                cameraDevice = camera
                createCaptureSession()
                isCameraReady = true
            } else {
                synchronized(cameraOpenCloseLock) {
                    camera.close()
                }
            }
        }

        override fun onDisconnected(camera: CameraDevice) {
            cameraOpenCloseLock.release()
            synchronized(cameraOpenCloseLock) {
                camera.close()
                cameraDevice = null
                isCameraReady = false
            }
        }

        override fun onError(camera: CameraDevice, error: Int) {
            cameraOpenCloseLock.release()
            synchronized(cameraOpenCloseLock) {
                camera.close()
                cameraDevice = null
                isCameraReady = false
            }
            if (!isActivityDestroyed && !isActivityPaused) {
                runOnUiThread {
                    Toast.makeText(this@MoodPredictorActivity, "Camera error: $error", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    companion object {
        private const val TAG = "MoodPredictorActivity"
        private const val CAMERA_PERMISSION_REQUEST_CODE = 100
        private const val CAMERA_TIMEOUT_MS = 2500L
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mood_predictor)
        isActivityDestroyed = false

        initializeViews()
        setupClickListeners()
        setupRecyclerView()
    }

    override fun onStart() {
        super.onStart()
        if (!isActivityPaused && !isActivityDestroyed) {
            setupCamera()
        }
    }

    override fun onResume() {
        super.onResume()
        isActivityPaused = false
        if (!isActivityDestroyed) {
            if (cameraPreview.isAvailable) {
                setupCamera()
            } else {
                cameraPreview.surfaceTextureListener = surfaceTextureListener
            }
        }
    }

    override fun onPause() {
        isActivityPaused = true
        synchronized(cameraOpenCloseLock) {
            closeCamera()
        }
        stopBackgroundThread()
        super.onPause()
    }

    override fun onStop() {
        synchronized(cameraOpenCloseLock) {
            closeCamera()
        }
        stopBackgroundThread()
        super.onStop()
    }

    override fun onDestroy() {
        isActivityDestroyed = true
        synchronized(cameraOpenCloseLock) {
            closeCamera()
        }
        stopBackgroundThread()
        super.onDestroy()
    }

    private val surfaceTextureListener = object : TextureView.SurfaceTextureListener {
        override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
            if (!isActivityDestroyed && !isActivityPaused) {
                setupCamera()
            }
        }

        override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
            if (!isActivityDestroyed && !isActivityPaused) {
                configureTransform(width, height)
            }
        }

        override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
            synchronized(cameraOpenCloseLock) {
                closeCamera()
            }
            return true
        }

        override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {
            if (!isActivityDestroyed && !isActivityPaused) {
                checkForFace()
            }
        }
    }

    private fun initializeViews() {
        try {
            btnBack = findViewById(R.id.btnBack)
            tvMoodStatus = findViewById(R.id.tvMoodStatus)
            tvMoodDescription = findViewById(R.id.tvMoodDescription)
            tvMoodEmoji = findViewById(R.id.tvMoodEmoji)
            cameraPreview = findViewById(R.id.cameraPreview)
            rvMoodHistory = findViewById(R.id.rvMoodHistory)
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing views: ${e.message}")
            if (!isActivityDestroyed && !isActivityPaused) {
                Toast.makeText(this, "Error initializing views", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            finish()
        }
    }

    private fun setupRecyclerView() {
        moodHistoryAdapter = MoodHistoryAdapter(moodHistoryList)
        rvMoodHistory.layoutManager = LinearLayoutManager(this)
        rvMoodHistory.adapter = moodHistoryAdapter
    }

    private fun setupCamera() {
        if (isActivityDestroyed || isActivityPaused) return

        try {
            cameraManager = getSystemService(CAMERA_SERVICE) as CameraManager
            if (cameraPreview.isAvailable) {
                openCamera()
            } else {
                cameraPreview.surfaceTextureListener = surfaceTextureListener
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error setting up camera: ${e.message}")
            if (!isActivityDestroyed && !isActivityPaused) {
                Toast.makeText(this, "Error setting up camera", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun checkForFace() {
        if (!isCameraReady || isAnalyzing || isActivityPaused || isActivityDestroyed) return

        val currentTime = System.currentTimeMillis()
        
        // Check if enough time has passed since last analysis
        if (currentTime - lastAnalysisTime < ANALYSIS_COOLDOWN) return

        // Simulate face detection
        if (faceDetectedTime == 0L) {
            faceDetectedTime = currentTime
        } else if (currentTime - faceDetectedTime >= FACE_DETECTION_DURATION) {
            isAnalyzing = true
            lastAnalysisTime = currentTime
            analyzeMoodFromCamera()
            faceDetectedTime = 0L
        }
    }

    private fun openCamera() {
        if (isActivityDestroyed || isActivityPaused) return

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED) {
            requestCameraPermission()
            return
        }

        try {
            startBackgroundThread()
            
            if (!cameraOpenCloseLock.tryAcquire(CAMERA_TIMEOUT_MS, TimeUnit.MILLISECONDS)) {
                throw RuntimeException("Time out waiting to lock camera opening.")
            }

            val cameraId = cameraManager.cameraIdList.find { id ->
                try {
                    val characteristics = cameraManager.getCameraCharacteristics(id)
                    val facing = characteristics.get(CameraCharacteristics.LENS_FACING) as Int
                    facing == CameraCharacteristics.LENS_FACING_FRONT
                } catch (e: Exception) {
                    Log.e(TAG, "Error getting camera characteristics: ${e.message}")
                    false
                }
            } ?: cameraManager.cameraIdList[0]

            cameraManager.openCamera(cameraId, stateCallback, backgroundHandler)
        } catch (e: Exception) {
            Log.e(TAG, "Error opening camera: ${e.message}")
            if (!isActivityDestroyed && !isActivityPaused) {
                runOnUiThread {
                    Toast.makeText(this, "Error opening camera", Toast.LENGTH_SHORT).show()
                }
            }
            cameraOpenCloseLock.release()
        }
    }

    private fun createCaptureSession() {
        if (isActivityDestroyed || isActivityPaused) return

        try {
            val surfaceTexture = cameraPreview.surfaceTexture ?: return
            val surface = Surface(surfaceTexture)
            val captureRequestBuilder = cameraDevice?.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW)
            captureRequestBuilder?.addTarget(surface)

            // Set auto-focus and auto-exposure
            captureRequestBuilder?.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
            captureRequestBuilder?.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH)

            cameraDevice?.createCaptureSession(listOf(surface), object : CameraCaptureSession.StateCallback() {
                override fun onConfigured(session: CameraCaptureSession) {
                    if (!isActivityDestroyed && !isActivityPaused) {
                        captureSession = session
                        try {
                            captureRequestBuilder?.set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                            session.setRepeatingRequest(captureRequestBuilder?.build()!!, null, backgroundHandler)
                        } catch (e: Exception) {
                            Log.e(TAG, "Error starting preview: ${e.message}")
                        }
                    } else {
                        session.close()
                    }
                }

                override fun onConfigureFailed(session: CameraCaptureSession) {
                    if (!isActivityDestroyed && !isActivityPaused) {
                        runOnUiThread {
                            Toast.makeText(this@MoodPredictorActivity, "Failed to configure camera", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }, backgroundHandler)
        } catch (e: Exception) {
            Log.e(TAG, "Error creating capture session: ${e.message}")
        }
    }

    private fun analyzeMoodFromCamera() {
        if (isActivityDestroyed || isActivityPaused) return

        try {
            // Simulate mood detection
            val moods = listOf(
                MoodType.HAPPY to "😊",
                MoodType.SAD to "😢",
                MoodType.ANGRY to "😠",
                MoodType.ANXIOUS to "😰",
                MoodType.TIRED to "😴",
                MoodType.NEUTRAL to "😐"
            )
            val (randomMood, emoji) = moods.random()
            
            runOnUiThread {
                if (!isActivityDestroyed && !isActivityPaused) {
                    try {
                        updateMoodUI(randomMood, emoji)
                        addToHistory(randomMood, "Detected from camera")
                    } catch (e: Exception) {
                        Log.e(TAG, "Error updating UI: ${e.message}")
                    } finally {
                        isAnalyzing = false
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error analyzing mood: ${e.message}")
            if (!isActivityDestroyed && !isActivityPaused) {
                runOnUiThread {
                    Toast.makeText(this, "Error analyzing mood", Toast.LENGTH_SHORT).show()
                    isAnalyzing = false
                }
            }
        }
    }

    private fun updateMoodUI(mood: MoodType, emoji: String) {
        if (isActivityDestroyed || isActivityPaused) return

        try {
            tvMoodStatus.text = mood.displayName
            tvMoodEmoji.text = emoji
            tvMoodDescription.text = when (mood) {
                MoodType.HAPPY -> "You're feeling positive and energetic!"
                MoodType.SAD -> "It's okay to feel down sometimes. Would you like to talk about it?"
                MoodType.ANGRY -> "Take a deep breath. Let's find a way to calm down."
                MoodType.ANXIOUS -> "Try some deep breathing exercises to help calm your mind."
                MoodType.TIRED -> "Make sure to get enough rest and take care of yourself."
                MoodType.NEUTRAL -> "You're feeling balanced and calm."
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error updating mood UI: ${e.message}")
            throw e
        }
    }

    private fun addToHistory(mood: MoodType, description: String) {
        if (isActivityDestroyed || isActivityPaused) return

        try {
            val moodEntry = MoodEntry(
                mood = mood,
                description = description,
                date = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(Date())
            )
            moodHistoryList.add(0, moodEntry)
            moodHistoryAdapter.notifyItemInserted(0)
        } catch (e: Exception) {
            Log.e(TAG, "Error adding to history: ${e.message}")
            throw e
        }
    }

    private fun requestCameraPermission() {
        if (isActivityDestroyed || isActivityPaused) return

        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.CAMERA),
            CAMERA_PERMISSION_REQUEST_CODE
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == CAMERA_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openCamera()
            } else if (!isActivityDestroyed && !isActivityPaused) {
                Toast.makeText(this, "Camera permission is required for mood detection", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun startBackgroundThread() {
        try {
            backgroundThread = HandlerThread("CameraBackground").apply {
                start()
            }
            backgroundHandler = Handler(backgroundThread?.looper!!)
        } catch (e: Exception) {
            Log.e(TAG, "Error starting background thread: ${e.message}")
        }
    }

    private fun stopBackgroundThread() {
        try {
            backgroundThread?.quitSafely()
            try {
                backgroundThread?.join()
            } catch (e: InterruptedException) {
                Log.e(TAG, "Error joining background thread: ${e.message}")
            }
            backgroundThread = null
            backgroundHandler = null
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping background thread: ${e.message}")
        }
    }

    private fun closeCamera() {
        try {
            cameraOpenCloseLock.acquire()
            try {
                captureSession?.close()
                captureSession = null
                cameraDevice?.close()
                cameraDevice = null
                isCameraReady = false
                isAnalyzing = false
                faceDetectedTime = 0L
                lastAnalysisTime = 0L
            } finally {
                cameraOpenCloseLock.release()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error closing camera: ${e.message}")
            cameraOpenCloseLock.release()
        }
    }

    private fun configureTransform(viewWidth: Int, viewHeight: Int) {
        if (isActivityDestroyed || isActivityPaused) return

        try {
            val matrix = Matrix()
            val viewRect = RectF(0f, 0f, viewWidth.toFloat(), viewHeight.toFloat())
            val bufferRect = RectF(0f, 0f, cameraPreview.width.toFloat(), cameraPreview.height.toFloat())
            val centerX = viewRect.centerX()
            val centerY = viewRect.centerY()

            // Calculate the scale to maintain aspect ratio
            val scale = Math.max(
                viewWidth.toFloat() / cameraPreview.width,
                viewHeight.toFloat() / cameraPreview.height
            )

            // Center the preview
            bufferRect.offset(centerX - bufferRect.centerX(), centerY - bufferRect.centerY())
            matrix.setRectToRect(viewRect, bufferRect, Matrix.ScaleToFit.FILL)
            matrix.postScale(scale, scale, centerX, centerY)

            // Handle rotation
            val rotation = windowManager.defaultDisplay.rotation
            when (rotation) {
                Surface.ROTATION_0 -> {
                    // No rotation needed
                }
                Surface.ROTATION_90 -> {
                    matrix.postRotate(90f, centerX, centerY)
                }
                Surface.ROTATION_180 -> {
                    matrix.postRotate(180f, centerX, centerY)
                }
                Surface.ROTATION_270 -> {
                    matrix.postRotate(270f, centerX, centerY)
                }
            }

            // Apply the transform
            cameraPreview.setTransform(matrix)
        } catch (e: Exception) {
            Log.e(TAG, "Error configuring transform: ${e.message}")
        }
    }
}

enum class MoodType(val displayName: String) {
    HAPPY("Happy"),
    SAD("Sad"),
    ANGRY("Angry"),
    ANXIOUS("Anxious"),
    TIRED("Tired"),
    NEUTRAL("Neutral")
}

data class MoodEntry(
    val mood: MoodType,
    val description: String,
    val date: String
)

class MoodHistoryAdapter(private val moodHistory: List<MoodEntry>) : 
    RecyclerView.Adapter<MoodHistoryAdapter.MoodHistoryViewHolder>() {

    class MoodHistoryViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val moodIcon = view.findViewById<TextView>(R.id.tvMoodEmoji)
        val moodType = view.findViewById<TextView>(R.id.tvMoodType)
        val moodDescription = view.findViewById<TextView>(R.id.tvMoodDescription)
        val moodDate = view.findViewById<TextView>(R.id.tvMoodDate)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MoodHistoryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_mood_history, parent, false)
        return MoodHistoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: MoodHistoryViewHolder, position: Int) {
        val entry = moodHistory[position]
        
        holder.moodType.text = entry.mood.displayName
        holder.moodDescription.text = entry.description
        holder.moodDate.text = entry.date
        
        // Set mood emoji based on mood type
        val emoji = when (entry.mood) {
            MoodType.HAPPY -> "😊"
            MoodType.SAD -> "😢"
            MoodType.ANGRY -> "😠"
            MoodType.ANXIOUS -> "😰"
            MoodType.TIRED -> "😴"
            MoodType.NEUTRAL -> "😐"
        }
        holder.moodIcon.text = emoji
    }

    override fun getItemCount() = moodHistory.size
} 