package com.wezdragon.catchthief

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.Toast

class UninstallActivity : BaseActivity() {

    private lateinit var cbReason1: CheckBox
    private lateinit var cbReason2: CheckBox
    private lateinit var cbReason3: CheckBox
    private lateinit var cbReason4: CheckBox
    private lateinit var cbReason5: CheckBox
    private lateinit var etUninstallFeedback: EditText
    private lateinit var btnConfirmUninstall: Button
    private lateinit var btnCancelUninstall: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_uninstall)

        cbReason1 = findViewById(R.id.cbReason1)
        cbReason2 = findViewById(R.id.cbReason2)
        cbReason3 = findViewById(R.id.cbReason3)
        cbReason4 = findViewById(R.id.cbReason4)
        cbReason5 = findViewById(R.id.cbReason5)
        etUninstallFeedback = findViewById(R.id.etUninstallFeedback)
        btnConfirmUninstall = findViewById(R.id.btnConfirmUninstall)
        btnCancelUninstall = findViewById(R.id.btnCancelUninstall)

        // Δυναμική εφαρμογή των μεταφρασμένων κειμένων (i18n)
        cbReason1.setText(R.string.uninstall_reason_device_use)
        cbReason2.setText(R.string.uninstall_reason_alt_method)
        cbReason3.setText(R.string.uninstall_reason_incompatibility)
        cbReason4.setText(R.string.uninstall_reason_needs_changed)
        cbReason5.setText(R.string.uninstall_reason_other_custom)
        btnCancelUninstall.setText(R.string.uninstall_btn_cancel)
        btnConfirmUninstall.setText(R.string.uninstall_btn_confirm)
        etUninstallFeedback.setHint(R.string.uninstall_hint_write_reason)

        fun updateButtonState() {
            val isOtherSelected = cbReason5.isChecked
            val hasCustomText = etUninstallFeedback.text.toString().trim().isNotEmpty()

            val shouldEnable = cbReason1.isChecked || cbReason2.isChecked ||
                               cbReason3.isChecked || cbReason4.isChecked ||
                               (isOtherSelected && hasCustomText)

            btnConfirmUninstall.isEnabled = shouldEnable

            if (shouldEnable) {
                btnConfirmUninstall.setTextColor(Color.parseColor("#FF2A2A"))
            } else {
                btnConfirmUninstall.setTextColor(Color.parseColor("#555555"))
            }
        }

        // Listeners για τα πρώτα 4 Checkboxes
        val standardCheckboxes = listOf(cbReason1, cbReason2, cbReason3, cbReason4)
        for (cb in standardCheckboxes) {
            cb.setOnCheckedChangeListener { _, _ -> updateButtonState() }
        }

        // Ενιαίος Listener για το 5ο Checkbox (Εμφάνιση πεδίου κειμένου & ενημέρωση κατάστασης κουμπιού)
        cbReason5.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                etUninstallFeedback.visibility = View.VISIBLE
                etUninstallFeedback.requestFocus()
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.showSoftInput(etUninstallFeedback, InputMethodManager.SHOW_IMPLICIT)
            } else {
                etUninstallFeedback.visibility = View.GONE
                etUninstallFeedback.text.clear()
            }
            updateButtonState()
        }

        etUninstallFeedback.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                updateButtonState()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        etUninstallFeedback.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND || actionId == EditorInfo.IME_ACTION_DONE) {
                val text = etUninstallFeedback.text.toString().trim()
                if (text.isNotEmpty()) {
                    val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                    imm?.hideSoftInputFromWindow(etUninstallFeedback.windowToken, 0)
                    executeFeedbackAndUninstall()
                    true
                } else false
            } else false
        }

        btnCancelUninstall.setOnClickListener { finish() }
        btnConfirmUninstall.setOnClickListener { executeFeedbackAndUninstall() }

        updateButtonState()
    }

    private fun executeFeedbackAndUninstall() {
        sendFeedbackToEmail()
        proceedWithUninstall()
    }

    private fun sendFeedbackToEmail() {
        val selectedReasons = StringBuilder()
        if (cbReason1.isChecked) selectedReasons.append("• ").append(cbReason1.text).append("\n")
        if (cbReason2.isChecked) selectedReasons.append("• ").append(cbReason2.text).append("\n")
        if (cbReason3.isChecked) selectedReasons.append("• ").append(cbReason3.text).append("\n")
        if (cbReason4.isChecked) selectedReasons.append("• ").append(cbReason4.text).append("\n")
        if (cbReason5.isChecked) {
            val extraFeedback = etUninstallFeedback.text.toString().trim()
            if (extraFeedback.isNotEmpty()) {
                selectedReasons.append("• ").append(cbReason5.text).append(": ").append(extraFeedback).append("\n")
            } else {
                selectedReasons.append("• ").append(cbReason5.text).append("\n")
            }
        }

        val recipient = "wezdragon.security@gmail.com"
        val subject = getString(R.string.email_uninstall_subject)
        val body = "${getString(R.string.email_uninstall_body_intro)}\n\n$selectedReasons"

        val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$recipient")
            putExtra(Intent.EXTRA_EMAIL, arrayOf(recipient))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }

        try {
            startActivity(emailIntent)
        } catch (_: Exception) {
            Toast.makeText(this, getString(R.string.err_no_email_app), Toast.LENGTH_SHORT).show()
        }
    }

    private fun proceedWithUninstall() {
        try {
            val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            val adminComponent = ComponentName(this, MyAdminReceiver::class.java)
            if (dpm.isAdminActive(adminComponent)) {
                dpm.removeActiveAdmin(adminComponent)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:$packageName")
        }
        startActivity(intent)
        finish()
    }
}