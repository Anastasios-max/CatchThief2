package com.wezdragon.catchthief

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.preference.PreferenceManager
import android.util.Log
import android.view.accessibility.AccessibilityEvent

class WezAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "CyberShield_Accessibility"
        private const val ACTION_DEBOUNCE_MS = 400L
        var instance: WezAccessibilityService? = null
            private set
    }

    private lateinit var keyguardManager: KeyguardManager
    private var lastDismissActionTime: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        Log.d(TAG, "CyberShield Service Connected επιτυχώς!")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        // 0. FAIL-SAFE: Αν ο νόμιμος κάτοχος έχει ταυτοποιηθεί πρόσφατα, δεν μπλοκάρουμε τίποτα
        if (SecurityState.isAccessGranted()) {
            return
        }

        val pkgName = event.packageName?.toString() ?: ""
        val className = event.className?.toString() ?: ""

        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        val blockPowerEnabled = prefs.getBoolean("block_power_menu", true)
        val blockQuickSettingsEnabled = prefs.getBoolean("block_quick_settings", true)

        val isDeviceLocked = keyguardManager.isKeyguardLocked

        // 1. Μπλοκάρισμα Power Menu
        val isPowerMenu = className.contains("GlobalActions", ignoreCase = true) ||
                className.contains("PowerOff", ignoreCase = true) ||
                className.contains("Shutdown", ignoreCase = true) ||
                className.contains("DeviceOptions", ignoreCase = true)

        if (isPowerMenu && blockPowerEnabled) {
            Log.w(TAG, "!!! ΑΠΟΤΡΟΠΗ POWER MENU !!!")
            performGlobalAction(GLOBAL_ACTION_BACK)
            return
        }

        // 2. Μπλοκάρισμα Quick Settings / Κουρτίνας σε Lockscreen (Samsung One UI)
        if (blockQuickSettingsEnabled && isDeviceLocked) {
            if (pkgName.equals("com.android.systemui", ignoreCase = true)) {

                val isTargetEvent = event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
                        (event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED && 
                         (className.contains("Notification", ignoreCase = true) || className.contains("Panel", ignoreCase = true)))

                val currentTime = System.currentTimeMillis()

                if (isTargetEvent && (currentTime - lastDismissActionTime > ACTION_DEBOUNCE_MS)) {
                    lastDismissActionTime = currentTime
                    Log.w(TAG, "!!! ΑΠΟΤΡΟΠΗ QUICK SETTINGS ΣΕ LOCKSCREEN !!!")

                    // Κλείσιμο κουρτίνας στο Android 12+
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
                    }

                    // Εφεδρικό κλείσιμο με Back action
                    performGlobalAction(GLOBAL_ACTION_BACK)
                }
            }
        }
    }

    override fun onInterrupt() {
        Log.d(TAG, "CyberShield Service Interrupted")
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        Log.d(TAG, "CyberShield Service Destroyed")
    }
}