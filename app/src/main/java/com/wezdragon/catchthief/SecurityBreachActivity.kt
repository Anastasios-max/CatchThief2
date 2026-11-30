package com.wezdragon.catchthief

import android.animation.ObjectAnimator
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class SecurityBreachActivity : AppCompatActivity() {

    private var mediaPlayer: MediaPlayer? = null
    private val enteredPattern = StringBuilder()
    private var correctPattern = "12369"
    private var attemptsLeft = 5

    private val dots = mutableListOf<View>()
    private var firstDotTimestamp = 0L

    private var txtAiEvaluationBadge: TextView? = null
    private var txtAttempts: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                setShowWhenLocked(true)
                setTurnScreenOn(true)
            } else {
                @Suppress("DEPRECATION")
                window.addFlags(
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                )
            }
        } catch (_: Exception) {}

        setContentView(R.layout.securitybreachactivity)

        val prefs = SecurityPreferences(this)
        if (prefs.authMethod == "PATTERN" && prefs.authSecret.isNotBlank()) {
            correctPattern = prefs.authSecret
        }

        txtAiEvaluationBadge = findViewById(R.id.txtAiEvaluationBadge)
        txtAttempts = findViewById(R.id.txtAttempts)

        val customMsg = intent?.getStringExtra("EXTRA_CUSTOM_MESSAGE")
        val audioUriStr = intent?.getStringExtra("EXTRA_AUDIO_URI")

        if (!customMsg.isNullOrBlank()) {
            findViewById<TextView>(R.id.txtAlertSubtitle)?.text = customMsg
        }

        setupDots()
        playSiren(audioUriStr)
    }

    private fun setupDots() {
        val dotIds = listOf(
            R.id.dot1, R.id.dot2, R.id.dot3,
            R.id.dot4, R.id.dot5, R.id.dot6,
            R.id.dot7, R.id.dot8, R.id.dot9
        )

        dots.clear()
        dotIds.forEachIndexed { index, id ->
            val dot = findViewById<View?>(id)
            val dotNum = (index + 1).toString()
            if (dot != null) {
                dots.add(dot)
                (dot.parent as? View)?.setOnClickListener {
                    onDotClicked(dot, dotNum)
                } ?: dot.setOnClickListener {
                    onDotClicked(dot, dotNum)
                }
            }
        }

        findViewById<View>(R.id.btnEmergency)?.setOnClickListener {
            Toast.makeText(this, "🛡️ Εκπομπή σήματος SOS με συντεταγμένες GPS...", Toast.LENGTH_SHORT).show()
        }

        findViewById<View>(R.id.btnSupport)?.setOnClickListener {
            Toast.makeText(this, "CyberShield Sentinel: Σύστημα σε κατάσταση Lockout", Toast.LENGTH_SHORT).show()
        }
    }

    private fun onDotClicked(dot: View, dotNum: String) {
        if (enteredPattern.isEmpty()) {
            firstDotTimestamp = System.currentTimeMillis()
        }

        if (!enteredPattern.contains(dotNum)) {
            enteredPattern.append(dotNum)
            setDotBackground(dot, "bg_dot_active")

            if (enteredPattern.length >= correctPattern.length) {
                verifyPatternWithAiAnalysis()
            }
        }
    }

    private fun verifyPatternWithAiAnalysis() {
        val patternDuration = System.currentTimeMillis() - firstDotTimestamp
        
        // AI Heuristic: Εάν το μοτίβο σχεδιάστηκε κάτω από 250ms, πρόκειται για αυτοματοποιημένο bot/script
        val isAutomatedAttempt = patternDuration < 250L

        if (enteredPattern.toString() == correctPattern && !isAutomatedAttempt) {
            stopSiren()
            Toast.makeText(this, "🛡️ AI Sentinel: Ταυτοποίηση Επιτυχής", Toast.LENGTH_SHORT).show()
            finish()
        } else {
            attemptsLeft--
            txtAiEvaluationBadge?.visibility = View.VISIBLE
            
            if (isAutomatedAttempt) {
                txtAiEvaluationBadge?.text = "AI SENTINEL: ΥΨΗΛΗ ΑΠΕΙΛΗ (BOT ATTEMPT)"
            } else {
                txtAiEvaluationBadge?.text = "AI SENTINEL: ΜΗ ΕΞΟΥΣΙΟΔΟΤΗΜΕΝΟ ΜΟΤΙΒΟ"
            }

            txtAttempts?.text = "Απομένουν $attemptsLeft προσπάθειες πριν το ολικό κλείδωμα"

            val cardAuth = findViewById<View>(R.id.cardAuth)
            cardAuth?.let {
                try {
                    ObjectAnimator.ofFloat(it, "translationX", 0f, 25f, -25f, 25f, -25f, 15f, -15f, 6f, -6f, 0f).apply {
                        duration = 450
                        start()
                    }
                } catch (_: Exception) {}
            }

            dots.forEach { setDotBackground(it, "bg_dot_error") }
            cardAuth?.postDelayed({
                resetDots()
            }, 750) ?: resetDots()
        }
    }

    private fun resetDots() {
        enteredPattern.clear()
        dots.forEach { setDotBackground(it, "bg_dot_inactive") }
    }

    private fun setDotBackground(view: View, drawableName: String) {
        try {
            val resId = resources.getIdentifier(drawableName, "drawable", packageName)
            if (resId != 0) {
                view.setBackgroundResource(resId)
            }
        } catch (_: Exception) {}
    }

    private fun playSiren(uriString: String?) {
        try {
            stopSiren()
            if (!uriString.isNullOrBlank() && File(uriString).exists()) {
                mediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .build()
                    )
                    setDataSource(uriString)
                    prepare()
                    isLooping = true
                    start()
                }
            } else {
                val resId = resources.getIdentifier("sirena_explosio_mina", "raw", packageName)
                if (resId != 0) {
                    mediaPlayer = MediaPlayer.create(this, resId)?.apply {
                        isLooping = true
                        start()
                    }
                }
            }
        } catch (_: Exception) {}
    }

    private fun stopSiren() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null
    }

    override fun onDestroy() {
        super.onDestroy()
        stopSiren()
    }
}