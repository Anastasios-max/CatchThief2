package com.wezdragon.catchthief

import android.app.Dialog
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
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
        val ctx = requireContext()

        adminSwitch = root.findViewById(R.id.ivAdminSwitch)
        adminStatusText = root.findViewById(R.id.tvAdminStatus)
        dpm = ctx.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        compName = ComponentName(ctx, MyAdminReceiver::class.java)

        val tvHelp: TextView = root.findViewById(R.id.tvHelp)
        val tvAbout: TextView = root.findViewById(R.id.tvAbout)
        val layoutUninstall: View = root.findViewById(R.id.layoutUninstallAction)

        adminSwitch.setOnClickListener {
            if (isUpdatingUI) return@setOnClickListener

            val isActiveInSystem = dpm.isAdminActive(compName)

            if (!isActiveInSystem) {
                adminSwitch.isChecked = false
                showInitialDialog(ctx)
            } else {
                // Απενεργοποίηση: Αλλάζουμε αμέσως το UI οπτικά για να μη φαίνεται κολλημένο
                isUpdatingUI = true
                adminSwitch.isChecked = false
                adminStatusText.setText(R.string.device_admin_inactive)
                adminStatusText.setTextColor(Color.parseColor("#BC171C"))
                isUpdatingUI = false

                dpm.removeActiveAdmin(compName)

                // Μικρή χρονοκαθυστέρηση ασφαλείας για να προλάβει το σύστημα να ολοκληρώσει το αφαίρεμα
                Handler(Looper.getMainLooper()).postDelayed({
                    updateUIState()
                }, 300)
            }
        }

        tvHelp.setOnClickListener {
            val intent = Intent(ctx, HelpActivity::class.java)
            startActivity(intent)
        }

        tvAbout.setOnClickListener {
            val intent = Intent(ctx, AboutActivity::class.java)
            startActivity(intent)
        }

        layoutUninstall.setOnClickListener {
            uninstallApp(ctx)
        }

        return root
    }

    private fun showInitialDialog(context: Context) {
        val dialog = Dialog(context)
        dialog.setContentView(R.layout.dialog_cyber_security)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.setCancelable(false)

        val btnCancel = dialog.findViewById<TextView>(R.id.btnCyberCancel)
        val btnContinue = dialog.findViewById<TextView>(R.id.btnCyberContinue)

        btnCancel?.setOnClickListener {
            dialog.dismiss()
            updateUIState()
        }

        btnContinue.setOnClickListener {
            dialog.dismiss()
            requestDeviceAdmin()
        }

        dialog.show()
    }

    private fun showSecondDialog(context: Context) {
        val dialog = Dialog(context)
        dialog.setContentView(R.layout.dialog_cyber_shield_pro)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.setCancelable(false)

        val tvMessage = dialog.findViewById<TextView>(R.id.tvDialog2Message)
        tvMessage?.text = "Η ενεργοποίηση ολοκληρώθηκε. Τώρα το σύστημά σας είναι πλήρως προστατευμένο από μη εξουσιοδοτημένες προσπάθειες.\n\nΑν θέλετε αργότερα να απεγκαταστήσετε το CyberShield πρέπει πρώτα να το απενεργοποιήσετε."

        val btnContinue = dialog.findViewById<TextView>(R.id.btnDialog2Continue)

        btnContinue.setOnClickListener {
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
                getString(R.string.device_admin_desc)
            )
        }
        startActivityForResult(intent, REQUEST_CODE_ENABLE_ADMIN)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_ENABLE_ADMIN) {
            if (dpm.isAdminActive(compName)) {
                showSecondDialog(requireContext())
            } else {
                updateUIState()
            }
        }
    }

    private fun uninstallApp(context: Context) {
        if (dpm.isAdminActive(compName)) {
            dpm.removeActiveAdmin(compName)
        }

        val packageUri = Uri.parse("package:" + context.packageName)
        val uninstallIntent = Intent(Intent.ACTION_UNINSTALL_PACKAGE, packageUri).apply {
            putExtra(Intent.EXTRA_RETURN_RESULT, true)
        }
        startActivity(uninstallIntent)
    }
}
