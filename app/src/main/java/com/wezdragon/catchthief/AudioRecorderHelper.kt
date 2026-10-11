package com.wezdragon.catchthief

import android.content.Context
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import java.io.File
import java.io.IOException

class AudioRecorderHelper(private val context: Context) {

    private var mediaRecorder: MediaRecorder? = null
    private var audioFile: File? = null
    private val TAG = "AudioRecorderHelper"

    fun startSecretAudioRecording() {
        try {
            audioFile = File(context.cacheDir, "break_in_audio_${System.currentTimeMillis()}.m4a")

            mediaRecorder = MediaRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(audioFile!!.absolutePath)
                prepare()
                start()
            }

            Log.d(TAG, "Η ηχογράφηση παραβίασης ξεκίνησε...")
            Toast.makeText(context, "Καταγραφή ηχητικού κλιπ...", Toast.LENGTH_SHORT).show()

            Handler(Looper.getMainLooper()).postDelayed({
                stopSecretAudioRecording()
            }, 20000)

        } catch (e: IOException) {
            Log.e(TAG, "Αποτυχία προετοιμασίας MediaRecorder: ${e.message}")
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα κατά την ηχογράφηση: ${e.message}")
        }
    }

    fun stopSecretAudioRecording() {
        try {
            mediaRecorder?.apply {
                stop()
                release()
            }
            mediaRecorder = null
            Log.d(TAG, "Η ηχογράφηση ολοκληρώθηκε. Αρχείο: ${audioFile?.absolutePath}")
            Toast.makeText(context, "Το ηχητικό κλιπ 20'' αποθηκεύτηκε!", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα κατά τον τερματισμό της ηχογράφησης: ${e.message}")
        }
    }
}
