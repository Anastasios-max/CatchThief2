package com.wezdragon.catchthief

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.io.File
import java.util.concurrent.Executors

class SecurityService : Service() {

    private lateinit var prefs: SecurityPreferences
    private val mainHandler = Handler(Looper.getMainLooper())
    private val bgExecutor = Executors.newSingleThreadExecutor()

    private var locationManager: LocationManager? = null
    private var alarmMediaPlayer: MediaPlayer? = null
    private var lastKnownLocation: Location? = null
    private var isReceiverRegistered = false
    private var isAlarmPlaying = false

    private val alarmRawResourceCandidates = arrayOf(
        arrayOf("voice_security_warning", "alarm_voice", "security_warning"),
        arrayOf("nikkolaos_door_alarm", "door_alarm", "nikkolaos_alarm"),
        arrayOf("outlaw_alarm_loop", "outlaw_alarm", "alarm_loop"),
        arrayOf("sirena_explosio_mina", "explosio_mina", "sirena_mina")
    )

    private val settingsSyncReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (!::prefs.isInitialized) return
            applyCurrentProtectionState()
        }
    }

    private val gpsLocationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            lastKnownLocation = location
            try {
                prefs.putString(
                    "last_known_gps_url",
                    "https://maps.google.com/?q=${location.latitude},${location.longitude}"
                )
                prefs.putString("last_known_gps_time", System.currentTimeMillis().toString())
            } catch (_: Exception) {
            }
        }

        @Deprecated("Deprecated in Android API")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}

        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
    }

    private val stopAlarmRunnable = Runnable {
        stopAlarmSiren()
    }

    override fun onCreate() {
        super.onCreate()
        prefs = SecurityPreferences(this)
        ensureNotificationChannel()
        registerSettingsReceiver()
        startForegroundWithPolicy()
        applyCurrentProtectionState()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!::prefs.isInitialized) {
            prefs = SecurityPreferences(this)
        }
        ensureNotificationChannel()
        registerSettingsReceiver()
        startForegroundWithPolicy()

        when (intent?.action) {
            ACTION_STOP_SHIELD -> {
                prefs.isShieldActive = false
                prefs.isProtectionEnabled = false
                stopAlarmSiren()
                stopLocationUpdates()
                broadcastSettingsUpdated()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_START_SHIELD -> {
                prefs.isShieldActive = true
                prefs.isProtectionEnabled = true
                applyCurrentProtectionState()
                broadcastSettingsUpdated()
            }

            ACTION_SYNC_SETTINGS -> {
                applyCurrentProtectionState()
            }

            ACTION_TRIGGER_ALARM -> {
                startAlarmSiren()
            }

            ACTION_STOP_ALARM -> {
                stopAlarmSiren()
            }

            ACTION_PANIC_LOCK -> {
                prefs.panicLockEnabled = true
                triggerDeviceLockNow()
            }

            ACTION_FAKE_SHUTDOWN -> {
                prefs.fakeShutdownEnabled = true
                prefs.blockPowerMenu = true
                launchFakeShutdownScreen()
            }

            ACTION_LOCATE_NOW -> {
                requestImmediateLocationFix()
            }

            ACTION_SECURITY_BREACH -> {
                val silent = intent.getBooleanExtra("silent_mode", false)
                val reason = intent.getStringExtra("trigger_reason") ?: "SECURITY_BREACH"
                handleSecurityBreach(reason, silent)
            }

            else -> {
                applyCurrentProtectionState()
            }
        }

        return START_STICKY
    }

    private fun handleSecurityBreach(reason: String, silentMode: Boolean) {
        Log.w("CyberShield_SecService", "Εκτέλεση πρωτοκόλλου παραβίασης: $reason (silent=$silentMode)")
        requestImmediateLocationFix()

        if (!silentMode && prefs.panicLockEnabled) {
            startAlarmSiren()
        }

        // Αποστολή ειδοποίησης σε Gmail / Telegram στο παρασκήνιο
        bgExecutor.execute {
            try {
                val gpsUrl = prefs.getString("last_known_gps_url", "Μη διαθέσιμο στίγμα GPS")
                val report = "🚨 CYBERSHIELD ALERT ($reason)\n" +
                    "Αποτυχημένες προσπάθειες: ${prefs.currentFailedAttempts}\n" +
                    "Τοποθεσία: $gpsUrl"

                if (prefs.gmailDispatchEnabled) {
                    try {
                        GmailDispatcher(applicationContext).sendEvidence(emptyList(), report)
                    } catch (e: Exception) {
                        Log.e("CyberShield_SecService", "Gmail error: ${e.message}")
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        stopAlarmSiren()
        stopLocationUpdates()
        mainHandler.removeCallbacksAndMessages(null)
        unregisterSettingsReceiver()
        try {
            bgExecutor.shutdownNow()
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val existing = nm.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "CyberShield AI Protection",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Ενεργή προστασία συσκευής, εντοπισμός και ειδοποιήσεις ασφαλείας"
                    setShowBadge(false)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    private fun buildServiceNotification(): Notification {
        val active = prefs.isShieldActive || prefs.isProtectionEnabled
        val title = if (active) {
            "🛡️ CyberShield AI — Ενεργή Προστασία"
        } else {
            "⚠️ CyberShield AI — Αναμονή Προστασίας"
        }

        val statusParts = mutableListOf<String>()
        if (active) statusParts.add("Ασπίδα Ενεργή")
        if (prefs.locationEnabled) statusParts.add("GPS")
        if (prefs.smartTrackingEnabled) statusParts.add("SMS SOS")
        if (prefs.immediateAlertEnabled) statusParts.add("Παραβίαση")
        if (prefs.blockPowerMenu || prefs.blockNotificationShade || prefs.fakeShutdownEnabled) {
            statusParts.add("Θωράκιση UI")
        }

        val contentText = if (statusParts.isNotEmpty()) {
            statusParts.joinToString(" • ")
        } else {
            "Πατήστε για άνοιγμα του πίνακα ελέγχου"
        }

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        val contentPendingIntent = PendingIntent.getActivity(this, 1001, openIntent, pendingFlags)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle(title)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setContentIntent(contentPendingIntent)
            .setOngoing(active)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    private fun startForegroundWithPolicy() {
        val notification = buildServiceNotification()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (_: Exception) {
            try {
                startForeground(NOTIFICATION_ID, notification)
            } catch (_: Exception) {
            }
        }
    }

    private fun updateServiceNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        try {
            nm.notify(NOTIFICATION_ID, buildServiceNotification())
        } catch (_: Exception) {
        }
    }

    private fun registerSettingsReceiver() {
        if (isReceiverRegistered) return
        val filter = IntentFilter(ACTION_SETTINGS_UPDATED)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(settingsSyncReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(settingsSyncReceiver, filter)
            }
            isReceiverRegistered = true
        } catch (_: Exception) {
        }
    }

    private fun unregisterSettingsReceiver() {
        if (!isReceiverRegistered) return
        try {
            unregisterReceiver(settingsSyncReceiver)
        } catch (_: Exception) {
        }
        isReceiverRegistered = false
    }

    private fun applyCurrentProtectionState() {
        val active = prefs.isShieldActive || prefs.isProtectionEnabled
        updateServiceNotification()

        if (!active) {
            stopLocationUpdates()
            return
        }

        if (prefs.locationEnabled) {
            startLocationUpdates()
        } else {
            stopLocationUpdates()
        }
    }

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    private fun startLocationUpdates() {
        if (!hasLocationPermission()) return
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
                        lastKnownLocation = last
                        prefs.putString(
                            "last_known_gps_url",
                            "https://maps.google.com/?q=${last.latitude},${last.longitude}"
                        )
                    }
                    lm.requestLocationUpdates(
                        provider,
                        15_000L,
                        10f,
                        gpsLocationListener,
                        Looper.getMainLooper()
                    )
                } catch (_: SecurityException) {
                } catch (_: Exception) {
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun requestImmediateLocationFix() {
        if (!hasLocationPermission()) return
        startLocationUpdates()
        try {
            val lm = locationManager ?: return
            val providers = listOfNotNull(
                LocationManager.GPS_PROVIDER.takeIf { lm.isProviderEnabled(it) },
                LocationManager.NETWORK_PROVIDER.takeIf { lm.isProviderEnabled(it) }
            )
            for (provider in providers) {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        lm.getCurrentLocation(
                            provider,
                            null,
                            ContextCompat.getMainExecutor(this)
                        ) { loc ->
                            if (loc != null) {
                                lastKnownLocation = loc
                                prefs.putString(
                                    "last_known_gps_url",
                                    "https://maps.google.com/?q=${loc.latitude},${loc.longitude}"
                                )
                            }
                        }
                    } else {
                        @Suppress("DEPRECATION")
                        lm.requestSingleUpdate(provider, gpsLocationListener, Looper.getMainLooper())
                    }
                } catch (_: Exception) {
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun stopLocationUpdates() {
        try {
            locationManager?.removeUpdates(gpsLocationListener)
        } catch (_: Exception) {
        }
    }

    private fun resolveAlarmUri(): Uri? {
        val customScreenAudio = prefs.fakeScreenAudioUri
        if (customScreenAudio.isNotBlank() && File(customScreenAudio).exists()) {
            return Uri.fromFile(File(customScreenAudio))
        }

        val customAlarm = prefs.customAlarmSoundUri
        if (customAlarm.isNotBlank() && File(customAlarm).exists()) {
            return Uri.fromFile(File(customAlarm))
        }

        val idx = prefs.alarmSoundIndex.coerceIn(0, alarmRawResourceCandidates.size - 1)
        for (resName in alarmRawResourceCandidates[idx]) {
            val resId = resources.getIdentifier(resName, "raw", packageName)
            if (resId != 0) {
                return Uri.parse("android.resource://$packageName/$resId")
            }
        }

        return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
    }

    private fun startAlarmSiren() {
        mainHandler.removeCallbacks(stopAlarmRunnable)
        stopAlarmSiren()

        val uri = resolveAlarmUri() ?: return
        try {
            alarmMediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@SecurityService, uri)
                isLooping = true
                setOnPreparedListener { mp ->
                    try {
                        mp.start()
                        isAlarmPlaying = true
                        triggerAlarmVibration()
                    } catch (_: Exception) {
                    }
                }
                prepareAsync()
            }

            val durationSec = prefs.alarmDurationSec.coerceIn(10, 600)
            mainHandler.postDelayed(stopAlarmRunnable, durationSec * 1000L)
        } catch (_: Exception) {
            isAlarmPlaying = false
        }
    }

    private fun stopAlarmSiren() {
        mainHandler.removeCallbacks(stopAlarmRunnable)
        isAlarmPlaying = false
        try {
            alarmMediaPlayer?.run {
                if (isPlaying) stop()
                reset()
                release()
            }
        } catch (_: Exception) {
        }
        alarmMediaPlayer = null
    }

    private fun triggerAlarmVibration() {
        try {
            val pattern = longArrayOf(0L, 600L, 300L, 600L, 300L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(
                    VibrationEffect.createWaveform(pattern, 0)
                )
            } else {
                @Suppress("DEPRECATION")
                val vib = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vib?.vibrate(VibrationEffect.createWaveform(pattern, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vib?.vibrate(pattern, 0)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun triggerDeviceLockNow() {
        try {
            val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager ?: return
            val adminComp = ComponentName(this, MyAdminReceiver::class.java)
            if (dpm.isAdminActive(adminComp)) {
                dpm.lockNow()
            }
        } catch (_: Exception) {
        }
    }

    private fun launchFakeShutdownScreen() {
        try {
            FakeShutdownLauncher.launch(this)
        } catch (_: Exception) {
        }
    }

    private fun broadcastSettingsUpdated() {
        try {
            sendBroadcast(Intent(ACTION_SETTINGS_UPDATED).apply {
                setPackage(packageName)
            })
        } catch (_: Exception) {
        }
    }

    companion object {
        const val CHANNEL_ID = "cybershield_protection_channel"
        const val NOTIFICATION_ID = 2026

        const val ACTION_SETTINGS_UPDATED = "com.wezdragon.catchthief.SETTINGS_UPDATED"
        const val ACTION_START_SHIELD = "com.wezdragon.catchthief.ACTION_START_SHIELD"
        const val ACTION_STOP_SHIELD = "com.wezdragon.catchthief.ACTION_STOP_SHIELD"
        const val ACTION_SYNC_SETTINGS = "com.wezdragon.catchthief.ACTION_SYNC_SETTINGS"
        const val ACTION_TRIGGER_ALARM = "com.wezdragon.catchthief.ACTION_TRIGGER_ALARM"
        const val ACTION_STOP_ALARM = "com.wezdragon.catchthief.ACTION_STOP_ALARM"
        const val ACTION_PANIC_LOCK = "com.wezdragon.catchthief.ACTION_PANIC_LOCK"
        const val ACTION_FAKE_SHUTDOWN = "com.wezdragon.catchthief.ACTION_FAKE_SHUTDOWN"
        const val ACTION_LOCATE_NOW = "com.wezdragon.catchthief.ACTION_LOCATE_NOW"
        const val ACTION_SECURITY_BREACH = "ACTION_SECURITY_BREACH"
    }
}