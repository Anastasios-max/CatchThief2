package com.wezdragon.catchthief

import android.Manifest
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.Button
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import java.util.Locale

class OnboardingFragment : Fragment() {

    companion object {
        private const val ARG_START_PHASE = "arg_start_phase"
        private const val PREFS_NAME = "wezdragon_onboarding_runtime"
        private const val KEY_TEMP_LANG = "temp_selected_language"

        fun newInstance(startPhase: Int = 1): OnboardingFragment {
            return OnboardingFragment().apply {
                arguments = Bundle().apply {
                    putInt(ARG_START_PHASE, startPhase.coerceIn(1, 8))
                }
            }
        }
    }

    private data class PhaseSpec(
        val phase: Int,
        val keyPrefix: String,
        val badgeEl: String,
        val badgeEn: String,
        val titleEl: String,
        val titleEn: String,
        val subtitleEl: String,
        val subtitleEn: String,
        val permissions: List<String>,
        val rationaleEn: String,
        val rationaleEl: String,
        val drawableName: String
    )

    private data class LangOption(val code: String, val flag: String, val label: String)

    private val languages52: List<LangOption> by lazy {
        listOf(
            LangOption("el", "🇬🇷", "Ελληνικά"),
            LangOption("en", "🇺🇸", "English"),
            LangOption("es", "🇪🇸", "Español"),
            LangOption("fr", "🇫🇷", "Français"),
            LangOption("de", "🇩🇪", "Deutsch"),
            LangOption("it", "🇮🇹", "Italiano"),
            LangOption("pt", "🇵🇹", "Português"),
            LangOption("ru", "🇷🇺", "Русский"),
            LangOption("ar", "🇸🇦", "العربية"),
            LangOption("tr", "🇹🇷", "Türkçe"),
            LangOption("nl", "🇳🇱", "Nederlands"),
            LangOption("sv", "🇸🇪", "Svenska"),
            LangOption("no", "🇳🇴", "Norsk"),
            LangOption("da", "🇩🇰", "Dansk"),
            LangOption("fi", "🇫🇮", "Suomi"),
            LangOption("pl", "🇵🇱", "Polski"),
            LangOption("cs", "🇨🇿", "Čeština"),
            LangOption("sk", "🇸🇰", "Slovenčina"),
            LangOption("hu", "🇭🇺", "Magyar"),
            LangOption("ro", "🇷🇴", "Română"),
            LangOption("bg", "🇧🇬", "Български"),
            LangOption("hr", "🇭🇷", "Hrvatski"),
            LangOption("sr", "🇷🇸", "Српски"),
            LangOption("uk", "🇺🇦", "Українська"),
            LangOption("he", "🇮🇱", "עברית"),
            LangOption("hi", "🇮🇳", "हिन्दी"),
            LangOption("bn", "🇧🇩", "বাংলা"),
            LangOption("ta", "🇮🇳", "தமிழ்"),
            LangOption("te", "🇮🇳", "తెలుగు"),
            LangOption("mr", "🇮🇳", "मराठी"),
            LangOption("gu", "🇮🇳", "ગુજરાતી"),
            LangOption("ur", "🇵🇰", "اردو"),
            LangOption("fa", "🇮🇷", "فارسی"),
            LangOption("th", "🇹🇭", "ไทย"),
            LangOption("vi", "🇻🇳", "Tiếng Việt"),
            LangOption("id", "🇮🇩", "Bahasa Indonesia"),
            LangOption("ms", "🇲🇾", "Bahasa Melayu"),
            LangOption("fil", "🇵🇭", "Filipino"),
            LangOption("zh", "🇨🇳", "中文"),
            LangOption("ja", "🇯🇵", "日本語"),
            LangOption("ko", "🇰🇷", "한국어"),
            LangOption("sw", "🇰🇪", "Kiswahili"),
            LangOption("af", "🇿🇦", "Afrikaans"),
            LangOption("sq", "🇦🇱", "Shqip"),
            LangOption("ka", "🇬🇪", "ქართული"),
            LangOption("hy", "🇦🇲", "Հայերեն"),
            LangOption("az", "🇦🇿", "Azərbaycanca"),
            LangOption("kk", "🇰🇿", "Қазақша"),
            LangOption("uz", "🇺🇿", "Oʻzbekcha"),
            LangOption("et", "🇪🇪", "Eesti"),
            LangOption("lv", "🇱🇻", "Latviešu"),
            LangOption("lt", "🇱🇹", "Lietuvių")
        )
    }

    private val phases: List<PhaseSpec> by lazy {
        listOf(
            PhaseSpec(
                1,
                "onb_p1",
                "STANDBY",
                "STANDBY",
                "Καλώς όρισες.\nΕίμαι το CyberShield",
                "Welcome.\nI am CyberShield",
                "24/7 Ενεργή Φύλαξη & Προστασία Συσκευής",
                "24/7 Active Guard & Device Protection",
                emptyList(),
                "",
                "",
                "phase_1_standby"
            ),
            PhaseSpec(
                2,
                "onb_p2",
                "INTRUDER CAPTURE & AI",
                "INTRUDER CAPTURE & AI",
                "Καταγραφή & Φωνητικές Εντολές AI",
                "Capture & AI Voice Commands",
                "Πες: «Ενεργοποίηση ασπίδας», «Πανικός» ή «Ψεύτικο κλείσιμο»",
                "Say: \"Activate shield\", \"Panic lock\" or \"Fake shutdown\"",
                listOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO),
                "Camera and microphone permissions are used for intrusion capture and CyberShield AI voice commands (e.g. \"Activate shield\", \"Panic lock\", \"Fake shutdown\").",
                "Η άδεια κάμερας και μικροφώνου χρησιμοποιείται για καταγραφή παραβίασης και φωνητικές εντολές AI (π.χ. «Ενεργοποίηση ασπίδας», «Πανικός», «Ψεύτικο κλείσιμο»).",
                "phase_2_intruder"
            ),
            PhaseSpec(
                3,
                "onb_p3",
                "EVIDENCE VAULT",
                "EVIDENCE VAULT",
                "Αποθήκευση Αποδεικτικών",
                "Evidence Storage",
                "Τοπική φύλαξη αρχείων καταγραφής",
                "Local storage for captured evidence",
                if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                    listOf(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                } else {
                    emptyList()
                },
                "Storage permission saves local evidence on supported Android versions.",
                "Η άδεια αποθήκευσης αποθηκεύει τοπικά αρχεία σε υποστηριζόμενες εκδόσεις.",
                "phase_3_evidence"
            ),
            PhaseSpec(
                4,
                "onb_p4",
                "GPS RADAR",
                "GPS RADAR",
                "Εντοπισμός Τοποθεσίας",
                "Location Tracking",
                "Συνεχής εντοπισμός GPS & εντολές SMS",
                "Continuous GPS tracking & SMS commands",
                listOf(Manifest.permission.ACCESS_FINE_LOCATION),
                "Location permission is used only when locating or tracking the device.",
                "Η άδεια τοποθεσίας χρησιμοποιείται μόνο όταν εντοπίζεται η συσκευή.",
                "phase_4_radar"
            ),
            PhaseSpec(
                5,
                "onb_p5",
                "INSTANT ALERT",
                "INSTANT ALERT",
                "Άμεσες Ειδοποιήσεις",
                "Instant Alerts",
                "Άμεση ενημέρωση για κάθε συμβάν",
                "Immediate alerts on security events",
                if (Build.VERSION.SDK_INT >= 33) {
                    listOf(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    emptyList()
                },
                "Notifications permission ensures alerts reach you immediately.",
                "Η άδεια ειδοποιήσεων εξασφαλίζει ότι λαμβάνεις άμεσα ειδοποιήσεις.",
                "phase_5_alert"
            ),
            PhaseSpec(
                6,
                "onb_p6",
                "STEALTH MODE",
                "STEALTH MODE",
                "Αθόρυβη Λειτουργία",
                "Stealth Mode",
                "Ψεύτικη απενεργοποίηση & μπλοκάρισμα κουμπιών",
                "Fake shutdown & power menu protection",
                emptyList(),
                "",
                "",
                "phase_6_stealth"
            ),
            PhaseSpec(
                7,
                "onb_p7",
                "PRIVACY GUARD",
                "PRIVACY GUARD",
                "Προστασία Ιδιωτικότητας",
                "Privacy Guard",
                "Έλεγχος δεδομένων και ασφάλειας",
                "Data and security control",
                emptyList(),
                "",
                "",
                "phase_7_privacy"
            ),
            PhaseSpec(
                8,
                "onb_p8",
                "FULL SHIELD",
                "FULL SHIELD",
                "Έτοιμο για Προστασία",
                "Ready to Protect",
                "Ολοκλήρωση αρχικής ρύθμισης",
                "Initial setup complete",
                emptyList(),
                "",
                "",
                "phase_8_shield"
            )
        )
    }

    private var currentPhaseIndex = 0
    private var pendingPermissionsAfterDialog: List<String> = emptyList()
    private var userManuallySelectedLanguage = false
    private var activeLanguageCode: String = "el"

    private var floatingLangPulseAnimator: ObjectAnimator? = null
    private var guardianPulseAnimator: ObjectAnimator? = null

    private var languageSelectorContainer: View? = null
    private var btnCurrentLanguage: View? = null
    private var tvSelectedFlag: TextView? = null
    private var tvSelectedLangName: TextView? = null
    private var ivPhaseGif: ImageView? = null
    private var tvPhaseBadge: TextView? = null
    private var tvPhaseTitle: TextView? = null
    private var tvPhaseSubtitle: TextView? = null
    private var tvProgressText: TextView? = null
    private var tvPhaseStepName: TextView? = null
    private var progressBarOnboarding: ProgressBar? = null
    private var btnPrevious: Button? = null
    private var btnNext: Button? = null
    private var btnSkip: Button? = null

    private val stepPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val ctx = context ?: return@registerForActivityResult
        val spec = phases.getOrNull(currentPhaseIndex) ?: return@registerForActivityResult
        val requested = if (results.isNotEmpty()) results.keys.toList() else pendingPermissionsAfterDialog
        pendingPermissionsAfterDialog = emptyList()

        requested.forEach { perm ->
            val granted = results[perm] == true ||
                ContextCompat.checkSelfPermission(ctx, perm) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                OnboardingPrefsHelper.clearSkippedPermission(ctx, perm)
            } else {
                OnboardingPrefsHelper.recordSkippedPhase(ctx, spec.phase, perm)
            }
        }

        advancePhaseOrFinish()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_onboarding, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        bindViews(view)

        val ctx = requireContext()
        val prefsLang = OnboardingPrefsHelper.getSelectedLanguage(ctx)
        val tempLang = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TEMP_LANG, null)
        activeLanguageCode = tempLang ?: prefsLang.ifBlank { "el" }

        applyAndLockLanguage(ctx, activeLanguageCode)

        val startPhase = arguments?.getInt(ARG_START_PHASE, 1) ?: 1
        currentPhaseIndex = (startPhase - 1).coerceIn(0, phases.lastIndex)

        setupLanguageSelector()
        startAmbientMotion()

        btnPrevious?.setOnClickListener {
            if (currentPhaseIndex > 0) {
                currentPhaseIndex--
                renderCurrentPhase()
            }
        }

        btnNext?.setOnClickListener {
            handleNextAction()
        }

        btnSkip?.setOnClickListener {
            handleSkipAction()
        }

        renderCurrentPhase()
    }

    private fun applyAndLockLanguage(ctx: Context, langCode: String) {
        activeLanguageCode = langCode
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TEMP_LANG, langCode)
            .commit()

        try {
            SecurityPreferences(ctx).appLanguage = langCode
        } catch (_: Exception) {
        }
        OnboardingPrefsHelper.lockLanguage(ctx, langCode)
        LocaleHelper.setLocale(ctx, langCode)
    }

    private fun bindViews(view: View) {
        languageSelectorContainer = view.findViewById(R.id.languageSelectorContainer)
        btnCurrentLanguage = view.findViewById(R.id.btnCurrentLanguage)
        tvSelectedFlag = view.findViewById(R.id.tvSelectedFlag)
        tvSelectedLangName = view.findViewById(R.id.tvSelectedLangName)
        ivPhaseGif = view.findViewById(R.id.ivPhaseGif)
        tvPhaseBadge = view.findViewById(R.id.tvPhaseBadge)
        tvPhaseTitle = view.findViewById(R.id.tvPhaseTitle)
        tvPhaseSubtitle = view.findViewById(R.id.tvPhaseSubtitle)
        tvProgressText = view.findViewById(R.id.tvProgressText)
        tvPhaseStepName = view.findViewById(R.id.tvPhaseStepName)
        progressBarOnboarding = view.findViewById(R.id.progressBarOnboarding)
        btnPrevious = view.findViewById(R.id.btnPrevious)
        btnNext = view.findViewById(R.id.btnNext)
        btnSkip = view.findViewById(R.id.btnSkip)
    }

    private fun startAmbientMotion() {
        languageSelectorContainer?.let { langView ->
            floatingLangPulseAnimator?.cancel()
            val sX = PropertyValuesHolder.ofFloat(View.SCALE_X, 1.0f, 1.03f, 1.0f)
            val sY = PropertyValuesHolder.ofFloat(View.SCALE_Y, 1.0f, 1.03f, 1.0f)
            floatingLangPulseAnimator = ObjectAnimator.ofPropertyValuesHolder(langView, sX, sY).apply {
                duration = 3500L
                repeatCount = ValueAnimator.INFINITE
                interpolator = AccelerateDecelerateInterpolator()
                start()
            }
        }

        ivPhaseGif?.let { bgView ->
            guardianPulseAnimator?.cancel()
            val sX = PropertyValuesHolder.ofFloat(View.SCALE_X, 1.0f, 1.025f, 1.0f)
            val sY = PropertyValuesHolder.ofFloat(View.SCALE_Y, 1.0f, 1.025f, 1.0f)
            guardianPulseAnimator = ObjectAnimator.ofPropertyValuesHolder(bgView, sX, sY).apply {
                duration = 4000L
                repeatCount = ValueAnimator.INFINITE
                interpolator = AccelerateDecelerateInterpolator()
                start()
            }
        }
    }

    override fun onDestroyView() {
        floatingLangPulseAnimator?.cancel()
        floatingLangPulseAnimator = null
        guardianPulseAnimator?.cancel()
        guardianPulseAnimator = null
        languageSelectorContainer = null
        btnCurrentLanguage = null
        tvSelectedFlag = null
        tvSelectedLangName = null
        ivPhaseGif = null
        tvPhaseBadge = null
        tvPhaseTitle = null
        tvPhaseSubtitle = null
        tvProgressText = null
        tvPhaseStepName = null
        progressBarOnboarding = null
        btnPrevious = null
        btnNext = null
        btnSkip = null
        super.onDestroyView()
    }

    private fun isGreek(): Boolean = activeLanguageCode.lowercase(Locale.ROOT).startsWith("el")

    private fun tr(resName: String, elFallback: String, enFallback: String): String {
        val ctx = context ?: return if (isGreek()) elFallback else enFallback
        val resId = ctx.resources.getIdentifier(resName, "string", ctx.packageName)
        if (resId != 0) {
            val str = ctx.getString(resId)
            if (str.isNotBlank()) return str
        }
        return if (isGreek()) elFallback else enFallback
    }

    private fun setupLanguageSelector() {
        updateSelectedLanguageLabel()
        btnCurrentLanguage?.setOnClickListener {
            showLanguagePickerDialog()
        }
    }

    private fun updateSelectedLanguageLabel() {
        val current = languages52.firstOrNull { it.code == activeLanguageCode } ?: languages52.first()
        tvSelectedFlag?.text = current.flag
        tvSelectedLangName?.text = current.label
    }

    private fun showLanguagePickerDialog() {
        val ctx = context ?: return
        val labels = languages52.map { "${it.flag}  ${it.label}" }.toTypedArray()
        val selectedIdx = languages52.indexOfFirst { it.code == activeLanguageCode }.takeIf { it >= 0 } ?: 0

        AlertDialog.Builder(ctx)
            .setTitle(tr("dialog_select_language_title", "Επιλογή γλώσσας", "Select language"))
            .setSingleChoiceItems(labels, selectedIdx) { dialog, which ->
                val chosen = languages52.getOrNull(which) ?: return@setSingleChoiceItems
                userManuallySelectedLanguage = true
                applyAndLockLanguage(ctx, chosen.code)
                updateSelectedLanguageLabel()
                renderCurrentPhase()
                dialog.dismiss()
            }
            .setNegativeButton(tr("btn_close", "Κλείσιμο", "Close"), null)
            .show()
    }

    private fun renderCurrentPhase() {
        val ctx = context ?: return
        val spec = phases[currentPhaseIndex]

        languageSelectorContainer?.visibility = if (spec.phase == 1) View.VISIBLE else View.GONE
        updateSelectedLanguageLabel()

        val badgeText = tr("${spec.keyPrefix}_badge", spec.badgeEl, spec.badgeEn)
        val titleText = tr("${spec.keyPrefix}_title", spec.titleEl, spec.titleEn)
        val subtitleText = tr("${spec.keyPrefix}_subtitle", spec.subtitleEl, spec.subtitleEn)

        tvPhaseBadge?.text = badgeText
        tvPhaseTitle?.text = titleText
        tvPhaseSubtitle?.text = subtitleText

        tvPhaseStepName?.text = "${spec.phase}/${phases.size} • $badgeText"
        val progressWord = tr("onb_progress_label", "Πρόοδος", "Progress")
        tvProgressText?.text = "$progressWord ${spec.phase}/${phases.size}"

        progressBarOnboarding?.max = phases.size
        progressBarOnboarding?.progress = spec.phase

        btnPrevious?.visibility = if (currentPhaseIndex == 0) View.INVISIBLE else View.VISIBLE
        btnPrevious?.text = tr("onb_btn_back", "ΠΙΣΩ", "BACK")

        val isLastPhase = currentPhaseIndex == phases.lastIndex
        btnNext?.text = if (isLastPhase) {
            tr("onb_btn_start", "ΕΝΑΡΞΗ", "START")
        } else {
            tr("onb_btn_next", "ΕΠΟΜΕΝΟ", "NEXT")
        }

        btnSkip?.text = tr("onb_btn_skip", "ΠΑΡΑΛΕΙΨΗ", "SKIP")

        loadPhaseGif(ctx, spec.drawableName)
    }

    private fun loadPhaseGif(ctx: Context, drawableName: String) {
        if (!isAdded || activity?.isFinishing == true) return
        val bgView = ivPhaseGif ?: return
        val resId = resources.getIdentifier(drawableName, "drawable", ctx.packageName)
        if (resId != 0) {
            Glide.with(ctx).load(resId).into(bgView)
        }
    }

    private fun handleNextAction() {
        val ctx = context ?: return
        val spec = phases[currentPhaseIndex]

        if (spec.phase == 1) {
            applyAndLockLanguage(ctx, activeLanguageCode)
        }

        val missingPerms = spec.permissions.filter { perm ->
            ContextCompat.checkSelfPermission(ctx, perm) != PackageManager.PERMISSION_GRANTED
        }

        if (missingPerms.isNotEmpty()) {
            showPermissionRationaleAndRequest(spec, missingPerms)
            return
        }

        spec.permissions.forEach { perm ->
            OnboardingPrefsHelper.clearSkippedPermission(ctx, perm)
        }

        advancePhaseOrFinish()
    }

    private fun showPermissionRationaleAndRequest(spec: PhaseSpec, permissions: List<String>) {
        val act = activity ?: return
        pendingPermissionsAfterDialog = permissions

        AlertDialog.Builder(act)
            .setTitle(tr("onb_perm_dialog_title", "Γιατί χρειάζεται αυτή η άδεια;", "Why is this permission needed?"))
            .setMessage(tr("${spec.keyPrefix}_rationale", spec.rationaleEl, spec.rationaleEn))
            .setPositiveButton(tr("onb_perm_continue", "Συνέχεια", "Continue")) { _, _ ->
                stepPermissionsLauncher.launch(permissions.toTypedArray())
            }
            .setNegativeButton(tr("onb_perm_skip", "Παράλειψη", "Skip")) { _, _ ->
                pendingPermissionsAfterDialog = emptyList()
                permissions.forEach { perm ->
                    OnboardingPrefsHelper.recordSkippedPhase(act, spec.phase, perm)
                }
                advancePhaseOrFinish()
            }
            .setCancelable(false)
            .show()
    }

    private fun handleSkipAction() {
        val ctx = context ?: return
        val spec = phases[currentPhaseIndex]
        applyAndLockLanguage(ctx, activeLanguageCode)
        spec.permissions.forEach { perm ->
            OnboardingPrefsHelper.recordSkippedPhase(ctx, spec.phase, perm)
        }
        advancePhaseOrFinish()
    }

    private fun advancePhaseOrFinish() {
        if (currentPhaseIndex < phases.lastIndex) {
            currentPhaseIndex++
            renderCurrentPhase()
        } else {
            finishOnboarding()
        }
    }

    private fun finishOnboarding() {
        val ctx = context ?: return
        applyAndLockLanguage(ctx, activeLanguageCode)
        try {
            SecurityPreferences(ctx).onboardingCompleted = true
        } catch (_: Exception) {
        }
        OnboardingPrefsHelper.markOnboardingCompleted(ctx)

        val mainAct = activity as? MainActivity
        if (mainAct != null) {
            mainAct.hideOnboarding()
        } else {
            val intent = Intent(ctx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            activity?.finish()
        }
    }
}