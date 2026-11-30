package com.wezdragon.catchthief

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.telephony.SmsManager
import android.util.Log

object SmsFallbackHelper {

    private const val TAG = "CyberShield_AI_SMS"

    /**
     * Ελέγχει αν υπάρχει ενεργή σύνδεση Internet (Wi-Fi ή Mobile Data)
     */
    fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val activeNetwork = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(activeNetwork) ?: return false

        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
               capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    /**
     * AI Μηχανή Ανάλυσης: Εξάγει επίπεδο μπαταρίας & κατάσταση φόρτισης
     */
    private fun getBatteryTelemetry(context: Context): Pair<Int, Boolean> {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val batteryPct = if (level >= 0 && scale > 0) (level * 100 / scale.toFloat()).toInt() else 0
        return Pair(batteryPct, isCharging)
    }

    /**
     * AI Threat Matrix: Υπολογίζει τον βαθμό απειλής και διαμορφώνει την απόκριση
     */
    private fun evaluateThreatIntelligence(attempts: Int, batteryPct: Int, hasGps: Boolean): String {
        return when {
            attempts >= 4 -> "CRITICAL THREAT (Βίαιη Παραβίαση)"
            batteryPct <= 15 -> "HIGH RISK (Κρίσιμη Στάθμη Μπαταρίας)"
            !hasGps -> "HIGH ALERT (Απόκρυψη / Απώλεια Στίγματος)"
            attempts >= 2 -> "WARNING (Επαναλαμβανόμενες Απόπειρες)"
            else -> "SUSPICIOUS ACTIVITY"
        }
    }

    /**
     * Αποστολή AI Panic SMS μόλις διαπιστωθεί αποκοπή δικτύου
     */
    fun sendPanicSmsIfNeeded(
        context: Context,
        locationLink: String?,
        failedAttempts: Int,
        customAiInsight: String? = null
    ) {
        val prefs = SecurityPreferences(context)
        val emergencyPhone = prefs.emergencyPhoneNumber.trim().replace(" ", "")

        if (emergencyPhone.isBlank()) {
            Log.d(TAG, "AI SMS: Δεν έχει καταχωρηθεί αριθμός έκτακτης ανάγκης.")
            return
        }

        // Αν υπάρχει σύνδεση, προτεραιότητα διατηρούν τα Telegram & Email
        if (isNetworkAvailable(context)) {
            Log.d(TAG, "AI SMS: Δίκτυο ενεργό. Παράκαμψη SMS.")
            return
        }

        Log.w(TAG, "AI SMS Triggered: Διακοπή δικτύου! Δημιουργία ευφυούς τηλεμετρίας...")

        val (batteryLevel, isCharging) = getBatteryTelemetry(context)
        val hasGps = !locationLink.isNullOrBlank()
        val threatAssessment = evaluateThreatIntelligence(failedAttempts, batteryLevel, hasGps)

        val chargingSymbol = if (isCharging) "⚡" else "🔋"
        val fallbackAiInsight = if (hasGps) "Στόχος εντοπισμένος." else "Αναζήτηση μέσω κεραιών δικτύου."
        val finalAiInsight = customAiInsight ?: fallbackAiInsight

        val intelligentPayload = buildString {
            append("🤖 [CYBERSHIELD AI SENTINEL]\n")
            append("🚨 ΚΑΤΑΣΤΑΣΗ: $threatAssessment\n")
            append("⚠️ Λάθος PIN: $failedAttempts | $chargingSymbol Μπαταρία: $batteryLevel%\n")
            append("🧠 AI Insight: $finalAiInsight\n")
            if (hasGps) {
                append("📍 GPS Link: $locationLink")
            } else {
                append("📍 GPS: Αδύνατη άμεση λήψη")
            }
        }

        try {
            val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }

            val parts = smsManager.divideMessage(intelligentPayload)
            smsManager.sendMultipartTextMessage(emergencyPhone, null, parts, null, null)
            Log.d(TAG, "AI Panic SMS παραδόθηκε επιτυχώς στο: $emergencyPhone")
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα αποστολής AI SMS: ${e.message}", e)
        }
    }
}