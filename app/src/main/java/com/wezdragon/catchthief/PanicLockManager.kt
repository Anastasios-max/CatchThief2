package com.wezdragon.catchthief

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.util.Log

class PanicLockManager(private val context: Context) {

    private val TAG = "PanicLockManager"
    private var mediaPlayer: MediaPlayer? = null
    private var audioManager: AudioManager? = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var originalVolume: Int = -1

    fun activatePanicLock() {
        Log.d(TAG, "Ενεργοποίηση Λειτουργίας Πανικού")
        startSiren()
    }

    fun deactivatePanicLock() {
        Log.d(TAG, "Απενεργοποίηση Λειτουργίας Πανικού")
        stopSiren()
    }

    private fun startSiren() {
        try {
            originalVolume = audioManager?.getStreamVolume(AudioManager.STREAM_ALARM) ?: -1
            val maxVolume = audioManager?.getStreamMaxVolume(AudioManager.STREAM_ALARM) ?: 0
            audioManager?.setStreamVolume(AudioManager.STREAM_ALARM, maxVolume, 0)

            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                setDataSource(context, alarmUri ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE))
                isLooping = true
                prepare()
                start()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα ενεργοποίησης σειρήνας: ${e.message}")
        }
    }

    private fun stopSiren() {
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
            Log.e(TAG, "Σφάλμα απενεργοποίησης σειρήνας: ${e.message}")
        }
    }
}
