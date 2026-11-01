package com.wezdragon.catchthief

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.util.Log
import androidx.core.content.ContextCompat

class SimSecurityHelper(private val context: Context) {

    private val TAG = "CyberShield_SIMHelper"

    fun generateCurrentSimFingerprint(): String {
        val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            ?: return ""

        val hasPhonePermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPhonePermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
            try {
                val subscriptionManager = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager
                val activeList = subscriptionManager?.activeSubscriptionInfoList
                if (!activeList.isNullOrEmpty()) {
                    return activeList.joinToString("-") { sub ->
                        "${sub.subscriptionId}_${sub.simSlotIndex}_${sub.carrierName}_${sub.countryIso}"
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Σφάλμα ανάγνωσης συνδρομών SIM: ${e.message}")
            }
        }

        val simOperator = telephonyManager.simOperator
        return if (!simOperator.isNullOrBlank()) simOperator else telephonyManager.simCountryIso ?: ""
    }

    /**
     * Αποστολή έκτακτου SMS όταν δίνεται μόνο το κείμενο (αντλεί αυτόματα το SOS νούμερο).
     */
    fun sendEmergencySms(message: String) {
        val prefs = SecurityPreferences(context)
        val emergencyNumber = prefs.emergencyPhoneNumber.trim()
        if (emergencyNumber.isNotBlank()) {
            sendEmergencySms(emergencyNumber, message)
        } else {
            Log.w(TAG, "⚠️ Δεν έχει οριστεί αριθμός έκτακτης ανάγκης.")
        }
    }

    /**
     * Αποστολή έκτακτου SMS με συγκεκριμένο αριθμό παραλήπτη.
     */
    fun sendEmergencySms(targetPhone: String, message: String) {
        val hasSmsPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasSmsPermission || targetPhone.isBlank()) {
            Log.w(TAG, "⚠️ Ακύρωση SMS: Λείπει η άδεια SEND_SMS ή ο αριθμός είναι κενός.")
            return
        }

        try {
            val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }

            val parts = smsManager?.divideMessage(message)
            if (parts != null && parts.size > 1) {
                smsManager.sendMultipartTextMessage(targetPhone, null, parts, null, null)
            } else {
                smsManager?.sendTextMessage(targetPhone, null, message, null, null)
            }
            Log.d(TAG, "✅ Έκτακτο SMS εστάλη επιτυχώς στο $targetPhone.")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Σφάλμα αποστολής έκτακτου SMS: ${e.message}")
        }
    }
}
