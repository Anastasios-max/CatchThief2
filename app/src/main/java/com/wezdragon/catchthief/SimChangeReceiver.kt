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

        // 1. Έλεγχος αν πρόκειται για εκκίνηση συσκευής ή αλλαγή κατάστασης SIM
        if (action != "android.intent.action.SIM_STATE_CHANGED" && action != Intent.ACTION_BOOT_COMPLETED) return

        val prefs = SecurityPreferences(context)
        if (!prefs.smartTrackingEnabled || !prefs.isProtectionEnabled) return

        // 2. Αναμονή μέχρι να φορτώσει πλήρως το δίκτυο της νέας κάρτας
        if (action == "android.intent.action.SIM_STATE_CHANGED") {
            val simStateExtra = intent.getStringExtra("ss")
            if (simStateExtra != null && simStateExtra != "LOADED" && simStateExtra != "READY") return
        }

        val currentSimId = getCurrentSimIdentifier(context) ?: return
        val savedSimId = prefs.savedSimId.trim()

        if (savedSimId.isBlank()) {
            // Αν δεν έχει αποθηκευτεί ακόμα SIM, κατοχυρώνεται η τρέχουσα ως νόμιμη
            prefs.savedSimId = currentSimId
            Log.d(TAG, "🔑 Αρχική κάρτα SIM κατοχυρώθηκε ως εξουσιοδοτημένη.")
            return
        }

        // 3. ΣΥΝΑΓΕΡΜΟΣ: Εντοπίστηκε ξένη κάρτα SIM στη συσκευή
        if (savedSimId != currentSimId) {
            Log.e(TAG, "🚨 ΠΑΡΑΒΙΑΣΗ! Εντοπίστηκε αλλαγή κάρτας SIM!")

            // Α. Άμεση εκκίνηση σειρήνας στο 100%
            val alarmIntent = Intent(context, SoundAlarmService::class.java).apply {
                this.action = SoundAlarmService.ACTION_START_ALARM
            }
            try {
                ContextCompat.startForegroundService(context, alarmIntent)
                Log.d(TAG, "🔊 Η σειρήνα ενεργοποιήθηκε στο 100%.")
            } catch (e: Exception) {
                Log.e(TAG, "Σφάλμα εκκίνησης SoundAlarmService: ${e.message}")
            }

            // Β. Άμεση ενεργοποίηση λήψης πειστηρίων (Φωτογραφίες & Ήχος)
            try {
                val evidenceIntent = Intent(context, SecurityService::class.java).apply {
                    this.action = "ACTION_TRIGGER_EVIDENCE_CAPTURE"
                }
                ContextCompat.startForegroundService(context, evidenceIntent)
            } catch (e: Exception) {
                Log.e(TAG, "Σφάλμα εκκίνησης SecurityService: ${e.message}")
            }

            // Γ. Εντοπισμός θέσης GPS, αποστολή SMS και κλήση στον αριθμό έκτακτης ανάγκης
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
                            Εντοπίστηκε αλλαγή κάρτας SIM στη συσκευή σας!
                            Η σειρήνα ενεργοποιήθηκε στο 100%.
                            📍 Στίγμα: $mapsLink
                        """.trimIndent()

                        // Αποστολή SMS από τον νέο αριθμό του κλέφτη
                        sendEmergencyAlertSms(context, emergencyNumber, alertMessage)

                        // Άμεση κλήση έκτακτης ανάγκης
                        triggerEmergencyCall(context, emergencyNumber)
                    }
                })
            }

            // Δ. Αποθήκευση του νέου αναγνωριστικού για αποφυγή επαναλαμβανόμενων μηνυμάτων
            prefs.savedSimId = currentSimId
        }
    }

    /**
     * Δημιουργεί αναγνωριστικό SIM συμβατό με όλες τις εκδόσεις Android
     * χωρίς κίνδυνο SecurityException από περιορισμούς στο ICCID.
     */
    private fun getCurrentSimIdentifier(context: Context): String? {
        val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            ?: return null

        val hasPhonePermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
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

    /**
     * Αποστολή SMS έκτακτης ανάγκης με υποστήριξη πολυμερών μηνυμάτων.
     */
    private fun sendEmergencyAlertSms(context: Context, targetPhone: String, message: String) {
        val hasSmsPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasSmsPermission) {
            Log.w(TAG, "⚠️ Λείπει η άδεια SEND_SMS.")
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
            Log.d(TAG, "✅ Το SMS έκτακτης ανάγκης στάλθηκε στο $targetPhone.")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Σφάλμα αποστολής SMS: ${e.message}")
        }
    }

    /**
     * Πραγματοποίηση κλήσης έκτακτης ανάγκης.
     */
    @SuppressLint("MissingPermission")
    private fun triggerEmergencyCall(context: Context, targetPhone: String) {
        val hasCallPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasCallPermission) {
            Log.w(TAG, "⚠️ Λείπει η άδεια CALL_PHONE για αυτόματη κλήση.")
            return
        }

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
