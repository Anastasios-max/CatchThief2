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
import com.wezdragon.catchthief.R

class SecurityDispatchService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val safeContext = if (Build.VERSION.SDK_INT >= 24) {
            createDeviceProtectedStorageContext()
        } else {
            this
        }

        val prefs = safeContext.getSharedPreferences("cybershield_prefs", Context.MODE_PRIVATE)
        val phone = prefs.getString("alert_phone", "6982042690") ?: "6982042690"

        // Ακαριαία αποστολή SMS χωρίς αναμονές thread
        sendEmergencySms(phone)

        // Τερματισμός υπηρεσίας μόλις δοθεί η εντολή στην κεραία
        stopSelf()
        return START_NOT_STICKY
    }

    private fun startForegroundNotification() {
        val channelId = "cybershield_security_channel"
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                channelId,
                "CyberShield Security Service",
                NotificationManager.IMPORTANCE_HIGH
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }

        val builder = if (Build.VERSION.SDK_INT >= 26) {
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
            val time = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            val message = "🚨 [CyberShield Alert] ΠΑΡΑΒΙΑΣΗ ΣΥΣΚΕΥΗΣ! Λάθος κωδικός πρόσβασης στις $time"

            smsManager.sendTextMessage(phoneNumber, null, message, null, null)
        } catch (_: Exception) {
            // Fallback safe
        }
    }
}
