package com.wezdragon.catchthief

import android.content.Context
import android.util.Log
import com.wezdragon.catchthief.data.SecurityPreferences
import java.io.*
import java.net.URL
import java.net.URLEncoder
import javax.net.ssl.HttpsURLConnection
import kotlin.concurrent.thread

class TelegramDispatcher(private val context: Context) {

    private val TAG = "CyberShield_Telegram"

    /**
     * Αποστολή όλων των πειστηρίων σε background νήμα για αποφυγή NetworkOnMainThreadException.
     */
    fun dispatchAllEvidence(
        files: List<File>,
        alertText: String,
        latitude: Double? = null,
        longitude: Double? = null
    ) {
        thread(start = true, name = "TelegramDispatcherThread") {
            val prefs = SecurityPreferences(context)
            val botToken = prefs.telegramBotToken
            val chatId = prefs.telegramChatId

            if (botToken.isBlank() || chatId.isBlank()) {
                Log.w(TAG, "Δεν έχει οριστεί Bot Token ή Chat ID στις ρυθμίσεις.")
                return@thread
            }

            // 1. Αποστολή προειδοποιητικού μηνύματος κειμένου
            sendTextMessage(botToken, chatId, alertText)

            // 2. Αποστολή γεωγραφικού στίγματος (εφόσον υπάρχει)
            if (latitude != null && longitude != null) {
                sendLocation(botToken, chatId, latitude, longitude)
            }

            // 3. Αποστολή αρχείων πολυμέσων (φωτογραφίες, ήχος, βίντεο)
            for (file in files) {
                if (!file.exists() || file.length() == 0L) continue

                when {
                    file.name.endsWith(".jpg", true) -> uploadFile(botToken, chatId, file, "sendPhoto", "photo")
                    file.name.endsWith(".m4a", true) -> uploadFile(botToken, chatId, file, "sendAudio", "audio")
                    file.name.endsWith(".mp4", true) -> uploadFile(botToken, chatId, file, "sendVideo", "video")
                    else -> uploadFile(botToken, chatId, file, "sendDocument", "document")
                }
            }

            Log.d(TAG, "Η διαδικασία αποστολής πειστηρίων ολοκληρώθηκε.")
        }
    }

    private fun sendTextMessage(botToken: String, chatId: String, text: String) {
        try {
            val url = URL("https://api.telegram.org/bot$botToken/sendMessage")
            val conn = (url.openConnection() as HttpsURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15000
                readTimeout = 15000
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            }

            val payload = "chat_id=$chatId&text=${URLEncoder.encode(text, "UTF-8")}&parse_mode=HTML"
            OutputStreamWriter(conn.outputStream, "UTF-8").use { it.write(payload) }

            val responseCode = conn.responseCode
            Log.d(TAG, "sendMessage Status Code: $responseCode")
            conn.disconnect()
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα αποστολής μηνύματος: ${e.message}")
        }
    }

    private fun sendLocation(botToken: String, chatId: String, latitude: Double, longitude: Double) {
        try {
            val url = URL("https://api.telegram.org/bot$botToken/sendLocation")
            val conn = (url.openConnection() as HttpsURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15000
                readTimeout = 15000
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            }

            val payload = "chat_id=$chatId&latitude=$latitude&longitude=$longitude"
            OutputStreamWriter(conn.outputStream, "UTF-8").use { it.write(payload) }

            val responseCode = conn.responseCode
            Log.d(TAG, "sendLocation Status Code: $responseCode")
            conn.disconnect()
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα αποστολής τοποθεσίας: ${e.message}")
        }
    }

    private fun uploadFile(botToken: String, chatId: String, file: File, endpoint: String, fieldName: String) {
        val boundary = "==CyberShield_${System.currentTimeMillis()}=="
        val lineEnd = "\r\n"
        val twoHyphens = "--"

        try {
            val url = URL("https://api.telegram.org/bot$botToken/$endpoint")
            val conn = (url.openConnection() as HttpsURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                useCaches = false
                connectTimeout = 20000
                readTimeout = 60000
                setRequestProperty("Connection", "Keep-Alive")
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            }

            DataOutputStream(conn.outputStream).use { output ->
                // chat_id παράμετρος
                output.writeBytes(twoHyphens + boundary + lineEnd)
                output.writeBytes("Content-Disposition: form-data; name=\"chat_id\"$lineEnd$lineEnd")
                output.writeBytes(chatId + lineEnd)

                // Αρχείο
                output.writeBytes(twoHyphens + boundary + lineEnd)
                output.writeBytes("Content-Disposition: form-data; name=\"$fieldName\"; filename=\"${file.name}\"$lineEnd")
                output.writeBytes("Content-Type: application/octet-stream$lineEnd$lineEnd")

                FileInputStream(file).use { input ->
                    val buffer = ByteArray(8192)
                    var bytesRead: Int
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                    }
                    output.flush()
                }

                output.writeBytes(lineEnd)
                output.writeBytes(twoHyphens + boundary + twoHyphens + lineEnd)
                output.flush()
            }

            val responseCode = conn.responseCode
            Log.d(TAG, "Upload ${file.name} Status Code: $responseCode")
            conn.disconnect()
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα upload αρχείου ${file.name}: ${e.message}")
        }
    }
}
