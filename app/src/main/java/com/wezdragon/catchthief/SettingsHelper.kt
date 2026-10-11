package com.wezdragon.catchthief

import android.app.AlertDialog
import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.text.InputType
import android.widget.EditText
import android.widget.TextView
import java.util.Locale

object SettingsHelper {

    fun showSingleChoice(
        context: Context,
        title: String,
        items: Array<String>,
        checkedItem: Int,
        onSelect: (Int) -> Unit
    ) {
        AlertDialog.Builder(context, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(title)
            .setSingleChoiceItems(items, checkedItem) { dialog, which ->
                onSelect(which)
                dialog.dismiss()
            }
            .setNegativeButton(context.getString(R.string.btn_cancel), null)
            .show()
    }

    fun showInputText(
        context: Context,
        title: String,
        currentValue: String,
        inputType: Int,
        hintText: String,
        onConfirm: (String) -> Unit
    ) {
        val input = EditText(context).apply {
            this.inputType = inputType
            setText(currentValue)
            setSelection(currentValue.length)
            hint = hintText
        }

        AlertDialog.Builder(context, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(title)
            .setView(input)
            .setPositiveButton(context.getString(R.string.btn_ok)) { dialog, _ ->
                onConfirm(input.text.toString().trim())
                dialog.dismiss()
            }
            .setNegativeButton(context.getString(R.string.btn_cancel), null)
            .show()
    }

    fun getLanguageName(code: String): String = when (code) {
        "en" -> "English"
        "sq" -> "Shqip"
        "de" -> "Deutsch"
        "es" -> "Español"
        "fr" -> "Français"
        "it" -> "Italiano"
        "pt" -> "Português"
        "tr" -> "Türkçe"
        "zh" -> "中文"
        "ru" -> "Русский"
        else -> "Ελληνικά"
    }

    fun setAppLocale(context: Context, languageCode: String) {
        val locale = Locale(languageCode)
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        context.resources.updateConfiguration(config, context.resources.displayMetrics)
    }
}
