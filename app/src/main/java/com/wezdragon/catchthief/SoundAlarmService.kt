package com.wezdragon.catchthief

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import java.io.File

class SoundAlarmService : Service() {

    private lateinit var prefs: SecurityPreferences
    private var mediaPlayer: MediaPlayer? = null
    private var audioManager: AudioManager? = null
    private var previousAlarmVolume: Int? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private val autoStopRunnable = Runnable {
        if (isRunning) {
            stopAlarmAndService()
        }
    }

    private val alarmRawResourceCandidates = arrayOf(
        arrayOf("voice_security_warning", "alarm_voice", "security_warning"),
        arrayOf("nikkolaos_door_alarm", "door_alarm", "nikkolaos_alarm"),
        arrayOf("outlaw_alarm_loop", "outlaw_alarm", "alarm_loop"),
        arrayOf("sirena_explosio_mina", "explosio_mina", "sirena_mina")
    )

    companion object {
        const val CHANNEL_ID = "cybershield_alarm_channel"
        const val NOTIFICATION_ID = 2003
        const val ACTION_START_ALARM = "com.wezdragon.catchthief.ACTION_START_ALARM"
        const val ACTION_STOP_ALARM = "com.wezdragon.catchthief.ACTION_STOP_ALARM"

        @Volatile
        var isRunning: Boolean = false
            private set
    }

    override fun onCreate() {
        super.onCreate()
        prefs = SecurityPreferences(this)
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!::prefs.isInitialized) {
            prefs = SecurityPreferences(this)
        }

        val notification = buildAlarmNotification()
        enterForeground(notification)

        if (intent?.action == ACTION_STOP_ALARM) {
            stopAlarmAndService()
            return START_NOT_STICKY
        }

        isRunning = true
        maximizeAlarmVolume()
        startAlarmPlayback()

        // Προγραμματισμός αυτόματης διακοπής βάσει της ρύθμισης alarmDurationSec
        mainHandler.removeCallbacks(autoStopRunnable)
        val durationMs = (prefs.alarmDurationSec.coerceIn(10, 600)) * 1000L
        mainHandler.postDelayed(autoStopRunnable, durationMs)

        return START_STICKY
    }

    private fun enterForeground(notification: Notification) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (_: Exception) {
        }
    }

    private fun maximizeAlarmVolume() {
        val manager = audioManager ?: return
        try {
            if (previousAlarmVolume == null) {
                previousAlarmVolume = manager.getStreamVolume(AudioManager.STREAM_ALARM)
            }
            val maxVolume = manager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            manager.setStreamVolume(AudioManager.STREAM_ALARM, maxVolume, 0)
        } catch (_: Exception) {
        }
    }

    private fun restoreAlarmVolume() {
        val manager = audioManager ?: return
        val savedVolume = previousAlarmVolume ?: return
        try {
            manager.setStreamVolume(AudioManager.STREAM_ALARM, savedVolume, 0)
        } catch (_: Exception) {
        } finally {
            previousAlarmVolume = null
        }
    }

    private fun resolveRawAlarmUri(index: Int): Uri? {
        val candidates = alarmRawResourceCandidates.getOrNull(index) ?: return null
        for (resName in candidates) {
            val resId = resources.getIdentifier(resName, "raw", packageName)
            if (resId != 0) {
                return Uri.parse("android.resource://$packageName/$resId")
            }
        }
        return null
    }

    private fun startAlarmPlayback() {
        releaseMediaPlayer()

        val customPath = prefs.fakeScreenAudioUri.ifBlank { prefs.customAlarmSoundUri }
        val customFile = if (customPath.isNotBlank()) File(customPath) else null

        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )

                if (customFile != null && customFile.exists() && customFile.length() > 0L) {
                    setDataSource(customFile.absolutePath)
                } else {
                    val selectedIdx = prefs.alarmSoundIndex.coerceIn(0, alarmRawResourceCandidates.size - 1)
                    val targetUri = resolveRawAlarmUri(selectedIdx)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

                    if (targetUri == null) {
                        release()
                        return
                    }
                    setDataSource(applicationContext, targetUri)
                }

                isLooping = true
                setOnPreparedListener { mp ->
                    try {
                        if (isRunning) {
                            mp.start()
                        }
                    } catch (_: Exception) {
                    }
                }
                setOnErrorListener { _, _, _ ->
                    releaseMediaPlayer()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (_: Exception) {
            releaseMediaPlayer()
        }
    }

    private fun stopAlarmAndService() {
        mainHandler.removeCallbacks(autoStopRunnable)
        isRunning = false
        releaseMediaPlayer()
        restoreAlarmVolume()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        } catch (_: Exception) {
        }
        stopSelf()
    }

    private fun releaseMediaPlayer() {
        val player = mediaPlayer ?: return
        mediaPlayer = null
        try {
            if (player.isPlaying) {
                player.stop()
            }
        } catch (_: Exception) {
        }
        try {
            player.reset()
            player.release()
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(autoStopRunnable)
        isRunning = false
        releaseMediaPlayer()
        restoreAlarmVolume()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "CyberShield Security Alarm",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Active security alarm notification"
                setSound(null, null)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildAlarmNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            2,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = Intent(this, SoundAlarmService::class.java).apply {
            action = ACTION_STOP_ALARM
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            3,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("CyberShield Alarm Active")
            .setContentText("Security alert triggered. Tap to open or stop alarm.")
            .setSmallIcon(R.drawable.ic_tile_shield)
            .setContentIntent(contentPendingIntent)
            .addAction(0, "Stop Alarm", stopPendingIntent)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .build()
    }
}