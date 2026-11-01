package com.wezdragon.catchthief

import android.content.Context
import android.location.Location
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.util.Log
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.gmail.Gmail
import com.google.api.services.gmail.GmailScopes
import com.google.api.services.gmail.model.Message
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Collections
import java.util.Properties
import javax.activation.DataHandler
import javax.activation.FileDataSource
import javax.mail.Message as JavaxMessage
import javax.mail.Session
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeBodyPart
import javax.mail.internet.MimeMessage
import javax.mail.internet.MimeMultipart

class GmailDispatcher(private val context: Context) {

    private val TAG = "GmailDispatcher"
    private val mainHandler = Handler(Looper.getMainLooper())

    private fun getGmailService(accountName: String): Gmail {
        val credential = GoogleAccountCredential.usingOAuth2(
            context,
            Collections.singleton(GmailScopes.GMAIL_SEND)
        ).apply {
            selectedAccountName = accountName
        }

        return Gmail.Builder(
            NetHttpTransport(),
            GsonFactory.getDefaultInstance(),
            credential
        ).setApplicationName("CyberShield").build()
    }

    /**
     * Παλαιά μέθοδος αποστολής πειστηρίων (διατηρείται για πλήρη συμβατότητα με SecurityService & InvisibleActivity).
     */
    fun sendEvidence(mediaFiles: List<File>, locationText: String) {
        val prefs = SecurityPreferences(context)
        val senderEmail = prefs.senderEmail.trim()
        val targetEmail = prefs.targetEmail.trim()

        if (senderEmail.isBlank() || targetEmail.isBlank()) {
            Log.w(TAG, "⚠️ Τα στοιχεία αποστολής Gmail δεν έχουν οριστεί.")
            AppLogger.log(context, "⚠️ [GMAIL] Skipped: Sender or Target missing.")
            return
        }

        val filesToSend = if (mediaFiles.isNotEmpty()) {
            mediaFiles.filter { it.exists() && it.length() > 0L }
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

        Thread {
            try {
                val service = getGmailService(senderEmail)
                val bodyHtml = """
                    <div style="font-family: Arial, sans-serif; background-color: #0b141d; color: #ffffff; padding: 20px; border-radius: 8px;">
                        <h2 style="color: #ff3344; margin-top: 0;">🚨 CyberShield: Νέα Απόπειρα Παραβίασης</h2>
                        <p style="color: #cfd8dc;">Εντοπίστηκε μη εξουσιοδοτημένη πρόσβαση στη συσκευή σας.</p>
                        <hr style="border: 1px solid #1f2d3d;" />
                        <p style="white-space: pre-wrap; color: #eceff1;">$locationText</p>
                        <p style="color: #00e676;"><b>📁 Συνημμένα Πειστήρια:</b> ${filesToSend.size} αρχεία</p>
                    </div>
                """.trimIndent()

                val mimeMessage = createMimeMessage(
                    senderEmail = senderEmail,
                    targetEmail = targetEmail,
                    subject = "🚨 CyberShield: Νέα Απόπειρα Παραβίασης Συσκευής!",
                    htmlBodyText = bodyHtml,
                    mediaFiles = filesToSend
                )
                val gmailMessage = createMessageWithEmail(mimeMessage)

                service.users().messages().send("me", gmailMessage).execute()

                Log.d(TAG, "✅ [OAuth2] Τα πειστήρια στάλθηκαν επιτυχώς!")
                AppLogger.log(context, "✅ [GMAIL API] Evidence dispatched successfully.")
            } catch (e: Exception) {
                Log.e(TAG, "❌ [OAuth2] Σφάλμα αποστολής: ${e.message}")
                AppLogger.log(context, "❌ [GMAIL ERROR] ${e.message}")
            }
        }.start()
    }

    /**
     * Προηγμένη αυτόματη διοχέτευση πειστηρίων και αναλυτικής τηλεμετρίας στο Gmail.
     */
    fun dispatchBreachTelemetry(
        mediaFiles: List<File> = emptyList(),
        location: Location? = null,
        failedAttempts: Int = 1
    ) {
        val prefs = SecurityPreferences(context)
        val senderEmail = prefs.senderEmail.trim()
        val targetEmail = prefs.targetEmail.trim()

        if (senderEmail.isBlank() || targetEmail.isBlank()) {
            AppLogger.log(context, "⚠️ [GMAIL] Παράλειψη: Δεν έχουν οριστεί διευθύνσεις αποστολέα/παραλήπτη.")
            return
        }

        Thread {
            try {
                AppLogger.log(context, "📧 [GMAIL] Εκκίνηση σύνθεσης αναφοράς τηλεμετρίας...")
                
                val telemetry = TelemetryHelper(context).collectTelemetry(failedAttempts)

                val filesToSend = if (mediaFiles.isNotEmpty()) {
                    mediaFiles.filter { it.exists() && it.length() > 0L }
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

                val mapsUrl = if (location != null) {
                    "https://maps.google.com/?q=${location.latitude},${location.longitude}"
                } else {
                    "Μη διαθέσιμο στίγμα GPS"
                }

                val chargingText = if (telemetry.isCharging) "🔌 Σε φόρτιση" else "🔋 Σε λειτουργία μπαταρίας"
                val htmlBody = """
                    <div style="font-family: Arial, sans-serif; background-color: #0b141d; color: #ffffff; padding: 20px; border-radius: 8px;">
                        <h2 style="color: #ff3344; margin-top: 0;">🚨 CyberShield: Ειδοποίηση Παραβίασης</h2>
                        <p style="color: #cfd8dc;">Εντοπίστηκε μη εξουσιοδοτημένη απόπειρα ξεκλειδώματος στη συσκευή σας.</p>
                        
                        <hr style="border: 1px solid #1f2d3d;" />
                        
                        <h3 style="color: #00d2ff;">📊 Τηλεμετρία Συσκευής</h3>
                        <ul style="line-height: 1.8; color: #eceff1;">
                            <li><b>Ώρα Συμβάντος:</b> ${telemetry.timestamp}</li>
                            <li><b>Συσκευή:</b> ${telemetry.deviceModel}</li>
                            <li><b>Έκδοση Λογισμικού:</b> ${telemetry.androidVersion}</li>
                            <li><b>Στάθμη Μπαταρίας:</b> ${telemetry.batteryPercent}% ($chargingText)</li>
                            <li><b>Κατάσταση Δικτύου:</b> ${telemetry.networkType}</li>
                            <li><b>Αποτυχημένες Προσπάθειες:</b> ${telemetry.failedAttempts}</li>
                            <li><b>Τοποθεσία GPS:</b> <a href="$mapsUrl" style="color: #00d2ff; text-decoration: underline;">$mapsUrl</a></li>
                        </ul>
                        
                        <hr style="border: 1px solid #1f2d3d;" />
                        
                        <h3 style="color: #00e676;">📁 Συνημμένα Πειστήρια</h3>
                        <p style="color: #cfd8dc;">Επισυνάφθηκαν <b>${filesToSend.size}</b> αρχεία πολυμέσων.</p>
                        
                        <p style="font-size: 12px; color: #78909c; margin-top: 30px;">
                            Το μήνυμα δημιουργήθηκε αυτόματα από την υπηρεσία προστασίας CyberShield.
                        </p>
                    </div>
                """.trimIndent()

                val service = getGmailService(senderEmail)
                val mimeMessage = createMimeMessage(
                    senderEmail = senderEmail,
                    targetEmail = targetEmail,
                    subject = "🚨 [CyberShield] Παραβίαση Συσκευής (${telemetry.deviceModel}) - ${telemetry.timestamp}",
                    htmlBodyText = htmlBody,
                    mediaFiles = filesToSend
                )

                val gmailMessage = createMessageWithEmail(mimeMessage)
                service.users().messages().send("me", gmailMessage).execute()

                AppLogger.log(context, "✅ [GMAIL] Η αναφορά τηλεμετρίας και τα ${filesToSend.size} πειστήρια στάλθηκαν επιτυχώς!")
            } catch (e: Exception) {
                AppLogger.log(context, "❌ [GMAIL ERROR] Σφάλμα αποστολής αναφοράς: ${e.message}")
            }
        }.start()
    }

    private fun createMimeMessage(
        senderEmail: String,
        targetEmail: String,
        subject: String,
        htmlBodyText: String,
        mediaFiles: List<File> = emptyList()
    ): MimeMessage {
        val props = Properties()
        val session = Session.getDefaultInstance(props, null)
        val email = MimeMessage(session).apply {
            setFrom(InternetAddress(senderEmail, "CyberShield Defense System"))
            addRecipient(JavaxMessage.RecipientType.TO, InternetAddress(targetEmail))
            setSubject(subject)
        }

        val multipart = MimeMultipart()

        val htmlPart = MimeBodyPart().apply {
            setContent(htmlBodyText, "text/html; charset=utf-8")
        }
        multipart.addBodyPart(htmlPart)

        for (file in mediaFiles) {
            if (file.exists() && file.length() > 0) {
                val filePart = MimeBodyPart().apply {
                    dataHandler = DataHandler(FileDataSource(file))
                    fileName = file.name
                }
                multipart.addBodyPart(filePart)
            }
        }

        email.setContent(multipart)
        return email
    }

    private fun createMessageWithEmail(emailContent: MimeMessage): Message {
        val buffer = ByteArrayOutputStream()
        emailContent.writeTo(buffer)
        val bytes = buffer.toByteArray()
        val encodedEmail = Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP)
        return Message().apply {
            raw = encodedEmail
        }
    }

    fun sendTestEmail(targetEmailOverride: String? = null, onResult: (Boolean, String?) -> Unit) {
        val prefs = SecurityPreferences(context)
        val senderEmail = prefs.senderEmail.trim()
        val targetEmail = if (!targetEmailOverride.isNullOrBlank()) targetEmailOverride.trim() else prefs.targetEmail.trim()

        if (senderEmail.isBlank() || targetEmail.isBlank()) {
            val err = "Missing email address"
            AppLogger.log(context, "⚠️ [GMAIL] Ping skipped: $err")
            mainHandler.post { onResult(false, err) }
            return
        }

        Thread {
            try {
                val service = getGmailService(senderEmail)
                val testHtml = "<h3 style='color:#00d2ff;'>🛡️ CyberShield Test Ping</h3><p>Η σύνδεση OAuth 2.0 με το Gmail λειτουργεί κανονικά!</p>"
                val mimeMessage = createMimeMessage(
                    senderEmail = senderEmail,
                    targetEmail = targetEmail,
                    subject = "🛡️ CyberShield: Test Ping OK (OAuth 2.0)",
                    htmlBodyText = testHtml
                )
                val gmailMessage = createMessageWithEmail(mimeMessage)
                service.users().messages().send("me", gmailMessage).execute()

                AppLogger.log(context, "✅ [GMAIL] Test ping επιτυχές!")
                mainHandler.post { onResult(true, null) }
            } catch (e: Exception) {
                AppLogger.log(context, "❌ [GMAIL ERROR] Test ping: ${e.message}")
                mainHandler.post { onResult(false, e.message) }
            }
        }.start()
    }

    fun sendTestEmail(onResult: (Boolean) -> Unit) {
        sendTestEmail(null) { success, _ -> onResult(success) }
    }
}
