package com.wezdragon.catchthief

import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.location.Location
import android.provider.Telephony
import android.telephony.SmsManager
import android.util.Log

class SmsReceiver : BroadcastReceiver() {

    private val TAG = "CyberShield_SMS"

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val prefs = SecurityPreferences(context)
        if (!prefs.smartTrackingEnabled || !prefs.isProtectionEnabled) return

        val emergencyNumber = prefs.emergencyPhoneNumber.trim().replace(" ", "")
        if (emergencyNumber.isBlank()) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        for (sms in messages) {
            val sender = sms.originatingAddress?.replace(" ", "") ?: continue
            val messageBody = sms.messageBody.trim().uppercase()

            // Έλεγχος ταυτοποίησης: Εντολές ΜΟΝΟ από τον αριθμό SOS
            if (sender.endsWith(emergencyNumber) || emergencyNumber.endsWith(sender)) {
                Log.d(TAG, "Λήφθηκε εξουσιοδοτημένη εντολή: $messageBody")
                executeCommand(context, messageBody, emergencyNumber)
                break
            }
        }
    }

    private fun executeCommand(context: Context, command: String, targetPhone: String) {
        when {
            command.contains("ALARM") -> {
                val panicIntent = Intent(context, PanicLockActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
                context.startActivity(panicIntent)
            }

            command.contains("STOP") -> {
                PanicLockActivity.instance?.finish()
            }

            command.contains("LOCATE") -> {
                LocationHelper(context).fetchBestLocation(object : LocationHelper.LocationResultListener {
                    override fun onLocationObtained(location: Location?) {
                        val mapsLink = if (location != null) {
                            "https://maps.google.com/?q=${location.latitude},${location.longitude}"
                        } else {
                            "Μη διαθέσιμο στίγμα GPS"
                        }
                        sendSmsResponse(context, targetPhone, "📍 CyberShield Τοποθεσία: $mapsLink")
                    }
                })
            }

            command.contains("WIPE") -> {
                executeFactoryReset(context, targetPhone)
            }
        }
    }

    private fun executeFactoryReset(context: Context, targetPhone: String) {
        val devicePolicyManager = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val adminComponent = ComponentName(context, MyAdminReceiver::class.java)

        if (devicePolicyManager.isAdminActive(adminComponent)) {
            sendSmsResponse(context, targetPhone, "⚠️ Ξεκινά η ολική διαγραφή δεδομένων της συσκευής.")
            devicePolicyManager.wipeData(0)
        } else {
            sendSmsResponse(context, targetPhone, "❌ Αποτυχία WIPE: Λείπουν τα δικαιώματα Device Administrator.")
        }
    }

    private fun sendSmsResponse(context: Context, targetPhone: String, message: String) {
        try {
            val smsManager = SmsManager.getDefault()
            smsManager.sendTextMessage(targetPhone, null, message, null, null)
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα αποστολής απάντησης SMS: ${e.message}")
        }
    }
}
