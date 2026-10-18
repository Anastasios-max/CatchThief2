package com.wezdragon.catchthief

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class AboutActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_about)

        findViewById<TextView>(R.id.btnBackAbout).setOnClickListener { finish() }

        // 1. Αξιολόγηση στο Google Play
        findViewById<TextView>(R.id.itemRateApp).setOnClickListener {
            val appPackageName = packageName
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$appPackageName")))
            } catch (e: Exception) {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$appPackageName")))
            }
        }

        // 2. Κοινοποίηση εφαρμογής
        findViewById<TextView>(R.id.itemShareApp).setOnClickListener {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "CyberShield Security")
                putExtra(Intent.EXTRA_TEXT, "Προστάτεψε τη συσκευή σου με το CyberShield: https://play.google.com/store/apps/details?id=$packageName")
            }
            startActivity(Intent.createChooser(shareIntent, "Κοινοποίηση μέσω"))
        }

        // 3. Επίσημη Ιστοσελίδα
        findViewById<TextView>(R.id.itemWebsite).setOnClickListener {
            val url = "https://anastasios-max.github.io/security-legal/#"
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }

        // 4. Όροι Χρήσης
        findViewById<TextView>(R.id.itemTerms).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Όροι Χρήσης")
                .setMessage("Η εφαρμογή CyberShield παρέχει υπηρεσίες προστασίας συσκευής. Η χρήση της υπόκειται στην τήρηση των κανόνων ασφαλείας του λειτουργικού συστήματος Android.")
                .setPositiveButton("ΕΝΤΑΞΕΙ", null)
                .show()
        }

        // 5. Πολιτική Απορρήτου
        findViewById<TextView>(R.id.itemPrivacy).setOnClickListener {
            val privacyUrl = "https://anastasios-max.github.io/security-legal/#"
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(privacyUrl)))
        }

        // 6. Βιβλιοθήκες Ανοιχτού Κώδικα
        findViewById<TextView>(R.id.itemLicenses).setOnClickListener {
            val licensesText = """
                • AndroidX Jetpack Components (Apache 2.0)
                • Kotlin Coroutines (Apache 2.0)
                • Google Material Components (Apache 2.0)
            """.trimIndent()

            AlertDialog.Builder(this)
                .setTitle("Βιβλιοθήκες Ανοιχτού Κώδικα")
                .setMessage(licensesText)
                .setPositiveButton("ΚΛΕΙΣΙΜΟ", null)
                .show()
        }
    }
}