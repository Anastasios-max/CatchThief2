package com.wezdragon.catchthief

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.io.File

class AudioRecorderHelper(private val context: Context) {

    private var mediaRecorder: MediaRecorder? = null
    private var outputFile: File? = null
    private val handler = Handler(Looper.getMainLooper())
    private var stopRunnable: Runnable? = null

    companion object {
        private const val TAG = "AudioRecorderHelper"
    }

    /**
     * Ξεκινάει την εγγραφή ήχου σε MP4 container (AAC codec).
     * @param durationSeconds Διάρκεια καταγραφής (π.χ. 5 έως 20 δευτερόλεπτα)
     * @param onComplete Callback που επιστρέφει το τελικό File ή null σε σφάλμα
     */
    fun startRecording(durationSeconds: Int, onComplete: (File?) -> Unit) {
        val durationMillis = durationSeconds.coerceIn(5, 20) * 1000L

        try {
            val audioDir = File(context.cacheDir, "security_audio").apply { if (!exists()) mkdirs() }
            outputFile = File(audioDir, "ALERT_AUDIO_${System.currentTimeMillis()}.mp4")

            mediaRecorder = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }).apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128000)
                setAudioSamplingRate(44100)
                setOutputFile(outputFile?.absolutePath)
                prepare()
                start()
            }

            Log.d(TAG, "Ηχογράφηση ξεκίνησε για $durationSeconds δευτερόλεπτα.")

            stopRunnable = Runnable {
                stopRecording { file ->
                    onComplete(file)
                }
            }
            handler.postDelayed(stopRunnable!!, durationMillis)

        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα κατά την έναρξη εγγραφής ήχου: ${e.message}", e)
            cleanup()
            onComplete(null)
        }
    }

    /**
     * Τερματίζει με ασφάλεια την εγγραφή
     */
    fun stopRecording(onComplete: ((File?) -> Unit)? = null) {
        stopRunnable?.let { handler.removeCallbacks(it) }
        try {
            mediaRecorder?.apply {
                stop()
                reset()
                release()
            }
            Log.d(TAG, "Ηχογράφηση ολοκληρώθηκε: ${outputFile?.absolutePath}")
            onComplete?.invoke(outputFile)
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα κατά τον τερματισμό της εγγραφής: ${e.message}", e)
            onComplete?.invoke(null)
        } finally {
            mediaRecorder = null
        }
    }

    private fun cleanup() {
        try {
            mediaRecorder?.reset()
            mediaRecorder?.release()
        } catch (_: Exception) {}
        mediaRecorder = null
    }
}
