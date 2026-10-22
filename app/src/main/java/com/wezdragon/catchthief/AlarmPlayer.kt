package com.wezdragon.catchthief

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import com.wezdragon.catchthief.data.SecurityPreferences

object AlarmPlayer {

    private var mediaPlayer: MediaPlayer? = null
    private var originalVolume: Int = -1

    fun startAlarm(context: Context) {
        if (mediaPlayer?.isPlaying == true) return

        val prefs = SecurityPreferences(context)
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

        audioManager?.let {
            originalVolume = it.getStreamVolume(AudioManager.STREAM_ALARM)
            val maxVol = it.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            it.setStreamVolume(AudioManager.STREAM_ALARM, maxVol, 0)
        }

        try {
            val customUri = prefs.customAlarmSoundUri

            val soundUri: Uri = if (!customUri.isNullOrEmpty()) {
                Uri.parse(customUri)
            } else {
                getDefaultAlarmUri(context, prefs.alarmSoundIndex)
            }

            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(context, soundUri)
                isLooping = true
                prepare()
                start()
            }
        } catch (_: Exception) {
            playSystemFallbackAlarm(context)
        }
    }

    fun stopAlarm(context: Context? = null) {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.stop()
                }
                it.release()
            }
            if (originalVolume != -1 && context != null) {
                val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                audioManager?.setStreamVolume(AudioManager.STREAM_ALARM, originalVolume, 0)
            }
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }
    }

    fun isPlaying(): Boolean = mediaPlayer?.isPlaying == true

    private fun getDefaultAlarmUri(context: Context, soundIndex: Int): Uri {
        val rawResId = when (soundIndex) {
            0 -> R.raw.sirena_explosio_mina
            1 -> R.raw.nikkolaus_dsidoor_alarm_useskeyh2170
            2 -> R.raw.berserk_intruder_alert_aiff
            3 -> R.raw.hello_mother_fucker
            else -> R.raw.sirena_explosio_mina
        }

        return Uri.parse("android.resource://${context.packageName}/$rawResId")
    }

    private fun playSystemFallbackAlarm(context: Context) {
        try {
            val fallbackUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(context, fallbackUri)
                isLooping = true
                prepare()
                start()
            }
        } catch (_: Exception) {
            mediaPlayer = null
        }
    }
}
