package com.wezdragon.catchthief

import android.Manifest
import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import java.util.Locale

class HomeFragment : Fragment() {

    private var btnMicAi: ImageButton? = null
    private var shieldContainer: View? = null
    private var layoutBottomProtectionBar: View? = null
    private var imgMainShield: ImageView? = null
    private var txtShieldBadge: TextView? = null
    private var txtProtectionStatus: TextView? = null
    private var switchProtectionToggle: SwitchCompat? = null

    private var isUpdatingSwitchProgrammatically = false
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListeningVoice = false
    private var isLeavingScreen = false
    private var commandExecutedInSession = false

    private val COLOR_GOLD = Color.parseColor("#FFCA28")
    private val COLOR_GOLD_MUTED = Color.parseColor("#8C6D1F")
    private val COLOR_TRACK_ON = Color.parseColor("#4DFFCA28")
    private val COLOR_TRACK_OFF = Color.parseColor("#26FFFFFF")
    private val COLOR_ACTIVE_GREEN = Color.parseColor("#00E676")

    private enum class VoiceFeatureCommand(
        val triggers: List<String>,
        val toastOn: String,
        val toastOff: String,
        val applyState: (SecurityPreferences, Boolean) -> Unit
    ) {
        FAILED_ATTEMPTS(
            triggers = listOf(
                "προσπαθεια", "προσπαθειες", "αποτυχημενες", "1η", "πρωτη",
                "attempt", "attempts", "failed", "first"
            ),
            toastOn = "🔐 Έλεγχος Προσπαθειών: ON",
            toastOff = "🔓 Έλεγχος Προσπαθειών: OFF",
            applyState = { p, enabled -> p.biometricLockEnabled = enabled }
        ),
        INTRUSION_ALERT(
            triggers = listOf(
                "παραβιαση", "ειδοποιηση", "αμεση",
                "intrusion", "alert", "breach"
            ),
            toastOn = "🚨 Ειδοποίηση Παραβίασης: ON",
            toastOff = "🔕 Ειδοποίηση Παραβίασης: OFF",
            applyState = { p, enabled -> p.immediateAlertEnabled = enabled }
        ),
        SOS_CONTROL(
            triggers = listOf(
                "sos", "εκτακτη", "ελεγχος",
                "emergency"
            ),
            toastOn = "🆘 Έλεγχος SOS: ON",
            toastOff = "🆘 Έλεγχος SOS: OFF",
            applyState = { p, enabled ->
                p.immediateAlertEnabled = enabled
                p.panicLockEnabled = enabled
            }
        ),
        CONTINUOUS_GPS(
            triggers = listOf(
                "gps", "τοποθεσια", "στιγμα", "εντοπισμος",
                "location", "tracking", "maps"
            ),
            toastOn = "🛰️ GPS: ON",
            toastOff = "🛰️ GPS: OFF",
            applyState = { p, enabled -> p.locationEnabled = enabled }
        ),
        SMART_SMS(
            triggers = listOf(
                "sms", "μηνυμα", "μηνυματα", "εξυπνο", "εξυπνος",
                "text", "message"
            ),
            toastOn = "📩 Εντολές SMS: ON",
            toastOff = "📩 Εντολές SMS: OFF",
            applyState = { p, enabled -> p.smartTrackingEnabled = enabled }
        ),
        BLOCK_POWER_MENU(
            triggers = listOf(
                "μενου", "τροφοδοσια", "power", "block", "μπλοκαρισμα"
            ),
            toastOn = "🛡️ Μπλοκάρισμα Μενού: ON",
            toastOff = "⚠️ Μπλοκάρισμα Μενού: OFF",
            applyState = { p, enabled -> p.blockPowerMenu = enabled }
        ),
        BLOCK_NOTIFICATION_SHADE(
            triggers = listOf(
                "κουρτινα", "μπαρα", "ειδοποιησεις",
                "shade", "notifications", "panel"
            ),
            toastOn = "🛡️ Μπλοκάρισμα Κουρτίνας: ON",
            toastOff = "⚠️ Μπλοκάρισμα Κουρτίνας: OFF",
            applyState = { p, enabled -> p.blockNotificationShade = enabled }
        ),
        FAKE_SHUTDOWN(
            triggers = listOf(
                "ψευτικο", "κλεισιμο",
                "fake", "shutdown"
            ),
            toastOn = "🛡️ Ψεύτικο Κλείσιμο: ON",
            toastOff = "⚠️ Ψεύτικο Κλείσιμο: OFF",
            applyState = { p, enabled -> p.fakeShutdownEnabled = enabled }
        ),
        PANIC_LOCK(
            triggers = listOf(
                "πανικος", "πανικο", "κλειδωμα",
                "panic", "lock"
            ),
            toastOn = "🔒 Πανικός: ON",
            toastOff = "🔓 Πανικός: OFF",
            applyState = { p, enabled -> p.panicLockEnabled = enabled }
        )
    }

    private val stateSyncReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (!isAdded || isLeavingScreen) return
            refreshProtectionUi()
        }
    }

    private val micPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!isAdded || isLeavingScreen) return@registerForActivityResult
        if (granted) {
            startVoiceListening()
        } else {
            Toast.makeText(
                requireContext(),
                "Απαιτείται άδεια μικροφώνου για φωνητικές εντολές",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private val deviceAdminLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (!isAdded || isLeavingScreen) return@registerForActivityResult
        refreshProtectionUi()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_home_supreme, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        isLeavingScreen = false
        bindViews(view)
        setupListeners()
        initSpeechRecognizerIfNeeded()
        refreshProtectionUi()
    }

    override fun onStart() {
        super.onStart()
        isLeavingScreen = false
        val ctx = context ?: return
        val filter = IntentFilter("com.wezdragon.catchthief.SETTINGS_UPDATED")
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ctx.registerReceiver(stateSyncReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                ctx.registerReceiver(stateSyncReceiver, filter)
            }
        } catch (_: Exception) {
        }
    }

    override fun onPause() {
        super.onPause()
        isLeavingScreen = true
        stopVoiceListeningQuietly()
    }

    override fun onStop() {
        super.onStop()
        isLeavingScreen = true
        stopVoiceListeningQuietly()
        try {
            context?.unregisterReceiver(stateSyncReceiver)
        } catch (_: Exception) {
        }
    }

    override fun onDestroyView() {
        isLeavingScreen = true
        stopVoiceListeningQuietly()
        destroySpeechRecognizer()
        super.onDestroyView()
    }

    override fun onResume() {
        super.onResume()
        isLeavingScreen = false
        initSpeechRecognizerIfNeeded()
        refreshProtectionUi()
    }

    private fun bindViews(view: View) {
        btnMicAi = view.findViewById(R.id.btnMicAi)
        shieldContainer = view.findViewById(R.id.shieldContainer)
        layoutBottomProtectionBar = view.findViewById(R.id.layoutBottomProtectionBar)
        imgMainShield = view.findViewById(R.id.imgMainShield)
        txtShieldBadge = view.findViewById(R.id.txtShieldBadge)
        txtProtectionStatus = view.findViewById(R.id.txtProtectionStatus)
        switchProtectionToggle = view.findViewById(R.id.switchProtectionToggle)

        btnMicAi?.bringToFront()
    }

    private fun setupListeners() {
        shieldContainer?.setOnClickListener(null)
        shieldContainer?.isClickable = false
        shieldContainer?.isFocusable = false
        imgMainShield?.setOnClickListener(null)
        imgMainShield?.isClickable = false
        imgMainShield?.isFocusable = false

        btnMicAi?.isClickable = true
        btnMicAi?.isFocusable = true
        btnMicAi?.isEnabled = true
        btnMicAi?.setOnClickListener {
            isLeavingScreen = false
            if (isListeningVoice) {
                stopVoiceListeningQuietly()
            } else {
                triggerVoiceActivation()
            }
        }

        layoutBottomProtectionBar?.setOnClickListener {
            val currentChecked = switchProtectionToggle?.isChecked ?: false
            switchProtectionToggle?.isChecked = !currentChecked
        }

        switchProtectionToggle?.setOnCheckedChangeListener { _, isChecked ->
            if (isUpdatingSwitchProgrammatically) return@setOnCheckedChangeListener
            if (isChecked) {
                enableProtectionWithAdmin()
            } else {
                disableProtection()
            }
        }
    }

    private fun getActiveLangCode(ctx: Context): String {
        val saved = OnboardingPrefsHelper.getSelectedLanguage(ctx)
        if (saved.isNotBlank()) return saved.lowercase(Locale.ROOT)

        val temp = ctx.getSharedPreferences("wezdragon_onboarding_runtime", Context.MODE_PRIVATE)
            .getString("temp_selected_language", "el")
        return (temp ?: "el").lowercase(Locale.ROOT)
    }

    private fun getLocalizedText(
        ctx: Context,
        stringResName: String,
        greekText: String,
        englishText: String
    ): String {
        val lang = getActiveLangCode(ctx)
        val resId = ctx.resources.getIdentifier(stringResName, "string", ctx.packageName)
        if (resId != 0) {
            val fromRes = ctx.getString(resId)
            if (fromRes.isNotBlank()) return fromRes
        }
        return if (lang.startsWith("el")) greekText else englishText
    }

    private fun refreshProtectionUi() {
        if (!isAdded) return
        val ctx = context ?: return
        val prefs = SecurityPreferences(ctx)
        val active = prefs.isShieldActive

        isUpdatingSwitchProgrammatically = true
        switchProtectionToggle?.isChecked = active
        switchProtectionToggle?.thumbTintList = ColorStateList.valueOf(if (active) COLOR_GOLD else COLOR_GOLD_MUTED)
        switchProtectionToggle?.trackTintList = ColorStateList.valueOf(if (active) COLOR_TRACK_ON else COLOR_TRACK_OFF)
        isUpdatingSwitchProgrammatically = false

        if (active) {
            txtProtectionStatus?.text = getLocalizedText(
                ctx,
                "protection_active",
                "Ενεργή Προστασία",
                "Protection Active"
            )
            txtProtectionStatus?.setTextColor(COLOR_GOLD)
            txtShieldBadge?.text = getLocalizedText(
                ctx,
                "badge_active",
                "ΕΝΕΡΓΗ",
                "ACTIVE"
            )
            txtShieldBadge?.setTextColor(COLOR_ACTIVE_GREEN)
            imgMainShield?.alpha = 1.0f
        } else {
            txtProtectionStatus?.text = getLocalizedText(
                ctx,
                "protection_disabled",
                "Ανενεργή Προστασία",
                "Protection Disabled"
            )
            txtProtectionStatus?.setTextColor(0xFFAAAAAA.toInt())
            txtShieldBadge?.text = getLocalizedText(
                ctx,
                "badge_disabled",
                "ΑΝΕΝΕΡΓΗ",
                "DISABLED"
            )
            txtShieldBadge?.setTextColor(0xFFFF2A55.toInt())
            imgMainShield?.alpha = 0.55f
        }
    }

    private fun enableProtectionWithAdmin() {
        val ctx = context ?: return
        val prefs = SecurityPreferences(ctx)
        prefs.isShieldActive = true
        prefs.isProtectionEnabled = true

        requestDeviceAdminIfNeeded(ctx)

        val mainAct = activity as? MainActivity
        if (mainAct != null) {
            mainAct.setProtectionEnabled(true)
        } else {
            try {
                ContextCompat.startForegroundService(ctx, Intent(ctx, SecurityService::class.java))
            } catch (_: Exception) {
            }
        }
        notifySettingsChanged(ctx)
        refreshProtectionUi()
        Toast.makeText(
            ctx,
            getLocalizedText(ctx, "toast_shield_on", "🛡️ Η Ασπίδα Ενεργοποιήθηκε", "🛡️ Shield Activated"),
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun disableProtection() {
        val ctx = context ?: return
        val prefs = SecurityPreferences(ctx)
        prefs.isShieldActive = false
        prefs.isProtectionEnabled = false

        val mainAct = activity as? MainActivity
        if (mainAct != null) {
            mainAct.setProtectionEnabled(false)
        } else {
            try {
                ctx.stopService(Intent(ctx, SecurityService::class.java))
            } catch (_: Exception) {
            }
        }
        notifySettingsChanged(ctx)
        refreshProtectionUi()
        Toast.makeText(
            ctx,
            getLocalizedText(ctx, "toast_shield_off", "⚠️ Η Ασπίδα Απενεργοποιήθηκε", "⚠️ Shield Disabled"),
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun notifySettingsChanged(ctx: Context) {
        try {
            ctx.sendBroadcast(Intent("com.wezdragon.catchthief.SETTINGS_UPDATED").apply {
                setPackage(ctx.packageName)
            })
        } catch (_: Exception) {
        }
    }

    private fun requestDeviceAdminIfNeeded(ctx: Context) {
        try {
            val dpm = ctx.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager ?: return
            val adminComponent = ComponentName(ctx, MyAdminReceiver::class.java)
            if (!dpm.isAdminActive(adminComponent)) {
                val explanation = getLocalizedText(
                    ctx,
                    "device_admin_explanation",
                    "Ενεργοποίηση άδειας διαχειριστή συσκευής για την προστασία CyberShield AI.",
                    "Enable Device Administrator permission for CyberShield AI protection."
                )
                val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                    putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
                    putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, explanation)
                }
                deviceAdminLauncher.launch(intent)
            }
        } catch (_: Exception) {
        }
    }

    private fun resolveSpeechLanguageTag(ctx: Context): String {
        val savedCode = getActiveLangCode(ctx)
        return when {
            savedCode.startsWith("el") -> "el-GR"
            savedCode.startsWith("en") -> "en-US"
            savedCode.startsWith("es") -> "es-ES"
            savedCode.startsWith("fr") -> "fr-FR"
            savedCode.startsWith("de") -> "de-DE"
            savedCode.startsWith("it") -> "it-IT"
            savedCode.startsWith("pt") -> "pt-PT"
            savedCode.startsWith("ru") -> "ru-RU"
            savedCode.startsWith("ar") -> "ar-SA"
            savedCode.startsWith("tr") -> "tr-TR"
            else -> Locale.getDefault().toLanguageTag()
        }
    }

    private fun triggerVoiceActivation() {
        if (!isAdded) return
        val ctx = context ?: return
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        startVoiceListening()
    }

    private fun updateMicVisualState(listening: Boolean) {
        btnMicAi?.alpha = if (listening) 1.0f else 0.9f
        btnMicAi?.scaleX = if (listening) 1.18f else 1.0f
        btnMicAi?.scaleY = if (listening) 1.18f else 1.0f
        btnMicAi?.imageTintList = ColorStateList.valueOf(
            if (listening) COLOR_ACTIVE_GREEN else Color.parseColor("#1F1300")
        )
    }

    private fun initSpeechRecognizerIfNeeded() {
        val ctx = context ?: return
        if (speechRecognizer != null) return
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) return

        try {
            val recognizer = SpeechRecognizer.createSpeechRecognizer(ctx)
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    if (!isAdded) return
                    isListeningVoice = true
                    updateMicVisualState(true)
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    isListeningVoice = false
                    updateMicVisualState(false)
                }

                override fun onError(error: Int) {
                    isListeningVoice = false
                    updateMicVisualState(false)
                    if (!isAdded || commandExecutedInSession) return

                    if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ||
                        error == SpeechRecognizer.ERROR_CLIENT
                    ) {
                        destroySpeechRecognizer()
                        initSpeechRecognizerIfNeeded()
                    }

                    val localCtx = context ?: return
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                            getLocalizedText(localCtx, "voice_no_match", "Δεν ακούστηκε καθαρή εντολή", "No speech recognized")
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                            getLocalizedText(localCtx, "voice_busy", "Το μικρόφωνο είναι απασχολημένο", "Microphone busy")
                        else ->
                            getLocalizedText(localCtx, "voice_retry", "Δοκίμασε ξανά τη φωνητική εντολή", "Please try again")
                    }
                    Toast.makeText(localCtx, msg, Toast.LENGTH_SHORT).show()
                    refreshProtectionUi()
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    if (!isAdded || commandExecutedInSession) return
                    val partials = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        .orEmpty()
                    if (partials.isNotEmpty() && tryExecuteCommandFromMatches(partials, isFinal = false)) {
                        commandExecutedInSession = true
                        isListeningVoice = false
                        updateMicVisualState(false)
                        try {
                            speechRecognizer?.cancel()
                        } catch (_: Exception) {
                        }
                    }
                }

                override fun onResults(results: Bundle?) {
                    isListeningVoice = false
                    updateMicVisualState(false)
                    if (!isAdded || commandExecutedInSession) return
                    val matches = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        .orEmpty()
                    if (matches.isNotEmpty()) {
                        commandExecutedInSession = tryExecuteCommandFromMatches(matches, isFinal = true)
                    } else {
                        refreshProtectionUi()
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            speechRecognizer = recognizer
        } catch (_: Exception) {
            speechRecognizer = null
        }
    }

    private fun startVoiceListening() {
        if (!isAdded) return
        val ctx = context ?: return

        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) {
            Toast.makeText(
                ctx,
                getLocalizedText(ctx, "voice_unavailable", "Δεν είναι διαθέσιμη η αναγνώριση φωνής", "Speech recognition unavailable"),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        initSpeechRecognizerIfNeeded()
        val recognizer = speechRecognizer ?: return

        val speechLangTag = resolveSpeechLanguageTag(ctx)
        val recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, speechLangTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, speechLangTag)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, ctx.packageName)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 400L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 200L)
        }

        try {
            commandExecutedInSession = false
            isListeningVoice = true
            updateMicVisualState(true)
            recognizer.startListening(recognizerIntent)
        } catch (_: Exception) {
            isListeningVoice = false
            updateMicVisualState(false)
            destroySpeechRecognizer()
        }
    }

    private fun stopVoiceListeningQuietly() {
        isListeningVoice = false
        updateMicVisualState(false)
        try {
            speechRecognizer?.cancel()
        } catch (_: Exception) {
        }
    }

    private fun destroySpeechRecognizer() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
    }

    private fun normalizeGreek(text: String): String {
        return text.lowercase(Locale.ROOT)
            .replace('ά', 'α')
            .replace('έ', 'ε')
            .replace('ή', 'η')
            .replace('ί', 'ι')
            .replace('ϊ', 'ι')
            .replace('ΐ', 'ι')
            .replace('ό', 'ο')
            .replace('ύ', 'υ')
            .replace('ϋ', 'υ')
            .replace('ΰ', 'υ')
            .replace('ώ', 'ω')
            .replace(Regex("[^a-zα-ω0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun matchesAnyToken(candidates: List<String>, triggers: List<String>): Boolean {
        val cleanTriggers = triggers.map { normalizeGreek(it) }.filter { it.isNotEmpty() }
        return candidates.any { phrase ->
            val cleanPhrase = normalizeGreek(phrase)
            val tokens = cleanPhrase.split(" ").filter { it.isNotEmpty() }
            cleanTriggers.any { trigger ->
                if (trigger.contains(" ")) {
                    cleanPhrase.contains(trigger)
                } else {
                    tokens.contains(trigger) || cleanPhrase.startsWith("$trigger ") || cleanPhrase == trigger
                }
            }
        }
    }

    private fun hasTurnOffIntent(candidates: List<String>): Boolean {
        return matchesAnyToken(
            candidates,
            listOf(
                "κλεισε", "σβησε", "βγαλε", "σταματα", "παυσε",
                "απενεργοποιηση", "απενεργοποιημενη", "απενεργοποιημενο", "απενεργοποιησει",
                "off", "stop", "disable", "disabled"
            )
        )
    }

    private fun hasShieldOffPhrase(candidates: List<String>): Boolean {
        return hasTurnOffIntent(candidates) || matchesAnyToken(
            candidates,
            listOf(
                "ασπιδα off", "προστασια off", "προστασιας off",
                "κλεισε την ασπιδα", "κλεισε ασπιδα",
                "απενεργοποιηση προστασιας", "απενεργοποιηση ασπιδας"
            )
        )
    }

    private fun hasShieldOnPhrase(candidates: List<String>): Boolean {
        return matchesAnyToken(
            candidates,
            listOf(
                "ενεργοποιηση", "ενεργοποιημενη", "ενεργοποιημενο", "ενεργοποιησε",
                "ανοιξε", "ξεκινα",
                "activate", "enable", "enabled", "start", "on",
                "ασπιδα on", "προστασια on", "προστασιας on",
                "ανοιξε την ασπιδα", "ανοιξε ασπιδα",
                "ενεργοποιηση προστασιας", "ενεργοποιηση ασπιδας"
            )
        )
    }

    private fun updateSingleFeatureQuietly(
        ctx: Context,
        turnOn: Boolean,
        toastOn: String,
        toastOff: String,
        setter: (SecurityPreferences, Boolean) -> Unit
    ) {
        val prefs = SecurityPreferences(ctx)
        setter(prefs, turnOn)
        notifySettingsChanged(ctx)
        refreshProtectionUi()
        Toast.makeText(ctx, if (turnOn) toastOn else toastOff, Toast.LENGTH_SHORT).show()
    }

    private fun tryExecuteCommandFromMatches(rawMatches: List<String>, isFinal: Boolean): Boolean {
        if (!isAdded) return false
        val ctx = context ?: return false
        val candidates = rawMatches.map { normalizeGreek(it) }
        val primarySpoken = rawMatches.firstOrNull().orEmpty()

        val matchedCommand = VoiceFeatureCommand.values().firstOrNull { cmd ->
            matchesAnyToken(candidates, cmd.triggers)
        }

        if (matchedCommand != null) {
            val turnOff = hasTurnOffIntent(candidates)
            val turnOn = hasShieldOnPhrase(candidates)
            if (!isFinal && !turnOff && !turnOn) return false

            updateSingleFeatureQuietly(
                ctx = ctx,
                turnOn = !turnOff,
                toastOn = matchedCommand.toastOn,
                toastOff = matchedCommand.toastOff,
                setter = matchedCommand.applyState
            )
            return true
        }

        val shieldOff = hasShieldOffPhrase(candidates)
        val shieldOn = hasShieldOnPhrase(candidates)

        if (shieldOff && !shieldOn) {
            disableProtection()
            return true
        }

        if (shieldOn && !shieldOff) {
            enableProtectionWithAdmin()
            return true
        }

        when {
            matchesAnyToken(candidates, listOf("αρχικη", "home", "main")) -> {
                (activity as? MainActivity)?.selectTab(0)
                return true
            }

            matchesAnyToken(candidates, listOf("ρυθμισεις", "settings")) -> {
                (activity as? MainActivity)?.selectTab(1)
                return true
            }

            matchesAnyToken(candidates, listOf("evidence", "logs", "καταγραφικο", "ιστορικο")) -> {
                (activity as? MainActivity)?.selectTab(2)
                return true
            }

            else -> {
                if (isFinal) {
                    refreshProtectionUi()
                    if (primarySpoken.isNotBlank()) {
                        Toast.makeText(ctx, primarySpoken, Toast.LENGTH_SHORT).show()
                    }
                }
                return false
            }
        }
    }
}