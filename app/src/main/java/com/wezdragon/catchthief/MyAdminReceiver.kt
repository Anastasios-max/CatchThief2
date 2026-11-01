package com.wezdragon.catchthief

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import android.location.Location
import android.util.Log
import androidx.core.content.ContextCompat

class MyAdminReceiver : DeviceAdminReceiver() {

    private val TAG = "MyAdminReceiver"

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Intent.ACTION_USER_PRESENT) {
            handleSuccessfulUnlock(context)
        }
    }

    override fun onPasswordFailed(context: Context, intent: Intent) {
        super.onPasswordFailed(context, intent)
        val prefs = SecurityPreferences(context)

        CyberAccessibilityService.instance?.onPasswordFailed()

        val failedAttempts = prefs.incrementFailedAttempts()
        val triggerLimit = prefs.failedAttemptsThreshold

        if (triggerLimit <= 0) return // Απενεργοποιημένο

        Log.w(TAG, "Λάθος κωδικός: $failedAttempts / $triggerLimit")

        if (failedAttempts >= triggerLimit) {
            Log.e(TAG, "🚨 Ενεργοποίηση αυτόνομης άμεσης ειδοποίησης & πειστηρίων!")

            // 1. Σιωπηρή καταγραφή πειστηρίων (Κάμερες, Ήχος, Dispatch)
            if (prefs.immediateAlertEnabled) {
                val captureIntent = Intent(context, SecurityService::class.java).apply {
                    action = "ACTION_SECURITY_BREACH"
                }
                try {
                    ContextCompat.startForegroundService(context, captureIntent)
                } catch (e: Exception) {
                    Log.e(TAG, "Σφάλμα SecurityService: ${e.message}")
                }
            }

            // 2. Συνεχής εντοπισμός GPS
            if (prefs.locationEnabled) {
                val trackIntent = Intent(context, LocationTrackingService::class.java).apply {
                    action = LocationTrackingService.ACTION_START_TRACKING
                }
                try {
                    ContextCompat.startForegroundService(context, trackIntent)
                } catch (e: Exception) {
                    Log.e(TAG, "Σφάλμα LocationTrackingService: ${e.message}")
                }
            }

            // 3. Αν είναι επιλεγμένο Panic Lock από τον χρήστη
            if (prefs.panicLockEnabled) {
                val alarmIntent = Intent(context, SoundAlarmService::class.java).apply {
                    action = SoundAlarmService.ACTION_START_ALARM
                }
                try {
                    ContextCompat.startForegroundService(context, alarmIntent)
                } catch (e: Exception) {
                    Log.e(TAG, "Σφάλμα SoundAlarmService: ${e.message}")
                }

                val panicIntent = Intent(context, PanicLockActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                    )
                }
                try {
                    context.startActivity(panicIntent)
                } catch (e: Exception) {
                    Log.e(TAG, "Σφάλμα PanicLockActivity: ${e.message}")
                }
            }

            // 4. Ειδοποίηση μέσω SMS αν υπάρχει ορισμένος αριθμός ανάγκης
            if (prefs.smartTrackingEnabled && prefs.emergencyPhoneNumber.isNotBlank()) {
                LocationHelper(context).fetchBestLocation(object : LocationHelper.LocationResultListener {
                    override fun onLocationObtained(location: Location?) {
                        val mapsLink = if (location != null) {
                            "https://maps.google.com/?q=${location.latitude},${location.longitude}"
                        } else {
                            "Μη διαθέσιμο στίγμα GPS"
                        }

                        val breachMessage = "🚨 [CyberShield ALERT] Παραβίαση συσκευής! Λάθη: $failedAttempts. Θέση: $mapsLink"
                        SimSecurityHelper(context).sendEmergencySms(breachMessage)
                    }
                })
            }
        }
    }

    override fun onPasswordSucceeded(context: Context, intent: Intent) {
        super.onPasswordSucceeded(context, intent)
        handleSuccessfulUnlock(context)
    }

    private fun handleSuccessfulUnlock(context: Context) {
        val prefs = SecurityPreferences(context)
        val hadBreach = prefs.currentFailedAttempts > 0
        prefs.resetFailedAttempts()

        try { PanicLockActivity.instance?.finish() } catch (_: Exception) {}
        try { FakeShutdownActivity.instance?.finish() } catch (_: Exception) {}

        val stopTrackIntent = Intent(context, LocationTrackingService::class.java).apply {
            action = LocationTrackingService.ACTION_STOP_TRACKING
        }
        try { context.stopService(stopTrackIntent) } catch (_: Exception) {}

        val stopAlarmIntent = Intent(context, SoundAlarmService::class.java).apply {
            action = SoundAlarmService.ACTION_STOP_ALARM
        }
        try { context.stopService(stopAlarmIntent) } catch (_: Exception) {}

        if (hadBreach) {
            val mainIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
            try { context.startActivity(mainIntent) } catch (_: Exception) {}
        }
    }
}