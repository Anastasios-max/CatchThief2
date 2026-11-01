package com.wezdragon.catchthief

import android.content.Context
import java.io.*
import java.net.URL
import java.net.URLEncoder
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.net.ssl.HttpsURLConnection

class TelegramDispatcher(private val context: Context) {

    private val TAG = "CyberShield_Telegram"

    companion object {
        private var lastDispatchTime = 0L
    }

    fun dispatchAllEvidence(
        files: List<File>,
        alertText: String,
        latitude: Double? = null,
        longitude: Double? = null
    ) {
        Thread {
            val now = System.currentTimeMillis()
            // Αν υπάρχουν αρχεία πειστηρίων, αποστέλλονται ΑΜΕΣΩΣ χωρίς περιορισμό
            if (files.isEmpty() && (now - lastDispatchTime < 5000L)) {
                AppLogger.log(context, "⚠️ [Dispatcher] Αποτροπή διπλού μηνύματος κειμένου.")
                return@Thread
            }
            lastDispatchTime = now

            AppLogger.log(context, "🚀 [Dispatcher] Εκκίνηση αποστολής στο Telegram...")
            val prefs = SecurityPreferences(context)
            val botToken = prefs.telegramBotToken.trim()
            val chatId = prefs.telegramChatId.trim()

            if (botToken.isBlank() || chatId.isBlank()) {
                val err = "❌ [Dispatcher] ΣΦΑΛΜΑ: Bot Token ή Chat ID είναι κενά!"
                AppLogger.log(context, err)
                AppLogger.showToast(context, err)
                return@Thread
            }

            // 1. Αποστολή κειμένου αναφοράς
            val plainText = alertText.replace("<b>", "").replace("</b>", "").replace("<br>", "\n")
            sendTextMessage(botToken, chatId, plainText)
            Thread.sleep(300)

            // 2. Αποστολή στίγματος GPS
            if (latitude != null && longitude != null) {
                AppLogger.log(context, "📍 [Dispatcher] Αποστολή τοποθεσίας GPS...")
                sendLocation(botToken, chatId, latitude, longitude)
                Thread.sleep(300)
            }

            // 3. Συλλογή των πειστηρίων
            val filesToSend = if (files.isNotEmpty()) {
                files.filter { it.exists() && it.length() > 0L }
            } else {
                val evidenceDir = File(context.filesDir, "evidence")
                if (evidenceDir.exists()) {
                    evidenceDir.listFiles()
                        ?.filter { it.exists() && it.length() > 0L }
                        ?.sortedByDescending { it.lastModified() }
                        ?.take(6)
                        ?: emptyList()
                } else {
                    emptyList()
                }
            }

            AppLogger.log(context, "🔍 [Dispatcher] Αρχεία για αποστολή: ${filesToSend.size}")

            if (filesToSend.isNotEmpty()) {
                try {
                    AppLogger.log(context, "📦 [Dispatcher] Πακετάρισμα ${filesToSend.size} αρχείων σε ZIP...")
                    val zipFile = zipEvidenceFiles(filesToSend)

                    if (zipFile != null && zipFile.exists() && zipFile.length() > 0L) {
                        AppLogger.log(context, "📤 [Dispatcher] Ανέβασμα ZIP (${zipFile.length()} bytes)...")
                        uploadFileToTelegram(
                            botToken = botToken,
                            chatId = chatId,
                            file = zipFile,
                            endpoint = "sendDocument",
                            fieldName = "document",
                            mimeType = "application/zip"
                        )
                        zipFile.delete() // Διαγράφεται ΜΟΝΟ το προσωρινό zip, όχι τα πειστήρια

                        AppLogger.log(context, "✅ [Dispatcher] Επιτυχής αποστολή πειστηρίων στο Telegram!")
                        AppLogger.showToast(context, "✅ Στάλθηκαν όλα τα πειστήρια στο Telegram!")
                    }
                } catch (e: Exception) {
                    val errMsg = "❌ [Dispatcher] Σφάλμα ZIP: ${e.message}"
                    AppLogger.log(context, errMsg)
                    AppLogger.showToast(context, errMsg)
                }
            } else {
                AppLogger.log(context, "⚠️ [Dispatcher] Δεν βρέθηκαν αρχεία μέσων.")
            }
        }.start()
    }

    private fun zipEvidenceFiles(files: List<File>): File? {
        val zipFile = File(context.cacheDir, "Evidence_Package_${System.currentTimeMillis()}.zip")
        try {
            ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
                for (file in files) {
                    FileInputStream(file).use { fis ->
                        BufferedInputStream(fis).use { bis ->
                            val zipEntry = ZipEntry(file.name)
                            zos.putNextEntry(zipEntry)
                            bis.copyTo(zos, 2048)
                            zos.closeEntry()
                        }
                    }
                }
            }
            return zipFile
        } catch (e: Exception) {
            AppLogger.log(context, "❌ [ZIP Error] ${e.message}")
            return null
        }
    }

    private fun sendTextMessage(botToken: String, chatId: String, text: String) {
        var conn: HttpsURLConnection? = null
        try {
            val url = URL("https://api.telegram.org/bot$botToken/sendMessage")
            conn = (url.openConnection() as HttpsURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                doInput = true
                connectTimeout = 15000
                readTimeout = 15000
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            }
            val payload = "chat_id=$chatId&text=${URLEncoder.encode(text, "UTF-8")}"
            OutputStreamWriter(conn.outputStream, "UTF-8").use { it.write(payload) }
            val responseCode = conn.responseCode
            AppLogger.log(context, "💬 [Telegram Text] Response Code: $responseCode")
        } catch (e: Exception) {
            AppLogger.log(context, "❌ [Telegram Text Error] ${e.message}")
        } finally {
            conn?.disconnect()
        }
    }

    private fun sendLocation(botToken: String, chatId: String, latitude: Double, longitude: Double) {
        var conn: HttpsURLConnection? = null
        try {
            val url = URL("https://api.telegram.org/bot$botToken/sendLocation")
            conn = (url.openConnection() as HttpsURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                doInput = true
                connectTimeout = 15000
                readTimeout = 15000
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            }
            val payload = "chat_id=$chatId&latitude=$latitude&longitude=$longitude"
            OutputStreamWriter(conn.outputStream, "UTF-8").use { it.write(payload) }
            val responseCode = conn.responseCode
            AppLogger.log(context, "📍 [Telegram Location] Response Code: $responseCode")
        } catch (e: Exception) {
            AppLogger.log(context, "❌ [Telegram Location Error] ${e.message}")
        } finally {
            conn?.disconnect()
        }
    }

    private fun uploadFileToTelegram(botToken: String, chatId: String, file: File, endpoint: String, fieldName: String, mimeType: String) {
        val boundary = "Boundary-" + System.currentTimeMillis()
        val url = URL("https://api.telegram.org/bot$botToken/$endpoint")
        var conn: HttpsURLConnection? = null

        try {
            val lineEnd = "\r\n"
            val twoHyphens = "--"

            val bodyHeader1 = (twoHyphens + boundary + lineEnd +
                    "Content-Disposition: form-data; name=\"chat_id\"" + lineEnd + lineEnd +
                    chatId + lineEnd).toByteArray(Charsets.UTF_8)

            val bodyHeader2 = (twoHyphens + boundary + lineEnd +
                    "Content-Disposition: form-data; name=\"$fieldName\"; filename=\"${file.name}\"" + lineEnd +
                    "Content-Type: $mimeType" + lineEnd + lineEnd).toByteArray(Charsets.UTF_8)

            val bodyFooter = (lineEnd + twoHyphens + boundary + twoHyphens + lineEnd).toByteArray(Charsets.UTF_8)

            conn = (url.openConnection() as HttpsURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                doInput = true
                useCaches = false
                connectTimeout = 60000
                readTimeout = 90000
                setRequestProperty("Connection", "Keep-Alive")
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            }

            conn.outputStream.use { os ->
                os.write(bodyHeader1)
                os.write(bodyHeader2)
                FileInputStream(file).use { fis ->
                    fis.copyTo(os, 8192)
                }
                os.write(bodyFooter)
                os.flush()
            }

            val responseCode = conn.responseCode
            AppLogger.log(context, "📁 [Telegram File Upload] Response Code: $responseCode")
            if (responseCode !in 200..299) {
                val err = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: "Άγνωστο σφάλμα"
                AppLogger.log(context, "❌ [Upload Failed] HTTP $responseCode: $err")
            }
        } catch (e: Exception) {
            AppLogger.log(context, "❌ [Upload Exception] ${e.message}")
        } finally {
            conn?.disconnect()
        }
    }
}
