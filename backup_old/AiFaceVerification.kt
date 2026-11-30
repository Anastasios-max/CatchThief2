package com.wezdragon.catchthief

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.util.Log
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.io.File
import kotlin.math.abs

data class AiResult(
    val faceDetected: Boolean = false,
    val confidence: Float = 0.0f,
    val summary: String = "",
    val facesCount: Int = 0,
    val isLookingAtScreen: Boolean = false,
    val eyeOpenProbability: Float = 0.0f,
    val headAngleDescription: String = "Άγνωστη"
)

object AiFaceVerification {
    private const val TAG = "AiFaceVerification"

    // Ρυθμίσεις ακριβείας: Ανίχνευση όλων των βιομετρικών δεικτών
    private val detectorOptions = FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
        .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
        .setMinFaceSize(0.12f) // Εντοπισμός ακόμα και αν ο εισβολέας στέκεται σε απόσταση
        .build()

    fun analyzeImage(imageFile: File): AiResult {
        return try {
            val bitmap = decodeSampledBitmap(imageFile, 1280, 720)
                ?: return AiResult(false, 0f, "Αδυναμία ανάγνωσης αρχείου εικόνας")
            
            // Διόρθωση πιθανής περιστροφής από τον φακό (EXIF orientation)
            val correctedBitmap = rotateBitmapIfNeeded(bitmap, imageFile.absolutePath)
            analyzeImage(correctedBitmap)
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα φόρτωσης εικόνας: ${e.message}")
            AiResult(false, 0f, "Σφάλμα I/O αρχείου εικόνας")
        }
    }

    fun analyzeImage(bitmap: Bitmap): AiResult {
        val detector = FaceDetection.getClient(detectorOptions)
        return try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val faces = Tasks.await(detector.process(image))

            if (faces.isEmpty()) {
                return AiResult(
                    faceDetected = false,
                    confidence = 0.0f,
                    summary = "❌ Δεν εντοπίστηκε ανθρώπινο πρόσωπο στο κάδρο.",
                    facesCount = 0
                )
            }

            // Επεξεργασία του πιο κοντινού/κυρίαρχου προσώπου (εισβολέας)
            val primaryFace = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() } ?: faces[0]
            val analysis = evaluateBiometrics(primaryFace, bitmap.width, bitmap.height)

            val summaryBuilder = StringBuilder()
            summaryBuilder.append("🎯 Εντοπίστηκε εισβολέας (${faces.size} πρόσωπο/-α).\n")
            summaryBuilder.append("• Βεβαιότητα AI: ${(analysis.confidence * 100).toInt()}%\n")
            summaryBuilder.append("• Προσανατολισμός: ${analysis.headAngleDescription}\n")
            summaryBuilder.append("• Οπτική επαφή με συσκευή: ${if (analysis.isLookingAtScreen) "ΝΑΙ (Άμεση)" else "ΟΧΙ (Πλάγια)"}\n")
            
            if (analysis.eyeOpenProbability >= 0f) {
                summaryBuilder.append("• Πιθανότητα ανοιχτών ματιών: ${(analysis.eyeOpenProbability * 100).toInt()}%")
            }

            AiResult(
                faceDetected = true,
                confidence = analysis.confidence,
                summary = summaryBuilder.toString().trim(),
                facesCount = faces.size,
                isLookingAtScreen = analysis.isLookingAtScreen,
                eyeOpenProbability = analysis.eyeOpenProbability,
                headAngleDescription = analysis.headAngleDescription
            )
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα εκτέλεσης ML Kit: ${e.message}")
            AiResult(false, 0f, "Σφάλμα επεξεργασίας νευρωνικού δικτύου")
        } finally {
            detector.close()
        }
    }

    private fun evaluateBiometrics(face: Face, imgWidth: Int, imgHeight: Int): BiometricEvaluation {
        // Γωνίες κεφαλής: Y (στροφή αριστερά/δεξιά), Z (κλίση στο πλάι)
        val rotY = face.headEulerAngleY // -90 έως 90
        val rotZ = face.headEulerAngleZ

        val angleDesc = when {
            rotY in -15f..15f -> "Κατά μέτωπο (Ευθεία)"
            rotY > 15f -> "Στροφή δεξιά (${rotY.toInt()}°)"
            else -> "Στροφή αριστερά (${rotY.toInt()}°)"
        }

        val leftEye = face.leftEyeOpenProbability ?: -1f
        val rightEye = face.rightEyeOpenProbability ?: -1f
        val avgEyeOpen = if (leftEye >= 0f && rightEye >= 0f) (leftEye + rightEye) / 2f else -1f

        // Ο εισβολέας κοιτάζει την οθόνη αν το πρόσωπο είναι ευθεία και τα μάτια ανοιχτά
        val isLooking = abs(rotY) < 22f && abs(rotZ) < 20f && (avgEyeOpen > 0.45f || avgEyeOpen == -1f)

        // Υπολογισμός ποιοτικού confidence score
        val faceArea = (face.boundingBox.width().toFloat() * face.boundingBox.height()) / (imgWidth * imgHeight)
        var score = 0.5f + (faceArea * 1.5f).coerceAtMost(0.3f)
        if (abs(rotY) < 15f) score += 0.15f
        if (avgEyeOpen > 0.6f) score += 0.05f

        return BiometricEvaluation(
            confidence = score.coerceIn(0.5f, 0.99f),
            isLookingAtScreen = isLooking,
            eyeOpenProbability = avgEyeOpen,
            headAngleDescription = angleDesc
        )
    }

    private data class BiometricEvaluation(
        val confidence: Float,
        val isLookingAtScreen: Boolean,
        val eyeOpenProbability: Float,
        val headAngleDescription: String
    )

    // Μείωση ανάλυσης εικόνας για ταχύτητα και αποτροπή OutOfMemory
    private fun decodeSampledBitmap(file: File, reqWidth: Int, reqHeight: Int): Bitmap? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, options)

        var inSampleSize = 1
        val height = options.outHeight
        val width = options.outWidth

        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }

        val decodeOptions = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeFile(file.absolutePath, decodeOptions)
    }

    private fun rotateBitmapIfNeeded(bitmap: Bitmap, path: String): Bitmap {
        return try {
            val exif = ExifInterface(path)
            val orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            val rotationAngle = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (rotationAngle != 0f) {
                val matrix = Matrix().apply { postRotate(rotationAngle) }
                Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            } else {
                bitmap
            }
        } catch (_: Exception) {
            bitmap
        }
    }
}