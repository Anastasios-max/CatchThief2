package com.wezdragon.catchthief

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

        fun findId(name: String): Int =
            resources.getIdentifier(name, "id", packageName)

        findViewById<ImageView>(findId("btnBackAbout"))?.setOnClickListener {
            finish()
        }

        findViewById<View>(findId("rowRateApp"))?.setOnClickListener {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")))
            } catch (e: Exception) {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName")))
            }
        }

        findViewById<View>(findId("rowShareApp"))?.setOnClickListener {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name))
                putExtra(Intent.EXTRA_TEXT, "CyberShield PRO: https://play.google.com/store/apps/details?id=$packageName")
            }
            startActivity(Intent.createChooser(shareIntent, "Share via"))
        }

        findViewById<View>(findId("rowWebsite"))?.setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://google.com")))
        }

        findViewById<View>(findId("rowTerms"))?.setOnClickListener {
            // Ενέργεια Όρων Χρήσης
        }

        findViewById<View>(findId("rowPrivacy"))?.setOnClickListener {
            // Ενέργεια Πολιτικής Απορρήτου
        }

        findViewById<View>(findId("rowLicenses"))?.setOnClickListener {
            // Ενέργεια Αδειών
        }
    }
}
