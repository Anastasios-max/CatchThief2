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
import android.view.Window
import android.view.WindowManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment

class HomeFragment : Fragment() {

    private lateinit var devicePolicyManager: DevicePolicyManager
    private lateinit var compName: ComponentName

    private var tvAdminStatus: TextView? = null
    private var ivAdminSwitch: ImageView? = null
    private var tvUninstallApp: TextView? = null
    private var layoutUninstallAction: View? = null
    private var tvHelp: TextView? = null
    private var tvAbout: TextView? = null

    companion object {
        private const val ADMIN_INTENT_REQ_CODE = 4782
        private const val PREFS_NAME = "CyberShield_Prefs"
        private const val KEY_DONT_SHOW_IMPORTANT = "dont_show_important"
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_home, container, false)

        devicePolicyManager = requireContext().getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        compName = ComponentName(requireContext(), MyAdminReceiver::class.java)

        // Σύνδεση στοιχείων Admin
        tvAdminStatus = view.findViewById(R.id.tvAdminStatus)
        ivAdminSwitch = view.findViewById(R.id.ivAdminSwitch)

        // Σύνδεση στοιχείων Απεγκατάστασης
        tvUninstallApp = view.findViewById(R.id.tvUninstallApp)
        layoutUninstallAction = view.findViewById(R.id.layoutUninstallAction)

        // Σύνδεση κουμπιού Βοήθειας
        tvHelp = view.findViewById(R.id.tvHelp)
        tvHelp?.setOnClickListener {
            val intent = Intent(requireContext(), HelpActivity::class.java)
            startActivity(intent)
        }

        // Σύνδεση κουμπιού Σχετικά
        tvAbout = view.findViewById(R.id.tvAbout)
        tvAbout?.setOnClickListener {
            val intent = Intent(requireContext(), AboutActivity::class.java)
            startActivity(intent)
        }

        updateAdminStatusUI()

        // Κλικ ΑΠΟΚΛΕΙΣΤΙΚΑ στον διακόπτη
        ivAdminSwitch?.setOnClickListener {
            if (devicePolicyManager.isAdminActive(compName)) {
                tvAdminStatus?.text = "Απενεργοποιήθηκε"
                tvAdminStatus?.setTextColor(Color.parseColor("#B71C1C"))
                ivAdminSwitch?.setImageResource(R.drawable.ic_switch_off)

                devicePolicyManager.removeActiveAdmin(compName)

                Handler(Looper.getMainLooper()).postDelayed({
                    updateAdminStatusUI()
                }, 1000)
            } else {
                showAdminPromptDialog()
            }
        }

        // Κλικ στην Απεγκατάσταση
        val uninstallClickListener = View.OnClickListener {
            showUninstallFeedbackDialog()
        }
        layoutUninstallAction?.setOnClickListener(uninstallClickListener)
        tvUninstallApp?.setOnClickListener(uninstallClickListener)

        return view
    }

    override fun onResume() {
        super.onResume()
        updateAdminStatusUI()
    }

    private fun updateAdminStatusUI() {
        if (!::devicePolicyManager.isInitialized || !::compName.isInitialized) return

        val isActive = devicePolicyManager.isAdminActive(compName)
        if (isActive) {
            tvAdminStatus?.text = "Ενεργοποιήθηκε"
            tvAdminStatus?.setTextColor(Color.parseColor("#00E676"))
            ivAdminSwitch?.setImageResource(R.drawable.ic_switch_on)
        } else {
            tvAdminStatus?.text = "Απενεργοποιήθηκε"
            tvAdminStatus?.setTextColor(Color.parseColor("#B71C1C"))
            ivAdminSwitch?.setImageResource(R.drawable.ic_switch_off)
        }
    }

    private fun showAdminPromptDialog() {
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_admin_prompt)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.90).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )

        val btnContinue = dialog.findViewById<Button>(R.id.btnContinueAdmin)
        btnContinue?.setOnClickListener {
            dialog.dismiss()
            val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, compName)
                putExtra(
                    DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "Η πρόσβαση διαχειριστή συσκευής επιτρέπει στο CyberShield να ανιχνεύει αποτυχημένες προσπάθειες ξεκλειδώματος."
                )
            }
            startActivityForResult(intent, ADMIN_INTENT_REQ_CODE)
        }
        dialog.show()
    }

    private fun showImportantNoticeDialog() {
        val prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_DONT_SHOW_IMPORTANT, false)) {
            return
        }

        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_important_notice)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.90).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )

        val btnClose = dialog.findViewById<ImageView>(R.id.btnCloseImportant)
        val cbDoNotShow = dialog.findViewById<CheckBox>(R.id.cbDoNotShowAgain)

        btnClose?.setOnClickListener {
            if (cbDoNotShow?.isChecked == true) {
                prefs.edit().putBoolean(KEY_DONT_SHOW_IMPORTANT, true).apply()
            }
            dialog.dismiss()
        }
        dialog.show()
    }

    private fun showUninstallFeedbackDialog() {
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_uninstall_feedback)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.92).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )

        val btnCancel = dialog.findViewById<Button>(R.id.btnCancelUninstall)
        val btnConfirm = dialog.findViewById<Button>(R.id.btnConfirmUninstall)

        val cbNotNeeded = dialog.findViewById<CheckBox>(R.id.cbNotNeeded)
        val cbTooExpensive = dialog.findViewById<CheckBox>(R.id.cbTooExpensive)
        val cbTooManyAds = dialog.findViewById<CheckBox>(R.id.cbTooManyAds)
        val cbNotWorking = dialog.findViewById<CheckBox>(R.id.cbNotWorking)
        val cbNotExpected = dialog.findViewById<CheckBox>(R.id.cbNotExpected)
        val cbOther = dialog.findViewById<CheckBox>(R.id.cbOther)
        val layoutOther = dialog.findViewById<View>(R.id.layoutOtherFeedback)
        val tvSupportHelp = dialog.findViewById<TextView>(R.id.tvSupportHelp)

        val checkBoxes = listOf(cbNotNeeded, cbTooExpensive, cbTooManyAds, cbNotWorking, cbNotExpected, cbOther)

        fun updateButtonState() {
            val isAnyChecked = checkBoxes.any { it?.isChecked == true }
            btnConfirm?.isEnabled = isAnyChecked
            if (isAnyChecked) {
                btnConfirm?.setTextColor(Color.parseColor("#B71C1C"))
            } else {
                btnConfirm?.setTextColor(Color.parseColor("#555555"))
            }
        }

        checkBoxes.forEach { cb ->
            cb?.setOnCheckedChangeListener { _, _ ->
                layoutOther?.visibility = if (cbOther?.isChecked == true) View.VISIBLE else View.GONE
                updateButtonState()
            }
        }

        tvSupportHelp?.setOnClickListener {
            val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:wezdragon.security@gmail.com")
                putExtra(Intent.EXTRA_SUBJECT, "Υποστήριξη CyberShield")
            }
            try {
                startActivity(emailIntent)
            } catch (e: Exception) {
            }
        }

        btnCancel?.setOnClickListener {
            dialog.dismiss()
        }

        btnConfirm?.setOnClickListener {
            dialog.dismiss()

            if (devicePolicyManager.isAdminActive(compName)) {
                devicePolicyManager.removeActiveAdmin(compName)
            }

            val uninstallIntent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.parse("package:" + requireContext().packageName)
            }
            startActivity(uninstallIntent)
        }

        dialog.show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == ADMIN_INTENT_REQ_CODE) {
            updateAdminStatusUI()
            if (devicePolicyManager.isAdminActive(compName)) {
                showImportantNoticeDialog()
            }
        }
    }
}
