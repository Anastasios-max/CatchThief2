package com.wezdragon.catchthief

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.telephony.SmsManager
import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SecurityDispatchService : Service() {

    private val TAG = "SecurityDispatchService"

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val context = this
        val prefs = SecurityPreferences(context)
        val phone = prefs.emergencyPhoneNumber.ifBlank { "6982042690" }

        Thread {
            try {
                // Άμεση αποστολή SMS χωρίς να παρεμβάλλεται στις κάμερες
                sendEmergencySms(phone)
            } catch (e: Exception) {
                Log.e(TAG, "Σφάλμα SMS: ${e.message}")
            } finally {
                stopForeground(true)
                stopSelf()
            }
        }.start()

        return START_NOT_STICKY
    }

    private fun startForegroundNotification() {
        val channelId = "cybershield_security_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "CyberShield Security Service",
                NotificationManager.IMPORTANCE_HIGH
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        val notification = builder
            .setContentTitle("CyberShield Security")
            .setContentText("Αποστολή σήματος συναγερμού...")
            .setSmallIcon(R.drawable.ic_launcher)
            .build()

        startForeground(1001, notification)
    }

    private fun sendEmergencySms(phoneNumber: String) {
        try {
            @Suppress("DEPRECATION")
            val smsManager = SmsManager.getDefault()
            val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            val message = "🚨 [CyberShield Alert] ΠΑΡΑΒΙΑΣΗ ΣΥΣΚΕΥΗΣ! Λάθος κωδικός πρόσβασης στις $time"

            smsManager.sendTextMessage(phoneNumber, null, message, null, null)
            Log.d(TAG, "📱 SMS στάλθηκε επιτυχώς στο $phoneNumber")
        } catch (e: Exception) {
            Log.w(TAG, "⚠️ Αποτυχία αποστολής SMS: ${e.message}")
        }
    }
}
