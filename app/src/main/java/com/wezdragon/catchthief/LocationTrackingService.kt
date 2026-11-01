package com.wezdragon.catchthief

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LocationTrackingService : Service(), LocationListener {

    companion object {
        const val ACTION_START_TRACKING = "com.wezdragon.catchthief.START_TRACKING"
        const val ACTION_STOP_TRACKING = "com.wezdragon.catchthief.STOP_TRACKING"
        private const val CHANNEL_ID = "cyber_location_tracker_channel"
        private const val NOTIFICATION_ID = 2002
    }

    private val TAG = "LocationTrackingService"
    private var locationManager: LocationManager? = null
    private lateinit var prefs: SecurityPreferences

    private var lastDispatchedLocation: Location? = null
    private var lastDispatchTime = 0L

    private val MIN_EMAIL_INTERVAL_MS = 5 * 60 * 1000L

    override fun onCreate() {
        super.onCreate()
        prefs = SecurityPreferences(this)
        locationManager = getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_TRACKING -> {
                Log.d(TAG, "🛑 Τερματισμός συνεχούς εντοπισμού GPS.")
                stopTracking()
                stopForeground(true)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                val notification = buildForegroundNotification("Ενεργή προστασία θέσης")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                startTracking()
            }
        }
        return START_STICKY
    }

    @SuppressLint("MissingPermission")
    private fun startTracking() {
        Log.d(TAG, "🛰️ Εκκίνηση συνεχούς λήψης στιγμάτων GPS & Δικτύου...")
        val lm = locationManager ?: return

        try {
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lm.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    30000L,
                    15f,
                    this,
                    Looper.getMainLooper()
                )
            }

            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                lm.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    30000L,
                    20f,
                    this,
                    Looper.getMainLooper()
                )
            }

            val lastGps = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            val lastNet = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            val bestInitial = lastGps ?: lastNet
            if (bestInitial != null) {
                onLocationChanged(bestInitial)
            }

        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα εκκίνησης requestLocationUpdates: ${e.message}")
        }
    }

    private fun stopTracking() {
        try {
            locationManager?.removeUpdates(this)
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα αφαίρεσης listeners τοποθεσίας: ${e.message}")
        }
    }

    override fun onLocationChanged(location: Location) {
        val now = System.currentTimeMillis()
        val distance = lastDispatchedLocation?.distanceTo(location) ?: 999f

        if (now - lastDispatchTime >= 60000L || distance >= 25f) {
            lastDispatchTime = now
            lastDispatchedLocation = location

            Log.d(TAG, "📍 Νέο έγκυρο στίγμα: ${location.latitude}, ${location.longitude} (Ακρίβεια: ±${location.accuracy}m)")

            updateNotification(location)
            dispatchLocationUpdates(location)
        }
    }

    private fun dispatchLocationUpdates(location: Location) {
        val timeStamp = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date())
        val mapsUrl = "https://maps.google.com/?q=${location.latitude},${location.longitude}"
        val batteryPct = TelemetryHelper(this).collectTelemetry().batteryPercent

        if (prefs.telegramBotToken.isNotBlank() && prefs.telegramChatId.isNotBlank()) {
            val telegramText = """
                🛰️ <b>[CyberShield Live GPS] Ανανέωση Θέσης</b>
                🕒 <b>Ώρα:</b> $timeStamp
                📍 <b>Στίγμα:</b> <a href="$mapsUrl">Προβολή στους Χάρτες</a>
                🎯 <b>Ακρίβεια:</b> ±${location.accuracy.toInt()}m
                🔋 <b>Μπαταρία:</b> $batteryPct%
            """.trimIndent()

            TelegramDispatcher(this).dispatchAllEvidence(
                files = emptyList(),
                alertText = telegramText,
                latitude = location.latitude,
                longitude = location.longitude
            )
        }

        val shouldSendEmail = (System.currentTimeMillis() - prefs.lastEmailTelemetryTime) > MIN_EMAIL_INTERVAL_MS
        if (shouldSendEmail && prefs.senderEmail.isNotBlank() && prefs.targetEmail.isNotBlank()) {
            prefs.lastEmailTelemetryTime = System.currentTimeMillis()
            GmailDispatcher(this).dispatchBreachTelemetry(
                mediaFiles = emptyList(),
                location = location,
                failedAttempts = prefs.currentFailedAttempts
            )
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "CyberShield GPS Live Tracking",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Συνεχής παρακολούθηση θέσης συσκευής σε πραγματικό χρόνο"
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildForegroundNotification(contentText: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("🛡️ CyberShield GPS Guard")
            .setContentText(contentText)
            .setSmallIcon(R.drawable.ic_tile_shield)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(location: Location) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val text = "Στίγμα: %.4f, %.4f (±%dm)".format(location.latitude, location.longitude, location.accuracy.toInt())
        manager?.notify(NOTIFICATION_ID, buildForegroundNotification(text))
    }

    override fun onProviderEnabled(provider: String) {}
    override fun onProviderDisabled(provider: String) {}
    @Deprecated("Deprecated in Java")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        stopTracking()
        super.onDestroy()
    }
}
