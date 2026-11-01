package com.wezdragon.catchthief

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import java.io.File

class SoundAlarmService : Service() {

    companion object {
        const val ACTION_START_ALARM = "com.wezdragon.catchthief.START_ALARM"
        const val ACTION_STOP_ALARM = "com.wezdragon.catchthief.STOP_ALARM"
        private const val CHANNEL_ID = "sound_alarm_channel"
        private const val NOTIFICATION_ID = 9981
    }

    private val TAG = "SoundAlarmService"
    private var mediaPlayer: MediaPlayer? = null
    private var audioManager: AudioManager? = null
    private var originalVolume: Int = -1

    // Χρονοδιακόπτης αυτόματης σίγασης
    private val timeoutHandler = Handler(Looper.getMainLooper())
    private val autoStopRunnable = Runnable {
        Log.w(TAG, "⏰ Έληξε το χρονικό όριο συναγερμού. Αυτόματος τερματισμός SoundAlarmService.")
        stopAlarmAndSelf()
    }

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_ALARM -> {
                startForeground(NOTIFICATION_ID, buildNotification())
                playAlarm()
            }
            ACTION_STOP_ALARM -> {
                stopAlarmAndSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun playAlarm() {
        if (mediaPlayer?.isPlaying == true) return

        try {
            audioManager?.let { am ->
                originalVolume = am.getStreamVolume(AudioManager.STREAM_ALARM)
                val maxVolume = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
                am.setStreamVolume(AudioManager.STREAM_ALARM, maxVolume, 0)
            }

            val prefs = SecurityPreferences(this)
            val audioFile = File(filesDir, "fake_screen_audio.mp3")

            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )

                if (audioFile.exists()) {
                    setDataSource(audioFile.absolutePath)
                } else if (prefs.fakeScreenAudioUri.isNotBlank()) {
                    try {
                        setDataSource(this@SoundAlarmService, Uri.parse(prefs.fakeScreenAudioUri))
                    } catch (e: Exception) {
                        loadDefaultSiren(this)
                    }
                } else {
                    loadDefaultSiren(this)
                }

                isLooping = true
                prepare()
                start()
            }

            // Ανάγνωση διάρκειας: 120 δευτερόλεπτα προεπιλογή (ή από τις ρυθμίσεις)
            val durationSec = getSharedPreferences("cyber_shield_prefs", Context.MODE_PRIVATE)
                .getInt("alarm_duration_sec", 120)
            val durationMs = durationSec.coerceAtLeast(10) * 1000L

            timeoutHandler.removeCallbacks(autoStopRunnable)
            timeoutHandler.postDelayed(autoStopRunnable, durationMs)

            Log.d(TAG, "🚨 Σειρήνα ξεκίνησε (Αυτόματη σίγαση σε $durationSec δευτερόλεπτα).")
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα εκκίνησης σειρήνας: ${e.message}")
        }
    }

    private fun loadDefaultSiren(player: MediaPlayer) {
        val fallbackUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        player.setDataSource(this, fallbackUri)
    }

    private fun stopAlarmAndSelf() {
        // Ακύρωση του χρονοδιακόπτη αυτόματης σίγασης
        timeoutHandler.removeCallbacks(autoStopRunnable)

        try {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
            mediaPlayer = null

            if (originalVolume != -1) {
                audioManager?.setStreamVolume(AudioManager.STREAM_ALARM, originalVolume, 0)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα κατά την επαναφορά ήχου: ${e.message}")
        }

        stopForeground(true)
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "CyberShield Security Alarm",
                NotificationManager.IMPORTANCE_HIGH
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("🚨 Συναγερμός Παραβίασης")
            .setContentText("Ανιχνεύθηκε μη εξουσιοδοτημένη προσπάθεια ξεκλειδώματος.")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        stopAlarmAndSelf()
    }
}
