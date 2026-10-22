package com.wezdragon.catchthief

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.ImageFormat
import android.hardware.camera2.*
import android.media.CamcorderProfile
import android.media.ImageReader
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.util.Size
import com.wezdragon.catchthief.data.SecurityPreferences
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EvidenceCaptureEngine(private val context: Context) {

    private val TAG = "CyberShield_Capture"

    interface CaptureCallback {
        fun onComplete(capturedFiles: List<File>)
        fun onError(e: Exception)
    }

    private val capturedFiles = mutableListOf<File>()
    private var handlerThread: HandlerThread? = null
    private var backgroundHandler: Handler? = null

    private fun startBackgroundThread() {
        handlerThread = HandlerThread("EvidenceThread").apply { start() }
        backgroundHandler = Handler(handlerThread!!.looper)
    }

    private fun stopBackgroundThread() {
        handlerThread?.quitSafely()
        try {
            handlerThread?.join()
            handlerThread = null
            backgroundHandler = null
        } catch (_: Exception) {}
    }

    fun startFullCaptureSequence(callback: CaptureCallback) {
        startBackgroundThread()
        capturedFiles.clear()

        val prefs = SecurityPreferences(context)
        if (!prefs.immediateAlertEnabled) {
            stopBackgroundThread()
            callback.onComplete(emptyList())
            return
        }

        val qualitySetting = prefs.photoQuality
        val shotCombination = prefs.pictureModeIndex
        val videoDuration = prefs.videoDurationSec.coerceIn(5, 20)
        val audioDuration = prefs.audioDurationSec.coerceIn(5, 20)

        // Ανάλυση εικόνας βάσει επιλογής
        val targetResolution = when (qualitySetting) {
            0 -> Size(640, 480)    // SD
            1 -> Size(1280, 720)   // HD
            2 -> Size(1920, 1080)  // Full HD
            3 -> Size(3840, 2160)  // Ultra HD / 4K
            else -> Size(1920, 1080)
        }

        // Συνδυασμός λήψεων (Εμπρός / Πίσω)
        val (frontCount, backCount) = when (shotCombination) {
            0 -> Pair(1, 0)
            1 -> Pair(1, 1)
            2 -> Pair(2, 2)
            3 -> Pair(3, 2)
            else -> Pair(1, 1)
        }

        // 1. Ριπή φωτογραφιών εμπρόσθιας κάμερας
        captureCameraBurst(CameraCharacteristics.LENS_FACING_FRONT, frontCount, targetResolution) {
            // 2. Ριπή φωτογραφιών οπίσθιας κάμερας
            captureCameraBurst(CameraCharacteristics.LENS_FACING_BACK, backCount, targetResolution) {
                // 3. Καταγραφή Πολυμέσων: Βίντεο με ήχο Ή Αυτόνομος Ήχος MP4
                if (prefs.videoEnabled && videoDuration > 0) {
                    recordVideoClip(videoDuration) { success ->
                        if (!success && prefs.audioRecordEnabled) {
                            // Fallback: Αν αποτύχει η κάμερα του βίντεο, γράψε μόνο ήχο
                            recordStandaloneAudio(audioDuration) {
                                stopBackgroundThread()
                                callback.onComplete(capturedFiles)
                            }
                        } else {
                            stopBackgroundThread()
                            callback.onComplete(capturedFiles)
                        }
                    }
                } else if (prefs.audioRecordEnabled && audioDuration > 0) {
                    recordStandaloneAudio(audioDuration) {
                        stopBackgroundThread()
                        callback.onComplete(capturedFiles)
                    }
                } else {
                    stopBackgroundThread()
                    callback.onComplete(capturedFiles)
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun captureCameraBurst(lensFacing: Int, count: Int, res: Size, onDone: () -> Unit) {
        if (count <= 0) {
            onDone()
            return
        }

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
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα ανάγνωσης κάμερας: ${e.message}")
        }

        if (targetCameraId == null) {
            onDone()
            return
        }

        try {
            val imageReader = ImageReader.newInstance(res.width, res.height, ImageFormat.JPEG, 2)
            var shotsTaken = 0

            manager.openCamera(targetCameraId, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    val surfaces = listOf(imageReader.surface)

                    imageReader.setOnImageAvailableListener({ reader ->
                        val image = reader.acquireNextImage() ?: return@setOnImageAvailableListener
                        val buffer = image.planes[0].buffer
                        val bytes = ByteArray(buffer.remaining())
                        buffer.get(bytes)
                        image.close()

                        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.getDefault()).format(Date())
                        val prefix = if (lensFacing == CameraCharacteristics.LENS_FACING_FRONT) "FRONT" else "BACK"
                        val storageDir = context.getExternalFilesDir("evidence")
                        val file = File(storageDir, "IMG_${prefix}_$timeStamp.jpg")

                        try {
                            FileOutputStream(file).use {
                                it.write(bytes)
                                it.flush()
                            }
                            synchronized(capturedFiles) {
                                capturedFiles.add(file)
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Σφάλμα εγγραφής φωτογραφίας: ${e.message}")
                        }

                        shotsTaken++
                        if (shotsTaken >= count) {
                            camera.close()
                            imageReader.close()
                            backgroundHandler?.postDelayed({ onDone() }, 200)
                        }
                    }, backgroundHandler)

                    try {
                        @Suppress("DEPRECATION")
                        camera.createCaptureSession(surfaces, object : CameraCaptureSession.StateCallback() {
                            override fun onConfigured(session: CameraCaptureSession) {
                                val captureBuilder = camera.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                                    addTarget(imageReader.surface)
                                }
                                for (i in 0 until count) {
                                    session.capture(captureBuilder.build(), null, backgroundHandler)
                                }
                            }

                            override fun onConfigureFailed(session: CameraCaptureSession) {
                                camera.close()
                                imageReader.close()
                                onDone()
                            }
                        }, backgroundHandler)
                    } catch (e: Exception) {
                        camera.close()
                        imageReader.close()
                        onDone()
                    }
                }

                override fun onDisconnected(camera: CameraDevice) {
                    camera.close()
                    imageReader.close()
                    onDone()
                }

                override fun onError(camera: CameraDevice, error: Int) {
                    camera.close()
                    imageReader.close()
                    onDone()
                }
            }, backgroundHandler)
        } catch (e: Exception) {
            onDone()
        }
    }

    @SuppressLint("MissingPermission")
    private fun recordVideoClip(durationSeconds: Int, onComplete: (Boolean) -> Unit) {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        var cameraId: String? = null

        try {
            for (id in manager.cameraIdList) {
                val chars = manager.getCameraCharacteristics(id)
                if (chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_FRONT) {
                    cameraId = id
                    break
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα επιλογής κάμερας για βίντεο: ${e.message}")
        }

        if (cameraId == null) {
            onComplete(false)
            return
        }

        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir = context.getExternalFilesDir("evidence")
        val videoFile = File(storageDir, "VID_$timeStamp.mp4")

        try {
            val idInt = cameraId.toIntOrNull() ?: 0
            val profile = when {
                CamcorderProfile.hasProfile(idInt, CamcorderProfile.QUALITY_1080P) -> CamcorderProfile.get(idInt, CamcorderProfile.QUALITY_1080P)
                CamcorderProfile.hasProfile(idInt, CamcorderProfile.QUALITY_720P) -> CamcorderProfile.get(idInt, CamcorderProfile.QUALITY_720P)
                else -> CamcorderProfile.get(idInt, CamcorderProfile.QUALITY_LOW)
            }

            val recorder = createMediaRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setVideoSource(MediaRecorder.VideoSource.SURFACE)
                setProfile(profile)
                setOutputFile(videoFile.absolutePath)
                prepare()
            }

            val recordSurface = recorder.surface

            manager.openCamera(cameraId, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    val surfaces = listOf(recordSurface)
                    try {
                        @Suppress("DEPRECATION")
                        camera.createCaptureSession(surfaces, object : CameraCaptureSession.StateCallback() {
                            override fun onConfigured(session: CameraCaptureSession) {
                                val builder = camera.createCaptureRequest(CameraDevice.TEMPLATE_RECORD).apply {
                                    addTarget(recordSurface)
                                }
                                session.setRepeatingRequest(builder.build(), null, backgroundHandler)
                                recorder.start()

                                backgroundHandler?.postDelayed({
                                    try {
                                        recorder.stop()
                                        recorder.release()
                                        camera.close()
                                        synchronized(capturedFiles) {
                                            capturedFiles.add(videoFile)
                                        }
                                        onComplete(true)
                                    } catch (e: Exception) {
                                        Log.e(TAG, "Σφάλμα κατά τον τερματισμό βίντεο: ${e.message}")
                                        recorder.release()
                                        camera.close()
                                        onComplete(false)
                                    }
                                }, (durationSeconds * 1000).toLong())
                            }

                            override fun onConfigureFailed(session: CameraCaptureSession) {
                                camera.close()
                                recorder.release()
                                onComplete(false)
                            }
                        }, backgroundHandler)
                    } catch (e: Exception) {
                        camera.close()
                        recorder.release()
                        onComplete(false)
                    }
                }

                override fun onDisconnected(camera: CameraDevice) {
                    camera.close()
                    recorder.release()
                    onComplete(false)
                }

                override fun onError(camera: CameraDevice, error: Int) {
                    camera.close()
                    recorder.release()
                    onComplete(false)
                }
            }, backgroundHandler)
        } catch (e: Exception) {
            Log.e(TAG, "Αποτυχία εκκίνησης εγγραφής βίντεο: ${e.message}")
            onComplete(false)
        }
    }

    /**
     * Αυτόνομη εγγραφή ήχου σε MP4 container (AAC) στο παρασκήνιο (5-20 sec)
     */
    @SuppressLint("MissingPermission")
    private fun recordStandaloneAudio(durationSeconds: Int, onDone: () -> Unit) {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir = context.getExternalFilesDir("evidence")
        val audioFile = File(storageDir, "AUDIO_$timeStamp.mp4")

        try {
            val recorder = createMediaRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128000)
                setAudioSamplingRate(44100)
                setOutputFile(audioFile.absolutePath)
                prepare()
                start()
            }

            Log.d(TAG, "Αυτόνομη καταγραφή ήχου σε εξέλιξη ($durationSeconds δευτ.)...")

            backgroundHandler?.postDelayed({
                try {
                    recorder.stop()
                    recorder.release()
                    synchronized(capturedFiles) {
                        capturedFiles.add(audioFile)
                    }
                    Log.d(TAG, "Ηχητικό πειστήριο αποθηκεύτηκε: ${audioFile.absolutePath}")
                } catch (e: Exception) {
                    Log.e(TAG, "Σφάλμα τερματισμού ηχογράφησης: ${e.message}")
                    try { recorder.release() } catch (_: Exception) {}
                }
                onDone()
            }, (durationSeconds * 1000).toLong())

        } catch (e: Exception) {
            Log.e(TAG, "Αποτυχία έναρξης ηχογράφησης παρασκηνίου: ${e.message}")
            onDone()
        }
    }

    private fun createMediaRecorder(): MediaRecorder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
    }
}