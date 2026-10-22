package com.wezdragon.catchthief

import android.content.Context
import android.util.Log
import com.wezdragon.catchthief.data.SecurityPreferences
import java.io.File
import java.util.Properties
import javax.activation.DataHandler
import javax.activation.FileDataSource
import javax.mail.Authenticator
import javax.mail.Message
import javax.mail.Multipart
import javax.mail.PasswordAuthentication
import javax.mail.Session
import javax.mail.Transport
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeBodyPart
import javax.mail.internet.MimeMessage
import javax.mail.internet.MimeMultipart
import kotlin.concurrent.thread

class EmailDispatcher(private val context: Context) {

    private val TAG = "CyberShield_Email"
    private val MAX_ATTACHMENT_BYTES = 22 * 1024 * 1024L // Όριο ασφαλείας 22MB για Gmail (μέγιστο 25MB μαζί με encoding)

    fun dispatchAllEvidence(
        files: List<File>,
        alertText: String,
        latitude: Double? = null,
        longitude: Double? = null
    ) {
        thread(start = true, name = "EmailDispatcherThread") {
            val prefs = SecurityPreferences(context)
            
            val recipientEmail = prefs.targetEmail.trim()
            val senderEmail = prefs.senderEmail.trim()
            val senderPassword = prefs.senderEmailPassword.trim() // Δυναμικό App Password από τις ρυθμίσεις

            if (recipientEmail.isBlank()) {
                Log.w(TAG, "Δεν έχει οριστεί Email παραλήπτη στις ρυθμίσεις.")
                return@thread
            }

            if (senderEmail.isBlank() || senderPassword.isBlank()) {
                Log.w(TAG, "Δεν έχουν συμπληρωθεί στοιχεία αποστολέα (Email/Password) στις ρυθμίσεις.")
                return@thread
            }

            try {
                val props = Properties().apply {
                    put("mail.smtp.auth", "true")
                    put("mail.smtp.starttls.enable", "true")
                    put("mail.smtp.host", "smtp.gmail.com")
                    put("mail.smtp.port", "587")
                    put("mail.smtp.ssl.protocols", "TLSv1.2")
                    put("mail.smtp.connectiontimeout", "15000")
                    put("mail.smtp.timeout", "30000")
                }

                val session = Session.getInstance(props, object : Authenticator() {
                    override fun getPasswordAuthentication(): PasswordAuthentication {
                        return PasswordAuthentication(senderEmail, senderPassword)
                    }
                })

                val message = MimeMessage(session).apply {
                    setFrom(InternetAddress(senderEmail, "CyberShield Security"))
                    setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail))
                    subject = "🚨 CYBERSHIELD: Εντοπίστηκε Παραβίαση Συσκευής!"
                }

                val locationLink = if (latitude != null && longitude != null) {
                    "https://maps.google.com/?q=$latitude,$longitude"
                } else {
                    "Μη διαθέσιμη"
                }

                val bodyHtml = """
                    <h3>⚠️ ΠΡΟΣΟΧΗ: Εντοπίστηκε παραβίαση συσκευής!</h3>
                    <p>${alertText.replace("\n", "<br/>")}</p>
                    <p><b>Τοποθεσία στον χάρτη:</b> <a href="$locationLink">$locationLink</a></p>
                    <p><i>Επισυνάπτονται τα καταγεγραμμένα πειστήρια (εικόνες &amp; βίντεο/ήχος MP4).</i></p>
                """.trimIndent()

                val textBodyPart = MimeBodyPart().apply {
                    setContent(bodyHtml, "text/html; charset=UTF-8")
                }

                val multipart: Multipart = MimeMultipart()
                multipart.addBodyPart(textBodyPart)

                var totalBytes = 0L

                // Επισύναψη αρχείων με ρητό MIME type και έλεγχο μεγέθους
                for (file in files) {
                    if (!file.exists() || file.length() == 0L) continue

                    if (totalBytes + file.length() > MAX_ATTACHMENT_BYTES) {
                        Log.w(TAG, "Παράλειψη αρχείου ${file.name}: Υπέρβαση ορίου 25MB SMTP.")
                        continue
                    }

                    val mimeType = when {
                        file.name.endsWith(".jpg", true) || file.name.endsWith(".jpeg", true) -> "image/jpeg"
                        file.name.startsWith("AUDIO_", true) || file.name.endsWith(".m4a", true) -> "audio/mp4"
                        file.name.endsWith(".mp4", true) -> "video/mp4"
                        else -> "application/octet-stream"
                    }

                    val attachmentPart = MimeBodyPart().apply {
                        val source = FileDataSource(file)
                        dataHandler = DataHandler(source)
                        fileName = file.name
                        setHeader("Content-Type", mimeType)
                    }

                    multipart.addBodyPart(attachmentPart)
                    totalBytes += file.length()
                }

                message.setContent(multipart)

                Log.d(TAG, "Γίνεται αποστολή email ($totalBytes bytes) προς $recipientEmail...")
                Transport.send(message)
                Log.d(TAG, "Το email στάλθηκε επιτυχώς!")

            } catch (e: Exception) {
                Log.e(TAG, "Αποτυχία αποστολής Email: ${e.message}", e)
            }
        }
    }
}
