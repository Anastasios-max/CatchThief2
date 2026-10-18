package com.wezdragon.catchthief

import android.app.admin.DevicePolicyManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class HelpActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_help)

        // Πίσω
        findViewById<TextView>(R.id.btnBackHelp).setOnClickListener { finish() }

        // Αντιγραφή ID
        val billingId = "CS-BILLING-ID-001"
        findViewById<TextView>(R.id.btnCopyBillingId).setOnClickListener {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Billing ID", billingId))
            Toast.makeText(this, "Το ID χρέωσης αντιγράφηκε!", Toast.LENGTH_SHORT).show()
        }

        // 1. Google Play Συνδρομές / Πληρωμές
        findViewById<TextView>(R.id.itemGooglePlayBilling).setOnClickListener {
            val url = "https://play.google.com/store/account/subscriptions"
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (e: Exception) {
                Toast.makeText(this, "Δεν βρέθηκε εφαρμογή περιήγησης", Toast.LENGTH_SHORT).show()
            }
        }

        // 2. DontKillMyApp / Ρυθμίσεις Μπαταρίας
        findViewById<TextView>(R.id.itemBatteryOptimization).setOnClickListener {
            val url = "https://dontkillmyapp.com/"
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (e: Exception) {
                Toast.makeText(this, "Δεν βρέθηκε εφαρμογή περιήγησης", Toast.LENGTH_SHORT).show()
            }
        }

        // 3. Ρυθμίσεις Οθόνης Κλειδώματος / Ασφάλειας
        findViewById<TextView>(R.id.itemLockScreenSettings).setOnClickListener {
            try {
                startActivity(Intent(DevicePolicyManager.ACTION_SET_NEW_PASSWORD))
            } catch (e: Exception) {
                try {
                    startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
                } catch (e2: Exception) {
                    startActivity(Intent(Settings.ACTION_SETTINGS))
                }
            }
        }

        // 4. Ρυθμίσεις Λογαριασμού Google (Συνδεδεμένες Εφαρμογές)
        findViewById<TextView>(R.id.itemGoogleAccountSettings).setOnClickListener {
            val url = "https://myaccount.google.com/connections?filters=3,4&hl=el"
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (e: Exception) {
                Toast.makeText(this, "Δεν βρέθηκε εφαρμογή περιήγησης", Toast.LENGTH_SHORT).show()
            }
        }

        // 5. Επικοινωνία μέσω Email
        findViewById<TextView>(R.id.itemContactSupport).setOnClickListener {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:wezdragon.security@gmail.com")
                putExtra(Intent.EXTRA_SUBJECT, "Υποστήριξη CyberShield [$billingId]")
            }
            try {
                startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(this, "Δεν βρέθηκε εφαρμογή email", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
