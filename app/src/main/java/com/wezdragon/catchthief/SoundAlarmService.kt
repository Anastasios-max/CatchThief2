package com.wezdragon.catchthief

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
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
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.wezdragon.catchthief.data.SecurityPreferences

class SoundAlarmService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var originalVolume: Int = -1
    private var audioManager: AudioManager? = null

    companion object {
        private const val NOTIFICATION_ID = 2001
        private const val CHANNEL_ID = "security_alarm_channel"
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundNotification()
        startAlarm()
        return START_NOT_STICKY
    }

    private fun startForegroundNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Συναγερμός Ασφαλείας",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Ενεργή ειδοποίηση κατά την αναπαραγωγή σειρήνας"
                setSound(null, null)
                enableVibration(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(channel)
        }

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("🚨 Συναγερμός Ενεργός!")
            .setContentText("Εκτελείται ηχητική σειρήνα εντοπισμού συσκευής.")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Χρήση του API level 34 απευθείας αντί της σταθεράς UPSIDE_DOWN_CAKE
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startAlarm() {
        if (mediaPlayer != null) return

        try {
            audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            audioManager?.let { am ->
                originalVolume = am.getStreamVolume(AudioManager.STREAM_ALARM)
                val maxVolume = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
                am.setStreamVolume(AudioManager.STREAM_ALARM, maxVolume, 0)
            }

            val prefs = SecurityPreferences(applicationContext)
            val customUri = prefs.customAlarmSoundUri

            // 1. Επιλογή URI: Προσαρμοσμένο αρχείο χρήστη ή ενσωματωμένο από το res/raw
            val soundUri: Uri = if (!customUri.isNullOrEmpty()) {
                Uri.parse(customUri)
            } else {
                val rawResId = when (prefs.alarmSoundIndex) {
                    0 -> R.raw.sirena_explosio_mina
                    1 -> R.raw.nikkolaus_dsidoor_alarm_useskeyh2170
                    2 -> R.raw.berserk_intruder_alert_aiff
                    3 -> R.raw.hello_mother_fucker
                    else -> R.raw.sirena_explosio_mina
                }
                Uri.parse("android.resource://$packageName/$rawResId")
            }

            // 2. Εκκίνηση αναπαραγωγής
            mediaPlayer = MediaPlayer().apply {
                setDataSource(applicationContext, soundUri)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                isLooping = true
                prepare()
                start()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            playFallbackAlarm()
        }
    }

    private fun playFallbackAlarm() {
        try {
            val fallbackUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setDataSource(applicationContext, fallbackUri)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                isLooping = true
                prepare()
                start()
            }
        } catch (ex: Exception) {
            ex.printStackTrace()
            stopAlarm()
            stopSelf()
        }
    }

    private fun stopAlarm() {
        try {
            mediaPlayer?.apply {
                if (isPlaying) stop()
                reset()
                release()
            }
            if (originalVolume != -1) {
                audioManager?.setStreamVolume(AudioManager.STREAM_ALARM, originalVolume, 0)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            mediaPlayer = null
            audioManager = null
        }
    }

    override fun onDestroy() {
        stopAlarm()
        super.onDestroy()
    }
}
