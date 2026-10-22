package com.wezdragon.catchthief

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import com.wezdragon.catchthief.data.SecurityPreferences

object StealthManager {

    fun toggleStealthMode(context: Context, enableStealth: Boolean) {
        val pm = context.packageManager
        val prefs = SecurityPreferences(context)

        // Τα ονόματα των Aliases ακριβώς όπως δηλώθηκαν στο Manifest
        val normalComponent = ComponentName(context, "com.wezdragon.catchthief.MainActivityAlias")
        val stealthComponent = ComponentName(context, "com.wezdragon.catchthief.StealthAlias")

        try {
            if (enableStealth) {
                // Ενεργοποιεί τη Μεταμφίεση και κλείνει το κανονικό
                pm.setComponentEnabledSetting(
                    normalComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
                pm.setComponentEnabledSetting(
                    stealthComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
                prefs.isDisguised = true
                Log.d("CyberShield_Stealth", "Το Stealth Mode ΕΝΕΡΓΟΠΟΙΗΘΗΚΕ (Αριθμομηχανή)")
            } else {
                // Επαναφέρει το CyberShield
                pm.setComponentEnabledSetting(
                    stealthComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
                pm.setComponentEnabledSetting(
                    normalComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
                prefs.isDisguised = false
                Log.d("CyberShield_Stealth", "Το Stealth Mode ΑΠΕΝΕΡΓΟΠΟΙΗΘΗΚΕ (Κανονικό)")
            }
        } catch (e: Exception) {
            Log.e("CyberShield_Stealth", "Σφάλμα κατά την αλλαγή εικονιδίου: ${e.message}")
        }
    }
}
