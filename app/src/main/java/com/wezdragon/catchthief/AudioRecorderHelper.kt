package com.wezdragon.catchthief

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.io.File

class AudioRecorderHelper(private val context: Context) {

    private val TAG = "AudioRecorderHelper"
    private var mediaRecorder: MediaRecorder? = null
    private var recordingFile: File? = null

    interface AudioRecordCallback {
        fun onRecordingCompleted(audioFile: File)
        fun onRecordingFailed(e: Exception)
    }

    fun startRecording(durationSeconds: Int, callback: AudioRecordCallback) {
        val duration = durationSeconds.coerceIn(5, 20)
        val outputDir = File(context.cacheDir, "evidence_audio").apply { if (!exists()) mkdirs() }
        recordingFile = File(outputDir, "AUD_${System.currentTimeMillis()}.m4a")

        try {
            mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128000)
                setAudioSamplingRate(44100)
                setOutputFile(recordingFile?.absolutePath)
                prepare()
                start()
            }

            Log.d(TAG, "Ηχογράφηση σε εξέλιξη για $duration δευτερόλεπτα...")

            // Αυτόματος τερματισμός μετά τη διάρκεια
            Handler(Looper.getMainLooper()).postDelayed({
                stopRecording(callback)
            }, (duration * 1000).toLong())

        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα εκκίνησης ηχογράφησης: ${e.message}")
            releaseRecorder()
            callback.onRecordingFailed(e)
        }
    }

    private fun stopRecording(callback: AudioRecordCallback) {
        try {
            mediaRecorder?.apply {
                stop()
                release()
            }
            mediaRecorder = null

            recordingFile?.let {
                if (it.exists() && it.length() > 0) {
                    Log.d(TAG, "Ηχογράφηση ολοκληρώθηκε: ${it.absolutePath}")
                    callback.onRecordingCompleted(it)
                } else {
                    callback.onRecordingFailed(IllegalStateException("Το παραχθέν αρχείο ήχου είναι άδειο"))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα κατά τον τερματισμό εγγραφής: ${e.message}")
            releaseRecorder()
            callback.onRecordingFailed(e)
        }
    }

    private fun releaseRecorder() {
        try {
            mediaRecorder?.reset()
            mediaRecorder?.release()
        } catch (_: Exception) {}
        mediaRecorder = null
    }
}
