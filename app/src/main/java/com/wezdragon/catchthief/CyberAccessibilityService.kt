package com.wezdragon.catchthief

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.LinearLayout
import androidx.core.app.NotificationCompat
import java.lang.reflect.Method

class CyberAccessibilityService : AccessibilityService() {

    companion object {
        var instance: CyberAccessibilityService? = null
            private set
        const val ACTION_ACCESSIBILITY_STATE_CHANGED = "com.wezdragon.catchthief.ACCESSIBILITY_STATE_CHANGED"
        private const val NOTIFICATION_ID = 1984
        private const val CHANNEL_ID = "cyber_accessibility_channel"
        private const val DOUBLE_TAP_TIMEOUT = 500L
        private const val EXIT_COOLDOWN_MS = 1000L
    }

    private val TAG = "CyberAccessibility"
    private var keyguardManager: KeyguardManager? = null
    private var windowManager: WindowManager? = null
    private var audioManager: AudioManager? = null

    // Fake Shutdown Overlay
    private var fakeShutdownView: View? = null
    private var isFakeShutdownActive = false
    private var lastTwoFingerTapTime = 0L
    private var lastExitTimestamp = 0L

    // Επαναφορά ήχου
    private var previousRingerMode: Int = AudioManager.RINGER_MODE_NORMAL
    private var previousVolume: Int = 0

    // Χρονισμοί & Κουμπιά
    private var lastPowerTriggerTime = 0L
    private var lastCollapseTime = 0L
    private var lastVolumeDownTime = 0L
    private var isVolumeDownPressed = false
    private var isVolumeUpPressed = false
    private var allowPowerMenuTemporarily = false

    private val mainHandler = Handler(Looper.getMainLooper())

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            try {
                when (intent?.action) {
                    Intent.ACTION_SCREEN_ON -> {
                        val km = keyguardManager ?: (getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager)
                        if (km?.isKeyguardLocked == true && !isFakeShutdownActive) {
                            snapNotificationShadeUp()
                        }
                    }
                    Intent.ACTION_USER_PRESENT -> {
                        if (isFakeShutdownActive) {
                            exitFakeShutdown()
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Σφάλμα ScreenReceiver: ${e.message}")
            }
        }
    }

    private val volumeChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "android.media.VOLUME_CHANGED_ACTION") {
                lastVolumeDownTime = System.currentTimeMillis()
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        try {
            instance = this
            keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager

            val info = serviceInfo ?: AccessibilityServiceInfo()
            info.flags = info.flags or
                    AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS or
                    AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
            serviceInfo = info

            startMeAsForeground()

            val prefs = SecurityPreferences(this)
            prefs.isProtectionEnabled = true

            val screenFilter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            val volFilter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(screenStateReceiver, screenFilter, Context.RECEIVER_EXPORTED)
                registerReceiver(volumeChangeReceiver, volFilter, Context.RECEIVER_EXPORTED)
            } else {
                registerReceiver(screenStateReceiver, screenFilter)
                registerReceiver(volumeChangeReceiver, volFilter)
            }

            Log.d(TAG, "🛡️ CyberAccessibilityService συνδέθηκε επιτυχώς.")
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα Εκκίνησης: ${e.message}")
        }
    }

    override fun onKeyEvent(event: KeyEvent?): Boolean {
        if (event == null) return false

        when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> {
                isVolumeUpPressed = (event.action == KeyEvent.ACTION_DOWN)
                checkHardwareExitCombo()
                if (isFakeShutdownActive) return true
            }
            KeyEvent.KEYCODE_VOLUME_DOWN -> {
                lastVolumeDownTime = System.currentTimeMillis()
                isVolumeDownPressed = (event.action == KeyEvent.ACTION_DOWN)
                checkHardwareExitCombo()
                if (isFakeShutdownActive) return true
            }
            KeyEvent.KEYCODE_POWER -> {
                if (isFakeShutdownActive) return true
            }
        }
        return super.onKeyEvent(event)
    }

    private fun checkHardwareExitCombo() {
        if (isVolumeUpPressed && isVolumeDownPressed && isFakeShutdownActive) {
            exitFakeShutdown()
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        try {
            if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

            val prefs = SecurityPreferences(this)
            val pkg = event.packageName?.toString() ?: ""
            val cls = event.className?.toString() ?: ""

            val km = keyguardManager ?: (getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager)
            val isLocked = km?.isKeyguardLocked == true

            if (isFakeShutdownActive) {
                if (isPowerMenuTriggered(event, pkg, cls)) {
                    performGlobalAction(GLOBAL_ACTION_BACK)
                }
                return
            }

            if ((prefs.fakeShutdownEnabled || prefs.blockPowerMenu) && !allowPowerMenuTemporarily) {
                if (isPowerMenuTriggered(event, pkg, cls)) {
                    handlePowerInterception(prefs)
                    return
                }
            }

            if (isLocked && prefs.blockNotificationShade) {
                val lowerPkg = pkg.lowercase()
                val lowerCls = cls.lowercase()
                if (lowerPkg.contains("systemui")) {
                    val isShade = lowerCls.contains("notification") || lowerCls.contains("shade") ||
                            lowerCls.contains("panel") || lowerCls.contains("quick") ||
                            lowerCls.contains("qs") || lowerCls.contains("statusbar")
                    if (isShade && !isBouncerPresent(cls)) {
                        snapNotificationShadeUp()
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα onAccessibilityEvent: ${e.message}")
        }
    }

    private fun handlePowerInterception(prefs: SecurityPreferences) {
        val now = System.currentTimeMillis()
        if (now - lastPowerTriggerTime < 800L) return
        lastPowerTriggerTime = now

        if (now - lastExitTimestamp < EXIT_COOLDOWN_MS) {
            return
        }

        performGlobalAction(GLOBAL_ACTION_BACK)

        val isVolumeDownCombo = isVolumeDownPressed || (now - lastVolumeDownTime < 4000L)

        if (isVolumeDownCombo) {
            isVolumeDownPressed = false
            lastVolumeDownTime = 0L

            mainHandler.postDelayed({
                performGlobalAction(GLOBAL_ACTION_BACK)
                launchBiometricUnlock()
            }, 300L) 
        } else if (prefs.fakeShutdownEnabled) {
            showFakeShutdownOverlay()
        } else if (prefs.blockPowerMenu) {
            mainHandler.postDelayed({
                launchBiometricUnlock()
            }, 300L)
        }
    }

    private fun showFakeShutdownOverlay() {
        if (isFakeShutdownActive) return
        isFakeShutdownActive = true

        mainHandler.post {
            try {
                silenceDevice()
                simulateShutdownHaptics()

                val params = WindowManager.LayoutParams().apply {
                    type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
                    format = PixelFormat.TRANSLUCENT
                    flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                            WindowManager.LayoutParams.FLAG_FULLSCREEN or
                            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                    width = WindowManager.LayoutParams.MATCH_PARENT
                    height = WindowManager.LayoutParams.MATCH_PARENT
                    gravity = Gravity.FILL
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                    screenBrightness = 0.001f
                }

                val inflater = LayoutInflater.from(this)
                fakeShutdownView = inflater.inflate(R.layout.activity_fake_shutdown, null)

                fakeShutdownView?.setOnTouchListener { _, event ->
                    if (event.actionMasked == MotionEvent.ACTION_POINTER_DOWN && event.pointerCount == 2) {
                        val currentTime = System.currentTimeMillis()
                        if (currentTime - lastTwoFingerTapTime <= DOUBLE_TAP_TIMEOUT) {
                            lastTwoFingerTapTime = 0L
                            exitFakeShutdown()
                        } else {
                            lastTwoFingerTapTime = currentTime
                        }
                    }
                    true
                }

                windowManager?.addView(fakeShutdownView, params)

                val dialog = fakeShutdownView?.findViewById<LinearLayout>(R.id.layoutShuttingDownDialog)
                mainHandler.postDelayed({
                    dialog?.visibility = View.GONE
                }, 1200L)

            } catch (e: Exception) {
                isFakeShutdownActive = false
            }
        }
    }

    fun exitFakeShutdown() {
        if (!isFakeShutdownActive) return
        isFakeShutdownActive = false
        lastExitTimestamp = System.currentTimeMillis()

        temporarilyAllowPowerMenu()

        mainHandler.post {
            try {
                fakeShutdownView?.let {
                    windowManager?.removeViewImmediate(it)
                    fakeShutdownView = null
                }
                restoreDeviceAudio()
                performGlobalAction(GLOBAL_ACTION_BACK)
            } catch (e: Exception) {}
        }
    }

    private fun silenceDevice() {
        try {
            audioManager?.let { am ->
                previousRingerMode = am.ringerMode
                previousVolume = am.getStreamVolume(AudioManager.STREAM_RING)
                am.ringerMode = AudioManager.RINGER_MODE_SILENT
            }
        } catch (_: Exception) {}
    }

    private fun restoreDeviceAudio() {
        try {
            audioManager?.let { am ->
                am.ringerMode = previousRingerMode
                am.setStreamVolume(AudioManager.STREAM_RING, previousVolume, 0)
            }
        } catch (_: Exception) {}
    }

    private fun simulateShutdownHaptics() {
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(120, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(120)
            }
        } catch (_: Exception) {}
    }

    private fun launchBiometricUnlock() {
        try {
            val intent = Intent(this, PowerUnlockBiometricActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION
                )
            }
            startActivity(intent)
        } catch (e: Exception) {}
    }

    fun temporarilyAllowPowerMenu() {
        allowPowerMenuTemporarily = true
        mainHandler.postDelayed({ allowPowerMenuTemporarily = false }, 2000L)
    }
    
    // Η μέθοδος που έλειπε για το MyAdminReceiver!
    fun onPasswordFailed() {
        snapNotificationShadeUp()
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

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
        }
    }

    private fun isBouncerPresent(className: String): Boolean {
        val lowerCls = className.lowercase()
        return lowerCls.contains("bouncer") || lowerCls.contains("patternview") ||
                lowerCls.contains("lockpattern") || lowerCls.contains("pinview") ||
                lowerCls.contains("credentialview")
    }

    private fun isPowerMenuTriggered(event: AccessibilityEvent, pkg: String, cls: String): Boolean {
        if (pkg == packageName) return false
        val lowerPkg = pkg.lowercase()
        val lowerCls = cls.lowercase()

        if (isBouncerPresent(cls)) return false

        if (lowerPkg.contains("globalactions") || lowerCls.contains("globalactions") ||
            lowerCls.contains("powerdialog") || lowerCls.contains("shutdowndialog")) {
            return true
        }

        val rootNode = rootInActiveWindow ?: event.source
        if (rootNode != null) {
            val hasPower = !rootNode.findAccessibilityNodeInfosByText("απενεργοποίηση").isNullOrEmpty() ||
                           !rootNode.findAccessibilityNodeInfosByText("Power off").isNullOrEmpty()
            
            val hasRestart = !rootNode.findAccessibilityNodeInfosByText("επανεκκίνηση").isNullOrEmpty() ||
                             !rootNode.findAccessibilityNodeInfosByText("Restart").isNullOrEmpty()

            if (hasPower && hasRestart) return true
        }

        return false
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
        } catch (e: Exception) {}
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        exitFakeShutdown()
        mainHandler.removeCallbacksAndMessages(null)
        try { unregisterReceiver(screenStateReceiver) } catch (_: Exception) {}
        try { unregisterReceiver(volumeChangeReceiver) } catch (_: Exception) {}
        super.onDestroy()
        if (instance == this) instance = null
    }
}
