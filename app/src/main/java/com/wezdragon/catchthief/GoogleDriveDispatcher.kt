package com.wezdragon.catchthief

import android.content.Context
import android.util.Base64
import android.util.Log
import com.wezdragon.catchthief.data.SecurityPreferences
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import kotlin.concurrent.thread

class GoogleDriveDispatcher(private val context: Context) {

    private val TAG = "CyberShield_Drive"

    /**
     * Μεταφόρτωση όλων των αρχείων πειστηρίων σε φάκελο στο Google Drive.
     */
    fun uploadEvidenceFolder(folderName: String, files: List<File>) {
        thread(start = true, name = "GoogleDriveDispatcherThread") {
            val prefs = SecurityPreferences(context)
            
            // Το Google Apps Script Web App URL ή Custom REST endpoint
            val uploadUrl = prefs.gdriveAccount.trim()

            if (uploadUrl.isBlank() || !uploadUrl.startsWith("http")) {
                Log.w(TAG, "Μη έγκυρο Endpoint Google Drive. Έλεγξε τις ρυθμίσεις.")
                return@thread
            }

            Log.d(TAG, "Έναρξη αρχειοθέτησης στο Google Drive: $folderName")

            for (file in files) {
                if (!file.exists() || file.length() == 0L) continue
                uploadSingleFile(uploadUrl, folderName, file)
            }

            Log.d(TAG, "Η αρχειοθέτηση στο Google Drive ολοκληρώθηκε.")
        }
    }

    private fun uploadSingleFile(scriptUrl: String, folderName: String, file: File) {
        try {
            val fileBytes = ByteArray(file.length().toInt())
            FileInputStream(file).use { it.read(fileBytes) }
            val base64Data = Base64.encodeToString(fileBytes, Base64.NO_WRAP)

            val mimeType = when {
                file.name.endsWith(".jpg", true) -> "image/jpeg"
                file.name.endsWith(".mp4", true) && file.name.startsWith("AUDIO_") -> "audio/mp4"
                file.name.endsWith(".mp4", true) -> "video/mp4"
                else -> "application/octet-stream"
            }

            val jsonPayload = JSONObject().apply {
                put("folderName", folderName)
                put("fileName", file.name)
                put("mimeType", mimeType)
                put("data", base64Data)
            }

            val url = URL(scriptUrl)
            val conn = (url.openConnection() as HttpsURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                doInput = true
                instanceFollowRedirects = true // Απαραίτητο για τα 302 redirects του Google Apps Script
                connectTimeout = 30000
                readTimeout = 60000
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }

            OutputStreamWriter(conn.outputStream, "UTF-8").use {
                it.write(jsonPayload.toString())
                it.flush()
            }

            val responseCode = conn.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK || responseCode == HttpURLConnection.HTTP_MOVED_TEMP) {
                Log.d(TAG, "Επιτυχής αποστολή στο Drive: ${file.name}")
            } else {
                Log.e(TAG, "Αποτυχία Drive Upload (${file.name}): HTTP $responseCode")
            }
            conn.disconnect()

        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα κατά το ανέβασμα του ${file.name} στο Drive: ${e.message}")
        }
    }
}
