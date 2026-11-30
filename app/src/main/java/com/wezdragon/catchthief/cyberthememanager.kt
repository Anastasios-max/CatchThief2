package com.wezdragon.catchthief

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable

object CyberThemeManager {

    enum class ThemePreset(
        val primaryColorHex: String,
        val accentGlowHex: String,
        val bgDarkHex: String,
        val cardBgHex: String
    ) {
        CYBER_CYAN("#52D7F6", "#00D2FF", "#030712", "#0B132B"),
        NEON_EMERALD("#00FF66", "#10B981", "#021A0F", "#062E1B"),
        CRIMSON_ALERT("#FF1744", "#FF2A55", "#140306", "#2B0B11"),
        SYNTH_PURPLE("#A855F7", "#EC4899", "#0B0418", "#1E0D3A")
    }

    fun getActiveTheme(context: Context): ThemePreset {
        val prefs = SecurityPreferences(context)
        val savedName = prefs.getString("custom_cyber_theme", ThemePreset.CYBER_CYAN.name)
        return try {
            ThemePreset.valueOf(savedName ?: ThemePreset.CYBER_CYAN.name)
        } catch (_: Exception) {
            ThemePreset.CYBER_CYAN
        }
    }

    fun setActiveTheme(context: Context, theme: ThemePreset) {
        val prefs = SecurityPreferences(context)
        prefs.putString("custom_cyber_theme", theme.name)
    }

    fun createNeonCardBackground(context: Context, strokeWidthDp: Int = 1): GradientDrawable {
        val theme = getActiveTheme(context)
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 24f
            setColor(Color.parseColor(theme.cardBgHex))
            setStroke(strokeWidthDp * 2, Color.parseColor(theme.primaryColorHex))
        }
    }
}