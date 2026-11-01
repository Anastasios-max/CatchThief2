package com.wezdragon.catchthief

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.ImageFormat
import android.hardware.camera2.*
import android.media.ImageReader
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EvidenceCaptureEngine(private val context: Context) {

    private val TAG = "EvidenceCaptureEngine"

    companion object {
        @Volatile
        private var isCapturing = false
    }

    interface CaptureCallback {
        fun onComplete(capturedFiles: List<File>)
        fun onError(e: Exception)
    }

    private fun getEvidenceStorageDir(): File {
        val dir = File(context.filesDir, "evidence")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    private val capturedFiles = mutableListOf<File>()

    @SuppressLint("MissingPermission")
    fun startFullCaptureSequence(callback: CaptureCallback) {
        synchronized(Companion) {
            if (isCapturing) {
                Log.w(TAG, "⚠️ Η διαδικασία καταγραφής τρέχει ήδη! Αγνοείται η διπλή κλήση.")
                return
            }
            isCapturing = true
        }

        try {
            val dir = getEvidenceStorageDir()
            if (dir.exists()) {
                val filesList = dir.listFiles()
                if (filesList != null) {
                    for (f in filesList) {
                        f.delete()
                    }
                }
            }
            Log.d(TAG, "🧹 Καθαρίστηκαν τα παλιά αρχεία από τον φάκελο evidence.")
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα καθαρισμού παλιών αρχείων: ${e.message}")
        }

        synchronized(capturedFiles) { capturedFiles.clear() }
        val prefs = SecurityPreferences(context)
        val audioDuration = prefs.audioDurationSec.coerceIn(5, 15)

        Log.d(TAG, "📸🎥🎙️ Έναρξη πλήρους ακολουθίας πειστηρίων (Φωτό, Βίντεο, Ήχος)...")

        captureCameraStill(CameraCharacteristics.LENS_FACING_FRONT) {
            captureCameraStill(CameraCharacteristics.LENS_FACING_BACK) {
                recordStandaloneVideo(5) {
                    recordStandaloneAudio(audioDuration) {
                        val result = synchronized(capturedFiles) { capturedFiles.toList() }
                        Log.d(TAG, "✅ Ολοκληρώθηκε η πλήρης συλλογή! Φρέσκα αρχεία: ${result.size}")
                        
                        Handler(Looper.getMainLooper()).postDelayed({
                            synchronized(Companion) {
                                isCapturing = false
                            }
                        }, 10000L)

                        callback.onComplete(result)
                    }
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun captureCameraStill(lensFacing: Int, onDone: () -> Unit) {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        var targetCameraId: String? = null

        try {
            for (id in manager.cameraIdList) {
                val chars = manager.getCameraCharacteristics(id)
                if (chars.get(CameraCharacteristics.LENS_FACING) == lensFacing) {
                    targetCameraId = id
                    break
                }
            }
        } catch (_: Exception) {}

        if (targetCameraId == null) {
            try { targetCameraId = manager.cameraIdList.firstOrNull() } catch (_: Exception) {}
        }

        if (targetCameraId == null) {
            onDone()
            return
        }

        var isFinished = false
        val finishOnce = {
            if (!isFinished) {
                isFinished = true
                onDone()
            }
        }

        try {
            val imageReader = ImageReader.newInstance(1280, 720, ImageFormat.JPEG, 2)
            val timeoutRunnable = Runnable { finishOnce() }
            Handler(Looper.getMainLooper()).postDelayed(timeoutRunnable, 3000L)

            manager.openCamera(targetCameraId, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    imageReader.setOnImageAvailableListener({ reader ->
                        try {
                            reader.acquireLatestImage()?.use { image ->
                                val buffer = image.planes[0].buffer
                                val bytes = ByteArray(buffer.remaining())
                                buffer.get(bytes)

                                val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                                val prefix = if (lensFacing == CameraCharacteristics.LENS_FACING_FRONT) "FRONT" else "BACK"
                                val file = File(getEvidenceStorageDir(), "IMG_${prefix}_$timeStamp.jpg")
                                FileOutputStream(file.absolutePath).use { it.write(bytes) }

                                if (file.exists() && file.length() > 0L) {
                                    synchronized(capturedFiles) { capturedFiles.add(file) }
                                    Log.d(TAG, "📁 Προστέθηκε φωτογραφία: ${file.name} (${file.length()} bytes)")
                                }
                            }
                        } catch (_: Exception) {}

                        Handler(Looper.getMainLooper()).removeCallbacks(timeoutRunnable)
                        try { camera.close(); imageReader.close() } catch (_: Exception) {}
                        finishOnce()
                    }, null)

                    try {
                        @Suppress("DEPRECATION")
                        camera.createCaptureSession(listOf(imageReader.surface), object : CameraCaptureSession.StateCallback() {
                            override fun onConfigured(session: CameraCaptureSession) {
                                try {
                                    val builder = camera.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                                        addTarget(imageReader.surface)
                                        set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_AUTO)
                                    }
                                    session.capture(builder.build(), null, null)
                                } catch (_: Exception) {
                                    Handler(Looper.getMainLooper()).removeCallbacks(timeoutRunnable)
                                    try { camera.close(); imageReader.close() } catch (_: Exception) {}
                                    finishOnce()
                                }
                            }
                            override fun onConfigureFailed(session: CameraCaptureSession) {
                                Handler(Looper.getMainLooper()).removeCallbacks(timeoutRunnable)
                                try { camera.close(); imageReader.close() } catch (_: Exception) {}
                                finishOnce()
                            }
                        }, null)
                    } catch (_: Exception) {
                        Handler(Looper.getMainLooper()).removeCallbacks(timeoutRunnable)
                        try { camera.close(); imageReader.close() } catch (_: Exception) {}
                        finishOnce()
                    }
                }

                override fun onDisconnected(camera: CameraDevice) {
                    Handler(Looper.getMainLooper()).removeCallbacks(timeoutRunnable)
                    finishOnce()
                }
                override fun onError(camera: CameraDevice, error: Int) {
                    Handler(Looper.getMainLooper()).removeCallbacks(timeoutRunnable)
                    finishOnce()
                }
            }, null)

        } catch (_: Exception) {
            finishOnce()
        }
    }

    @SuppressLint("MissingPermission")
    private fun recordStandaloneVideo(durationSeconds: Int, onDone: () -> Unit) {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        var targetCameraId: String? = null

        try {
            for (id in manager.cameraIdList) {
                val chars = manager.getCameraCharacteristics(id)
                if (chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_FRONT) {
                    targetCameraId = id
                    break
                }
            }
        } catch (_: Exception) {}

        if (targetCameraId == null) {
            try { targetCameraId = manager.cameraIdList.firstOrNull() } catch (_: Exception) {}
        }

        if (targetCameraId == null) {
            onDone()
            return
        }

        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val videoFile = File(getEvidenceStorageDir(), "VID_$timeStamp.mp4")

        var mediaRecorder: MediaRecorder? = null
        var cameraDevice: CameraDevice? = null
        var captureSession: CameraCaptureSession? = null
        var isDone = false

        val finishVideo = {
            if (!isDone) {
                isDone = true
                try { captureSession?.close() } catch (_: Exception) {}
                try { cameraDevice?.close() } catch (_: Exception) {}
                try {
                    mediaRecorder?.stop()
                    mediaRecorder?.release()
                } catch (_: Exception) {}

                if (videoFile.exists() && videoFile.length() > 0L) {
                    synchronized(capturedFiles) { capturedFiles.add(videoFile) }
                    Log.d(TAG, "📁 Προστέθηκε βίντεο: ${videoFile.name} (${videoFile.length()} bytes)")
                }
                onDone()
            }
        }

        try {
            mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setVideoSource(MediaRecorder.VideoSource.SURFACE)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setVideoEncoder(MediaRecorder.VideoEncoder.H264)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setVideoEncodingBitRate(1000000)
                setVideoFrameRate(30)
                setVideoSize(640, 480)
                setOutputFile(videoFile.absolutePath)
                prepare()
            }

            val recorderSurface = mediaRecorder.surface

            manager.openCamera(targetCameraId, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    cameraDevice = camera
                    try {
                        camera.createCaptureSession(listOf(recorderSurface), object : CameraCaptureSession.StateCallback() {
                            override fun onConfigured(session: CameraCaptureSession) {
                                captureSession = session
                                try {
                                    val builder = camera.createCaptureRequest(CameraDevice.TEMPLATE_RECORD).apply {
                                        addTarget(recorderSurface)
                                        set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_AUTO)
                                    }
                                    session.setRepeatingRequest(builder.build(), null, null)
                                    mediaRecorder?.start()

                                    Handler(Looper.getMainLooper()).postDelayed({ finishVideo() }, (durationSeconds * 1000).toLong())
                                } catch (_: Exception) {
                                    finishVideo()
                                }
                            }

                            override fun onConfigureFailed(session: CameraCaptureSession) { finishVideo() }
                        }, null)
                    } catch (_: Exception) {
                        finishVideo()
                    }
                }

                override fun onDisconnected(camera: CameraDevice) { finishVideo() }
                override fun onError(camera: CameraDevice, error: Int) { finishVideo() }
            }, null)

        } catch (_: Exception) {
            try { mediaRecorder?.release() } catch (_: Exception) {}
            onDone()
        }
    }

    @SuppressLint("MissingPermission")
    private fun recordStandaloneAudio(durationSeconds: Int, onDone: () -> Unit) {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val audioFile = File(getEvidenceStorageDir(), "AUDIO_$timeStamp.m4a")

        try {
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(audioFile.absolutePath)
                prepare()
                start()
            }

            Handler(Looper.getMainLooper()).postDelayed({
                try {
                    recorder.stop()
                    recorder.release()
                    if (audioFile.exists() && audioFile.length() > 0L) {
                        synchronized(capturedFiles) { capturedFiles.add(audioFile) }
                        Log.d(TAG, "📁 Προστέθηκε ήχος: ${audioFile.name} (${audioFile.length()} bytes)")
                    }
                } catch (_: Exception) {
                    try { recorder.release() } catch (_: Exception) {}
                }
                onDone()
            }, (durationSeconds * 1000).toLong())

        } catch (_: Exception) {
            onDone()
        }
    }
}
