package com.wezdragon.catchthief

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SecurityService : Service() {

    private val CHANNEL_ID = "SecurityServiceChannel"
    private val NOTIFICATION_ID = 1001
    private val TAG = "SecurityService"

    private var wakeLock: PowerManager.WakeLock? = null
    private var capturedLocation: Location? = null

    private var isMediaDone = false
    private var isLocationDone = false
    private var isDispatched = false

    private val timeoutHandler = Handler(Looper.getMainLooper())
    private val fallbackRunnable = Runnable {
        Log.w(TAG, "Timeout καταγραφής. Εκτέλεση αποστολής διαθέσιμων δεδομένων...")
        val prefs = SecurityPreferences(this)
        isMediaDone = true
        isLocationDone = true
        checkCompletionAndDispatch(prefs)
    }

    companion object {
        @Volatile
        private var isServiceRunning = false
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "SecurityService: onCreate()")
        createNotificationChannel()
        acquireWakeLock()

        val initialNotification = buildNotification(
            "CyberShield Active",
            "Η προστασία παραβίασης καταγράφει πειστήρια."
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val fgsTypes = ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION or
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA or
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                startForeground(NOTIFICATION_ID, initialNotification, fgsTypes)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, initialNotification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
            } else {
                startForeground(NOTIFICATION_ID, initialNotification)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Fallback σε βασικό Foreground Service: ${e.message}")
            startForeground(NOTIFICATION_ID, initialNotification)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: "ACTION_DEFAULT"
        Log.d(TAG, "SecurityService onStartCommand: $action")

        if (action == "ACTION_STOP_PROTECTION") {
            cleanupAndStop()
            return START_NOT_STICKY
        }

        val prefs = SecurityPreferences(this)

        if (action == "ACTION_TEST_DISPATCH") {
            Handler(Looper.getMainLooper()).post {
                Toast.makeText(this, "⚙️ Εκτέλεση Test Dispatch...", Toast.LENGTH_SHORT).show()
            }
            executeTestDispatch(prefs)
            return START_NOT_STICKY
        }

        synchronized(Companion) {
            if (isServiceRunning && action != "ACTION_TEST_DISPATCH") {
                Log.w(TAG, "⚠️ Η SecurityService εκτελείται ήδη! Αγνοείται η νέα κλήση.")
                return START_NOT_STICKY
            }
            isServiceRunning = true
        }

        capturedLocation = null
        isMediaDone = false
        isLocationDone = false
        isDispatched = false

        timeoutHandler.postDelayed(fallbackRunnable, 45000L)

        if (prefs.locationEnabled) {
            try {
                Log.d(TAG, "Εκκίνηση λήψης τοποθεσίας...")
                LocationHelper(this).fetchBestLocation(object : LocationHelper.LocationResultListener {
                    override fun onLocationObtained(location: Location?) {
                        Log.d(TAG, "Τοποθεσία ελήφθη επιτυχώς.")
                        capturedLocation = location
                        isLocationDone = true
                        checkCompletionAndDispatch(prefs)
                    }
                })
            } catch (e: Exception) {
                Log.e(TAG, "Σφάλμα LocationHelper: ${e.message}")
                isLocationDone = true
                checkCompletionAndDispatch(prefs)
            }
        } else {
            isLocationDone = true
        }

        try {
            Log.d(TAG, "Εκκίνηση EvidenceCaptureEngine...")
            val engine = EvidenceCaptureEngine(this)
            engine.startFullCaptureSequence(object : EvidenceCaptureEngine.CaptureCallback {
                override fun onComplete(capturedFiles: List<File>) {
                    Log.d(TAG, "Ολοκληρώθηκε η λήψη. Αρχεία στον engine: ${capturedFiles.size}")
                    isMediaDone = true
                    checkCompletionAndDispatch(prefs)
                }

                override fun onError(e: Exception) {
                    Log.e(TAG, "Σφάλμα στο EvidenceCaptureEngine: ${e.message}", e)
                    isMediaDone = true
                    checkCompletionAndDispatch(prefs)
                }
            })
        } catch (e: Exception) {
            Log.e(TAG, "Αποτυχία έναρξης καταγραφής: ${e.message}", e)
            isMediaDone = true
            checkCompletionAndDispatch(prefs)
        }

        return START_NOT_STICKY
    }

    private fun buildNotification(title: String, text: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .build()
    }

    private fun executeTestDispatch(prefs: SecurityPreferences) {
        val timeStamp = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date())
        if (prefs.locationEnabled) {
            try {
                LocationHelper(this).fetchBestLocation(object : LocationHelper.LocationResultListener {
                    override fun onLocationObtained(location: Location?) {
                        sendTestAlert(prefs, timeStamp, location)
                    }
                })
            } catch (e: Exception) {
                sendTestAlert(prefs, timeStamp, null)
            }
        } else {
            sendTestAlert(prefs, timeStamp, null)
        }
    }

    private fun sendTestAlert(prefs: SecurityPreferences, timeStamp: String, location: Location?) {
        val lat = location?.latitude
        val lon = location?.longitude
        val locationUrl = if (lat != null && lon != null) "https://maps.google.com/?q=$lat,$lon" else "Μη διαθέσιμη"

        val testAlertText = """
            🛡️ <b>CyberShield // Δοκιμαστικό Σήμα</b>
            ✅ <b>Κατάσταση:</b> Σύνδεση επιτυχής!
            🕒 <b>Ώρα:</b> $timeStamp
            📍 <b>GPS:</b> $locationUrl
        """.trimIndent()

        if (prefs.telegramBotToken.isNotBlank() && prefs.telegramChatId.isNotBlank()) {
            TelegramDispatcher(this).dispatchAllEvidence(emptyList(), testAlertText, lat, lon)
        }

        if (prefs.gmailDispatchEnabled && prefs.senderEmail.isNotBlank()) {
            GmailDispatcher(this).sendEvidence(emptyList(), "Δοκιμαστικό μήνυμα ελέγχου.\n\n$testAlertText")
        }
    }

    private fun checkCompletionAndDispatch(prefs: SecurityPreferences) {
        if (isMediaDone && isLocationDone && !isDispatched) {
            isDispatched = true
            timeoutHandler.removeCallbacks(fallbackRunnable)

            val timeStamp = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date())
            val lat = capturedLocation?.latitude
            val lon = capturedLocation?.longitude
            val locationUrl = if (lat != null && lon != null) "https://maps.google.com/?q=$lat,$lon" else "Μη διαθέσιμη"

            val evidenceDir = File(filesDir, "evidence")
            val currentFiles = if (evidenceDir.exists()) {
                evidenceDir.listFiles()
                    ?.filter { it.exists() && it.length() > 0L }
                    ?.sortedByDescending { it.lastModified() }
                    ?.take(4)
                    ?: emptyList()
            } else {
                emptyList()
            }

            val alertText = """
                ⚠️ <b>ΠΡΟΣΟΧΗ: Αυτός ο κερατάς έχει εισβάλλει στη συσκευή!</b>
                🕒 <b>Ώρα:</b> $timeStamp
                📍 <b>Τοποθεσία:</b> $locationUrl
                📁 <b>Συνολικά Πειστήρια:</b> ${currentFiles.size} αρχεία
            """.trimIndent()

            if (prefs.telegramBotToken.isNotBlank() && prefs.telegramChatId.isNotBlank()) {
                TelegramDispatcher(this).dispatchAllEvidence(currentFiles, alertText, lat, lon)
            }

            if (prefs.gmailDispatchEnabled) {
                val emailBody = "Προσοχή! Εντοπίστηκε μη εξουσιοδοτημένη πρόσβαση.\n\nΏρα: $timeStamp\nΤοποθεσία: $locationUrl"
                GmailDispatcher(this).sendEvidence(currentFiles, emailBody)
            }

            Handler(Looper.getMainLooper()).postDelayed({
                synchronized(Companion) {
                    isServiceRunning = false
                }
                stopSelf()
            }, 15000L)
        }
    }

    private fun cleanupAndStop() {
        timeoutHandler.removeCallbacks(fallbackRunnable)
        releaseWakeLock()
        synchronized(Companion) {
            isServiceRunning = false
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun acquireWakeLock() {
        try {
            val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "CatchThief:WakeLock").apply { 
                acquire(90 * 1000L) 
            }
        } catch (_: Exception) {}
    }

    private fun releaseWakeLock() {
        try { 
            if (wakeLock?.isHeld == true) wakeLock?.release()
            wakeLock = null 
        } catch (_: Exception) {}
    }

    override fun onDestroy() {
        cleanupAndStop()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Security Channel", NotificationManager.IMPORTANCE_LOW).apply {
                setSound(null, null)
                enableVibration(false)
            }
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
    }
}
