package com.wezdragon.catchthief

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.TextView

class AboutActivity : BaseActivity() {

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

        // 2. Κοινοποίηση εφαρμογής (δυναμικό κείμενο από strings.xml)
        findViewById<TextView>(R.id.itemShareApp).setOnClickListener {
            val shareText = getString(R.string.share_text, packageName)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name))
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            startActivity(Intent.createChooser(shareIntent, getString(R.string.share_via)))
        }

        // 3. Επίσημη Ιστοσελίδα
        findViewById<TextView>(R.id.itemWebsite).setOnClickListener {
            val url = "https://anastasios-max.github.io/security-legal/#"
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }

        // 4. Όροι Χρήσης
        findViewById<TextView>(R.id.itemTerms).setOnClickListener {
            val termsUrl = "https://anastasios-max.github.io/security-legal/terms_use.html"
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(termsUrl)))
        }

        // 5. Πολιτική Απορρήτου
        findViewById<TextView>(R.id.itemPrivacy).setOnClickListener {
            val privacyUrl = "https://anastasios-max.github.io/security-legal/privacy_policy.html"
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(privacyUrl)))
        }

        // 6. Βιβλιοθήκες Ανοιχτού Κώδικα
        findViewById<TextView>(R.id.itemLicenses).setOnClickListener {
            val intent = Intent(this, OpenSourceActivity::class.java)
            startActivity(intent)
        }
    }
}
