package com.wezdragon.catchthief

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.provider.Settings
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat

class ExperimentalActivity : AppCompatActivity() {

    private lateinit var btnBack: ImageView
    private lateinit var switchBlockPower: SwitchCompat
    private lateinit var switchBlockNotifications: SwitchCompat
    private lateinit var prefs: SharedPreferences

    companion object {
        private const val PREFS_NAME = "CyberShieldSettings"
        const val KEY_BLOCK_POWER = "exp_block_power"
        const val KEY_BLOCK_NOTIFICATIONS = "exp_block_notifications"
    }

    override fun attachBaseContext(newBase: Context) {
        // Εφαρμόζει δυναμικά την επιλεγμένη γλώσσα στο Activity και στο Layout XML
        super.attachBaseContext(LocaleHelper.onAttach(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_experimental)

        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        btnBack = findViewById(R.id.btnBack)
        switchBlockPower = findViewById(R.id.switchBlockPower)
        switchBlockNotifications = findViewById(R.id.switchBlockNotifications)

        btnBack.setOnClickListener {
            finish()
        }

        // Φόρτωση προηγούμενων επιλογών
        switchBlockPower.isChecked = prefs.getBoolean(KEY_BLOCK_POWER, false)
        switchBlockNotifications.isChecked = prefs.getBoolean(KEY_BLOCK_NOTIFICATIONS, false)

        // 1. Αποτροπή Τερματισμού (Power Menu)
        switchBlockPower.setOnClickListener {
            val targetState = switchBlockPower.isChecked
            if (targetState) {
                if (!isAccessibilityServiceEnabled()) {
                    switchBlockPower.isChecked = false
                    showAccessibilityPromptDialog()
                } else {
                    prefs.edit().putBoolean(KEY_BLOCK_POWER, true).apply()
                }
            } else {
                switchBlockPower.isChecked = true
                requestBiometricAuth {
                    switchBlockPower.isChecked = false
                    prefs.edit().putBoolean(KEY_BLOCK_POWER, false).apply()
                    Toast.makeText(this, getString(R.string.msg_protection_disabled), Toast.LENGTH_SHORT).show()
                }
            }
        }

        // 2. Μπλοκάρισμα Quick Settings / Notifications
        switchBlockNotifications.setOnClickListener {
            val targetState = switchBlockNotifications.isChecked
            if (targetState) {
                if (!isAccessibilityServiceEnabled()) {
                    switchBlockNotifications.isChecked = false
                    showAccessibilityPromptDialog()
                } else {
                    prefs.edit().putBoolean(KEY_BLOCK_NOTIFICATIONS, true).apply()
                }
            } else {
                switchBlockNotifications.isChecked = true
                requestBiometricAuth {
                    switchBlockNotifications.isChecked = false
                    prefs.edit().putBoolean(KEY_BLOCK_NOTIFICATIONS, false).apply()
                    Toast.makeText(this, getString(R.string.msg_blocking_disabled), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (!isAccessibilityServiceEnabled()) {
            if (switchBlockPower.isChecked) switchBlockPower.isChecked = false
            if (switchBlockNotifications.isChecked) switchBlockNotifications.isChecked = false
            prefs.edit()
                .putBoolean(KEY_BLOCK_POWER, false)
                .putBoolean(KEY_BLOCK_NOTIFICATIONS, false)
                .apply()
        }
    }

    private fun requestBiometricAuth(onSuccessAction: () -> Unit) {
        val bioManager = BiometricsManager(
            context = this,
            onSuccess = {
                runOnUiThread {
                    onSuccessAction()
                }
            },
            onError = { _, errString ->
                runOnUiThread {
                    Toast.makeText(
                        this,
                        getString(R.string.msg_auth_failed, errString),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
        bioManager.authenticate(this)
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expectedServiceName = "$packageName/${WezAccessibilityService::class.java.canonicalName}"
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        return enabledServices.contains(expectedServiceName) || enabledServices.contains(packageName)
    }

    private fun showAccessibilityPromptDialog() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.dialog_accessibility_title))
            .setMessage(getString(R.string.dialog_accessibility_desc))
            .setPositiveButton(getString(R.string.btn_goto_settings)) { _, _ ->
                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                startActivity(intent)
            }
            .setNegativeButton(getString(R.string.btn_cancel), null)
            .show()
    }
}