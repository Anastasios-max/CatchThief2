package com.wezdragon.catchthief

import android.app.Dialog
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import androidx.fragment.app.Fragment

class HomeFragment : Fragment() {

    private lateinit var dpm: DevicePolicyManager
    private lateinit var compName: ComponentName
    private lateinit var adminSwitch: SwitchCompat
    private lateinit var adminStatusText: TextView
    private var isUpdatingUI = false

    companion object {
        const val REQUEST_CODE_ENABLE_ADMIN = 1001
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val root = inflater.inflate(R.layout.fragment_home, container, false)
        val act = requireActivity()

        adminSwitch = root.findViewById(R.id.ivAdminSwitch)
        adminStatusText = root.findViewById(R.id.tvAdminStatus)
        dpm = act.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        compName = ComponentName(act, MyAdminReceiver::class.java)

        val tvHelp: TextView = root.findViewById(R.id.tvHelp)
        val tvAbout: TextView = root.findViewById(R.id.tvAbout)
        val layoutUninstall: View = root.findViewById(R.id.layoutUninstallAction)

        adminSwitch.setOnClickListener {
            if (isUpdatingUI) return@setOnClickListener

            val isActiveInSystem = dpm.isAdminActive(compName)

            if (!isActiveInSystem) {
                adminSwitch.isChecked = false
                showInitialDialog()
            } else {
                isUpdatingUI = true
                adminSwitch.isChecked = false
                adminStatusText.setText(R.string.device_admin_inactive)
                adminStatusText.setTextColor(Color.parseColor("#BC171C"))
                isUpdatingUI = false

                dpm.removeActiveAdmin(compName)

                Handler(Looper.getMainLooper()).postDelayed({
                    updateUIState()
                }, 300)
            }
        }

        tvHelp.setOnClickListener {
            val intent = Intent(act, HelpActivity::class.java)
            startActivity(intent)
        }

        tvAbout.setOnClickListener {
            val intent = Intent(act, AboutActivity::class.java)
            startActivity(intent)
        }

        layoutUninstall.setOnClickListener {
            val intent = Intent(act, UninstallActivity::class.java)
            startActivity(intent)
        }

        return root
    }

    private fun showInitialDialog() {
        val act = requireActivity()
        val dialog = Dialog(act)
        val dialogView = LayoutInflater.from(act).inflate(R.layout.dialog_cyber_security, null)
        dialog.setContentView(dialogView)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.setCancelable(false)

        val btnCancel = dialog.findViewById<TextView>(R.id.btnCyberCancel)
        val btnContinue = dialog.findViewById<TextView>(R.id.btnCyberContinue)

        btnCancel?.text = getString(R.string.btn_cancel)
        btnContinue?.text = getString(R.string.btn_ok)

        btnCancel?.setOnClickListener {
            dialog.dismiss()
            updateUIState()
        }

        btnContinue?.setOnClickListener {
            dialog.dismiss()
            requestDeviceAdmin()
        }

        dialog.show()
    }

    private fun showSecondDialog() {
        val act = requireActivity()
        val dialog = Dialog(act)
        val dialogView = LayoutInflater.from(act).inflate(R.layout.dialog_cyber_shield_pro, null)
        dialog.setContentView(dialogView)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.setCancelable(false)

        val tvTitle = dialog.findViewById<TextView>(R.id.tvDialog2Title)
        tvTitle?.text = getString(R.string.app_name)

        val tvMessage = dialog.findViewById<TextView>(R.id.tvDialog2Message)
        tvMessage?.text = getString(R.string.dialog_admin_enabled_msg)

        val btnContinue = dialog.findViewById<TextView>(R.id.btnDialog2Continue)
        btnContinue?.text = getString(R.string.btn_ok)

        btnContinue?.setOnClickListener {
            dialog.dismiss()
            updateUIState()
        }

        dialog.show()
    }

    override fun onStart() {
        super.onStart()
        updateUIState()
    }

    override fun onResume() {
        super.onResume()
        updateUIState()
    }

    private fun updateUIState() {
        isUpdatingUI = true
        val isAdminActive = dpm.isAdminActive(compName)
        adminSwitch.isChecked = isAdminActive

        if (isAdminActive) {
            adminStatusText.setText(R.string.device_admin_active)
            adminStatusText.setTextColor(Color.parseColor("#00E676"))
        } else {
            adminStatusText.setText(R.string.device_admin_inactive)
            adminStatusText.setTextColor(Color.parseColor("#BC171C"))
        }
        isUpdatingUI = false
    }

    private fun requestDeviceAdmin() {
        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, compName)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                requireActivity().getString(R.string.device_admin_desc)
            )
        }
        startActivityForResult(intent, REQUEST_CODE_ENABLE_ADMIN)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_ENABLE_ADMIN) {
            if (dpm.isAdminActive(compName)) {
                showSecondDialog()
            } else {
                updateUIState()
            }
        }
    }
}
