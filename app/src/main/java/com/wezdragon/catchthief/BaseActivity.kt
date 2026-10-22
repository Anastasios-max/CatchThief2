package com.wezdragon.catchthief

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.appcompat.app.AppCompatActivity
import com.wezdragon.catchthief.data.SecurityPreferences
import java.util.Locale

open class BaseActivity : AppCompatActivity() {

    override fun attachBaseContext(newBase: Context) {
        val prefs = SecurityPreferences(newBase)
        val lang = prefs.appLanguage
        super.attachBaseContext(updateBaseContextLocale(newBase, lang))
    }

    override fun applyOverrideConfiguration(overrideConfiguration: Configuration?) {
        if (overrideConfiguration != null) {
            val prefs = SecurityPreferences(this)
            val lang = prefs.appLanguage
            val locale = if (lang.isBlank() || lang == "system") {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    android.content.res.Resources.getSystem().configuration.locales[0]
                } else {
                    @Suppress("DEPRECATION")
                    android.content.res.Resources.getSystem().configuration.locale
                }
            } else {
                Locale(lang)
            }
            overrideConfiguration.setLocale(locale)
            overrideConfiguration.setLayoutDirection(locale)
        }
        super.applyOverrideConfiguration(overrideConfiguration)
    }

    private fun updateBaseContextLocale(context: Context, languageCode: String): Context {
        if (languageCode.isBlank() || languageCode == "system") {
            return context
        }
        val locale = Locale(languageCode)
        Locale.setDefault(locale)

        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)

        return context.createConfigurationContext(config)
    }
}
