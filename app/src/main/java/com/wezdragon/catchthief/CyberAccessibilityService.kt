package com.wezdragon.catchthief

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import androidx.core.app.NotificationCompat
import java.lang.reflect.Method

class CyberAccessibilityService : AccessibilityService() {

    companion object {
        var instance: CyberAccessibilityService? = null
            private set
        const val ACTION_ACCESSIBILITY_STATE_CHANGED = "com.wezdragon.catchthief.ACCESSIBILITY_STATE_CHANGED"
        private const val NOTIFICATION_ID = 1984
        private const val CHANNEL_ID = "cyber_accessibility_channel"
    }

    private val TAG = "CyberAccessibility"
    private var keyguardManager: KeyguardManager? = null
    private var lastCollapseTime = 0L
    private var lastPowerTriggerTime = 0L

    private var isVolumeDownPressed = false
    private var isVolumeUpPressed = false
    private var allowPowerMenuTemporarily = false

    private val volumeComboHandler = Handler(Looper.getMainLooper())
    private val triggerHardwareUnlockRunnable = Runnable {
        if (isVolumeUpPressed && isVolumeDownPressed) {
            Log.d(TAG, "🔑 Hardware Combo επιβεβαιώθηκε!")
            FakeShutdownActivity.instance?.requestBiometricUnlock()
        }
    }

    private val unlockTimeoutHandler = Handler(Looper.getMainLooper())
    private val restoreBlockerRunnable = Runnable {
        val km = keyguardManager ?: (getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager)
        if (km?.isKeyguardLocked == true && FakeShutdownActivity.instance == null) {
            snapNotificationShadeUp()
        }
    }

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            try {
                // Καμία αυτόματη ενέργεια πανικού εδώ. 
                // Η οθόνη κλειδώνει φυσιολογικά χωρίς να ενοχλείται ο κάτοχος.
                when (intent?.action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        unlockTimeoutHandler.removeCallbacks(restoreBlockerRunnable)
                    }
                    Intent.ACTION_SCREEN_ON -> {
                        val km = keyguardManager ?: (getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager)
                        if (FakeShutdownActivity.instance == null && km?.isKeyguardLocked == true) {
                            snapNotificationShadeUp()
                        }
                    }
                    Intent.ACTION_USER_PRESENT -> {
                        unlockTimeoutHandler.removeCallbacks(restoreBlockerRunnable)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Σφάλμα στο ScreenReceiver: ${e.message}")
            }
        }
    }

    private fun launchPanicLock() {
        try {
            val intent = Intent(this, PanicLockActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION
                )
            }
            startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα εκκίνησης PanicLockActivity: ${e.message}")
        }
    }

    private fun startMeAsForeground() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "CatchThief Security Active",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Κρατάει την υπηρεσία ασφαλείας ενεργή στο παρασκήνιο"
                }
                val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                manager?.createNotificationChannel(channel)
            }

            val notificationIntent = Intent(this, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                this, 0, notificationIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("CatchThief Προστασία")
                .setContentText("Η ασπίδα ασφαλείας λειτουργεί στο παρασκήνιο.")
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .build()

            startForeground(NOTIFICATION_ID, notification)
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα στο startForeground: ${e.message}")
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        try {
            instance = this
            startMeAsForeground()
            keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager

            val prefs = SecurityPreferences(this)
            prefs.isProtectionEnabled = true

            val updateIntent = Intent(ACTION_ACCESSIBILITY_STATE_CHANGED).apply {
                setPackage(packageName)
                putExtra("is_enabled", true)
            }
            sendBroadcast(updateIntent)

            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(screenStateReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                registerReceiver(screenStateReceiver, filter)
            }

            val km = keyguardManager ?: (getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager)
            if (km?.isKeyguardLocked == true && FakeShutdownActivity.instance == null) {
                snapNotificationShadeUp()
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα Εκκίνησης: ${e.message}")
        }
    }

    override fun onKeyEvent(event: KeyEvent?): Boolean {
        if (event == null) return false
        when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> {
                if (event.action == KeyEvent.ACTION_DOWN) {
                    if (!isVolumeUpPressed) { isVolumeUpPressed = true; checkVolumeCombo() }
                } else if (event.action == KeyEvent.ACTION_UP) {
                    isVolumeUpPressed = false
                    volumeComboHandler.removeCallbacks(triggerHardwareUnlockRunnable)
                }
                if (FakeShutdownActivity.instance != null) return true
            }
            KeyEvent.KEYCODE_VOLUME_DOWN -> {
                if (event.action == KeyEvent.ACTION_DOWN) {
                    if (!isVolumeDownPressed) { isVolumeDownPressed = true; checkVolumeCombo() }
                } else if (event.action == KeyEvent.ACTION_UP) {
                    isVolumeDownPressed = false
                    volumeComboHandler.removeCallbacks(triggerHardwareUnlockRunnable)
                }
                if (FakeShutdownActivity.instance != null) return true
            }
        }
        return super.onKeyEvent(event)
    }

    private fun checkVolumeCombo() {
        if (isVolumeUpPressed && isVolumeDownPressed) {
            volumeComboHandler.removeCallbacks(triggerHardwareUnlockRunnable)
            volumeComboHandler.postDelayed(triggerHardwareUnlockRunnable, 2500L)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        try {
            val prefs = SecurityPreferences(this)
            val packageName = event.packageName?.toString() ?: ""
            val className = event.className?.toString() ?: ""

            val km = keyguardManager ?: (getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager)
            val isLocked = km?.isKeyguardLocked == true

            if (FakeShutdownActivity.instance != null) {
                if (isPowerMenuTriggered(event, packageName, className)) performGlobalAction(GLOBAL_ACTION_BACK)
                return
            }

            if ((prefs.fakeShutdownEnabled || prefs.blockPowerMenu) && !allowPowerMenuTemporarily) {
                if (!FakeShutdownActivity.isCoolingDown()) {
                    if (isPowerMenuTriggered(event, packageName, className)) {
                        handlePowerMenuInterception(prefs)
                        return
                    }
                }
            }

            // Έλεγχος αποπλάνησης / κουρτίνας ειδοποιήσεων σε κλειδωμένη οθόνη
            if (isLocked) {
                val lowerPkg = packageName.lowercase()
                val lowerCls = className.lowercase()
                if (lowerPkg.contains("systemui")) {
                    val isShadeTriggered = lowerCls.contains("notification") || lowerCls.contains("shade") || 
                                           lowerCls.contains("panel") || lowerCls.contains("quick") || 
                                           lowerCls.contains("qs") || lowerCls.contains("statusbar") || lowerCls.contains("expand")
                    if (isShadeTriggered && !isBouncerPresent(className)) {
                        snapNotificationShadeUp()

                        // 🚨 ΕΔΩ ΕΝΕΡΓΟΠΟΙΕΙΤΑΙ ΤΟ ΘΗΡΙΟ: Αν ο χρήστης έχει ενεργοποιημένη τη Λειτουργία Πανικού
                        if (prefs.panicLockEnabled && PanicLockActivity.instance == null) {
                            Log.w(TAG, "🚨 Επιχείρηση bypass κουρτίνας σε κλειδωμένη οθόνη! Ενεργοποίηση PanicLock.")
                            launchPanicLock()
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα onAccessibilityEvent: ${e.message}")
        }
    }

    private fun isBouncerPresent(className: String): Boolean {
        val lowerCls = className.lowercase()
        return lowerCls.contains("bouncer") || lowerCls.contains("lockpatternview") || lowerCls.contains("keyguardpatternview") ||
               lowerCls.contains("patternview") || lowerCls.contains("pinview") || lowerCls.contains("credentialview") || lowerCls.contains("lockscreen")
    }

    private fun isPowerMenuTriggered(event: AccessibilityEvent, pkg: String, cls: String): Boolean {
        if (pkg == packageName) return false
        val lowerPkg = pkg.lowercase()
        val lowerCls = cls.lowercase()
        if (lowerPkg.contains("globalactions") || lowerPkg.contains("samsung.android.globalactions") || lowerCls.contains("globalactions") ||
            lowerCls.contains("powerdialog") || lowerCls.contains("shutdowndialog") || lowerCls.contains("poweroff")) return true

        for (t in event.text) {
            val textStr = t.toString().lowercase()
            if (textStr.contains("απενεργοποίηση") || textStr.contains("power off") || textStr.contains("επανεκκίνηση") || 
                textStr.contains("restart") || textStr.contains("shut down") || textStr.contains("reboot")) return true
        }

        val rootNode = rootInActiveWindow ?: event.source
        if (rootNode != null) {
            val powerKeywords = listOf("απενεργοποίηση", "επανεκκίνηση", "power off", "restart", "shut down", "reboot")
            for (kw in powerKeywords) {
                if (!rootNode.findAccessibilityNodeInfosByText(kw).isNullOrEmpty()) return true
            }
        }
        return false
    }

    private fun handlePowerMenuInterception(prefs: SecurityPreferences) {
        val now = System.currentTimeMillis()
        if (now - lastPowerTriggerTime < 800L) return
        lastPowerTriggerTime = now

        performGlobalAction(GLOBAL_ACTION_BACK)
        closeSystemDialogs()

        val wasVolumeCombo = isVolumeDownPressed
        Handler(Looper.getMainLooper()).post {
            if (wasVolumeCombo && prefs.blockPowerMenu) launchBiometricUnlock()
            else if (prefs.fakeShutdownEnabled) launchFakeShutdown()
            else if (prefs.blockPowerMenu) launchBiometricUnlock()
        }
    }

    private fun closeSystemDialogs() {
        try { 
            @Suppress("DEPRECATION")
            sendBroadcast(Intent(Intent.ACTION_CLOSE_SYSTEM_DIALOGS)) 
        } catch (_: Exception) {}
    }

    private fun launchBiometricUnlock() {
        try {
            startActivity(Intent(this, PowerUnlockBiometricActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            })
        } catch (_: Exception) {}
    }

    private fun launchFakeShutdown() {
        try {
            startActivity(Intent(this, FakeShutdownActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            })
        } catch (_: Exception) {}
    }

    fun onPasswordFailed() {
        unlockTimeoutHandler.removeCallbacks(restoreBlockerRunnable)
        snapNotificationShadeUp()
    }

    fun suppressBlockerTemporarily(durationMs: Long) {
        Handler(Looper.getMainLooper()).postDelayed({
            val km = keyguardManager ?: (getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager)
            if (km?.isKeyguardLocked == true && FakeShutdownActivity.instance == null) snapNotificationShadeUp()
        }, durationMs)
    }

    fun temporarilyAllowPowerMenu() {
        allowPowerMenuTemporarily = true
        Handler(Looper.getMainLooper()).postDelayed({ allowPowerMenuTemporarily = false }, 5000L)
    }

    private fun snapNotificationShadeUp() {
        val now = System.currentTimeMillis()
        if (now - lastCollapseTime < 50L) return
        lastCollapseTime = now

        try {
            val statusBarService = getSystemService("statusbar")
            val statusBarManagerClass = Class.forName("android.app.StatusBarManager")
            val collapseMethod: Method = statusBarManagerClass.getMethod("collapsePanels")
            collapseMethod.isAccessible = true
            collapseMethod.invoke(statusBarService)
        } catch (_: Exception) {}

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        unlockTimeoutHandler.removeCallbacks(restoreBlockerRunnable)
        volumeComboHandler.removeCallbacks(triggerHardwareUnlockRunnable)
        try { unregisterReceiver(screenStateReceiver) } catch (_: Exception) {}
        super.onDestroy()
        if (instance == this) instance = null
    }
}
