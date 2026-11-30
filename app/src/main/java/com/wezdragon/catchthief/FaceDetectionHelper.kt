package com.wezdragon.catchthief

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.FaceDetector
import android.util.Log
import java.io.File

object FaceDetectionHelper {

    private const val TAG = "FaceDetectionHelper"

    /**
     * Σαρώνει τοπικά τις φωτογραφίες στον φάκελο evidence και ελέγχει
     * αν υπάρχει καταγεγραμμένο πρόσωπο εισβολέα.
     * ΠΟΤΕ δεν σκάει - όλα σε try-catch, και πάντα RGB_565 για το FaceDetector.
     */
    fun scanForIntruderFaces(context: Context): Int {
        return try {
            val evidenceDir = File(context.filesDir, "evidence")
            if (!evidenceDir.exists() || !evidenceDir.isDirectory) return 0

            val imageFiles = evidenceDir.listFiles { file ->
                file.isFile && file.name.startsWith("IMG_") && file.name.endsWith(".jpg", true)
            } ?: return 0

            // Μόνο τις 10 πιο πρόσφατες - για να μην πνίξει τη μνήμη
            val filesToScan = imageFiles.sortedByDescending { it.lastModified() }.take(10)

            var detectedFacesCount = 0

            for (file in filesToScan) {
                var bitmap: Bitmap? = null
                var rgb565Bitmap: Bitmap? = null
                try {
                    // 1. Φόρτωσε μικρή - inSampleSize 4 για γρήγορη σάρωση
                    val options = BitmapFactory.Options().apply {
                        inSampleSize = 4
                        // ΚΡΙΣΙΜΟ: Το FaceDetector θέλει RGB_565, όχι ARGB_8888
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }
                    bitmap = BitmapFactory.decodeFile(file.absolutePath, options) ?: continue

                    // 2. Αν παρ' όλα αυτά δεν είναι RGB_565, μετέτρεψέ το
                    rgb565Bitmap = if (bitmap.config != Bitmap.Config.RGB_565) {
                        try {
                            bitmap.copy(Bitmap.Config.RGB_565, true)
                        } catch (e: Exception) {
                            null
                        }
                    } else {
                        bitmap
                    }
                    val bmp = rgb565Bitmap ?: continue

                    // 3. Το FaceDetector θέλει ζυγό πλάτος/ύψος
                    val width = bmp.width
                    val height = bmp.height
                    if (width <= 0 || height <= 0) continue
                    if (width % 2 != 0 || height % 2 != 0) {
                        // Κόψε 1 pixel για να γίνει ζυγό
                        val fixed = try {
                            Bitmap.createBitmap(bmp, 0, 0, width - (width % 2), height - (height % 2), null, false)
                        } catch (e: Exception) { null }
                        if (fixed == null) continue
                        // Χρησιμοποίησε το fixed για τη σάρωση
                        val maxFaces = 5
                        val faces = arrayOfNulls<FaceDetector.Face>(maxFaces)
                        val detector = FaceDetector(fixed.width, fixed.height, maxFaces)
                        val facesFound = try { detector.findFaces(fixed, faces) } catch (e: Exception) { 0 }
                        if (facesFound > 0) {
                            detectedFacesCount += facesFound
                            Log.d(TAG, "Εντοπίστηκαν $facesFound πρόσωπα στο αρχείο: ${file.name}")
                        }
                        try { if (fixed != bmp) fixed.recycle() } catch (e: Exception) {}
                        continue
                    }

                    // 4. Κανονική σάρωση
                    val maxFaces = 5
                    val faces = arrayOfNulls<FaceDetector.Face>(maxFaces)
                    val detector = FaceDetector(width, height, maxFaces)
                    val facesFound = try { detector.findFaces(bmp, faces) } catch (e: Exception) { 0 }

                    if (facesFound > 0) {
                        detectedFacesCount += facesFound
                        Log.d(TAG, "Εντοπίστηκε/ήκαν $facesFound πρόσωπο/α στο αρχείο: ${file.name}")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Σφάλμα κατά την ανίχνευση προσώπου στο αρχείο ${file.name}: ${e.message}")
                } finally {
                    // 5. ΠΑΝΤΑ recycle - αλλιώς τρώει μνήμη και σκάει
                    try { if (rgb565Bitmap != null && rgb565Bitmap != bitmap) rgb565Bitmap.recycle() } catch (e: Exception) {}
                    try { bitmap?.recycle() } catch (e: Exception) {}
                }
            }

            detectedFacesCount
        } catch (e: Exception) {
            Log.e(TAG, "FaceDetectionHelper: ${e.message}")
            0
        }
    }
}
