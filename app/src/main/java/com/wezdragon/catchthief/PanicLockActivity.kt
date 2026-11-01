package com.wezdragon.catchthief

import android.content.Context
import android.graphics.Color
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class PanicLockActivity : AppCompatActivity() {

    companion object {
        var instance: PanicLockActivity? = null
            private set
    }

    private val TAG = "PanicLockActivity"
    private var mediaPlayer: MediaPlayer? = null
    private var audioManager: AudioManager? = null
    private var originalVolume: Int = -1
    private lateinit var rootView: FrameLayout
    private lateinit var redAlertText: TextView
    private val flashHandler = Handler(Looper.getMainLooper())
    private var isRedColor = true

    private val flashRunnable = object : Runnable {
        override fun run() {
            rootView.setBackgroundColor(if (isRedColor) Color.RED else Color.BLUE)
            redAlertText.setTextColor(if (isRedColor) Color.YELLOW else Color.WHITE)
            isRedColor = !isRedColor
            flashHandler.postDelayed(this, 300)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        instance = this
        setupWindowFlags()
        
        rootView = FrameLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        
        redAlertText = TextView(this).apply {
            text = "RED ALERT"
            textSize = 64f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        
        rootView.addView(redAlertText)
        setContentView(rootView)
        rootView.setBackgroundColor(Color.BLACK)

        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        startAlarmSequence()
        startFlashing()
    }

    private fun setupWindowFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )
    }

    private fun startAlarmSequence() {
        try {
            originalVolume = audioManager?.getStreamVolume(AudioManager.STREAM_ALARM) ?: -1
            val maxVolume = audioManager?.getStreamMaxVolume(AudioManager.STREAM_ALARM) ?: 0
            audioManager?.setStreamVolume(AudioManager.STREAM_ALARM, maxVolume, 0)

            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                setDataSource(this@PanicLockActivity, alarmUri ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE))
                isLooping = true
                prepare()
                start()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα εκκίνησης συναγερμού: ${e.message}")
        }
    }

    private fun startFlashing() {
        flashHandler.post(flashRunnable)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance == this) {
            instance = null
        }
        flashHandler.removeCallbacks(flashRunnable)
        stopAlarm()
    }

    private fun stopAlarm() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
            mediaPlayer = null

            if (originalVolume != -1) {
                audioManager?.setStreamVolume(AudioManager.STREAM_ALARM, originalVolume, 0)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα παύσης συναγερμού: ${e.message}")
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {}
}
