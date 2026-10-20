package com.wezdragon.catchthief

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.ImageFormat
import android.hardware.camera2.*
import android.media.ImageReader
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import java.io.File
import java.io.FileOutputStream

class CameraCaptureHelper(private val context: Context) {

    private val TAG = "CameraCaptureHelper"
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var imageReader: ImageReader? = null
    private var backgroundThread: HandlerThread? = null
    private var backgroundHandler: Handler? = null

    interface CameraCaptureCallback {
        fun onPhotosCaptured(photos: List<File>)
        fun onError(e: Exception)
    }

    private fun startBackgroundThread() {
        backgroundThread = HandlerThread("CameraBackgroundThread").also { it.start() }
        backgroundHandler = Handler(backgroundThread!!.looper)
    }

    private fun stopBackgroundThread() {
        backgroundThread?.quitSafely()
        try {
            backgroundThread?.join()
            backgroundThread = null
            backgroundHandler = null
        } catch (_: InterruptedException) {}
    }

    @SuppressLint("MissingPermission")
    fun captureFrontPhoto(callback: CameraCaptureCallback) {
        startBackgroundThread()

        try {
            // Εύρεση αναγνωριστικού μπροστινής κάμερας
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val characteristics = cameraManager.getCameraCharacteristics(id)
                characteristics.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_FRONT
            } ?: cameraManager.cameraIdList.firstOrNull()

            if (cameraId == null) {
                callback.onError(IllegalStateException("Δεν βρέθηκε διαθέσιμη κάμερα στη συσκευή"))
                stopBackgroundThread()
                return
            }

            // Δημιουργία ImageReader για ανάγνωση του JPEG buffer χωρίς ορατό preview
            imageReader = ImageReader.newInstance(1280, 720, ImageFormat.JPEG, 2)
            val capturedFiles = mutableListOf<File>()

            imageReader?.setOnImageAvailableListener({ reader ->
                val image = reader.acquireLatestImage() ?: return@setOnImageAvailableListener
                val buffer = image.planes[0].buffer
                val bytes = ByteArray(buffer.remaining())
                buffer.get(bytes)
                image.close()

                val outputDir = File(context.cacheDir, "evidence_photos").apply { if (!exists()) mkdirs() }
                val photoFile = File(outputDir, "IMG_${System.currentTimeMillis()}.jpg")

                try {
                    FileOutputStream(photoFile).use { it.write(bytes) }
                    capturedFiles.add(photoFile)
                    Log.d(TAG, "Φωτογραφία αποθηκεύτηκε: ${photoFile.absolutePath}")
                } catch (e: Exception) {
                    Log.e(TAG, "Σφάλμα αποθήκευσης φωτογραφίας: ${e.message}")
                } finally {
                    closeCamera()
                    callback.onPhotosCaptured(capturedFiles)
                }
            }, backgroundHandler)

            cameraManager.openCamera(cameraId, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    cameraDevice = camera
                    createCaptureSession()
                }

                override fun onDisconnected(camera: CameraDevice) {
                    closeCamera()
                }

                override fun onError(camera: CameraDevice, error: Int) {
                    closeCamera()
                    callback.onError(RuntimeException("Σφάλμα κάμερας: $error"))
                }
            }, backgroundHandler)

        } catch (e: Exception) {
            Log.e(TAG, "Αποτυχία ανοίγματος κάμερας: ${e.message}")
            closeCamera()
            callback.onError(e)
        }
    }

    private fun createCaptureSession() {
        val device = cameraDevice ?: return
        val reader = imageReader ?: return

        try {
            val surface = reader.surface
            val captureRequestBuilder = device.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                addTarget(surface)
                set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
            }

            device.createCaptureSession(listOf(surface), object : CameraCaptureSession.StateCallback() {
                override fun onConfigured(session: CameraCaptureSession) {
                    captureSession = session
                    try {
                        session.capture(captureRequestBuilder.build(), null, backgroundHandler)
                    } catch (e: Exception) {
                        Log.e(TAG, "Σφάλμα κατά την εκτέλεση του capture: ${e.message}")
                    }
                }

                override fun onConfigureFailed(session: CameraCaptureSession) {
                    Log.e(TAG, "Η συνεδρία λήψης απέτυχε.")
                    closeCamera()
                }
            }, backgroundHandler)

        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα δημιουργίας CaptureSession: ${e.message}")
            closeCamera()
        }
    }

    private fun closeCamera() {
        try {
            captureSession?.close()
            captureSession = null
            cameraDevice?.close()
            cameraDevice = null
            imageReader?.close()
            imageReader = null
        } catch (_: Exception) {}
        stopBackgroundThread()
    }
}
