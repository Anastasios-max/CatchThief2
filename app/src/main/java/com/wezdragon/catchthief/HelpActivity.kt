package com.wezdragon.catchthief

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class HelpActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_help)

        // 1. Κουμπί επιστροφής
        findViewById<ImageView>(R.id.btnBackHelp).setOnClickListener {
            finish()
        }

        // 2. Βοήθεια Πληρωμών Google Play
        findViewById<Button>(R.id.btnPaymentHelp).setOnClickListener {
            val url = "https://support.google.com/googleplay/topic/3364260"
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }

        // 3. DontKillMyApp
        findViewById<Button>(R.id.btnDontKillMyApp).setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://dontkillmyapp.com")))
        }

        // 4. Ρυθμίσεις Κλειδώματος Οθόνης
        findViewById<Button>(R.id.btnOpenLockSettings).setOnClickListener {
            try {
                startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
            } catch (e: Exception) {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            }
        }

        // 5. Ρυθμίσεις Λογαριασμού Google
        findViewById<Button>(R.id.btnRevokeGoogle).setOnClickListener {
            val url = "https://myaccount.google.com/permissions"
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }

        // 6. Αποστολή Email Υποστήριξης
        findViewById<Button>(R.id.btnContactSupport).setOnClickListener {
            val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:wezdragon.security@gmail.com")
                putExtra(Intent.EXTRA_SUBJECT, "Υποστήριξη CyberShield")
            }
            try {
                startActivity(emailIntent)
            } catch (e: Exception) {
                Toast.makeText(this, "Δεν βρέθηκε εφαρμογή email", Toast.LENGTH_SHORT).show()
            }
        }

        // 7. Αντιγραφή ID Χρέωσης
        val tvBillingId = findViewById<TextView>(R.id.tvBillingId)
        findViewById<Button>(R.id.btnCopyBillingId).setOnClickListener {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("Billing ID", tvBillingId.text)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(this, "Αντιγράφηκε στο πρόχειρο!", Toast.LENGTH_SHORT).show()
        }
    }
}
