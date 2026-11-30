package com.wezdragon.catchthief

import android.graphics.*
import java.io.File
import java.io.FileOutputStream

object ForensicWatermarkHelper {

    fun applyForensicStamp(
        imageFile: File,
        timestamp: String,
        latitude: Double,
        longitude: Double,
        eventType: String
    ) {
        if (!imageFile.exists() || imageFile.length() == 0L) return

        try {
            val bitmap = BitmapFactory.decodeFile(imageFile.absolutePath) ?: return
            val mutableBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true)
            val canvas = Canvas(mutableBitmap)

            val width = mutableBitmap.width.toFloat()
            val height = mutableBitmap.height.toFloat()

            val bannerHeight = height * 0.09f
            val bannerPaint = Paint().apply {
                color = Color.parseColor("#CC050C14")
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, height - bannerHeight, width, height, bannerPaint)

            val linePaint = Paint().apply {
                color = Color.parseColor("#00E5FF")
                strokeWidth = (height * 0.003f).coerceAtLeast(3f)
            }
            canvas.drawLine(0f, height - bannerHeight, width, height - bannerHeight, linePaint)

            val textPaint = Paint().apply {
                color = Color.WHITE
                textSize = bannerHeight * 0.28f
                isAntiAlias = true
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }

            val coordsText = if (latitude != 0.0 || longitude != 0.0) {
                "GPS: %.5f, %.5f".format(latitude, longitude)
            } else {
                "GPS: N/A"
            }

            val line1 = "🛡️ CYBERSHIELD SECURE LOG | $eventType"
            val line2 = "$timestamp | $coordsText"

            val paddingX = width * 0.03f
            canvas.drawText(line1, paddingX, height - (bannerHeight * 0.55f), textPaint)
            textPaint.color = Color.parseColor("#A0B2C6")
            canvas.drawText(line2, paddingX, height - (bannerHeight * 0.18f), textPaint)

            FileOutputStream(imageFile).use { out ->
                mutableBitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            mutableBitmap.recycle()
            bitmap.recycle()
        } catch (_: Exception) {}
    }
}
