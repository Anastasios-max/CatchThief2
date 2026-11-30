package com.wezdragon.catchthief

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.io.File

class FakeShutdownActivity : AppCompatActivity() {

    companion object {
        @Volatile
        var instance: FakeShutdownActivity? = null
            private set

        @Volatile
        var lastExitTimestamp: Long = 0L

        fun isCoolingDown(): Boolean {
            return (System.currentTimeMillis() - lastExitTimestamp) < 2500L
        }
    }

    private val TAG = "FakeShutdownActivity"
    private var layoutShuttingDownDialog: LinearLayout? = null
    private var customDecoyImageView: ImageView? = null
    private var audioManager: AudioManager? = null
    private var previousRingerMode: Int = AudioManager.RINGER_MODE_NORMAL
    private var previousVolume: Int = 0

    private var isExiting = false
    private var isAuthenticating = false

    private var lastTwoFingerTapTime = 0L
    private val DOUBLE_TAP_TIMEOUT = 500L

    private val powerConnectionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_POWER_CONNECTED) {
                Log.d(TAG, "Φορτιστής συνδέθηκε: Αίτημα ταυτοποίησης.")
                requestBiometricUnlock()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        instance = this

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }

        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )

        setupImmersiveWindow()
        setContentView(R.layout.activity_fake_shutdown)
        window.decorView.setBackgroundColor(Color.BLACK)

        layoutShuttingDownDialog = findViewById(R.id.layoutShuttingDownDialog)
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager

        val prefs = SecurityPreferences(this)
        val hasCustomImage = showCustomFakeScreenImageIfAvailable(prefs)

        silenceDevice()
        startStealthEvidenceAndGps(prefs)
        simulateShutdownHaptics()

        val filter = IntentFilter(Intent.ACTION_POWER_CONNECTED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(powerConnectionReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(powerConnectionReceiver, filter)
        }

        val decoyDurationMs = if (hasCustomImage) 2500L else 1500L
        Handler(Looper.getMainLooper()).postDelayed({
            if (!isFinishing && !isDestroyed) {
                layoutShuttingDownDialog?.visibility = View.GONE
                customDecoyImageView?.visibility = View.GONE
                dimScreenToPitchBlack()
            }
        }, decoyDurationMs)
    }

    private fun showCustomFakeScreenImageIfAvailable(prefs: SecurityPreferences): Boolean {
        val imagePath = prefs.fakeScreenImagePath
        if (imagePath.isBlank()) return false
        val imageFile = File(imagePath)
        if (!imageFile.exists()) return false

        return try {
            val bitmap = BitmapFactory.decodeFile(imageFile.absolutePath) ?: return false
            val rootView = findViewById<ViewGroup>(android.R.id.content)
            val iv = ImageView(this).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    Gravity.CENTER
                )
                scaleType = ImageView.ScaleType.CENTER_CROP
                setBackgroundColor(Color.BLACK)
                setImageBitmap(bitmap)
            }
            layoutShuttingDownDialog?.visibility = View.GONE
            rootView.addView(iv)
            customDecoyImageView = iv
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun setupImmersiveWindow() {
        window.addFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        hideSystemBars()
    }

    private fun hideSystemBars() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.let { controller ->
                controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                controller.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                    View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                )
        }
    }

    private fun dimScreenToPitchBlack() {
        try {
            val params = window.attributes
            params.screenBrightness = 0.001f
            window.attributes = params

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                setTurnScreenOn(false)
            } else {
                @Suppress("DEPRECATION")
                window.clearFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
            }
            hideSystemBars()
        } catch (_: Exception) {
        }
    }

    private fun silenceDevice() {
        try {
            audioManager?.let { am ->
                previousRingerMode = am.ringerMode
                previousVolume = am.getStreamVolume(AudioManager.STREAM_RING)
                am.ringerMode = AudioManager.RINGER_MODE_SILENT
            }
        } catch (_: Exception) {
        }
    }

    private fun restoreDeviceSettings() {
        try {
            val params = window.attributes
            params.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            window.attributes = params

            audioManager?.let { am ->
                am.ringerMode = previousRingerMode
                am.setStreamVolume(AudioManager.STREAM_RING, previousVolume, 0)
            }
        } catch (_: Exception) {
        }
    }

    private fun startStealthEvidenceAndGps(prefs: SecurityPreferences) {
        if (prefs.locationEnabled) {
            val trackIntent = Intent(this, LocationTrackingService::class.java).apply {
                action = LocationTrackingService.ACTION_START_TRACKING
            }
            try {
                ContextCompat.startForegroundService(this, trackIntent)
            } catch (_: Exception) {
            }
        }

        try {
            val securityIntent = Intent(this, SecurityService::class.java).apply {
                action = SecurityService.ACTION_SECURITY_BREACH
                putExtra("trigger_reason", "FAKE_SHUTDOWN_ATTEMPT")
                putExtra("silent_mode", true)
            }
            ContextCompat.startForegroundService(this, securityIntent)
        } catch (_: Exception) {
        }
    }

    private fun simulateShutdownHaptics() {
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(100, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(100)
            }
        } catch (_: Exception) {
        }
    }

    override fun dispatchTouchEvent(event: MotionEvent?): Boolean {
        if (event == null || isExiting) return true

        if (!isAuthenticating && event.actionMasked == MotionEvent.ACTION_POINTER_DOWN) {
            if (event.pointerCount == 2) {
                val now = System.currentTimeMillis()
                if (now - lastTwoFingerTapTime <= DOUBLE_TAP_TIMEOUT) {
                    lastTwoFingerTapTime = 0L
                    requestBiometricUnlock()
                    return true
                } else {
                    lastTwoFingerTapTime = now
                }
            }
        }
        return true
    }

    fun requestBiometricUnlock() {
        if (isAuthenticating || isExiting) return
        isAuthenticating = true

        runOnUiThread {
            val params = window.attributes
            params.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            window.attributes = params

            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && km != null && km.isKeyguardLocked) {
                km.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
                    override fun onDismissSucceeded() {
                        super.onDismissSucceeded()
                        isAuthenticating = false
                        try {
                            SecurityState.grantAccess()
                        } catch (e: Exception) {
                            Log.e(TAG, "Σφάλμα SecurityState: ${e.message}")
                        }
                        exitFakeShutdown()
                    }

                    override fun onDismissCancelled() {
                        super.onDismissCancelled()
                        isAuthenticating = false
                        dimScreenToPitchBlack()
                    }

                    override fun onDismissError() {
                        super.onDismissError()
                        isAuthenticating = false
                        dimScreenToPitchBlack()
                    }
                })
            } else {
                try {
                    val fallbackBiometrics = BiometricsManager(
                        context = this,
                        onSuccess = {
                            isAuthenticating = false
                            try {
                                SecurityState.grantAccess()
                            } catch (_: Exception) {
                            }
                            exitFakeShutdown()
                        },
                        onError = { _, _ ->
                            isAuthenticating = false
                            dimScreenToPitchBlack()
                        }
                    )
                    fallbackBiometrics.authenticate(this)
                } catch (_: Exception) {
                    isAuthenticating = false
                    dimScreenToPitchBlack()
                }
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (isExiting) return super.dispatchKeyEvent(event)
        if (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP || event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) return false
        if (event.keyCode == KeyEvent.KEYCODE_POWER) return true
        return super.dispatchKeyEvent(event)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
    }

    private fun exitFakeShutdown() {
        if (isExiting) return
        isExiting = true

        lastExitTimestamp = System.currentTimeMillis()
        restoreDeviceSettings()

        CyberAccessibilityService.instance?.temporarilyAllowPowerMenu()

        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        try {
            startActivity(homeIntent)
        } catch (_: Exception) {
        }

        finishAndRemoveTask()
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(powerConnectionReceiver)
        } catch (_: Exception) {
        }
        restoreDeviceSettings()
        if (instance == this) instance = null
        super.onDestroy()
    }
}