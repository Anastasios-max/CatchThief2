package com.wezdragon.catchthief

import android.app.KeyguardManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class PanicLockActivity : AppCompatActivity() {

    companion object {
        var instance: PanicLockActivity? = null
    }

    private var mediaPlayer: MediaPlayer? = null
    private lateinit var audioManager: AudioManager
    private var originalVolume: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        instance = this

        // 1. Πλήρες κλείδωμα οθόνης & μέγιστη φωτεινότητα
        setupLockscreenFlags()

        setContentView(R.layout.activity_panic_lock)

        // 2. Επιθετικό, γρήγορο Flashing Animation (300ms)
        val alertContainer = findViewById<LinearLayout>(R.id.alertContainer)
        alertContainer?.let { startFastStrobeAnimation(it) }

        // 3. Ενεργοποίηση επιλεγμένης σειρήνας στη διαπασών
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        playAlarmAtMaxVolume()
    }

    private fun setupLockscreenFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            keyguardManager.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )
    }

    private fun startFastStrobeAnimation(view: View) {
        val strobe = AlphaAnimation(0.05f, 1.0f).apply {
            duration = 250 // Γρήγορο αναβόσβημα για έντονο ψυχολογικό εφέ
            repeatMode = Animation.REVERSE
            repeatCount = Animation.INFINITE
        }
        view.startAnimation(strobe)
    }private fun playAlarmAtMaxVolume() {
    try {
        // 1. Μέγιστη ένταση στο κανάλι ALARM
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        originalVolume = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
        audioManager.setStreamVolume(AudioManager.STREAM_ALARM, maxVol, 0)

        val prefs = getSharedPreferences("CatchThiefSettings", Context.MODE_PRIVATE)
        
        // Κλειδιά ρυθμίσεων αποκλειστικά για το Panic Lock / SMS ALARM
        val customAudioPath = prefs.getString("panic_alarm_sound_path", null)
        val soundResId = prefs.getInt("panic_alarm_sound_res", R.raw.sirena_explosio_mina)

        // 2. Αρχικοποίηση MediaPlayer χωρίς fallback στον ήχο συστήματος
        mediaPlayer = when {
            !customAudioPath.isNullOrEmpty() && File(customAudioPath).exists() -> {
                MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(this@PanicLockActivity, Uri.fromFile(File(customAudioPath)))
                    prepare()
                }
            }
            else -> {
                // Φόρτωση απευθείας από τα raw resources της εφαρμογής σου
                MediaPlayer.create(this, soundResId).apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                }
            }
        }

        // 3. Εκκίνηση σε ασταμάτητη λούπα
        mediaPlayer?.apply {
            isLooping = true
            start()
        }

    } catch (e: Exception) {
        e.printStackTrace()
    }
}

    override fun onBackPressed() {
        // Αποτροπή ακύρωσης από το φυσικό κουμπί πίσω
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance == this) {
            instance = null
        }

        mediaPlayer?.let {
            if (it.isPlaying) it.stop()
            it.release()
        }
        mediaPlayer = null

        // Επαναφορά αρχικής έντασης
        try {
            if (::audioManager.isInitialized && originalVolume > 0) {
                audioManager.setStreamVolume(AudioManager.STREAM_ALARM, originalVolume, 0)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
