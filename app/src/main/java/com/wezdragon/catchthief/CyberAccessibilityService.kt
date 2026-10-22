package com.wezdragon.catchthief.services

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.wezdragon.catchthief.FakeShutdownActivity
import com.wezdragon.catchthief.data.SecurityPreferences

class CyberAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "CyberShield_A11y"
        private const val ACTION_DEBOUNCE_MS = 400L
        var instance: CyberAccessibilityService? = null
            private set
    }

    private lateinit var keyguardManager: KeyguardManager
    private lateinit var prefs: SecurityPreferences
    private var lastDismissActionTime: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        prefs = SecurityPreferences(this)
        Log.d(TAG, "CyberAccessibilityService συνδέθηκε επιτυχώς.")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val isDeviceLocked = keyguardManager.isKeyguardLocked
        val pkgName = event.packageName?.toString() ?: ""
        val className = event.className?.toString() ?: ""

        // 1. Μπλοκάρισμα Power Menu & Εκκίνηση Fake Shutdown (μόνο σε κλειδωμένη οθόνη)
        if (prefs.blockPowerMenu && isDeviceLocked) {
            val isPowerMenu = className.contains("GlobalActions", ignoreCase = true) ||
                    className.contains("PowerOff", ignoreCase = true) ||
                    className.contains("Shutdown", ignoreCase = true) ||
                    className.contains("DeviceOptions", ignoreCase = true)

            if (isPowerMenu) {
                Log.w(TAG, "Ανίχνευση απόπειρας ανοίγματος Power Menu -> Εκτέλεση Back Action")
                performGlobalAction(GLOBAL_ACTION_BACK)

                // Αν είναι ενεργοποιημένο το Fake Shutdown, το εκκινούμε αμέσως
                if (prefs.fakeShutdownEnabled) {
                    val intent = Intent(this, FakeShutdownActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    }
                    startActivity(intent)
                }
                return
            }
        }

        // 2. Μπλοκάρισμα Quick Settings / Κουρτίνας Ειδοποιήσεων σε Lockscreen
        if (prefs.blockNotificationShade && isDeviceLocked) {
            if (pkgName.equals("com.android.systemui", ignoreCase = true)) {
                val isTargetEvent = event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
                        (event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
                                (className.contains("Notification", ignoreCase = true) ||
                                 className.contains("Panel", ignoreCase = true)))

                val currentTime = System.currentTimeMillis()

                if (isTargetEvent && (currentTime - lastDismissActionTime > ACTION_DEBOUNCE_MS)) {
                    lastDismissActionTime = currentTime
                    Log.w(TAG, "Ανίχνευση απόπειρας κατεβάσματος Quick Settings -> Σύμπτυξη Panel")

                    // Android 12+ (API 31+) άμεση εντολή κλεισίματος notification shade
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
                    }

                    // Εφεδρικό κλείσιμο μέσω Back
                    performGlobalAction(GLOBAL_ACTION_BACK)
                }
            }
        }
    }

    override fun onInterrupt() {
        Log.w(TAG, "CyberAccessibilityService διακόπηκε από το σύστημα.")
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        Log.d(TAG, "CyberAccessibilityService τερματίστηκε.")
    }
}