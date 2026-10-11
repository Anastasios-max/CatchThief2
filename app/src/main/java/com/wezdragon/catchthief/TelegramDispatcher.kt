package com.wezdragon.catchthief

import android.content.Context
import android.util.Log
import java.io.*
import java.net.URL
import javax.net.ssl.HttpsURLConnection

class TelegramDispatcher(private val context: Context) {

    private val TAG = "CyberShield_Telegram"

    fun dispatchAllEvidence(files: List<File>, alertText: String) {
        val prefs = context.getSharedPreferences("cybershield_prefs", Context.MODE_PRIVATE)
        val botToken = prefs.getString("telegram_token", "") ?: ""
        val chatId = prefs.getString("telegram_chat_id", "") ?: ""

        if (botToken.isBlank() || chatId.isBlank()) {
            Log.w(TAG, "Λείπει το Bot Token ή Chat ID.")
            return
        }

        sendTextMessage(botToken, chatId, alertText)

        for (file in files) {
            if (!file.exists()) continue
            when {
                file.name.endsWith(".jpg", true) -> uploadFile(botToken, chatId, file, "sendPhoto", "photo")
                file.name.endsWith(".m4a", true) -> uploadFile(botToken, chatId, file, "sendAudio", "audio")
                file.name.endsWith(".mp4", true) -> uploadFile(botToken, chatId, file, "sendVideo", "video")
                else -> uploadFile(botToken, chatId, file, "sendDocument", "document")
            }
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

            val payload = "chat_id=$chatId&text=${java.net.URLEncoder.encode(text, "UTF-8")}"
            OutputStreamWriter(conn.outputStream).use { it.write(payload) }
            conn.responseCode
            conn.disconnect()
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα Telegram κειμένου: ${e.message}")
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
                connectTimeout = 15000
                readTimeout = 60000
                setRequestProperty("Connection", "Keep-Alive")
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            }

            DataOutputStream(conn.outputStream).use { output ->
                output.writeBytes(twoHyphens + boundary + lineEnd)
                output.writeBytes("Content-Disposition: form-data; name=\"chat_id\"$lineEnd$lineEnd")
                output.writeBytes(chatId + lineEnd)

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

            conn.responseCode
            conn.disconnect()
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα upload ${file.name}: ${e.message}")
        }
    }
}
