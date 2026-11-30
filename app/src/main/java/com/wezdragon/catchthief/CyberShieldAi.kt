package com.wezdragon.catchthief

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.view.accessibility.AccessibilityManager

/**
 * CyberShield AI - Ο Επιτηρητής
 * Καθαρά λειτουργικό αρχείο - Δεν έχει UI, δεν έχει χρώματα, δεν έχει layout.
 * Μόνο υπολογίζει: Πόσο % προστασία έχεις, και τι λέει το AI.
 * Single Source of Truth για το ποσοστό προστασίας σε όλη την εφαρμογή.
 */
object CyberShieldAi {

    data class AiState(
        val protectionPercent: Int,
        val badgeText: String,
        val threatLevel: String,
        val message: String,
        val isDeviceAdminActive: Boolean,
        val isAccessibilityActive: Boolean,
        val isProtectionOn: Boolean,
        val missing: List<String>
    ) {
        // Συμβατότητα: Παλιά ονόματα που χρησιμοποιούσαν άλλα αρχεία
        val score: Int get() = protectionPercent
        val status: String get() = badgeText
    }

    fun evaluate(context: Context): AiState {
        val prefs = SecurityPreferences(context)
        val isAdmin = isDeviceAdminActive(context)
        val isAcc = isAccessibilityEnabled(context)
        val isProtectionOn = prefs.isProtectionEnabled && isAdmin && isAcc
        val attempts = prefs.currentFailedAttempts

        var score = 0
        val missing = mutableListOf<String>()

        if (isAdmin) score += 25 else missing.add("Device Admin")
        if (isAcc) score += 20 else missing.add("Sentinel (Accessibility)")
        if (prefs.emergencyEmail.isNotBlank() || prefs.emergencyPhoneNumber.isNotBlank()) score += 20 else missing.add("Emergency Contact")
        if (prefs.isProtectionEnabled) score += 15 else missing.add("Προστασία OFF")
        if (prefs.tileAdded) score += 10 else missing.add("Shield Guard Tile (προαιρετικό)")
        if (prefs.aiSmartFilter) score += 10 else missing.add("AI Smart Filter")

        score = score.coerceIn(0, 100)

        val badgeText = when {
            score >= 90 -> "[ PROTECTED ]"
            score >= 60 -> "[ PARTIAL ]"
            else -> "[ AT RISK ]"
        }

        val threatLevel = when {
            attempts == 0 && score >= 90 -> "ΚΑΜΙΑ ΑΠΕΙΛΗ • SECURE"
            attempts == 0 -> "ΧΑΜΗΛΗ"
            attempts in 1..2 -> "ΜΕΣΑΙΑ • $attempts ΑΠΟΠΕΙΡΕΣ"
            else -> "ΥΨΗΛΗ • $attempts ΑΠΟΠΕΙΡΕΣ"
        }

        val message = when {
            attempts > 0 -> "Το AI κατέγραψε $attempts απόπειρες. Τα πειστήρια στάλθηκαν. Έλεγξε τα Πειστήρια."
            missing.isEmpty() -> "ΤΕΛΕΙΟ. Όλα ενεργά. Ο Επιτηρητής σε φυλάει."
            score >= 70 -> "Καλή προστασία, αλλά λείπει: ${missing.joinToString(", ")}. Φτιάξ' το από Ρυθμίσεις."
            else -> "Χαμηλή προστασία. Λείπει: ${missing.joinToString(", ")}."
        }

        return AiState(
            protectionPercent = score,
            badgeText = badgeText,
            threatLevel = threatLevel,
            message = message,
            isDeviceAdminActive = isAdmin,
            isAccessibilityActive = isAcc,
            isProtectionOn = isProtectionOn,
            missing = missing
        )
    }

    fun isDeviceAdminActive(context: Context): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager ?: return false
        return try {
            dpm.isAdminActive(ComponentName(context.applicationContext, MyAdminReceiver::class.java))
        } catch (_: Exception) { false }
    }

    fun isAccessibilityEnabled(context: Context): Boolean {
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager ?: return false
        return am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { it.resolveInfo?.serviceInfo?.packageName == context.packageName }
    }
}