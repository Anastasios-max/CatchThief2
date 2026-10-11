package com.wezdragon.catchthief

import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import java.util.Locale

object SettingsLogic {

    fun hasPerm(ctx: Context, vararg perms: String): Boolean =
        perms.all { ContextCompat.checkSelfPermission(ctx, it) == PackageManager.PERMISSION_GRANTED }

    fun setLocale(ctx: Context, code: String) {
        val l = Locale(code)
        Locale.setDefault(l)
        val cfg = Configuration(ctx.resources.configuration)
        cfg.setLocale(l)
        ctx.resources.updateConfiguration(cfg, ctx.resources.displayMetrics)
    }

    fun langName(code: String): String = when (code) {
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

    fun showInputDialog(
        ctx: Context,
        title: String,
        currentVal: String,
        hint: String,
        inputType: Int,
        onSave: (String) -> Unit
    ) {
        val edit = EditText(ctx).apply {
            this.inputType = inputType
            setText(currentVal)
            setSelection(currentVal.length)
            this.hint = hint
        }
        AlertDialog.Builder(ctx, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(title)
            .setView(edit)
            .setPositiveButton(ctx.getString(R.string.btn_ok)) { d, _ ->
                onSave(edit.text.toString().trim())
                d.dismiss()
            }
            .setNegativeButton(ctx.getString(R.string.btn_cancel), null)
            .show()
    }
}
