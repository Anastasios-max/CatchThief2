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

class HelpActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_help)

        findViewById<TextView>(R.id.btnBackHelp).setOnClickListener { finish() }

        val billingId = "CS-BILLING-ID-001"
        findViewById<TextView>(R.id.btnCopyBillingId).setOnClickListener {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Billing ID", billingId))
            Toast.makeText(this, getString(R.string.toast_billing_copied), Toast.LENGTH_SHORT).show()
        }

        // 1. Google Play Συνδρομές
        findViewById<TextView>(R.id.itemGooglePlayBilling).setOnClickListener {
            val url = "https://play.google.com/store/account/subscriptions"
            openExternalBrowser(url)
        }

        // 2. DontKillMyApp
        findViewById<TextView>(R.id.itemBatteryOptimization).setOnClickListener {
            val url = "https://dontkillmyapp.com/"
            openExternalBrowser(url)
        }

        // 3. Ρυθμίσεις Οθόνης Κλειδώματος
        findViewById<TextView>(R.id.itemLockScreenSettings).setOnClickListener {
            try {
                startActivity(Intent(DevicePolicyManager.ACTION_SET_NEW_PASSWORD))
            } catch (_: Exception) {
                try {
                    startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
                } catch (_: Exception) {
                    startActivity(Intent(Settings.ACTION_SETTINGS))
                }
            }
        }

        // 4. Ρυθμίσεις Λογαριασμού Google
        findViewById<TextView>(R.id.itemGoogleAccountSettings).setOnClickListener {
            val url = "https://myaccount.google.com/connections?filters=3,4&hl=el"
            openExternalBrowser(url)
        }

        // 5. Επικοινωνία μέσω Email
        findViewById<TextView>(R.id.itemContactSupport).setOnClickListener {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:wezdragon.security@gmail.com")
                putExtra(Intent.EXTRA_SUBJECT, getString(R.string.email_support_subject, billingId))
            }
            try {
                startActivity(intent)
            } catch (_: Exception) {
                Toast.makeText(this, getString(R.string.err_no_email_app), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun openExternalBrowser(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(this, getString(R.string.err_no_browser_app), Toast.LENGTH_SHORT).show()
        }
    }
}
