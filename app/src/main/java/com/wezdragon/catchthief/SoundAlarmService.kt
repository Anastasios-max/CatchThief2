package com.wezdragon.catchthief

import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.IBinder

class SoundAlarmService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var originalVolume: Int = -1
    private var audioManager: AudioManager? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startAlarm()
        return START_NOT_STICKY
    }

    private fun startAlarm() {
        if (mediaPlayer != null) return

        try {
            audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            audioManager?.let { am ->
                originalVolume = am.getStreamVolume(AudioManager.STREAM_ALARM)
                val maxVolume = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
                // Ορισμός μέγιστης έντασης για τον συναγερμό
                am.setStreamVolume(AudioManager.STREAM_ALARM, maxVolume, 0)
            }

            // Χρήση του default alarm tone της συσκευής
            val alertUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            mediaPlayer = MediaPlayer().apply {
                setDataSource(applicationContext, alertUri)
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
            // Επαναφορά της αρχικής έντασης αν είχε αλλαχθεί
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
