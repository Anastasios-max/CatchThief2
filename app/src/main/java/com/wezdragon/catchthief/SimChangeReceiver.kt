package com.wezdragon.catchthief

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.net.Uri
import android.os.Build
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.util.Log
import androidx.core.content.ContextCompat

class SimChangeReceiver : BroadcastReceiver() {

    private val TAG = "CyberShield_SIM"

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return

        if (action != "android.intent.action.SIM_STATE_CHANGED" && action != Intent.ACTION_BOOT_COMPLETED) return

        val prefs = SecurityPreferences(context)
        if (!prefs.smartTrackingEnabled || !prefs.isProtectionEnabled) return

        if (action == "android.intent.action.SIM_STATE_CHANGED") {
            val simStateExtra = intent.getStringExtra("ss")
            if (simStateExtra != null && simStateExtra != "LOADED" && simStateExtra != "READY") return
        }

        val currentSimId = getCurrentSimIdentifier(context) ?: return
        val savedSimId = prefs.savedSimId.trim()

        if (savedSimId.isBlank()) {
            prefs.savedSimId = currentSimId
            Log.d(TAG, "🔑 Αρχική κάρτα SIM κατοχυρώθηκε ως εξουσιοδοτημένη.")
            return
        }

        // Εντοπίστηκε αλλαγή κάρτας SIM
        if (savedSimId != currentSimId) {
            Log.e(TAG, "🚨 ΠΑΡΑΒΙΑΣΗ! Εντοπίστηκε αλλαγή κάρτας SIM!")

            // 1. Ενεργοποίηση Panic Lock (Black Screen & Σειρήνα)
            try {
                val panicIntent = Intent(context, PanicLockActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
                context.startActivity(panicIntent)
            } catch (e: Exception) {
                Log.e(TAG, "Σφάλμα εκκίνησης PanicLockActivity: ${e.message}")
            }

            // 2. Εντοπισμός GPS, Αποστολή SMS και Τηλεφωνική Κλήση
            val emergencyNumber = prefs.emergencyPhoneNumber.trim()
            if (emergencyNumber.isNotBlank()) {
                LocationHelper(context).fetchBestLocation(object : LocationHelper.LocationResultListener {
                    override fun onLocationObtained(location: Location?) {
                        val mapsLink = if (location != null) {
                            "https://maps.google.com/?q=${location.latitude},${location.longitude}"
                        } else {
                            "Μη διαθέσιμο στίγμα GPS"
                        }

                        val alertMessage = """
                            🚨 [CyberShield ALERT]
                            Ο κλέφτης έβαλε νέα κάρτα SIM στο κινητό σου!
                            Η λειτουργία Panic Lock ενεργοποιήθηκε.
                            📍 Στίγμα: $mapsLink
                        """.trimIndent()

                        sendEmergencyAlertSms(context, emergencyNumber, alertMessage)
                        triggerEmergencyCall(context, emergencyNumber)
                    }
                })

                startContinuousTrackingService(context)
            }

            prefs.savedSimId = currentSimId
        }
    }

    private fun startContinuousTrackingService(context: Context) {
        try {
            val trackingIntent = Intent(context, LocationTrackingService::class.java)
            ContextCompat.startForegroundService(context, trackingIntent)
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα εκκίνησης συνεχούς εντοπισμού: ${e.message}")
        }
    }

    private fun getCurrentSimIdentifier(context: Context): String? {
        val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            ?: return null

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
                Log.w(TAG, "Προειδοποίηση ανάγνωσης συνδρομών SIM: ${e.message}")
            }
        }

        val simOperator = telephonyManager.simOperator
        return if (!simOperator.isNullOrBlank()) simOperator else telephonyManager.simCountryIso
    }

    private fun sendEmergencyAlertSms(context: Context, targetPhone: String, message: String) {
        val hasSmsPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasSmsPermission) return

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
        } catch (e: Exception) {
            Log.e(TAG, "❌ Σφάλμα SMS: ${e.message}")
        }
    }

    @SuppressLint("MissingPermission")
    private fun triggerEmergencyCall(context: Context, targetPhone: String) {
        val hasCallPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasCallPermission) return

        try {
            val callIntent = Intent(Intent.ACTION_CALL).apply {
                data = Uri.parse("tel:$targetPhone")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(callIntent)
            Log.d(TAG, "📞 Η κλήση έκτακτης ανάγκης ξεκίνησε.")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Σφάλμα πραγματοποίησης κλήσης: ${e.message}")
        }
    }
}
