package com.wezdragon.catchthief

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.Toast

class MyAdminReceiver : DeviceAdminReceiver() {

    private val TAG = "MyAdminReceiver"

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        Log.d(TAG, "Device Admin: Ενεργοποιήθηκε")
        Toast.makeText(context, "CatchThief: Τα δικαιώματα διαχειριστή ενεργοποιήθηκαν", Toast.LENGTH_SHORT).show()
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        Log.d(TAG, "Device Admin: Απενεργοποιήθηκε")
        Toast.makeText(context, "CatchThief: Τα δικαιώματα διαχειριστή απενεργοποιήθηκαν", Toast.LENGTH_SHORT).show()
    }

    override fun onPasswordFailed(context: Context, intent: Intent) {
        super.onPasswordFailed(context, intent)
        Log.d(TAG, "Device Admin: Αποτυχημένη προσπάθεια ξεκλειδώματος!")
        Toast.makeText(context, "CatchThief: Εντοπίστηκε παραβίαση!", Toast.LENGTH_LONG).show()

        // Αυτόματη έναρξη καταγραφής μυστικού ηχητικού κλιπ 20 δευτερολέπτων
        val audioRecorder = AudioRecorderHelper(context)
        audioRecorder.startSecretAudioRecording()
    }

    override fun onPasswordSucceeded(context: Context, intent: Intent) {
        super.onPasswordSucceeded(context, intent)
        Log.d(TAG, "Device Admin: Επιτυχής είσοδος")
    }
}
