package com.wezdragon.catchthief

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment

class StatusFragment : Fragment() {

    private lateinit var dpm: DevicePolicyManager
    private lateinit var adminComponent: ComponentName
    private var tvStatus: TextView? = null
    private var btnToggleAdmin: View? = null
    private var btnHelp: View? = null
    private var btnUninstall: View? = null

    private val adminLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        updateAdminStatus()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_status, container, false)

        dpm = requireContext().getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val adminClass = try {
            Class.forName("com.wezdragon.catchthief.receiver.DeviceAdminReceiver")
        } catch (_: Exception) {
            Class.forName("com.wezdragon.catchthief.DeviceAdminReceiver")
        }
        adminComponent = ComponentName(requireContext(), adminClass)

        // Ευέλικτη εύρεση IDs
        tvStatus = view.findViewById(resources.getIdentifier("tvStatus", "id", requireContext().packageName))
            ?: view.findViewById(resources.getIdentifier("statusText", "id", requireContext().packageName))
            ?: view.findViewById(resources.getIdentifier("tv_status", "id", requireContext().packageName))

        btnToggleAdmin = view.findViewById(resources.getIdentifier("btnToggleAdmin", "id", requireContext().packageName))
            ?: view.findViewById(resources.getIdentifier("switchProtection", "id", requireContext().packageName))
            ?: view.findViewById(resources.getIdentifier("btn_toggle_admin", "id", requireContext().packageName))

        btnHelp = view.findViewById(resources.getIdentifier("btnHelp", "id", requireContext().packageName))
            ?: view.findViewById(resources.getIdentifier("btn_help", "id", requireContext().packageName))

        btnUninstall = view.findViewById(resources.getIdentifier("btnUninstallApp", "id", requireContext().packageName))
            ?: view.findViewById(resources.getIdentifier("btnUninstall", "id", requireContext().packageName))
            ?: view.findViewById(resources.getIdentifier("btn_uninstall", "id", requireContext().packageName))

        btnToggleAdmin?.setOnClickListener {
            if (dpm.isAdminActive(adminComponent)) {
                dpm.removeActiveAdmin(adminComponent)
                updateAdminStatus()
            } else {
                val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                    putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
                    putExtra(
                        DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                        getString(R.string.admin_explanation)
                    )
                }
                adminLauncher.launch(intent)
            }
        }

        btnHelp?.setOnClickListener {
            try {
                startActivity(Intent(requireContext(), Class.forName("com.wezdragon.catchthief.HelpActivity")))
            } catch (_: Exception) {}
        }

        btnUninstall?.setOnClickListener {
            if (dpm.isAdminActive(adminComponent)) {
                dpm.removeActiveAdmin(adminComponent)
            }
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.parse("package:${requireContext().packageName}")
            }
            startActivity(intent)
        }

        updateAdminStatus()
        return view
    }

    override fun onResume() {
        super.onResume()
        updateAdminStatus()
    }

    private fun updateAdminStatus() {
        val targetView = tvStatus ?: return
        val isActive = dpm.isAdminActive(adminComponent)
        targetView.text = if (isActive) getString(R.string.status_enabled) else getString(R.string.status_disabled)
    }
}
