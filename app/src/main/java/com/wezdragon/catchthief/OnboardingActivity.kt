package com.wezdragon.catchthief

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.wezdragon.catchthief.data.SecurityPreferences

class OnboardingActivity : AppCompatActivity() {

    private lateinit var tvStepIndicator: TextView
    private lateinit var tvTitle: TextView
    private lateinit var tvDescription: TextView
    private lateinit var btnNext: Button
    
    private var currentStep = 1
    private lateinit var prefs: SecurityPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)

        prefs = SecurityPreferences(this)

        tvStepIndicator = findViewById(R.id.tvStepIndicator)
        tvTitle = findViewById(R.id.tvTitle)
        tvDescription = findViewById(R.id.tvDescription)
        btnNext = findViewById(R.id.btnNext)

        updateStepUI()

        btnNext.setOnClickListener {
            when (currentStep) {
                1 -> { currentStep = 2; updateStepUI() }
                2 -> { currentStep = 3; updateStepUI() }
                3 -> { currentStep = 4; updateStepUI() }
                4 -> {
                    prefs.onboardingCompleted = true
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                }
            }
        }
    }

    private fun updateStepUI() {
        when (currentStep) {
            1 -> {
                tvStepIndicator.text = "ΒΗΜΑ 1 από 4"
                tvTitle.text = "Καλώς ήρθατε στο CyberShield"
                tvDescription.text = "Το απόλυτο σύστημα αντικλεπτικής προστασίας. Ας ρυθμίσουμε τα βασικά."
                btnNext.text = "ΞΕΚΙΝΗΣΗ"
            }
            2 -> {
                tvStepIndicator.text = "ΒΗΜΑ 2 από 4"
                tvTitle.text = "Θωράκιση Συσκευής"
                tvDescription.text = "Απαιτούνται δικαιώματα διαχειριστή και προστασίας."
                btnNext.text = "ΧΟΡΗΓΗΣΗ ΑΔΕΙΩΝ"
            }
            3 -> {
                tvStepIndicator.text = "ΒΗΜΑ 3 από 4"
                tvTitle.text = "Άμεσες Ειδοποιήσεις"
                tvDescription.text = "Σύνδεση με Telegram Bot για άμεση αποστολή φωτογραφιών και στίγματος."
                btnNext.text = "ΡΥΘΜΙΣΗ"
            }
            4 -> {
                tvStepIndicator.text = "ΒΗΜΑ 4 από 4"
                tvTitle.text = "Όλα Έτοιμα!"
                tvDescription.text = "Το CyberShield είναι ενεργό και έτοιμο."
                btnNext.text = "ΜΠΕΣ ΣΤΗΝ ΕΦΑΡΜΟΓΗ"
            }
        }
    }
}