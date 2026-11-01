package com.wezdragon.catchthief

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity

class PowerUnlockBiometricActivity : AppCompatActivity() {

    private lateinit var biometricsManager: BiometricsManager
    private var isAuthenticating = false
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            km?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContentView(R.layout.layout_power_shield_overlay)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                finishAndRemoveTask()
            }
        })

        biometricsManager = BiometricsManager(
            context = this,
            onSuccess = {
                Toast.makeText(this, "🛡️ Ταυτοποίηση Επιτυχής", Toast.LENGTH_SHORT).show()

                CyberAccessibilityService.instance?.let { service ->
                    Handler(Looper.getMainLooper()).postDelayed({
                        service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
                    }, 500L)
                }
                finishAndRemoveTask()
            },
            onError = { _, _ ->
                isAuthenticating = false
                finishAndRemoveTask()
            }
        )
    }

    override fun onResume() {
        super.onResume()
        if (!isAuthenticating && !isFinishing) {
            isAuthenticating = true
            mainHandler.postDelayed({
                if (!isFinishing && !isDestroyed) {
                    try {
                        biometricsManager.authenticate(this)
                    } catch (e: Exception) {
                        isAuthenticating = false
                    }
                }
            }, 250L)
        }
    }

    override fun onPause() {
        super.onPause()
        isAuthenticating = false
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        isAuthenticating = false
    }

    override fun onDestroy() {
        isAuthenticating = false
        mainHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
