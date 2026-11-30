package com.wezdragon.catchthief

import android.annotation.TargetApi
import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import java.util.Locale

object LocaleHelper {

    private const val PREFS_NAME = "CyberShieldSettings"
    private const val KEY_APP_LANGUAGE = "system_app_language"

    fun onAttach(context: Context): Context {
        val lang = getLanguage(context)
        return applyLocale(context, lang)
    }

    fun getLanguage(context: Context): String {
        return getPersistedData(context, "system")
    }

    fun setLocale(context: Context, language: String): Context {
        persist(context, language)
        return applyLocale(context, language)
    }

    fun applyAppLocale(context: Context, language: String): Context {
        return setLocale(context, language)
    }

    fun applyLocale(context: Context, language: String): Context {
        val targetLocale = when {
            language == "system" || language.isBlank() -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    Resources.getSystem().configuration.locales[0]
                } else {
                    @Suppress("DEPRECATION")
                    Resources.getSystem().configuration.locale
                }
            }
            language.contains("-r") -> {
                val parts = language.split("-r")
                Locale(parts[0], parts[1])
            }
            language.contains("-") -> {
                val parts = language.split("-")
                Locale(parts[0], parts[1])
            }
            else -> Locale(language)
        }

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            updateResources(context, targetLocale)
        } else {
            updateResourcesLegacy(context, targetLocale)
        }
    }

    private fun getPersistedData(context: Context, defaultLanguage: String): String {
        val preferences: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return preferences.getString(KEY_APP_LANGUAGE, defaultLanguage) ?: defaultLanguage
    }

    private fun persist(context: Context, language: String) {
        val preferences: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        preferences.edit().putString(KEY_APP_LANGUAGE, language).apply()
    }

    @TargetApi(Build.VERSION_CODES.N)
    private fun updateResources(context: Context, locale: Locale): Context {
        Locale.setDefault(locale)

        val configuration = Configuration(context.resources.configuration)
        val localeList = LocaleList(locale)
        LocaleList.setDefault(localeList)
        configuration.setLocales(localeList)
        configuration.setLayoutDirection(locale)

        @Suppress("DEPRECATION")
        context.resources.updateConfiguration(configuration, context.resources.displayMetrics)

        return context.createConfigurationContext(configuration)
    }

    @Suppress("DEPRECATION")
    private fun updateResourcesLegacy(context: Context, locale: Locale): Context {
        Locale.setDefault(locale)

        val resources: Resources = context.resources
        val configuration: Configuration = resources.configuration
        configuration.locale = locale
        configuration.setLayoutDirection(locale)
        resources.updateConfiguration(configuration, resources.displayMetrics)

        return context
    }
}