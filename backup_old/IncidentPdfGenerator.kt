package com.wezdragon.catchthief

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream

object IncidentPdfGenerator {

    fun generateDossierPdf(context: Context, record: IncidentRecord): File? {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        val headerPaint = Paint().apply {
            color = Color.parseColor("#0D1B2A")
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, 595f, 80f, headerPaint)

        val linePaint = Paint().apply {
            color = Color.parseColor("#00E5FF")
            strokeWidth = 3f
        }
        canvas.drawLine(0f, 80f, 595f, 80f, linePaint)

        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("CYBERSHIELD - INCIDENT DOSSIER", 25f, 48f, titlePaint)

        var y = 120f
        val textPaint = Paint().apply {
            color = Color.BLACK
            textSize = 12f
        }
        val boldPaint = Paint().apply {
            color = Color.parseColor("#1B263B")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        fun printRow(lbl: String, valStr: String) {
            canvas.drawText(lbl, 25f, y, boldPaint)
            canvas.drawText(valStr, 190f, y, textPaint)
            y += 24f
        }

        printRow("ΤΥΠΟΣ ΣΥΜΒΑΝΤΟΣ:", record.eventType.name)
        printRow("ΧΡΟΝΟΣΗΜΑΝΣΗ:", record.timestampText)
        printRow("GPS ΣΥΝΤΕΤΑΓΜΕΝΕΣ:", "${record.latitude}, ${record.longitude}")
        printRow("ΤΟΠΟΘΕΣΙΑ:", if (record.locationText.isNotBlank()) record.locationText else "N/A")
        printRow("ΠΑΡΟΧΟΣ:", if (record.carrier.isNotBlank()) record.carrier else "N/A")
        printRow("ΚΑΤΑΣΤΑΣΗ:", if (record.isLocked) "ΑΣΦΑΛΙΣΜΕΝΟ" else "ΕΛΕΥΘΕΡΟ")

        y += 20f
        val photoItem = record.mediaList.firstOrNull { !it.isVideo && !it.isAudio && File(it.filePath).exists() }
        if (photoItem != null) {
            canvas.drawText("ΚΑΤΑΓΕΓΡΑΜΜΕΝΗ ΕΙΚΟΝΑ:", 25f, y, boldPaint)
            y += 15f
            try {
                val orig = BitmapFactory.decodeFile(photoItem.filePath)
                if (orig != null) {
                    val scaled = Bitmap.createScaledBitmap(orig, 300, 220, true)
                    canvas.drawBitmap(scaled, 25f, y, null)
                    orig.recycle()
                }
            } catch (_: Exception) {}
        }

        pdfDocument.finishPage(page)
        val exportDir = File(context.cacheDir, "dossiers").apply { if (!exists()) mkdirs() }
        val pdfFile = File(exportDir, "Incident_Report_${record.id}.pdf")

        return try {
            pdfDocument.writeTo(FileOutputStream(pdfFile))
            pdfDocument.close()
            pdfFile
        } catch (_: Exception) {
            pdfDocument.close()
            null
        }
    }

    fun generateReport(context: Context, details: String, outputPath: String): File {
        val file = File(outputPath)
        file.parentFile?.mkdirs()
        file.writeText("CYBERSHIELD SECURITY INCIDENT REPORT\n\n$details")
        return file
    }
}
