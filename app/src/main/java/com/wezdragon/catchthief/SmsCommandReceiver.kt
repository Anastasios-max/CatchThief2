package com.wezdragon.catchthief

import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.location.Location
import android.provider.Telephony
import android.util.Log
import androidx.core.content.ContextCompat

class SmsCommandReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "CyberShield_SMS"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val prefs = SecurityPreferences(context)
        if (!prefs.smartTrackingEnabled) return

        val configuredSos = prefs.emergencyPhoneNumber.trim().replace(" ", "")

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        for (sms in messages) {
            val body = sms.displayMessageBody?.trim()?.uppercase() ?: continue
            val sender = sms.displayOriginatingAddress?.trim()?.replace(" ", "") ?: ""

            // Αν έχει οριστεί αριθμός SOS, δεχόμαστε εντολές ΜΟΝΟ από αυτόν
            if (configuredSos.isNotBlank()) {
                val isAuthorizedSender = sender.endsWith(configuredSos) || configuredSos.endsWith(sender)
                if (!isAuthorizedSender) {
                    continue
                }
            }

            Log.d(TAG, "Εκτέλεση εντολής SMS από $sender: $body")

            when {
                body.contains("ALARM") || body.contains("#ALARM_START") -> {
                    val alarmIntent = Intent(context, SoundAlarmService::class.java).apply {
                        action = SoundAlarmService.ACTION_START_ALARM
                    }
                    try {
                        ContextCompat.startForegroundService(context, alarmIntent)
                    } catch (_: Exception) {
                    }

                    val secAlarmIntent = Intent(context, SecurityService::class.java).apply {
                        action = SecurityService.ACTION_TRIGGER_ALARM
                    }
                    try {
                        ContextCompat.startForegroundService(context, secAlarmIntent)
                    } catch (_: Exception) {
                    }

                    val panicIntent = Intent(context, PanicLockActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    }
                    try {
                        context.startActivity(panicIntent)
                    } catch (_: Exception) {
                    }
                }

                body.contains("STOP") || body.contains("#ALARM_STOP") -> {
                    try {
                        context.stopService(Intent(context, SoundAlarmService::class.java))
                    } catch (_: Exception) {
                    }
                    try {
                        val stopSecAlarm = Intent(context, SecurityService::class.java).apply {
                            action = SecurityService.ACTION_STOP_ALARM
                        }
                        ContextCompat.startForegroundService(context, stopSecAlarm)
                    } catch (_: Exception) {
                    }
                    try {
                        PanicLockActivity.instance?.finish()
                    } catch (_: Exception) {
                    }
                    try {
                        FakeShutdownActivity.instance?.finish()
                    } catch (_: Exception) {
                    }
                }

                body.contains("LOCATE") || body.contains("#LOCATE_NOW") -> {
                    val serviceIntent = Intent(context, SecurityService::class.java).apply {
                        action = SecurityService.ACTION_LOCATE_NOW
                    }
                    try {
                        ContextCompat.startForegroundService(context, serviceIntent)
                    } catch (_: Exception) {
                    }

                    try {
                        LocationHelper(context).fetchBestLocation(object : LocationHelper.LocationResultListener {
                            override fun onLocationObtained(location: Location?) {
                                val mapsLink = if (location != null) {
                                    "https://maps.google.com/?q=${location.latitude},${location.longitude}"
                                } else {
                                    prefs.getString("last_known_gps_url", "Μη διαθέσιμο στίγμα GPS")
                                }
                                val reply = "[CyberShield GPS] Θέση συσκευής: $mapsLink"
                                try {
                                    SimSecurityHelper(context).sendEmergencySms(reply)
                                } catch (_: Exception) {
                                }
                            }
                        })
                    } catch (_: Exception) {
                    }
                }

                body.contains("SHUTDOWN") || body.contains("#FAKE_SHUTDOWN") -> {
                    try {
                        FakeShutdownLauncher.launch(context)
                    } catch (_: Exception) {
                    }
                }

                body.contains("LOCK") || body.contains("#LOCK_DEVICE") -> {
                    val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
                    val adminComponent = ComponentName(context, MyAdminReceiver::class.java)
                    if (dpm.isAdminActive(adminComponent)) {
                        dpm.lockNow()
                    }
                }

                body.contains("WIPE") || body.contains("#WIPE_DATA") -> {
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