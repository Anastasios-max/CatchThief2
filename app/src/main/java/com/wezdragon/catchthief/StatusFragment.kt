package com.wezdragon.catchthief

import android.app.AlertDialog
import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.ColorStateList
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.widget.SwitchCompat
import androidx.fragment.app.Fragment

class StatusFragment : Fragment() {

    private lateinit var dpm: DevicePolicyManager
    private lateinit var adminComponent: ComponentName
    private lateinit var prefs: SecurityPreferences

    private var tvProtectionStatus: TextView? = null
    private var switchProtectionState: SwitchCompat? = null
    private var btnHelp: Button? = null
    private var btnAbout: Button? = null
    private var btnUninstallShield: Button? = null

    private var isUpdatingUI = false

    private val COLOR_CYBER_GREEN = Color.parseColor("#00FF66")
    private val COLOR_CYBER_BLUE = Color.parseColor("#00D2FF")
    private val COLOR_ALERT_RED = Color.parseColor("#BC171C")
    private val COLOR_CYBER_CYAN = Color.parseColor("#6CE5D9")
    private val COLOR_CYAN_TRACK = Color.parseColor("#406CE5D9")

    private val accessibilityStatusReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            updateProtectionStatus()
        }
    }

    private val adminLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        updateProtectionStatus()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val root = inflater.inflate(R.layout.fragment_status, container, false)
        prefs = SecurityPreferences(requireContext())

        dpm = requireContext().getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        adminComponent = ComponentName(requireContext(), MyAdminReceiver::class.java)

        tvProtectionStatus = root.findViewById(R.id.tvProtectionStatus)
        switchProtectionState = root.findViewById(R.id.switchProtectionState)
        btnHelp = root.findViewById(R.id.btnHelp)
        btnAbout = root.findViewById(R.id.btnAbout)
        btnUninstallShield = root.findViewById(R.id.btnUninstallShield)

        switchProtectionState?.thumbTintList = ColorStateList.valueOf(COLOR_CYBER_CYAN)
        switchProtectionState?.trackTintList = ColorStateList.valueOf(COLOR_CYAN_TRACK)

        switchProtectionState?.setOnClickListener {
            if (isUpdatingUI) return@setOnClickListener
            val isAdmin = dpm.isAdminActive(adminComponent)
            val isA11y = isAccessibilityServiceEnabled()

            if (!isAdmin) {
                switchProtectionState?.isChecked = false
                requestDeviceAdmin()
            } else if (!isA11y) {
                switchProtectionState?.isChecked = true
                promptAccessibilityActivation()
            } else {
                isUpdatingUI = true
                switchProtectionState?.isChecked = false
                tvProtectionStatus?.text = "Ανενεργό (Disabled)"
                tvProtectionStatus?.setTextColor(COLOR_ALERT_RED)
                tvProtectionStatus?.setShadowLayer(10f, 0f, 0f, COLOR_ALERT_RED)
                prefs.isProtectionEnabled = false
                isUpdatingUI = false

                try { dpm.removeActiveAdmin(adminComponent) } catch (_: Exception) {}
                Handler(Looper.getMainLooper()).postDelayed({ updateProtectionStatus() }, 300)
            }
        }

        btnHelp?.setOnClickListener { openHelpSection() }
        btnAbout?.setOnClickListener { openAboutSection() }
        btnUninstallShield?.setOnClickListener { showUninstallRoutine() }

        val filter = IntentFilter("com.wezdragon.catchthief.ACCESSIBILITY_STATE_CHANGED")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requireContext().registerReceiver(accessibilityStatusReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            requireContext().registerReceiver(accessibilityStatusReceiver, filter)
        }

        updateProtectionStatus()
        return root
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        return try {
            val expectedServiceName = "${requireContext().packageName}/${CyberAccessibilityService::class.java.canonicalName}"
            val enabledServices = Settings.Secure.getString(
                requireContext().contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false

            enabledServices.contains(expectedServiceName) || enabledServices.contains(requireContext().packageName)
        } catch (_: Exception) {
            false
        }
    }

    private fun promptAccessibilityActivation() {
        AlertDialog.Builder(requireContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("Ενεργοποίηση CyberShield")
            .setMessage("Ενεργοποιήστε την υπηρεσία στην Προσβασιμότητα για πλήρη προστασία.")
            .setPositiveButton("Ρυθμίσεις") { _, _ -> startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
            .setNegativeButton("Ακύρωση", null)
            .show()
    }

    private fun openHelpSection() {
        AlertDialog.Builder(requireContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("🛡️ CyberShield • Οδηγός Χρήσης")
            .setMessage("1. Όριο αποτυχημένων προσπαθειών\n2. Άμεση ειδοποίηση & φωτογραφίες\n3. Προστασία Power Menu & Status Bar")
            .setPositiveButton("Κατάλαβα", null)
            .show()
    }

    private fun openAboutSection() {
        AlertDialog.Builder(requireContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("🛡️ CyberShield Pro")
            .setMessage("Έκδοση: 2.4.0 (God Hybrid Build)\nΑνάπτυξη: WezDragon Security Systems")
            .setPositiveButton("Κλείσιμο", null)
            .show()
    }

    private fun requestDeviceAdmin() {
        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
            putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Ενεργοποίηση διαχειριστή συσκευής για προστασία.")
        }
        adminLauncher.launch(intent)
    }

    private fun showUninstallRoutine() {
        AlertDialog.Builder(requireContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("Ασφαλής Απεγκατάσταση")
            .setMessage("Για να αφαιρεθεί η εφαρμογή, θα απενεργοποιηθούν πρώτα τα δικαιώματα διαχειριστή συσκευής. Θέλετε να συνεχίσετε;")
            .setPositiveButton("Απεγκατάσταση") { _, _ ->
                try {
                    if (dpm.isAdminActive(adminComponent)) {
                        dpm.removeActiveAdmin(adminComponent)
                    }
                } catch (_: Exception) {}
                val uninstallIntent = Intent(Intent.ACTION_DELETE).apply {
                    data = Uri.parse("package:${requireContext().packageName}")
                }
                startActivity(uninstallIntent)
            }
            .setNegativeButton("Άκυρο", null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        updateProtectionStatus()
    }

    private fun updateProtectionStatus() {
        val targetStatus = tvProtectionStatus ?: return
        val targetSwitch = switchProtectionState ?: return

        isUpdatingUI = true
        val isAdmin = dpm.isAdminActive(adminComponent)
        val isA11y = isAccessibilityServiceEnabled()

        targetSwitch.isChecked = isAdmin
        prefs.isProtectionEnabled = isAdmin

        if (isAdmin && isA11y) {
            targetStatus.text = "Πλήρως Ενεργό (Active)"
            targetStatus.setTextColor(COLOR_CYBER_GREEN)
            targetStatus.setShadowLayer(10f, 0f, 0f, COLOR_CYBER_GREEN)
            targetSwitch.thumbTintList = ColorStateList.valueOf(COLOR_CYBER_GREEN)
        } else if (isAdmin) {
            targetStatus.text = "Ενεργό (Μερική Προστασία)"
            targetStatus.setTextColor(COLOR_CYBER_BLUE)
            targetStatus.setShadowLayer(10f, 0f, 0f, COLOR_CYBER_BLUE)
            targetSwitch.thumbTintList = ColorStateList.valueOf(COLOR_CYBER_CYAN)
        } else {
            targetStatus.text = "Ανενεργό (Disabled)"
            targetStatus.setTextColor(COLOR_ALERT_RED)
            targetStatus.setShadowLayer(10f, 0f, 0f, COLOR_ALERT_RED)
            targetSwitch.thumbTintList = ColorStateList.valueOf(COLOR_ALERT_RED)
        }
        isUpdatingUI = false
    }

    override fun onDestroyView() {
        try {
            requireContext().unregisterReceiver(accessibilityStatusReceiver)
        } catch (_: Exception) {}
        super.onDestroyView()
        tvProtectionStatus = null
        switchProtectionState = null
        btnHelp = null
        btnAbout = null
        btnUninstallShield = null
    }
}
