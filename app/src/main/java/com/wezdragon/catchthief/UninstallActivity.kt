package com.wezdragon.catchthief

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class UninstallActivity : AppCompatActivity() {

    private lateinit var prefs: SecurityPreferences

    private var reasonCheckBoxes: List<CheckBox> = emptyList()
    private var cbReason5: CheckBox? = null
    private var etUninstallFeedback: EditText? = null
    private var btnConfirmUninstall: Button? = null
    private var btnCancelUninstall: Button? = null

    private var uninstallLaunched = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = SecurityPreferences(this)

        setContentView(R.layout.activity_uninstall)
        bindViews()
        setupListeners()
        updateConfirmButtonState()
    }

    private fun bindViews() {
        val cb1 = findViewById<CheckBox>(R.id.cbReason1)
        val cb2 = findViewById<CheckBox>(R.id.cbReason2)
        val cb3 = findViewById<CheckBox>(R.id.cbReason3)
        val cb4 = findViewById<CheckBox>(R.id.cbReason4)
        val cb5 = findViewById<CheckBox>(R.id.cbReason5)

        cbReason5 = cb5
        reasonCheckBoxes = listOfNotNull(cb1, cb2, cb3, cb4, cb5)
        etUninstallFeedback = findViewById(R.id.etUninstallFeedback)
        btnConfirmUninstall = findViewById(R.id.btnConfirmUninstall)
        btnCancelUninstall = findViewById(R.id.btnCancelUninstall)
    }

    private fun setupListeners() {
        reasonCheckBoxes.forEach { checkBox ->
            checkBox.setOnCheckedChangeListener { _, _ ->
                etUninstallFeedback?.visibility =
                    if (cbReason5?.isChecked == true) View.VISIBLE else View.GONE
                updateConfirmButtonState()
            }
        }

        btnCancelUninstall?.setOnClickListener {
            resetAuthorizationFlag()
            finish()
        }

        btnConfirmUninstall?.setOnClickListener {
            showFinalConfirmationDialog()
        }
    }

    private fun updateConfirmButtonState() {
        val hasSelectedReason = reasonCheckBoxes.any { it.isChecked }
        btnConfirmUninstall?.apply {
            isEnabled = hasSelectedReason
            setTextColor(
                if (hasSelectedReason) Color.parseColor("#00E5FF")
                else Color.parseColor("#555555")
            )
        }
    }

    private fun showFinalConfirmationDialog() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.uninstall_btn_confirm))
            .setMessage(getString(R.string.uninstall_prompt))
            .setPositiveButton(getString(R.string.uninstall_btn_confirm)) { _, _ ->
                performSafeUninstall()
            }
            .setNegativeButton(getString(R.string.btn_cancel), null)
            .show()
    }

    private fun performSafeUninstall() {
        isAuthorizedUninstall = true
        uninstallLaunched = true
        prefs.isShieldActive = false

        stopRunningServices()
        removeDeviceAdminIfActive()

        try {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        } catch (_: Exception) {
            uninstallLaunched = false
            resetAuthorizationFlag()
            Toast.makeText(
                this,
                getString(R.string.desc_uninstall),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun removeDeviceAdminIfActive() {
        try {
            val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager ?: return
            val adminComponent = ComponentName(this, MyAdminReceiver::class.java)
            if (dpm.isAdminActive(adminComponent)) {
                dpm.removeActiveAdmin(adminComponent)
            }
        } catch (_: Exception) {
        }
    }

    private fun stopRunningServices() {
        try {
            stopService(Intent(this, SoundAlarmService::class.java))
        } catch (_: Exception) {
        }

        try {
            stopService(Intent(this, SecurityService::class.java))
        } catch (_: Exception) {
        }

        try {
            stopService(Intent(this, LocationTrackingService::class.java))
        } catch (_: Exception) {
        }
    }

    override fun onResume() {
        super.onResume()
        // Αν ο χρήστης επέστρεψε από τον installer χωρίς να ολοκληρωθεί η απεγκατάσταση,
        // επαναφέρουμε τη σημαία ώστε να μην μείνει μόνιμα ενεργή η εξαίρεση.
        if (uninstallLaunched) {
            uninstallLaunched = false
            resetAuthorizationFlag()
        }
    }

    override fun onDestroy() {
        if (!uninstallLaunched) {
            resetAuthorizationFlag()
        }
        super.onDestroy()
    }

    private fun resetAuthorizationFlag() {
        isAuthorizedUninstall = false
    }

    companion object {
        @Volatile
        var isAuthorizedUninstall: Boolean = false
    }
}