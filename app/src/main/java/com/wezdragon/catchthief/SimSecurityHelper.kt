package com.wezdragon.catchthief

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.util.Log

class SimSecurityHelper(private val context: Context) {

    private val TAG = "SimSecurityHelper"

    /**
     * Δημιουργεί ένα μοναδικό αποτύπωμα της τρέχουσας κάρτας SIM.
     */
    @SuppressLint("HardwareIds")
    fun generateCurrentSimFingerprint(): String {
        return try {
            val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            val simOperator = tm?.simOperator ?: "unknown_op"
            val simCountry = tm?.simCountryIso ?: "unknown_iso"

            var subIdPart = ""
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                try {
                    val sm = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager
                    val activeSubs = sm?.activeSubscriptionInfoList
                    if (!activeSubs.isNullOrEmpty()) {
                        subIdPart = activeSubs.joinToString("-") { "${it.subscriptionId}:${it.carrierName}" }
                    }
                } catch (_: Exception) {}
            }

            val rawFingerprint = "$simOperator|$simCountry|$subIdPart"
            Log.d(TAG, "🔑 SIM Fingerprint Generated: $rawFingerprint")
            rawFingerprint
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα δημιουργίας SIM fingerprint: ${e.message}")
            ""
        }
    }

    /**
     * Ελέγχει αν η τοποθετημένη SIM είναι διαφορετική από αυτή που αποθηκεύτηκε.
     */
    fun isSimCardTampered(): Boolean {
        val prefs = SecurityPreferences(context)
        val savedSim = prefs.savedSimId.trim()
        if (savedSim.isBlank()) return false

        val currentSim = generateCurrentSimFingerprint().trim()
        if (currentSim.isBlank() || currentSim.startsWith("unknown")) {
            return false
        }

        val isDifferent = savedSim != currentSim
        if (isDifferent) {
            Log.w(TAG, "🚨 ΑΛΛΑΓΗ SIM! Αποθηκευμένη: $savedSim | Τρέχουσα: $currentSim")
        }
        return isDifferent
    }

    /**
     * Στέλνει αθόρυβο SMS στο τηλέφωνο έκτακτης ανάγκης (ασφαλές για όλες τις εκδόσεις Android).
     */
    fun sendEmergencySms(messageText: String) {
        val prefs = SecurityPreferences(context)
        val targetPhone = prefs.emergencyPhoneNumber.trim()

        if (targetPhone.isBlank()) {
            Log.w(TAG, "⚠️ Δεν έχει οριστεί αριθμός έκτακτης ανάγκης για SMS.")
            return
        }

        try {
            val smsManager: SmsManager? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }

            if (smsManager == null) {
                Log.e(TAG, "❌ Αδυναμία λήψης SmsManager από το σύστημα.")
                return
            }

            val parts = smsManager.divideMessage(messageText)
            if (parts != null && parts.size > 1) {
                smsManager.sendMultipartTextMessage(targetPhone, null, parts, null, null)
            } else {
                smsManager.sendTextMessage(targetPhone, null, messageText, null, null)
            }
            Log.d(TAG, "✅ Το SMS έκτακτης ανάγκης στάλθηκε επιτυχώς στο $targetPhone")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Σφάλμα αποστολής SMS: ${e.message}")
        }
    }

    /**
     * Πραγματοποιεί άμεση κλήση στο τηλέφωνο έκτακτης ανάγκης.
     */
    @SuppressLint("MissingPermission")
    fun triggerEmergencyCall() {
        val prefs = SecurityPreferences(context)
        val targetPhone = prefs.emergencyPhoneNumber.trim()
        if (targetPhone.isBlank()) return

        try {
            val callIntent = Intent(Intent.ACTION_CALL).apply {
                data = Uri.parse("tel:$targetPhone")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(callIntent)
            Log.d(TAG, "📞 Κλήση έκτακτης ανάγκης σε εξέλιξη...")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Σφάλμα έναρξης κλήσης: ${e.message}")
        }
    }
}
