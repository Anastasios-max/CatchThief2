package com.wezdragon.catchthief

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast

class AboutActivity : BaseActivity() {

    private lateinit var prefs: SecurityPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = SecurityPreferences(this)
        setContentView(R.layout.activity_about)

        bindBackButton()
        populateInfo()
        bindActions()
    }

    private fun bindBackButton() {
        findViewById<View>(R.id.btnBackAbout)?.setOnClickListener {
            finish()
        }
    }

    private fun populateInfo() {
        val versionName = getAppVersionName()
        findViewById<TextView>(R.id.tvAboutVersion)?.text =
            getStringOrFallback(R.string.about_version_format, "Version %1\$s", versionName)

        val userName = prefs.userName?.trim().orEmpty()
        findViewById<TextView>(R.id.tvAboutOperator)?.apply {
            if (userName.isNotEmpty()) {
                visibility = View.VISIBLE
                text = getStringOrFallback(
                    R.string.about_operator_format,
                    "Operator: %1\$s",
                    userName
                )
            } else {
                visibility = View.GONE
            }
        }

        val shieldStateLabel = if (prefs.isShieldActive) {
            getStringOrFallback(R.string.status_shield_active, "Active")
        } else {
            getStringOrFallback(R.string.status_shield_standby, "Standby")
        }

        val fearLabel = prefs.userFear?.takeIf { it.isNotBlank() }
            ?: getStringOrFallback(R.string.about_mode_default, "Standard")

        findViewById<TextView>(R.id.tvAboutRuntimeSummary)?.text =
            getStringOrFallback(
                R.string.about_runtime_summary_format,
                "Shield: %1\$s  •  Profile: %2\$s",
                shieldStateLabel,
                fearLabel
            )
    }

    private fun bindActions() {
        findViewById<View>(R.id.btnAboutPrivacyPolicy)?.setOnClickListener {
            openUrlSafely("https://play.google.com/store/apps/details?id=$packageName")
        }

        findViewById<View>(R.id.btnAboutShareApp)?.setOnClickListener {
            shareAppSafely()
        }
    }

    private fun openUrlSafely(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(
                this,
                getStringOrFallback(R.string.err_open_link, "Unable to open link."),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun shareAppSafely() {
        try {
            val appName = getString(R.string.app_name)
            val shareText = getStringOrFallback(
                R.string.about_share_text_format,
                "%1\$s — Android device security & anti-theft protection.",
                appName
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, appName)
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            startActivity(Intent.createChooser(intent, appName))
        } catch (_: Exception) {
            Toast.makeText(
                this,
                getStringOrFallback(R.string.err_share_app, "Unable to share app."),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun getAppVersionName(): String {
        return try {
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0)
            }
            packageInfo.versionName ?: "1.0"
        } catch (_: Exception) {
            "1.0"
        }
    }

    private fun getStringOrFallback(resId: Int, fallback: String, vararg args: Any): String {
        return try {
            val raw = getString(resId)
            if (args.isEmpty()) raw else String.format(raw, *args)
        } catch (_: Exception) {
            if (args.isEmpty()) fallback else String.format(fallback, *args)
        }
    }
}