package com.wezdragon.catchthief

import android.app.Activity
import android.location.Location
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.WindowManager
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class InvisibleActivity : Activity() {

    private val TAG = "InvisibleActivity"
    private var capturedLocation: Location? = null
    private var isCaptureDone = false
    private val mainHandler = Handler(Looper.getMainLooper())

    private val safetyTimeoutRunnable = Runnable {
        if (!isCaptureDone) {
            Log.w(TAG, "⏱️ Timeout λήψης πειστηρίων — ολοκλήρωση με όσα αρχεία υπάρχουν.")
            finishAndDispatch(emptyList(), SecurityPreferences(this))
        }
    }

    companion object {
        @Volatile
        private var isAnyInstanceActive = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        synchronized(Companion) {
            if (isAnyInstanceActive) {
                Log.w(TAG, "⚠️ Η InvisibleActivity τρέχει ήδη! Αυτή η παρουσία κλείνει αμέσως.")
                finish()
                return
            }
            isAnyInstanceActive = true
        }

        Log.d(TAG, "InvisibleActivity onCreate: Ξεκίνησε η μοναδική κρυφή διαδικασία.")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        // Ασφάλεια 35 δευτερολέπτων ώστε να μην κλειδώσει ποτέ το isAnyInstanceActive
        mainHandler.postDelayed(safetyTimeoutRunnable, 35_000L)

        // 1. Ξεκινάμε την καταγραφή πειστηρίων
        startEvidenceCapture()

        // 2. Παράλληλα παίρνουμε το GPS
        try {
            LocationHelper(this).fetchBestLocation(object : LocationHelper.LocationResultListener {
                override fun onLocationObtained(location: Location?) {
                    capturedLocation = location
                }
            })
        } catch (_: Exception) {
        }
    }

    private fun startEvidenceCapture() {
        val prefs = SecurityPreferences(this)

        Log.d(TAG, "Ξεκινάει ο EvidenceCaptureEngine...")
        try {
            val engine = EvidenceCaptureEngine(this)
            engine.startFullCaptureSequence(object : EvidenceCaptureEngine.CaptureCallback {
                override fun onComplete(capturedFiles: List<File>) {
                    Log.d(TAG, "✅ Ολοκληρώθηκε η λήψη αρχείων: ${capturedFiles.size}")
                    val validFiles = capturedFiles.filter { it.exists() && it.length() > 0L }
                    finishAndDispatch(validFiles, prefs)
                }

                override fun onError(e: Exception) {
                    Log.e(TAG, "❌ Σφάλμα στον engine: ${e.message}")
                    finishAndDispatch(emptyList(), prefs)
                }
            })
        } catch (e: Exception) {
            Log.e(TAG, "❌ Εξαίρεση κατά την εκκίνηση EvidenceCaptureEngine: ${e.message}")
            finishAndDispatch(emptyList(), prefs)
        }
    }

    private fun finishAndDispatch(files: List<File>, prefs: SecurityPreferences) {
        if (isCaptureDone) return
        isCaptureDone = true
        mainHandler.removeCallbacks(safetyTimeoutRunnable)
        prefs.pendingBreachCapture = false

        val timeStamp = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date())
        val lat = capturedLocation?.latitude
        val lon = capturedLocation?.longitude
        val locationUrl = if (lat != null && lon != null) "https://maps.google.com/?q=$lat,$lon" else "Μη διαθέσιμη"

        val alertText = """
            ⚠️ <b>ΠΡΟΣΟΧΗ: Εντοπίστηκε μη εξουσιοδοτημένη πρόσβαση στη συσκευή!</b>
            🕒 <b>Ώρα:</b> $timeStamp
            📍 <b>Τοποθεσία:</b> $locationUrl
            📁 <b>Συνολικά Πειστήρια:</b> ${files.size} αρχεία
        """.trimIndent()

        // 1. Αποστολή στο Telegram
        if (prefs.telegramBotToken.isNotBlank() && prefs.telegramChatId.isNotBlank()) {
            try {
                TelegramDispatcher(this).dispatchAllEvidence(files, alertText, lat, lon)
            } catch (e: Exception) {
                Log.e(TAG, "Σφάλμα TelegramDispatcher: ${e.message}")
            }
        }

        // 2. Αποστολή στο Gmail (εφόσον είναι ενεργός ο διακόπτης ή συνδεδεμένος λογαριασμός)
        val effectiveTarget = prefs.targetEmail.ifBlank { prefs.senderEmail }
        if (prefs.gmailDispatchEnabled && effectiveTarget.isNotBlank()) {
            try {
                GmailDispatcher(this).sendEvidence(files, alertText)
            } catch (e: Exception) {
                Log.e(TAG, "Σφάλμα GmailDispatcher: ${e.message}")
            }
        }

        mainHandler.postDelayed({
            synchronized(Companion) {
                isAnyInstanceActive = false
            }
            if (!isFinishing) finish()
        }, 8000L)
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(safetyTimeoutRunnable)
        super.onDestroy()
        synchronized(Companion) {
            isAnyInstanceActive = false
        }
    }
}