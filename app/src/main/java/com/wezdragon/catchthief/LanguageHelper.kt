package com.wezdragon.catchthief

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.Build
import java.util.Locale

/**
 * CYBERSHIELD AI 2026 - ΕΝΙΑΙΟ ΣΥΣΤΗΜΑ ΓΛΩΣΣΑΣ
 * - Επιλογή ΜΟΝΟ στη Φάση 1 του onboarding. Από εκεί και πέρα η γλώσσα ακολουθεί παντού:
 *   Φάσεις 2-8, Home, Settings, Evidence, Dialogs, Notifications.
 * - Μετά το onboarding, η αλλαγή γίνεται από Settings (και από γρήγορη συντόμευση στο Home που ανοίγει Settings).
 * - Δουλεύει ΠΡΑΓΜΑΤΙΚΑ: αποθηκεύεται, εφαρμόζεται σε attachBaseContext, κάνει recreate.
 * - Καμία hard-coded φράση. Όλα από @string / values-*
 * - Αγγλικά = global βάση, Ελληνικά + 50+ γλώσσες.
 */
object LanguageHelper {
    private const val PREFS = "cybershield_lang"
    private const val KEY = "app_language"
    const val DEFAULT = "en"

    // 50+ γλώσσες - κωδικοί BCP 47
    val SUPPORTED: List<String> = listOf(
        "en","el","es","fr","de","it","pt","nl","ar","tr","ru","uk","pl","ro","bg","sr","hr","cs","sk","sl","hu","fi","sv","da","no","is","et","lv","lt","sq","mk","bs","ca","eu","gl","cy","ga","mt","he","fa","ur","hi","bn","ta","te","mr","th","vi","id","ms","fil","ko","ja","zh"
    )

    fun getLanguage(context: Context): String {
        val p: SharedPreferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return p.getString(KEY, DEFAULT) ?: DEFAULT
    }

    fun setLanguage(context: Context, code: String) {
        val safe = if (code in SUPPORTED) code else DEFAULT
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, safe).apply()
    }

    fun getLocale(context: Context): Locale {
        val code = getLanguage(context)
        // Για zh -> zh-Hans, για fil -> fil, κλπ. Κρατάμε απλό: Locale.forLanguageTag
        return try { Locale.forLanguageTag(code) } catch (e: Exception) { Locale.ENGLISH }
    }

    /** Κάλεσέ το ΠΑΝΤΑ στο attachBaseContext() κάθε Activity (Onboarding, Home, Settings, Evidence) */
    fun wrap(base: Context): Context {
        val locale = getLocale(base)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        // Για Android 13+ το per-app locale γίνεται από το σύστημα, αλλά το δικό μας wrap καλύπτει όλα τα API
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
            base.createConfigurationContext(config)
        } else {
            @Suppress("DEPRECATION")
            base.resources.updateConfiguration(config, base.resources.displayMetrics)
            base
        }
    }

    /** Όταν ο χρήστης αλλάζει γλώσσα στη Φάση 1 ή στα Settings */
    fun applyAndRecreate(activity: android.app.Activity, code: String) {
        setLanguage(activity, code)
        activity.recreate()
    }
}
