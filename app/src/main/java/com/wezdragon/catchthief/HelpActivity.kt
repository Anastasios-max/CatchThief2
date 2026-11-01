package com.wezdragon.catchthief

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

    private val SUPPORT_EMAIL = "wezdragon.security@gmail.com"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_help)

        // 1. Κουμπί Επιστροφής
        try {
            findViewById<TextView>(R.id.btnBackHelp)?.setOnClickListener { finish() }
        } catch (_: Exception) {}

        // 2. Αντιγραφή ID / Support Contact
        try {
            findViewById<TextView>(R.id.btnCopyBillingId)?.setOnClickListener {
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("Support Contact", SUPPORT_EMAIL)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(this, getString(R.string.toast_billing_copied), Toast.LENGTH_SHORT).show()
            }
        } catch (_: Exception) {}

        // 3. Google Play Συνδρομές (itemGooglePlayBilling) -> Άνοιγμα συνδρομών Google Play στο Store
        try {
            findViewById<TextView>(R.id.itemGooglePlayBilling)?.setOnClickListener {
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/account/subscriptions"))
                    startActivity(intent)
                } catch (e: Exception) {
                    Toast.makeText(this, "Δεν ήταν δυνατό το άνοιγμα των συνδρομών", Toast.LENGTH_SHORT).show()
                }
            }
        } catch (_: Exception) {}

        // 4. Ρυθμίσεις Μπαταρίας (itemBatteryOptimization)
        try {
            findViewById<TextView>(R.id.itemBatteryOptimization)?.setOnClickListener {
                val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                startActivity(intent)
            }
        } catch (_: Exception) {}

        // 5. Ρυθμίσεις Ασφάλειας / Lock Screen (itemLockScreenSettings)
        try {
            findViewById<TextView>(R.id.itemLockScreenSettings)?.setOnClickListener {
                val intent = Intent(Settings.ACTION_SECURITY_SETTINGS)
                startActivity(intent)
            }
        } catch (_: Exception) {}

        // 6. Λογαριασμός Google / Google Account Settings (itemGoogleAccountSettings)
        try {
            findViewById<TextView>(R.id.itemGoogleAccountSettings)?.setOnClickListener {
                val intent = Intent(Settings.ACTION_SYNC_SETTINGS)
                startActivity(intent)
            }
        } catch (_: Exception) {}

        // 7. Επικοινωνία / Contact & Support (itemContactSupport)
        try {
            findViewById<TextView>(R.id.itemContactSupport)?.setOnClickListener {
                val subjectText = getString(R.string.email_support_subject, getString(R.string.app_name))
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:$SUPPORT_EMAIL")
                    putExtra(Intent.EXTRA_EMAIL, arrayOf(SUPPORT_EMAIL))
                    putExtra(Intent.EXTRA_SUBJECT, subjectText)
                }
                startActivity(intent)
            }
        } catch (_: Exception) {
            Toast.makeText(this, getString(R.string.err_no_email_app), Toast.LENGTH_SHORT).show()
        }
    }
}
