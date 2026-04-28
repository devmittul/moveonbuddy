package com.example.moveonbuddy

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.cardview.widget.CardView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.moveonbuddy.base.BaseActivity
import com.example.moveonbuddy.database.AppDatabase
import com.example.moveonbuddy.database.JournalDao
import com.example.moveonbuddy.database.JournalEntry
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

class MoodJournalActivity : BaseActivity() {
    private lateinit var btnBack: CardView
    private lateinit var emojiContainer: View
    private lateinit var etJournalEntry: TextInputEditText
    private lateinit var chipGroupTriggers: ChipGroup
    private lateinit var btnSave: MaterialButton
    private lateinit var rvJournalHistory: RecyclerView
    private lateinit var journalHistoryAdapter: JournalHistoryAdapter
    private lateinit var btnRecordAudio: MaterialButton
    private lateinit var btnPlayAudio: MaterialButton
    private lateinit var tvRecordingStatus: TextView
    private lateinit var tvRecordingDuration: TextView
    
    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null
    private var audioFile: File? = null
    private var isRecording = false
    private var isPlaying = false
    private var recordingStartTime: Long = 0
    private val recordingHandler = Handler(Looper.getMainLooper())
    private val recordingRunnable = object : Runnable {
        override fun run() {
            if (isRecording) {
                updateRecordingDuration()
                recordingHandler.postDelayed(this, 1000)
            }
        }
    }
    
    private val journalHistoryList = mutableListOf<JournalEntry>()
    private var selectedEmoji: String = "😊"
    private val emojis = listOf(
        "😊", "😢", "😠", "😰", "😴", "😐",
        "😍", "😔", "😤", "😨", "😪", "😶"
    )
    private lateinit var journalDao: JournalDao

    companion object {
        private const val AUDIO_PERMISSION_REQUEST_CODE = 200
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mood_journal)

        // Initialize database
        val db = AppDatabase.getDatabase(this)
        journalDao = db.journalDao()

        initializeViews()
        setupClickListeners()
        setupEmojiSelection()
        setupRecyclerView()
        checkAudioPermission()
        loadJournalEntries()
    }

    private fun loadJournalEntries() {
        lifecycleScope.launch {
            journalDao.getAllEntries().collect { entries ->
                journalHistoryList.clear()
                journalHistoryList.addAll(entries)
                journalHistoryAdapter.notifyDataSetChanged()
            }
        }
    }

    private fun initializeViews() {
        btnBack = findViewById(R.id.btnBack)
        emojiContainer = findViewById(R.id.emojiContainer)
        etJournalEntry = findViewById(R.id.etJournalEntry)
        chipGroupTriggers = findViewById(R.id.chipGroupTriggers)
        btnSave = findViewById(R.id.btnSave)
        rvJournalHistory = findViewById(R.id.rvJournalHistory)
        btnRecordAudio = findViewById(R.id.btnRecordAudio)
        btnPlayAudio = findViewById(R.id.btnPlayAudio)
        tvRecordingStatus = findViewById(R.id.tvRecordingStatus)
        tvRecordingDuration = findViewById(R.id.tvRecordingDuration)
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            finish()
        }

        btnSave.setOnClickListener {
            saveJournalEntry()
        }

        btnRecordAudio.setOnClickListener {
            if (isRecording) {
                stopRecording()
            } else {
                startRecording()
            }
        }

        btnPlayAudio.setOnClickListener {
            if (isPlaying) {
                stopPlaying()
            } else {
                startPlaying()
            }
        }
    }

    private fun checkAudioPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) 
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                AUDIO_PERMISSION_REQUEST_CODE
            )
        }
    }

    private fun startRecording() {
        try {
            audioFile = File(getExternalFilesDir(Environment.DIRECTORY_MUSIC),
                "mood_journal_${System.currentTimeMillis()}.3gp")
            
            mediaRecorder = MediaRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP)
                setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB)
                setOutputFile(audioFile?.absolutePath)
                prepare()
                start()
            }
            
            isRecording = true
            recordingStartTime = System.currentTimeMillis()
            recordingHandler.post(recordingRunnable)
            
            btnRecordAudio.text = "Stop Recording"
            tvRecordingStatus.text = "Recording..."
            tvRecordingDuration.visibility = View.VISIBLE
            tvRecordingDuration.text = "00:00"
            btnPlayAudio.visibility = View.GONE
        } catch (e: IOException) {
            e.printStackTrace()
            Toast.makeText(this, "Failed to start recording", Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopRecording() {
        mediaRecorder?.apply {
            stop()
            release()
        }
        mediaRecorder = null
        isRecording = false
        recordingHandler.removeCallbacks(recordingRunnable)
        
        btnRecordAudio.text = "Record Audio"
        tvRecordingStatus.text = "Recording saved"
        tvRecordingDuration.visibility = View.GONE
        btnPlayAudio.visibility = View.VISIBLE
    }

    private fun startPlaying() {
        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(audioFile?.absolutePath)
                prepare()
                start()
            }
            
            mediaPlayer?.setOnCompletionListener {
                stopPlaying()
            }
            
            isPlaying = true
            btnPlayAudio.text = "Stop"
            tvRecordingStatus.text = "Playing..."
        } catch (e: IOException) {
            e.printStackTrace()
            Toast.makeText(this, "Failed to play recording", Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopPlaying() {
        mediaPlayer?.apply {
            stop()
            release()
        }
        mediaPlayer = null
        isPlaying = false
        btnPlayAudio.text = "Play"
        tvRecordingStatus.text = "Tap to start recording"
    }

    private fun setupEmojiSelection() {
        emojis.forEach { emoji ->
            val emojiView = TextView(this).apply {
                text = emoji
                textSize = 32f
                setPadding(16, 8, 16, 8)
                setOnClickListener {
                    selectedEmoji = emoji
                    updateEmojiSelection()
                }
            }
            (emojiContainer as ViewGroup).addView(emojiView)
        }
        updateEmojiSelection()
    }

    private fun updateEmojiSelection() {
        for (i in 0 until (emojiContainer as ViewGroup).childCount) {
            val view = (emojiContainer as ViewGroup).getChildAt(i) as TextView
            view.alpha = if (view.text == selectedEmoji) 1.0f else 0.5f
        }
    }

    private fun setupRecyclerView() {
        journalHistoryAdapter = JournalHistoryAdapter(journalHistoryList, lifecycleScope)
        journalHistoryAdapter.setJournalDao(journalDao)
        rvJournalHistory.layoutManager = LinearLayoutManager(this)
        rvJournalHistory.adapter = journalHistoryAdapter
    }

    private fun saveJournalEntry() {
        val entry = etJournalEntry.text.toString().trim()
        if (entry.isEmpty() && audioFile == null) {
            Toast.makeText(this, "Please write something or record audio", Toast.LENGTH_SHORT).show()
            return
        }

        val selectedTriggers = mutableListOf<String>()
        for (i in 0 until chipGroupTriggers.childCount) {
            val chip = chipGroupTriggers.getChildAt(i) as Chip
            if (chip.isChecked) {
                selectedTriggers.add(chip.text.toString())
            }
        }

        val journalEntry = JournalEntry(
            emoji = selectedEmoji,
            entry = entry,
            audioPath = audioFile?.absolutePath,
            triggers = selectedTriggers,
            date = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(Date())
        )

        lifecycleScope.launch {
            journalDao.insertEntry(journalEntry)
        }

        etJournalEntry.text?.clear()
        chipGroupTriggers.clearCheck()
        audioFile = null
        btnPlayAudio.visibility = View.GONE
        tvRecordingStatus.text = "Tap to start recording"
        Toast.makeText(this, "Journal entry saved", Toast.LENGTH_SHORT).show()
    }

    private fun updateRecordingDuration() {
        val duration = System.currentTimeMillis() - recordingStartTime
        val minutes = TimeUnit.MILLISECONDS.toMinutes(duration)
        val seconds = TimeUnit.MILLISECONDS.toSeconds(duration) % 60
        tvRecordingDuration.text = String.format("%02d:%02d", minutes, seconds)
    }

    override fun onDestroy() {
        super.onDestroy()
        mediaRecorder?.release()
        mediaPlayer?.release()
        journalHistoryAdapter.releaseMediaPlayer()
        recordingHandler.removeCallbacks(recordingRunnable)
    }
}

class JournalHistoryAdapter(
    private val journalHistory: MutableList<JournalEntry>,
    private val lifecycleScope: androidx.lifecycle.LifecycleCoroutineScope
) : RecyclerView.Adapter<JournalHistoryAdapter.JournalHistoryViewHolder>() {

    private var currentPlayingPosition = -1
    private var mediaPlayer: MediaPlayer? = null
    private lateinit var journalDao: JournalDao

    fun setJournalDao(dao: JournalDao) {
        journalDao = dao
    }

    class JournalHistoryViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val emoji: TextView = view.findViewById(R.id.tvEmoji)
        val entry: TextView = view.findViewById(R.id.tvEntry)
        val triggers: TextView = view.findViewById(R.id.tvTriggers)
        val date: TextView = view.findViewById(R.id.tvDate)
        val btnPlayAudio: MaterialButton = view.findViewById(R.id.btnPlayAudio)
        val btnDelete: MaterialButton = view.findViewById(R.id.btnDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): JournalHistoryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_journal_history, parent, false)
        return JournalHistoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: JournalHistoryViewHolder, position: Int) {
        val entry = journalHistory[position]
        holder.emoji.text = entry.emoji
        holder.entry.text = entry.entry
        holder.date.text = entry.date
        holder.triggers.text = entry.triggers.joinToString(", ")
        
        // Set up delete button
        holder.btnDelete.setOnClickListener {
            // Stop playing if this is the currently playing item
            if (position == currentPlayingPosition) {
                stopPlaying()
                currentPlayingPosition = -1
            }
            
            // Delete the audio file if it exists
            entry.audioPath?.let { audioPath ->
                File(audioPath).delete()
            }
            
            // Remove the entry from the database
            lifecycleScope.launch {
                journalDao.deleteEntry(entry)
            }
        }
        
        if (entry.audioPath != null) {
            holder.btnPlayAudio.visibility = View.VISIBLE
            holder.btnPlayAudio.text = if (position == currentPlayingPosition) "Stop" else "Play Audio"
            
            holder.btnPlayAudio.setOnClickListener {
                if (position == currentPlayingPosition) {
                    stopPlaying()
                    currentPlayingPosition = -1
                    holder.btnPlayAudio.text = "Play Audio"
                } else {
                    stopPlaying() // Stop any currently playing audio
                    startPlaying(entry.audioPath, position, holder.itemView.context)
                    currentPlayingPosition = position
                    holder.btnPlayAudio.text = "Stop"
                    notifyDataSetChanged() // Update all items to reflect the current playing state
                }
            }
        } else {
            holder.btnPlayAudio.visibility = View.GONE
        }
    }

    private fun startPlaying(audioPath: String, position: Int, context: Context) {
        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(audioPath)
                prepare()
                start()
            }
            
            mediaPlayer?.setOnCompletionListener {
                stopPlaying()
                currentPlayingPosition = -1
                notifyDataSetChanged()
            }
        } catch (e: IOException) {
            e.printStackTrace()
            Toast.makeText(context, "Failed to play recording", Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopPlaying() {
        mediaPlayer?.apply {
            stop()
            release()
        }
        mediaPlayer = null
    }

    override fun getItemCount() = journalHistory.size

    fun releaseMediaPlayer() {
        stopPlaying()
        currentPlayingPosition = -1
    }
} 