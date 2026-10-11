package com.wezdragon.catchthief

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.ImageFormat
import android.hardware.camera2.*
import android.media.CamcorderProfile
import android.media.ImageReader
import android.media.MediaRecorder
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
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

        val prefs = context.getSharedPreferences("CyberShieldSettings", Context.MODE_PRIVATE)
        val cameraSelection = prefs.getInt("data_camera_selection", 0)
        val isVideoEnabled = prefs.getBoolean("data_record_video", false)

        // 0 = Μπροστινή (Selfie), 1 = Πίσω, 2 = Και οι δύο διαδοχικά
        val (frontCount, backCount) = when (cameraSelection) {
            0 -> Pair(1, 0)
            1 -> Pair(0, 1)
            2 -> Pair(1, 1)
            else -> Pair(1, 0)
        }

        captureCameraBurst(CameraCharacteristics.LENS_FACING_FRONT, frontCount) {
            captureCameraBurst(CameraCharacteristics.LENS_FACING_BACK, backCount) {
                if (isVideoEnabled) {
                    recordVideoClip(7) {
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
    private fun captureCameraBurst(lensFacing: Int, count: Int, onDone: () -> Unit) {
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
            val imageReader = ImageReader.newInstance(1280, 720, ImageFormat.JPEG, 2)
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
                            capturedFiles.add(file)
                        } catch (e: Exception) {
                            Log.e(TAG, "Σφάλμα εγγραφής φωτογραφίας: ${e.message}")
                        }

                        shotsTaken++
                        if (shotsTaken >= count) {
                            camera.close()
                            imageReader.close()
                            backgroundHandler?.postDelayed({ onDone() }, 300)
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
    private fun recordVideoClip(durationSeconds: Int, onDone: () -> Unit) {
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
            Log.e(TAG, "Σφάλμα βίντεο κάμερας: ${e.message}")
        }

        if (cameraId == null) {
            onDone()
            return
        }

        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir = context.getExternalFilesDir("evidence")
        val videoFile = File(storageDir, "VID_$timeStamp.mp4")

        try {
            val idInt = cameraId.toIntOrNull() ?: 0
            val profile = if (CamcorderProfile.hasProfile(idInt, CamcorderProfile.QUALITY_720P)) {
                CamcorderProfile.get(idInt, CamcorderProfile.QUALITY_720P)
            } else {
                CamcorderProfile.get(idInt, CamcorderProfile.QUALITY_LOW)
            }

            @Suppress("DEPRECATION")
            val recorder = MediaRecorder().apply {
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
                                        capturedFiles.add(videoFile)
                                    } catch (e: Exception) {
                                        Log.e(TAG, "Σφάλμα λήξης βίντεο: ${e.message}")
                                    }
                                    onDone()
                                }, (durationSeconds * 1000).toLong())
                            }

                            override fun onConfigureFailed(session: CameraCaptureSession) {
                                camera.close()
                                recorder.release()
                                onDone()
                            }
                        }, backgroundHandler)
                    } catch (e: Exception) {
                        camera.close()
                        recorder.release()
                        onDone()
                    }
                }

                override fun onDisconnected(camera: CameraDevice) {
                    camera.close()
                    recorder.release()
                    onDone()
                }

                override fun onError(camera: CameraDevice, error: Int) {
                    camera.close()
                    recorder.release()
                    onDone()
                }
            }, backgroundHandler)
        } catch (e: Exception) {
            onDone()
        }
    }
}
