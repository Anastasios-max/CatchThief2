package com.wezdragon.catchthief

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatActivity

open class BaseActivity : AppCompatActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase))
    }

    override fun applyOverrideConfiguration(overrideConfiguration: Configuration?) {
        if (overrideConfiguration != null) {
            val lang = LocaleHelper.getLanguage(this)
            val updatedContext = LocaleHelper.applyLocale(this, lang)
            overrideConfiguration.setTo(updatedContext.resources.configuration)
        }
        super.applyOverrideConfiguration(overrideConfiguration)
    }
}
