package com.wezdragon.catchthief

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment

class SettingsFragment : Fragment() {

    private lateinit var tvLanguageSub: TextView

    // Πλήρης λίστα γλωσσών (Display Name με σημαία)
    private val languageDisplayNames = arrayOf(
        "Προεπιλογή συστήματος ⚙️",
        "Ελληνικά 🇬🇷",
        "English 🇬🇧",
        "Deutsch 🇩🇪",
        "Français 🇫🇷",
        "Español 🇪🇸",
        "Italiano 🇮🇹",
        "Português 🇵🇹",
        "Русский 🇷🇺",
        "Polski 🇵🇱",
        "Shqip 🇦🇱",
        "Türkçe 🇹🇷",
        "中文 🇨🇳",
        "العربية 🇸🇦",
        "Azərbaycan 🇦🇿",
        "বাংলা 🇧🇩",
        "Bahasa Indonesia 🇮🇩",
        "فارسی 🇮🇷",
        "हिन्दी 🇮🇳",
        "日本語 🇯🇵",
        "한국어 🇰🇷",
        "Dansk 🇩🇰",
        "Nederlands 🇳🇱",
        "ไทย 🇹🇭",
        "Українська 🇺🇦",
        "Tiếng Việt 🇻🇳",
        "Svenska 🇸🇪",
        "Čeština 🇨🇿",
        "Eesti 🇪🇪",
        "Suomi 🇫🇮",
        "Hrvatski 🇭🇷",
        "Magyar 🇭🇺",
        "עברית 🇮🇱",
        "ქართული 🇬🇪",
        "Bahasa Melayu 🇲🇾",
        "Norsk 🇳🇴",
        "தமிழ் 🇮🇳",
        "తెలుగు 🇮🇳",
        "اردو 🇵🇰"
    )

    // Αντίστοιχοι ISO κωδικοί Android
    private val languageCodes = arrayOf(
        "system", // 0: System Default
        "el",     // 1: Ελληνικά
        "en",     // 2: English
        "de",     // 3: Deutsch
        "fr",     // 4: Français
        "es",     // 5: Español
        "it",     // 6: Italiano
        "pt",     // 7: Português
        "ru",     // 8: Русский
        "pl",     // 9: Polski
        "sq",     // 10: Shqip
        "tr",     // 11: Türkçe
        "zh",     // 12: 中文
        "ar",     // 13: العربية
        "az",     // 14: Azərbaycan
        "bn",     // 15: বাংলা
        "in",     // 16: Bahasa Indonesia (Android code: in ή id)
        "fa",     // 17: فارسی
        "hi",     // 18: हिन्दी
        "ja",     // 19: 日本語
        "ko",     // 20: 한국어
        "da",     // 21: Dansk
        "nl",     // 22: Nederlands
        "th",     // 23: ไทย
        "uk",     // 24: Українська
        "vi",     // 25: Tiếng Việt
        "sv",     // 26: Svenska
        "cs",     // 27: Čeština
        "et",     // 28: Eesti
        "fi",     // 29: Suomi
        "hr",     // 30: Hrvatski
        "hu",     // 31: Magyar
        "iw",     // 32: עברית (Android standard code: iw)
        "ka",     // 33: ქართული
        "ms",     // 34: Bahasa Melayu
        "nb",     // 35: Norsk (Bokmål)
        "ta",     // 36: தமிழ்
        "te",     // 37: తెలుగు
        "ur"      // 38: اردو
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val root = inflater.inflate(R.layout.fragment_settings, container, false)

        val btnSelectLanguage: View = root.findViewById(R.id.btnSelectLanguage)
        tvLanguageSub = root.findViewById(R.id.tvLanguageSub)

        updateCurrentLanguageLabel()

        btnSelectLanguage.setOnClickListener {
            showLanguageDialog()
        }

        val btnUninstall: View? = root.findViewById(R.id.rowUninstall)
        btnUninstall?.setOnClickListener {
            val intent = Intent(requireContext(), UninstallActivity::class.java)
            startActivity(intent)
        }

        return root
    }

    private fun updateCurrentLanguageLabel() {
        val currentLang = LocaleHelper.getLanguage(requireContext())
        val index = languageCodes.indexOf(currentLang)
        tvLanguageSub.text = if (index != -1) {
            languageDisplayNames[index]
        } else {
            "Προεπιλογή συστήματος ⚙️"
        }
    }

    private fun showLanguageDialog() {
        val currentCode = LocaleHelper.getLanguage(requireContext())
        val checkedItem = languageCodes.indexOf(currentCode).let { if (it == -1) 0 else it }

        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle(getString(R.string.title_language))

        builder.setSingleChoiceItems(languageDisplayNames, checkedItem) { dialog, which ->
            val selectedCode = languageCodes[which]

            if (selectedCode == currentCode) {
                dialog.dismiss()
                return@setSingleChoiceItems
            }

            val act = requireActivity()
            LocaleHelper.setLocale(act, selectedCode)
            dialog.dismiss()

            // Πλήρης ανανέωση του Task stack ώστε να εφαρμοστεί παντού
            val intent = Intent(act, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            act.finish()
        }

        builder.setNegativeButton(android.R.string.cancel, null)
        builder.show()
    }
}