package com.wezdragon.catchthief

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity

class UninstallActivity : AppCompatActivity() {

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

        // Σύνδεση των Views με τα IDs του layout
        cbReason1 = findViewById(R.id.cbReason1)
        cbReason2 = findViewById(R.id.cbReason2)
        cbReason3 = findViewById(R.id.cbReason3)
        cbReason4 = findViewById(R.id.cbReason4)
        cbReason5 = findViewById(R.id.cbReason5)
        etUninstallFeedback = findViewById(R.id.etUninstallFeedback)
        btnConfirmUninstall = findViewById(R.id.btnConfirmUninstall)
        btnCancelUninstall = findViewById(R.id.btnCancelUninstall)

        // Λίστα με τα checkboxes για εύκολο έλεγχο
        val checkboxes = listOf(cbReason1, cbReason2, cbReason3, cbReason4, cbReason5)

        // Συνάρτηση ελέγχου για το πότε θα ενεργοποιηθεί το κουμπί κατάργησης
        val updateButtonState = {
            val anyChecked = checkboxes.any { it.isChecked }
            btnConfirmUninstall.isEnabled = anyChecked
            
            // Αλλαγή χρώματος ανάλογα με το αν είναι ενεργό ή όχι (γκρι / κανονικό χρώμα)
            if (anyChecked) {
                btnConfirmUninstall.setBackgroundColor(android.graphics.Color.parseColor("#D32F2F")) // Κόκκινο/Ζωντανό
                btnConfirmUninstall.setTextColor(android.graphics.Color.WHITE)
            } else {
                btnConfirmUninstall.setBackgroundColor(android.graphics.Color.parseColor("#333333")) // Σκούρο γκρι
                btnConfirmUninstall.setTextColor(android.graphics.Color.parseColor("#78909C"))
            }
        }

        // Ακρόαση αλλαγών στα checkboxes
        for (cb in checkboxes) {
            cb.setOnCheckedChangeListener { _, _ ->
                updateButtonState()
            }
        }

        // Ειδικός έλεγχος για την επιλογή "Άλλος λόγος" (εμφάνιση/απόκρυψη του EditText)
        cbReason5.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                etUninstallFeedback.visibility = View.VISIBLE
            } else {
                etUninstallFeedback.visibility = View.GONE
                etUninstallFeedback.text.clear()
            }
            updateButtonState()
        }

        // Κμπί Ακύρωσης: Κλείνει την οθόνη
        btnCancelUninstall.setOnClickListener {
            finish()
        }

        // Κουμπί Κατάργησης Εγκατάστασης: Καλεί το σύστημα Android για απεγκατάσταση
        btnConfirmUninstall.setOnClickListener {
            val packageName = packageName
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        }
    }
}
