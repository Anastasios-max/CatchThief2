package com.wezdragon.catchthief

import android.content.Context
import android.util.Log
import androidx.preference.PreferenceManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.io.File
import java.util.Properties
import javax.activation.DataHandler
import javax.activation.FileDataSource
import javax.mail.*
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeBodyPart
import javax.mail.internet.MimeMessage
import javax.mail.internet.MimeMultipart

class EmailSenderWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    private val TAG = "CyberShield_Mailer"

    override fun doWork(): Result {
        val prefs = PreferenceManager.getDefaultSharedPreferences(applicationContext)
        val targetEmail = prefs.getString("delivery_email_address", "") ?: ""

        if (targetEmail.isEmpty()) {
            Log.e(TAG, "Δεν έχει οριστεί διεύθυνση email παραλήπτη!")
            return Result.failure()
        }

        // Στοιχεία αποστολέα
        val senderEmail = "westdragon.security@gmail.com"
        val senderPassword = "app_password_here" // Εδώ μπαίνει ο κωδικός εφαρμογής (App Password)

        val props = Properties().apply {
            put("mail.smtp.auth", "true")
            put("mail.smtp.starttls.enable", "true")
            put("mail.smtp.host", "smtp.gmail.com")
            put("mail.smtp.port", "587")
        }

        val session = Session.getInstance(props, object : Authenticator() {
            override fun getPasswordAuthentication(): PasswordAuthentication {
                return PasswordAuthentication(senderEmail, senderPassword)
            }
        })

        try {
            val message = MimeMessage(session).apply {
                setFrom(InternetAddress(senderEmail))
                setRecipients(Message.RecipientType.TO, InternetAddress.parse(targetEmail))
                subject = "[CyberShield] Πειστήρια Παραβίασης Συσκευής!"
            }

            val multipart = MimeMultipart()

            // Κείμενο μηνύματος
            val textBodyPart = MimeBodyPart().apply {
                setText("Εντοπίστηκε μη εξουσιοδοτημένη πρόσβαση στη συσκευή σας.\nΣυνημμένα θα βρείτε τα αυτόματα πειστήρια (φωτογραφίες, βίντεο, ήχο).")
            }
            multipart.addBodyPart(textBodyPart)

            // Επισύναψη αρχείων από τον φάκελο evidence
            val evidenceDir = applicationContext.getExternalFilesDir("evidence")
            if (evidenceDir != null && evidenceDir.exists()) {
                val files = evidenceDir.listFiles()
                if (files != null) {
                    for (file in files) {
                        if (file.isFile) {
                            val fileBodyPart = MimeBodyPart().apply {
                                dataHandler = DataHandler(FileDataSource(file))
                                fileName = file.name
                            }
                            multipart.addBodyPart(fileBodyPart)
                        }
                    }
                }
            }

            message.setContent(multipart)
            Transport.send(message)
            Log.d(TAG, "Το email στάλθηκε επιτυχώς με τα πειστήρια!")

            return Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα αποστολής email: ${e.message}")
            return Result.retry()
        }
    }
}
