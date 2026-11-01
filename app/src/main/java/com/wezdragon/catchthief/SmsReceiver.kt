package com.wezdragon.catchthief.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import androidx.core.content.ContextCompat
import com.wezdragon.catchthief.FakeShutdownActivity
import com.wezdragon.catchthief.LocationTrackingService
import com.wezdragon.catchthief.PanicLockActivity
import com.wezdragon.catchthief.SecurityPreferences
import com.wezdragon.catchthief.SecurityService
import com.wezdragon.catchthief.SoundAlarmService

class SmsReceiver : BroadcastReceiver() {

    private val TAG = "SmsReceiver"

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val prefs = SecurityPreferences(context)
        if (!prefs.smartTrackingEnabled) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return

        for (sms in messages) {
            val sender = sms.displayOriginatingAddress ?: ""
            val body = sms.displayMessageBody?.trim() ?: ""

            Log.d(TAG, "SMS από: $sender | Περιεχόμενο: $body")

            val emergencyNumber = prefs.emergencyPhoneNumber.replace(" ", "").replace("-", "")
            val isFromAuthorizedNumber = emergencyNumber.isNotBlank() && sender.endsWith(emergencyNumber.takeLast(10))

            // 1. Πλήρης Λειτουργία Πανικού (#PANIC#)
            if (body.contains("#PANIC#", ignoreCase = true) || (isFromAuthorizedNumber && body.contains("PANIC", ignoreCase = true))) {
                Log.w(TAG, "🚨 Έναρξη πλήρους αλυσίδας πανικού μέσω SMS!")

                // Α. Σιωπηρή καταγραφή πειστηρίων & τηλεμετρία
                val secIntent = Intent(context, SecurityService::class.java).apply {
                    action = "ACTION_SECURITY_BREACH"
                }
                try {
                    ContextCompat.startForegroundService(context, secIntent)
                } catch (e: Exception) {
                    Log.e(TAG, "Σφάλμα SecurityService: ${e.message}")
                }

                // Β. Συνεχής εντοπισμός GPS
                val locIntent = Intent(context, LocationTrackingService::class.java).apply {
                    action = LocationTrackingService.ACTION_START_TRACKING
                }
                try {
                    ContextCompat.startForegroundService(context, locIntent)
                } catch (e: Exception) {
                    Log.e(TAG, "Σφάλμα LocationTrackingService: ${e.message}")
                }

                // Γ. Σειρήνα συναγερμού
                val alarmIntent = Intent(context, SoundAlarmService::class.java).apply {
                    action = SoundAlarmService.ACTION_START_ALARM
                }
                try {
                    ContextCompat.startForegroundService(context, alarmIntent)
                } catch (e: Exception) {
                    Log.e(TAG, "Σφάλμα SoundAlarmService: ${e.message}")
                }

                // Δ. Total Black οθόνη πανικού με Red Alert SOS
                if (prefs.panicLockEnabled) {
                    val panicUi = Intent(context, PanicLockActivity::class.java).apply {
                        addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                        )
                    }
                    try {
                        context.startActivity(panicUi)
                    } catch (e: Exception) {
                        Log.e(TAG, "Σφάλμα PanicLockActivity: ${e.message}")
                    }
                }

                abortBroadcast()
                break
            }

            // 2. Μόνο Σιωπηρή Καταγραφή & GPS (#TRACK#)
            if (body.contains("#TRACK#", ignoreCase = true)) {
                Log.w(TAG, "🛰️ Σιωπηρή εκκίνηση καταγραφής & GPS!")
                val secIntent = Intent(context, SecurityService::class.java).apply {
                    action = "ACTION_SECURITY_BREACH"
                }
                ContextCompat.startForegroundService(context, secIntent)

                val locIntent = Intent(context, LocationTrackingService::class.java).apply {
                    action = LocationTrackingService.ACTION_START_TRACKING
                }
                ContextCompat.startForegroundService(context, locIntent)
                abortBroadcast()
                break
            }

            // 3. Διακοπή Σειρήνας / Αφοπλισμός (#STOP# / #DISARM#)
            if (body.contains("#STOP#", ignoreCase = true) || body.contains("#DISARM#", ignoreCase = true)) {
                Log.w(TAG, "🛑 Διακοπή σειρήνας μέσω SMS")
                val stopAlarm = Intent(context, SoundAlarmService::class.java).apply {
                    action = SoundAlarmService.ACTION_STOP_ALARM
                }
                context.stopService(stopAlarm)
                abortBroadcast()
                break
            }

            // 4. Αφύπνιση από Fake Shutdown (#WAKE#)
            if (body.contains("#WAKE#", ignoreCase = true)) {
                Log.w(TAG, "🔓 Επαναφορά από Fake Shutdown")
                FakeShutdownActivity.instance?.finishAndRemoveTask()
                abortBroadcast()
                break
            }
        }
    }
}