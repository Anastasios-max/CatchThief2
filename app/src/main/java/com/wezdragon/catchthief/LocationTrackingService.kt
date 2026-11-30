package com.wezdragon.catchthief

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.core.content.ContextCompat

class LocationTrackingService : Service() {

    companion object {
        const val CHANNEL_ID = "cybershield_location_channel"
        const val NOTIFICATION_ID = 3031
        const val ACTION_START_TRACKING = "com.wezdragon.catchthief.ACTION_START_TRACKING"
        const val ACTION_STOP_TRACKING = "com.wezdragon.catchthief.ACTION_STOP_TRACKING"
        private const val TAG = "CyberShield_GPS"

        fun startSafely(context: Context) {
            val intent = Intent(context, LocationTrackingService::class.java).apply {
                action = ACTION_START_TRACKING
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (e: Exception) {
                Log.w(TAG, "Αποφυγή background FGS block: ${e.message}")
            }
        }
    }

    private lateinit var prefs: SecurityPreferences
    private var locationManager: LocationManager? = null

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            val mapsUrl = "https://maps.google.com/?q=${location.latitude},${location.longitude}"
            try {
                prefs.putString("last_known_gps_url", mapsUrl)
                prefs.putString("last_known_gps_time", System.currentTimeMillis().toString())
            } catch (_: Exception) {
            }
            Log.d(TAG, "Νέο στίγμα GPS: $mapsUrl")
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
    }

    override fun onCreate() {
        super.onCreate()
        prefs = SecurityPreferences(this)
        ensureChannel()
        promoteNow()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!::prefs.isInitialized) {
            prefs = SecurityPreferences(this)
        }
        ensureChannel()
        promoteNow()

        if (intent?.action == ACTION_STOP_TRACKING) {
            stopLocationUpdates()
            try {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } catch (_: Exception) {
            }
            stopSelf()
            return START_NOT_STICKY
        }

        startLocationUpdates()
        return START_STICKY
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "CyberShield GPS Tracking",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Συνεχής εντοπισμός τοποθεσίας συσκευής"
                    setShowBadge(false)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    private fun promoteNow() {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        val pendingIntent = PendingIntent.getActivity(this, 3032, openIntent, pendingFlags)

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle("📍 CyberShield GPS")
            .setContentText("Ενεργός εντοπισμός τοποθεσίας")
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Fallback startForeground: ${e.message}")
            try {
                startForeground(NOTIFICATION_ID, notification)
            } catch (_: Exception) {
            }
        }
    }

    private fun startLocationUpdates() {
        val hasFine = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasFine && !hasCoarse) {
            Log.w(TAG, "Λείπει άδεια τοποθεσίας — αναμονή χωρίς crash")
            return
        }

        try {
            if (locationManager == null) {
                locationManager = getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            }
            val lm = locationManager ?: return

            val providers = listOfNotNull(
                LocationManager.GPS_PROVIDER.takeIf { lm.isProviderEnabled(it) },
                LocationManager.NETWORK_PROVIDER.takeIf { lm.isProviderEnabled(it) }
            )

            for (provider in providers) {
                try {
                    val last = lm.getLastKnownLocation(provider)
                    if (last != null) {
                        prefs.putString(
                            "last_known_gps_url",
                            "https://maps.google.com/?q=${last.latitude},${last.longitude}"
                        )
                    }
                    lm.requestLocationUpdates(
                        provider,
                        15_000L,
                        10f,
                        locationListener,
                        Looper.getMainLooper()
                    )
                } catch (_: SecurityException) {
                } catch (_: Exception) {
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun stopLocationUpdates() {
        try {
            locationManager?.removeUpdates(locationListener)
        } catch (_: Exception) {
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        stopLocationUpdates()
        super.onDestroy()
    }
}