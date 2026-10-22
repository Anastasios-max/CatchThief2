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
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.wezdragon.catchthief.data.SecurityPreferences
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SecurityService : Service() {

    private val CHANNEL_ID = "SecurityServiceChannel"
    private val NOTIFICATION_ID = 1001
    private val TAG = "SecurityService"

    private var wakeLock: PowerManager.WakeLock? = null

    private val evidenceFiles = mutableListOf<File>()
    private var capturedLocation: Location? = null

    private var isMediaDone = false
    private var isLocationDone = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        acquireWakeLock()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("CatchThief Active")
            .setContentText("Η προστασία παραβίασης βρίσκεται σε λειτουργία.")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .build()

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                var fgsTypes = ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    fgsTypes = fgsTypes or ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                }
                startForeground(NOTIFICATION_ID, notification, fgsTypes)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Fallback Foreground Service: ${e.message}")
            startForeground(NOTIFICATION_ID, notification)
        }

        Log.d(TAG, "SecurityService: Εκκίνηση αλληλουχίας καταγραφής.")
        val prefs = SecurityPreferences(this)

        // 1. Λήψη Στίγματος GPS
        if (prefs.locationEnabled) {
            try {
                LocationHelper(this).fetchBestLocation(object : LocationHelper.LocationResultListener {
                    override fun onLocationObtained(location: Location?) {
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

        // 2. Λήψη Πολυμέσων (Φωτογραφίες, Βίντεο & Ήχος MP4 παρασκηνίου)
        try {
            val engine = EvidenceCaptureEngine(this)
            engine.startFullCaptureSequence(object : EvidenceCaptureEngine.CaptureCallback {
                override fun onComplete(capturedFiles: List<File>) {
                    synchronized(evidenceFiles) {
                        evidenceFiles.addAll(capturedFiles)
                    }
                    isMediaDone = true
                    checkCompletionAndDispatch(prefs)
                }

                override fun onError(e: Exception) {
                    Log.e(TAG, "Σφάλμα EvidenceCaptureEngine: ${e.message}")
                    isMediaDone = true
                    checkCompletionAndDispatch(prefs)
                }
            })
        } catch (e: Exception) {
            Log.e(TAG, "Αποτυχία έναρξης μηχανής πολυμέσων: ${e.message}")
            isMediaDone = true
            checkCompletionAndDispatch(prefs)
        }

        return START_NOT_STICKY
    }

    @Synchronized
    private fun checkCompletionAndDispatch(prefs: SecurityPreferences) {
        if (isMediaDone && isLocationDone) {
            Log.d(TAG, "Όλες οι καταγραφές ολοκληρώθηκαν. Προετοιμασία αποστολής...")

            val timeStamp = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date())
            val lat = capturedLocation?.latitude
            val lon = capturedLocation?.longitude
            val locationUrl = if (lat != null && lon != null) {
                "https://maps.google.com/?q=$lat,$lon"
            } else {
                "Μη διαθέσιμη"
            }

            // Ελέγχουμε αν υπάρχει αρχείο ήχου/βίντεο στα καταγεγραμμένα πειστήρια
            val hasAudioEvidence = evidenceFiles.any { it.extension.equals("mp4", ignoreCase = true) }
            val audioStatus = if (hasAudioEvidence) "Περιλαμβάνεται (MP4)" else "Δεν καταγράφηκε"

            val alertText = """
                ⚠️ <b>ΠΡΟΣΟΧΗ: Εντοπίστηκε παραβίαση συσκευής!</b>
                
                🕒 <b>Ώρα:</b> $timeStamp
                📍 <b>Τοποθεσία:</b> $locationUrl
                🎙️ <b>Ηχητικό/Βίντεο:</b> $audioStatus
                📁 <b>Συνολικά Πειστήρια:</b> ${evidenceFiles.size} αρχεία
            """.trimIndent()

            val currentFiles = synchronized(evidenceFiles) { evidenceFiles.toList() }

            // Α. Αποστολή στο Telegram
            if (prefs.telegramBotToken.isNotBlank() && prefs.telegramChatId.isNotBlank()) {
                val telegramDispatcher = TelegramDispatcher(this)
                telegramDispatcher.dispatchAllEvidence(
                    files = currentFiles,
                    alertText = alertText,
                    latitude = lat,
                    longitude = lon
                )
            } else {
                Log.w(TAG, "Παράλειψη Telegram: Δεν έχουν συμπληρωθεί Token/ChatID.")
            }

            // Β. Αποστολή στο Email
            if (prefs.targetEmail.isNotBlank()) {
                val emailDispatcher = EmailDispatcher(this)
                emailDispatcher.dispatchAllEvidence(
                    files = currentFiles,
                    alertText = alertText,
                    latitude = lat,
                    longitude = lon
                )
            } else {
                Log.w(TAG, "Παράλειψη Email: Δεν έχει οριστεί Target Email.")
            }

            // Γ. Συγχρονισμός και Αρχειοθέτηση στο Google Drive
            if (prefs.googleDriveSyncEnabled) {
                try {
                    val driveDispatcher = GoogleDriveDispatcher(this)
                    driveDispatcher.uploadEvidenceFolder(
                        folderName = "Breach_$timeStamp",
                        files = currentFiles
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "Σφάλμα κατά το ανέβασμα στο Google Drive: ${e.message}")
                }
            }

            releaseWakeLock()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun acquireWakeLock() {
        try {
            val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "CatchThief:SecurityServiceWakeLock"
            ).apply {
                acquire(90 * 1000L)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Αποτυχία λήψης WakeLock: ${e.message}")
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
            wakeLock = null
        } catch (_: Exception) {}
    }

    override fun onDestroy() {
        releaseWakeLock()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val serviceChannel = NotificationChannel(
                CHANNEL_ID,
                "Security Service Channel",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Παρακολούθηση ασφαλείας CatchThief"
                setSound(null, null)
                enableVibration(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(serviceChannel)
        }
    }
}
