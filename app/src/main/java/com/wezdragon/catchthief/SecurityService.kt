package com.wezdragon.catchthief

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat

class SecurityService : Service() {

    private val CHANNEL_ID = "SecurityServiceChannel"

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Δημιουργία ειδοποίησης γιαForeground Service ώστε να μην σκοτώνει το Android την υπηρεσία
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("CatchThief Active")
            .setContentText("Η προστασία παραβίασης βρίσκεται σε λειτουργία.")
            .setSmallIcon(R.drawable.ic_launcher)
            .build()

        startForeground(1, notification)

        // Εδώ θα μπει η λογική διαχείρισης των συμβάντων ασφαλείας στο παρασκήνιο

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val serviceChannel = NotificationChannel(
                CHANNEL_ID,
                "Security Service Channel",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(serviceChannel)
        }
    }
}
