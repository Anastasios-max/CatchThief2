package com.wezdragon.catchthief

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import com.wezdragon.catchthief.data.SecurityPreferences

class FakeShutdownActivity : AppCompatActivity() {

    private lateinit var prefs: SecurityPreferences
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setupWindowFlags()
        setContentView(R.layout.activity_fake_shutdown)

        prefs = SecurityPreferences(this)
        val layoutShuttingDown = findViewById<View>(R.id.layoutShuttingDown)

        triggerShutdownVibration()

        // Μετά από 2.5 δευτερόλεπτα, εξαφανίζεται η ένδειξη και η οθόνη γίνεται μαύρη
        handler.postDelayed({
            layoutShuttingDown.visibility = View.GONE
            setScreenBrightness(0.01f)
            silenceDevice()
            triggerBackgroundCapture()
        }, 2500)
    }

    private fun setupWindowFlags() {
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

        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )

        hideSystemUI()
    }

    private fun hideSystemUI() {
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_FULLSCREEN
        )
    }

    private fun setScreenBrightness(value: Float) {
        val params = window.attributes
        params.screenBrightness = value
        window.attributes = params
    }

    private fun silenceDevice() {
        try {
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audioManager.ringerMode = AudioManager.RINGER_MODE_SILENT
        } catch (_: Exception) {}
    }

    private fun triggerShutdownVibration() {
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(400, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(400)
        }
    }

    private fun triggerBackgroundCapture() {
        val engine = EvidenceCaptureEngine(this)
        engine.startFullCaptureSequence(object : EvidenceCaptureEngine.CaptureCallback {
            override fun onComplete(capturedFiles: List<java.io.File>) {
                val dispatcher = TelegramDispatcher(this@FakeShutdownActivity)
                dispatcher.dispatchAllEvidence(
                    files = capturedFiles,
                    alertText = "🚨 FAKE SHUTDOWN TRIGGERED!\nΟ εισβολέας επιχείρησε να απενεργοποιήσει τη συσκευή.",
                    latitude = null,
                    longitude = null
                )
            }
            override fun onError(e: Exception) {}
        })
    }

    // Αναχαίτιση πλήκτρων ήχου και back
    override fun dispatchKeyEvent(event: KeyEvent?): Boolean {
        return true
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Αποτροπή εξόδου
    }
}
