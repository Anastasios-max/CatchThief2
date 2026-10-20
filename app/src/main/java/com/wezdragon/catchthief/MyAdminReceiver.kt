package com.wezdragon.catchthief

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import android.widget.Toast
import com.wezdragon.catchthief.data.SecurityPreferences

class MyAdminReceiver : DeviceAdminReceiver() {

    private val TAG = "MyAdminReceiver"

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        Log.d(TAG, "Device Admin: Ενεργοποιήθηκε")
        Toast.makeText(context, "CatchThief: Δικαιώματα διαχειριστή ενεργά", Toast.LENGTH_SHORT).show()
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        Log.d(TAG, "Device Admin: Απενεργοποιήθηκε")
        Toast.makeText(context, "CatchThief: Δικαιώματα διαχειριστή ανενεργά", Toast.LENGTH_SHORT).show()
    }

    override fun onPasswordFailed(context: Context, intent: Intent) {
        super.onPasswordFailed(context, intent)

        val prefs = SecurityPreferences(context)

        // Αν είναι απενεργοποιημένη η Άμεση Ειδοποίηση και το Break-in, σταματάμε
        if (!prefs.immediateAlertEnabled && !prefs.breakInEnabled) {
            Log.d(TAG, "Όλες οι ειδοποιήσεις ασφαλείας είναι απενεργοποιημένες.")
            return
        }

        val currentFailed = prefs.incrementFailedAttempts()
        val threshold = prefs.failedAttemptsThreshold

        Log.d(TAG, "Αποτυχημένη προσπάθεια: $currentFailed / Όριο: $threshold")

        // Ενεργοποίηση ΜΟΝΟ όταν φτάσουμε ή ξεπεράσουμε το επιλεγμένο όριο
        if (currentFailed >= threshold) {
            Log.w(TAG, "Συμπληρώθηκε το όριο ($threshold)! Εκκίνηση SecurityService.")

            val serviceIntent = Intent(context, SecurityService::class.java).apply {
                action = "ACTION_SECURITY_BREACH_DETECTED"
            }

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent)
                } else {
                    context.startService(serviceIntent)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Αδυναμία εκκίνησης SecurityService: ${e.message}")
            }

            // Μηδενισμός μετά την έναυση ώστε ο επόμενος κύκλος να μετρήσει ξανά από την αρχή
            prefs.resetFailedAttempts()
        }
    }

    override fun onPasswordSucceeded(context: Context, intent: Intent) {
        super.onPasswordSucceeded(context, intent)
        Log.d(TAG, "Device Admin: Επιτυχής είσοδος. Επαναφορά μετρητή αποτυχιών.")
        SecurityPreferences(context).resetFailedAttempts()
    }
}
