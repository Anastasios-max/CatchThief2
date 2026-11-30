package com.wezdragon.catchthief

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.content.ContextCompat

class CyberAccessibilityService : AccessibilityService() {

    private lateinit var prefs: SecurityPreferences

    @Volatile
    private var lastTriggerTimeMs: Long = 0L

    @Volatile
    private var lastLockGuardTimeMs: Long = 0L

    @Volatile
    private var allowPowerMenuUntilMs: Long = 0L

    companion object {
        private const val TRIGGER_COOLDOWN_MS = 2500L
        private const val LOCK_GUARD_COOLDOWN_MS = 350L
        private const val POWER_MENU_ALLOW_WINDOW_MS = 4500L

        private val SYSTEM_SECURITY_PACKAGES = setOf(
            "com.android.settings",
            "com.samsung.android.settings",
            "com.google.android.packageinstaller",
            "com.android.packageinstaller",
            "com.sec.android.app.packageinstaller"
        )

        private val TAMPER_KEYWORDS = listOf(
            "απεγκατάσταση",
            "απενεργοποίηση",
            "αναγκαστική διακοπή",
            "πληροφορίες εφαρμογής",
            "διαχειριστής συσκευής",
            "uninstall",
            "disable",
            "force stop",
            "app info",
            "device admin"
        )

        private val POWER_MENU_PRIMARY_KEYWORDS = listOf(
            "απενεργοποίηση",
            "επανεκκίνηση",
            "λειτουργία έκτακτης ανάγκης",
            "μενού απενεργοποίησης",
            "power off",
            "restart",
            "reboot",
            "emergency mode",
            "power menu",
            "shut down",
            "shutdown"
        )

        private val POWER_MENU_SECONDARY_KEYWORDS = listOf(
            "έκτακτη ανάγκη",
            "κλείδωμα",
            "emergency",
            "lockdown",
            "medical info",
            "ιατρικές πληροφορίες"
        )

        private val SHADE_KEYWORDS = listOf(
            "λειτουργία πτήσης",
            "δεδομένα κινητής",
            "γρήγορες ρυθμίσεις",
            "διαγραφή όλων",
            "ρυθμίσεις ειδοποιήσεων",
            "airplane mode",
            "flight mode",
            "mobile data",
            "quick settings",
            "clear all",
            "notification settings",
            "wi-fi",
            "bluetooth"
        )

        @Volatile
        var instance: CyberAccessibilityService? = null
            private set

        @Volatile
        var isServiceConnected: Boolean = false
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        prefs = SecurityPreferences(this)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        if (!::prefs.isInitialized) {
            prefs = SecurityPreferences(this)
        }
        isServiceConnected = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (!::prefs.isInitialized) {
            prefs = SecurityPreferences(this)
        }

        if (!prefs.isShieldActive || UninstallActivity.isAuthorizedUninstall) {
            return
        }

        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED,
            AccessibilityEvent.TYPE_WINDOWS_CHANGED,
            AccessibilityEvent.TYPE_VIEW_CLICKED -> {
                handleSystemOverlayShield(event)
                handleSecurityEvent(event)
            }
        }
    }

    override fun onInterrupt() {
    }

    override fun onUnbind(intent: Intent?): Boolean {
        isServiceConnected = false
        if (instance == this) {
            instance = null
        }
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        isServiceConnected = false
        if (instance == this) {
            instance = null
        }
        super.onDestroy()
    }

    fun temporarilyAllowPowerMenu() {
        allowPowerMenuUntilMs = SystemClock.elapsedRealtime() + POWER_MENU_ALLOW_WINDOW_MS
    }

    fun isPowerMenuTemporarilyAllowed(): Boolean {
        return SystemClock.elapsedRealtime() < allowPowerMenuUntilMs
    }

    fun onPasswordFailed() {
        if (!::prefs.isInitialized) {
            prefs = SecurityPreferences(this)
        }
        if (!prefs.isShieldActive || UninstallActivity.isAuthorizedUninstall) {
            return
        }
        lastTriggerTimeMs = SystemClock.elapsedRealtime()
    }

    private fun handleSystemOverlayShield(event: AccessibilityEvent) {
        if (!prefs.blockPowerMenu && !prefs.blockNotificationShade && !prefs.fakeShutdownEnabled) {
            return
        }

        val packageName = event.packageName?.toString().orEmpty()
        if (packageName == this.packageName) return

        // Αγνόησε τις Ρυθμίσεις Android ώστε να μην μπερδεύεται το κουμπί "Απενεργοποίηση" εφαρμογής με το Power Menu
        val isSettingsPackage = packageName in SYSTEM_SECURITY_PACKAGES ||
            packageName.contains("settings", ignoreCase = true) ||
            packageName.contains("packageinstaller", ignoreCase = true)
        if (isSettingsPackage) return

        val isSystemSurface = packageName.isEmpty() ||
            packageName == "com.android.systemui" ||
            packageName == "android" ||
            packageName.contains("systemui", ignoreCase = true) ||
            packageName.contains("globalactions", ignoreCase = true) ||
            packageName.contains("shutdown", ignoreCase = true)

        if (!isSystemSurface) return

        val now = SystemClock.elapsedRealtime()
        if (now - lastLockGuardTimeMs < LOCK_GUARD_COOLDOWN_MS) {
            return
        }

        val screenTexts = collectScreenTexts(event)
        if (screenTexts.isEmpty()) return

        val combinedText = screenTexts.joinToString(separator = " ").lowercase()

        // 1. Έλεγχος Power Menu / Fake Shutdown (Samsung One UI & Android)
        val hasPrimaryPower = POWER_MENU_PRIMARY_KEYWORDS.any { combinedText.contains(it) }
        val secondaryCount = POWER_MENU_SECONDARY_KEYWORDS.count { combinedText.contains(it) }
        val className = event.className?.toString().orEmpty().lowercase()
        val isGlobalActionsClass = className.contains("globalactions") || className.contains("shutdown")

        val isPowerMenuVisible = isGlobalActionsClass ||
            hasPrimaryPower ||
            secondaryCount >= 2

        if (isPowerMenuVisible && !isPowerMenuTemporarilyAllowed() && !FakeShutdownActivity.isCoolingDown()) {
            if (prefs.fakeShutdownEnabled) {
                lastLockGuardTimeMs = now
                performGlobalAction(GLOBAL_ACTION_BACK)
                FakeShutdownLauncher.launch(this)
                return
            } else if (prefs.blockPowerMenu) {
                lastLockGuardTimeMs = now
                performGlobalAction(GLOBAL_ACTION_BACK)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
                }
                return
            }
        }

        // 2. Έλεγχος Κουρτίνας Ειδοποιήσεων / Quick Settings
        if (prefs.blockNotificationShade) {
            val shadeMatches = SHADE_KEYWORDS.count { combinedText.contains(it) }
            val isShadeClass = className.contains("notificationpanel") ||
                className.contains("statusbarwindow") ||
                className.contains("quicksettings")

            if (isShadeClass || shadeMatches >= 2) {
                lastLockGuardTimeMs = now
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
                } else {
                    performGlobalAction(GLOBAL_ACTION_BACK)
                }
            }
        }
    }

    private fun handleSecurityEvent(event: AccessibilityEvent) {
        if (UninstallActivity.isAuthorizedUninstall) return

        val packageName = event.packageName?.toString().orEmpty()
        if (packageName.isBlank() || packageName == this.packageName) {
            return
        }

        val isSystemTarget = packageName in SYSTEM_SECURITY_PACKAGES ||
            packageName.contains("packageinstaller", ignoreCase = true) ||
            packageName.contains("settings", ignoreCase = true)

        if (!isSystemTarget) return

        val now = SystemClock.elapsedRealtime()
        if (now - lastTriggerTimeMs < TRIGGER_COOLDOWN_MS) {
            return
        }

        val screenTexts = collectScreenTexts(event)
        if (screenTexts.isEmpty()) return

        val combinedText = screenTexts.joinToString(separator = " ").lowercase()
        val appNameLower = getString(R.string.app_name).lowercase()

        val mentionsApp = combinedText.contains("cybershield") ||
            combinedText.contains("catchthief") ||
            (appNameLower.isNotBlank() && combinedText.contains(appNameLower))

        if (!mentionsApp) return

        val hasTamperAction = TAMPER_KEYWORDS.any { keyword ->
            combinedText.contains(keyword)
        }

        val isPackageInstallerPrompt = packageName.contains("packageinstaller", ignoreCase = true) &&
            (combinedText.contains("uninstall") || combinedText.contains("απεγκατάσταση"))

        if (hasTamperAction || isPackageInstallerPrompt) {
            lastTriggerTimeMs = now
            onTamperAttemptDetected()
        }
    }

    private fun collectScreenTexts(event: AccessibilityEvent): List<String> {
        val result = mutableListOf<String>()

        event.text?.forEach { charSeq ->
            val str = charSeq?.toString()?.trim()
            if (!str.isNullOrEmpty()) {
                result.add(str)
            }
        }

        event.contentDescription?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let {
            result.add(it)
        }

        try {
            rootInActiveWindow?.let { root ->
                traverseNodeText(root, result, 0)
            }
        } catch (_: Exception) {
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                windows?.forEach { windowInfo ->
                    windowInfo.root?.let { winRoot ->
                        traverseNodeText(winRoot, result, 0)
                    }
                }
            }
        } catch (_: Exception) {
        }

        return result
    }

    private fun traverseNodeText(node: AccessibilityNodeInfo, out: MutableList<String>, depth: Int) {
        if (depth > 12) return
        try {
            node.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { out.add(it) }
            node.contentDescription?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { out.add(it) }

            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                try {
                    traverseNodeText(child, out, depth + 1)
                } finally {
                    @Suppress("DEPRECATION")
                    child.recycle()
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun onTamperAttemptDetected() {
        if (UninstallActivity.isAuthorizedUninstall) return

        try {
            val alarmIntent = Intent(this, SoundAlarmService::class.java).apply {
                action = SoundAlarmService.ACTION_START_ALARM
            }
            ContextCompat.startForegroundService(this, alarmIntent)
        } catch (_: Exception) {
        }

        try {
            val alertIntent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            startActivity(alertIntent)
        } catch (_: Exception) {
        }
    }
}