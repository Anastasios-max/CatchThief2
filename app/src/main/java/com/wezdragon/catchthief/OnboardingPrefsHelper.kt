package com.wezdragon.catchthief

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

object OnboardingPrefsHelper {

    private const val PREFS_NAME = "cyber_shield_prefs"
    private const val KEY_LOCKED_LANG = "locked_language_code"
    private const val KEY_LANG_LOCKED = "is_language_locked"
    private const val KEY_SKIPPED_PHASES = "skipped_phases"
    private const val KEY_SKIPPED_PERMS = "skipped_permissions"
    private const val KEY_ONBOARDING_FINISHED = "onboarding_finished"
    private const val KEY_ONBOARDING_COMPLETED_LEGACY = "onboarding_completed"

    fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getSelectedLanguage(context: Context): String =
        prefs(context).getString(KEY_LOCKED_LANG, "el") ?: "el"

    fun isLanguageLocked(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LANG_LOCKED, false)

    fun lockLanguage(context: Context, langCode: String) {
        prefs(context).edit()
            .putString(KEY_LOCKED_LANG, langCode)
            .putBoolean(KEY_LANG_LOCKED, true)
            .commit()
    }

    fun recordSkippedPhase(context: Context, phaseNumber: Int, permission: String?) {
        val p = prefs(context)
        val phases = p.getStringSet(KEY_SKIPPED_PHASES, emptySet())?.toMutableSet() ?: mutableSetOf()
        phases.add(phaseNumber.toString())

        val perms = p.getStringSet(KEY_SKIPPED_PERMS, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (!permission.isNullOrBlank()) {
            perms.add(permission)
        }

        p.edit()
            .putStringSet(KEY_SKIPPED_PHASES, phases)
            .putStringSet(KEY_SKIPPED_PERMS, perms)
            .commit()
    }

    fun recordSkippedPermission(context: Context, permission: String) {
        val p = prefs(context)
        val perms = p.getStringSet(KEY_SKIPPED_PERMS, emptySet())?.toMutableSet() ?: mutableSetOf()
        perms.add(permission)
        p.edit().putStringSet(KEY_SKIPPED_PERMS, perms).commit()
    }

    fun clearSkippedPermission(context: Context, permission: String) {
        val p = prefs(context)
        val perms = p.getStringSet(KEY_SKIPPED_PERMS, emptySet())?.toMutableSet() ?: mutableSetOf()
        perms.remove(permission)
        p.edit().putStringSet(KEY_SKIPPED_PERMS, perms).commit()
    }

    fun hasAnySkippedOrMissingPermission(context: Context, trackedPermissions: List<String>): Boolean {
        val p = prefs(context)
        val skippedPhases = p.getStringSet(KEY_SKIPPED_PHASES, emptySet()).orEmpty()
        val skippedPerms = p.getStringSet(KEY_SKIPPED_PERMS, emptySet()).orEmpty()
        val anyMissing = trackedPermissions.any { perm ->
            ContextCompat.checkSelfPermission(context, perm) != PackageManager.PERMISSION_GRANTED
        }
        return skippedPhases.isNotEmpty() || skippedPerms.isNotEmpty() || anyMissing
    }

    fun isOnboardingCompleted(context: Context): Boolean {
        val p = prefs(context)
        return p.getBoolean(KEY_ONBOARDING_FINISHED, false) ||
            p.getBoolean(KEY_ONBOARDING_COMPLETED_LEGACY, false)
    }

    fun markOnboardingCompleted(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_ONBOARDING_FINISHED, true)
            .putBoolean(KEY_ONBOARDING_COMPLETED_LEGACY, true)
            .commit()
    }

    fun resetOnboardingState(context: Context) {
        prefs(context).edit()
            .remove(KEY_LOCKED_LANG)
            .remove(KEY_LANG_LOCKED)
            .remove(KEY_SKIPPED_PHASES)
            .remove(KEY_SKIPPED_PERMS)
            .putBoolean(KEY_ONBOARDING_FINISHED, false)
            .putBoolean(KEY_ONBOARDING_COMPLETED_LEGACY, false)
            .commit()
    }

    fun ensurePermissionOnFeatureUse(
        activity: Activity,
        permission: String?,
        valueExplanationEl: String,
        valueExplanationEn: String,
        requestCode: Int
    ): Boolean {
        if (permission.isNullOrBlank()) return true
        if (ContextCompat.checkSelfPermission(activity, permission) == PackageManager.PERMISSION_GRANTED) {
            clearSkippedPermission(activity, permission)
            return true
        }

        val isEl = getSelectedLanguage(activity) == "el"
        AlertDialog.Builder(activity)
            .setTitle(if (isEl) "Γιατί χρειάζεται αυτή η άδεια;" else "Why is this permission needed?")
            .setMessage(if (isEl) valueExplanationEl else valueExplanationEn)
            .setPositiveButton(if (isEl) "Παραχώρηση τώρα" else "Grant now") { _, _ ->
                ActivityCompat.requestPermissions(activity, arrayOf(permission), requestCode)
            }
            .setNegativeButton(if (isEl) "Όχι τώρα" else "Not now") { _, _ ->
                recordSkippedPermission(activity, permission)
            }
            .show()

        return false
    }
}