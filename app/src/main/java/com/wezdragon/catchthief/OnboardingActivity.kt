package com.wezdragon.catchthief

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class OnboardingActivity : AppCompatActivity() {

    private lateinit var securityPrefs: SecurityPreferences

    override fun attachBaseContext(newBase: Context) {
        val savedLang = OnboardingPrefsHelper.getSelectedLanguage(newBase)
        val tempLang = newBase.getSharedPreferences("wezdragon_onboarding_runtime", Context.MODE_PRIVATE)
            .getString("temp_selected_language", null)
        val activeLang = (tempLang ?: savedLang).ifBlank { "el" }
        super.attachBaseContext(LocaleHelper.applyLocale(newBase, activeLang))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        applyLockedLanguageBeforeInflate()
        super.onCreate(savedInstanceState)

        securityPrefs = SecurityPreferences(this)

        if (securityPrefs.onboardingCompleted || OnboardingPrefsHelper.isOnboardingCompleted(this)) {
            OnboardingPrefsHelper.markOnboardingCompleted(this)
            startActivity(Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
            return
        }

        setContentView(R.layout.activity_onboarding)

        if (savedInstanceState == null) {
            val startPhase = intent?.getIntExtra("start_phase", 1)?.coerceIn(1, 8) ?: 1
            supportFragmentManager.beginTransaction()
                .replace(android.R.id.content, OnboardingFragment.newInstance(startPhase))
                .commit()
        }
    }

    private fun applyLockedLanguageBeforeInflate() {
        val savedLang = OnboardingPrefsHelper.getSelectedLanguage(this)
        val tempLang = getSharedPreferences("wezdragon_onboarding_runtime", Context.MODE_PRIVATE)
            .getString("temp_selected_language", null)

        val activeLang = (tempLang ?: savedLang).ifBlank { "el" }
        LocaleHelper.setLocale(this, activeLang)
    }
}