package com.wezdragon.catchthief

// ProtectionController - Κεντρική λογική σύζευξης - FIXED
// Master = isShieldActive (Home). Όλα τα modules ελέγχονται από εδώ.
// Crook Catcher (local trigger) + Cerberus (remote) σε ένα.
// Χρησιμοποιεί ΜΟΝΟ όσα υπάρχουν ήδη στο SecurityPreferences:
// isShieldActive + getBoolean(key, default) - τίποτα άλλο, για να μην ξανασπάσει το build.
object ProtectionController {

    // Κανονικά modules: Master ON + δικό τους switch ON
    fun isModuleActive(p: SecurityPreferences, own: Boolean): Boolean =
        p.isShieldActive && own

    fun canDetect(p: SecurityPreferences): Boolean =
        p.isShieldActive && p.getBoolean("smart_detection", true)

    fun canCapture(p: SecurityPreferences): Boolean =
        p.isShieldActive && (p.getBoolean("photo_enabled", true) || p.getBoolean("video_enabled", true))

    fun canNotify(p: SecurityPreferences): Boolean =
        p.isShieldActive && p.getBoolean("instant_notification", true)

    fun canFakeShutdown(p: SecurityPreferences): Boolean =
        p.isShieldActive && p.getBoolean("fake_shutdown", false)

    fun canBlockPower(p: SecurityPreferences): Boolean =
        p.isShieldActive && p.getBoolean("block_power_menu", false)

    fun canAlarm(p: SecurityPreferences): Boolean =
        p.isShieldActive && p.getBoolean("alarm_enabled", true)

    // Wake-up: Remote + Voice δουλεύουν και με Master OFF για να ξυπνήσουν
    fun canRemote(p: SecurityPreferences): Boolean =
        p.getBoolean("remote_control", false)

    fun canVoice(p: SecurityPreferences): Boolean =
        p.getBoolean("voice_command", false)

    // Παράδειγμα trigger: Λάθος PIN x3
    // if (canDetect(p)) { capture + notify + save evidence }
    // Παράδειγμα remote: SMS "LOCK" -> if (canRemote(p)) { lock(); p.isShieldActive = true }
    // Παράδειγμα voice: "CyberShield ενεργοποίησε" -> if (canVoice(p)) { p.isShieldActive = true }
}
