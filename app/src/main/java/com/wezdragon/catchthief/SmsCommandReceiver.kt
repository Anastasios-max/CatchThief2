package com.wezdragon.catchthief

import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Telephony
import android.util.Log
import com.wezdragon.catchthief.data.SecurityPreferences

class SmsCommandReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val prefs = SecurityPreferences(context)
        
        // Αν ο Έξυπνος Εντοπισμός είναι κλειστός, αγνοούμε τα SMS
        if (!prefs.smartTrackingEnabled) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        for (sms in messages) {
            val body = sms.displayMessageBody?.trim() ?: continue
            val sender = sms.displayOriginatingAddress ?: ""
            
            Log.d("CyberShield_SMS", "Ελήφθη SMS από: $sender -> $body")

            when {
                // 1. Εντολή εκκίνησης σειρήνας
                body.equals("#ALARM_START", ignoreCase = true) -> {
                    Log.e("CyberShield_SMS", "Εντολή: ΣΕΙΡΗΝΑ ON")
                    val alarmIntent = Intent(context, SoundAlarmService::class.java)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(alarmIntent)
                    } else {
                        context.startService(alarmIntent)
                    }
                }
                
                // 2. Εντολή διακοπής σειρήνας
                body.equals("#ALARM_STOP", ignoreCase = true) -> {
                    Log.e("CyberShield_SMS", "Εντολή: ΣΕΙΡΗΝΑ OFF")
                    context.stopService(Intent(context, SoundAlarmService::class.java))
                }

                // 3. Εντολή εντοπισμού (Λήψη φωτογραφίας, βίντεο & GPS)
                body.equals("#LOCATE_NOW", ignoreCase = true) -> {
                    Log.e("CyberShield_SMS", "Εντολή: ΕΝΤΟΠΙΣΜΟΣ")
                    val serviceIntent = Intent(context, SecurityService::class.java).apply {
                        action = "ACTION_TRIGGER_EVIDENCE_CAPTURE"
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(serviceIntent)
                    } else {
                        context.startService(serviceIntent)
                    }
                }

                // 4. Εντολή Άμεσου Κλειδώματος Οθόνης
                body.equals("#LOCK_DEVICE", ignoreCase = true) -> {
                    Log.e("CyberShield_SMS", "Εντολή: ΚΛΕΙΔΩΜΑ")
                    val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
                    val adminComponent = ComponentName(context, MyAdminReceiver::class.java)
                    
                    if (dpm.isAdminActive(adminComponent)) {
                        dpm.lockNow()
                    }
                }

                // 5. Εντολή Διαγραφής Δεδομένων (Factory Reset)
                body.equals("#WIPE_DATA", ignoreCase = true) -> {
                    Log.e("CyberShield_SMS", "Εντολή: ΔΙΑΓΡΑΦΗ ΔΕΔΟΜΕΝΩΝ!")
                    val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
                    val adminComponent = ComponentName(context, MyAdminReceiver::class.java)
                    
                    if (dpm.isAdminActive(adminComponent)) {
                        dpm.wipeData(0)
                    }
                }
            }
        }
    }
}