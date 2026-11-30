package com.wezdragon.catchthief

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Toast

class HelpActivity : BaseActivity() {

    companion object {
        private const val SUPPORT_EMAIL = "wezdragon.security@gmail.com"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_help)

        // 1. Κουμπί Επιστροφής
        findViewById<View>(R.id.btnBackHelp)?.setOnClickListener {
            finish()
        }

        // 2. Αντιγραφή ID / Support Contact
        findViewById<View>(R.id.btnCopyBillingId)?.setOnClickListener {
            try {
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                val clip = ClipData.newPlainText("Support Contact", SUPPORT_EMAIL)
                clipboard?.setPrimaryClip(clip)
                Toast.makeText(this, getString(R.string.toast_billing_copied), Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
            }
        }

        // 3. Google Play Συνδρομές
        findViewById<View>(R.id.itemGooglePlayBilling)?.setOnClickListener {
            try {
                val intent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/account/subscriptions")
                )
                startActivity(intent)
            } catch (_: Exception) {
                Toast.makeText(
                    this,
                    "Δεν ήταν δυνατό το άνοιγμα των συνδρομών",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        // 4. Ρυθμίσεις Μπαταρίας
        findViewById<View>(R.id.itemBatteryOptimization)?.setOnClickListener {
            openSettingsWithFallback(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        }

        // 5. Ρυθμίσεις Ασφάλειας / Lock Screen
        findViewById<View>(R.id.itemLockScreenSettings)?.setOnClickListener {
            openSettingsWithFallback(Settings.ACTION_SECURITY_SETTINGS)
        }

        // 6. Λογαριασμός Google / Sync Settings
        findViewById<View>(R.id.itemGoogleAccountSettings)?.setOnClickListener {
            openSettingsWithFallback(Settings.ACTION_SYNC_SETTINGS)
        }

        // 7. Επικοινωνία / Contact & Support
        findViewById<View>(R.id.itemContactSupport)?.setOnClickListener {
            try {
                val subjectText = getString(
                    R.string.email_support_subject,
                    getString(R.string.app_name)
                )
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:$SUPPORT_EMAIL")
                    putExtra(Intent.EXTRA_EMAIL, arrayOf(SUPPORT_EMAIL))
                    putExtra(Intent.EXTRA_SUBJECT, subjectText)
                }
                startActivity(intent)
            } catch (_: Exception) {
                Toast.makeText(this, getString(R.string.err_no_email_app), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun openSettingsWithFallback(primaryAction: String) {
        try {
            startActivity(Intent(primaryAction))
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (_: Exception) {
            }
        }
    }
}