package com.wezdragon.catchthief

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity

class AboutActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_about)

        findViewById<ImageView>(R.id.btnBackAbout).setOnClickListener {
            finish()
        }

        findViewById<View>(R.id.rowRateApp).setOnClickListener {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")))
            } catch (e: Exception) {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName")))
            }
        }

        findViewById<View>(R.id.rowShareApp).setOnClickListener {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "CyberShield Security")
                putExtra(Intent.EXTRA_TEXT, "Προστάτεψε τη συσκευή σου από κλοπή με το CyberShield: https://play.google.com/store/apps/details?id=$packageName")
            }
            startActivity(Intent.createChooser(shareIntent, "Κοινοποίηση μέσω"))
        }

        // Κεντρική Ιστοσελίδα -> Browser
        findViewById<View>(R.id.rowWebsite).setOnClickListener {
            openInBrowser("https://anastasios-max.github.io/security-legal/")
        }

        // Όροι Χρήσης -> Browser
        findViewById<View>(R.id.rowTerms).setOnClickListener {
            openInBrowser("https://anastasios-max.github.io/security-legal/terms_use.html")
        }

        // Πολιτική Απορρήτου -> Browser
        findViewById<View>(R.id.rowPrivacy).setOnClickListener {
            openInBrowser("https://anastasios-max.github.io/security-legal/privacy_policy.html")
        }

        // Βιβλιοθήκες ανοιχτού κώδικα
        findViewById<View>(R.id.rowLicenses).setOnClickListener {
            showOpenSourceLicensesDialog()
        }
    }

    private fun openInBrowser(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        startActivity(intent)
    }

    private fun showOpenSourceLicensesDialog() {
        val libraries = arrayOf(
            "AndroidX Core KTX (Google) - Apache 2.0",
            "AndroidX AppCompat (Google) - Apache 2.0",
            "Material Components for Android (Google) - Apache 2.0",
            "AndroidX Preference KTX (Google) - Apache 2.0",
            "AndroidX Work Runtime KTX (Google) - Apache 2.0",
            "AndroidX Biometric (Google) - Apache 2.0",
            "Android Mail / Activation (Sun/Oracle) - CDDL 1.1 / GPL v2"
        )

        AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("Βιβλιοθήκες ανοιχτού κώδικα")
            .setItems(libraries) { _, which ->
                val urls = arrayOf(
                    "https://developer.android.com/jetpack/androidx/releases/core",
                    "https://developer.android.com/jetpack/androidx/releases/appcompat",
                    "https://material.io/develop/android/docs/getting-started",
                    "https://developer.android.com/jetpack/androidx/releases/preference",
                    "https://developer.android.com/jetpack/androidx/releases/work",
                    "https://developer.android.com/jetpack/androidx/releases/biometric",
                    "https://javaee.github.io/javamail/"
                )
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(urls[which])))
            }
            .setPositiveButton("Κλείσιμο", null)
            .show()
    }
}