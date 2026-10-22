package com.wezdragon.catchthief

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.wezdragon.catchthief.data.SecurityPreferences

// Ακούει για αλλαγές στην κάρτα SIM ή όταν ανοίγει το κινητό
class SimChangeReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        
        // Λειτουργεί μόνο στην αλλαγή SIM ή στην εκκίνηση του τηλεφώνου
        if (action != "android.intent.action.SIM_STATE_CHANGED" && action != Intent.ACTION_BOOT_COMPLETED) return

        val prefs = SecurityPreferences(context)
        if (!prefs.smartTrackingEnabled) return

        // Αν είναι αλλαγή SIM, βεβαιωνόμαστε ότι το δίκτυο έχει φορτώσει
        if (action == "android.intent.action.SIM_STATE_CHANGED") {
            val simStateExtra = intent.getStringExtra("ss")
            if (simStateExtra != "LOADED" && simStateExtra != "READY") return
        }

        val currentSimId = getCurrentSimIdentifier(context) ?: return
        val savedSimId = prefs.savedSimId

        if (savedSimId.isBlank()) {
            // Αν δεν υπάρχει αποθηκευμένη SIM, αποθηκεύει την τρέχουσα ως 'Νόμιμη'
            prefs.savedSimId = currentSimId
            return
        }

        // ΣΥΝΑΓΕΡΜΟΣ: Ο κωδικός της SIM άλλαξε! (Ο κλέφτης έβαλε άλλη κάρτα)
        if (savedSimId != currentSimId) {
            Log.e("CyberShield_SIM", "ΠΡΟΣΟΧΗ! Εντοπίστηκε αλλαγή κάρτας SIM!")

            // 1. Άμεση ενεργοποίηση ηχητικού συναγερμού
            val alarmIntent = Intent(context, SoundAlarmService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(alarmIntent)
            } else {
                context.startService(alarmIntent)
            }

            // 2. Αποστολή κρυφού SMS στον αριθμό έκτακτης ανάγκης (Από τον αριθμό του κλέφτη!)
            val emergencyNumber = prefs.emergencyPhoneNumber
            if (emergencyNumber.isNotBlank()) {
                sendEmergencyAlertSms(context, emergencyNumber)
            }

            // 3. Άμεση λήψη φωτογραφίας/GPS για αποστολή στο Telegram
            val evidenceIntent = Intent(context, SecurityService::class.java).apply {
                this.action = "ACTION_TRIGGER_EVIDENCE_CAPTURE"
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(evidenceIntent)
            } else {
                context.startService(evidenceIntent)
            }

            // 4. Αποθήκευση της νέας SIM ώστε να μη στέλνει το SMS 100 φορές
            prefs.savedSimId = currentSimId
        }
    }

    // Εξάγει το μοναδικό σειριακό αριθμό (ICCID) της κάρτας SIM
    private fun getCurrentSimIdentifier(context: Context): String? {
        val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            ?: return null

        val hasPhonePermission = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED

        return if (hasPhonePermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
            val subscriptionManager = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager
            val activeSubscriptionList = try {
                subscriptionManager?.activeSubscriptionInfoList
            } catch (_: SecurityException) {
                null
            }

            if (!activeSubscriptionList.isNullOrEmpty()) {
                activeSubscriptionList.joinToString("-") { "${it.subscriptionId}_${it.iccId ?: it.simSlotIndex}" }
            } else {
                telephonyManager.simOperator
            }
        } else {
            telephonyManager.simOperator
        }
    }

    // Αποστέλλει το SMS
    private fun sendEmergencyAlertSms(context: Context, targetPhone: String) {
        val hasSmsPermission = ContextCompat.checkSelfPermission(context, android.Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
        if (!hasSmsPermission) return

        try {
            val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }

            val message = "🚨 CyberShield ALERT: Εντοπίστηκε αλλαγή κάρτας SIM! Η Σειρήνα & η Καταγραφή ενεργοποιήθηκαν."
            smsManager?.sendTextMessage(targetPhone, null, message, null, null)
        } catch (e: Exception) {
            Log.e("CyberShield_SIM", "Σφάλμα αποστολής SMS: ${e.message}")
        }
    }
}