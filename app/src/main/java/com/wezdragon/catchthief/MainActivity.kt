package com.wezdragon.catchthief

import android.Manifest
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.LocaleList
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private val tag = "MainActivityDebug"

    private lateinit var prefs: SecurityPreferences

    private var viewPager: ViewPager2? = null
    private var btnNavHome: LinearLayout? = null
    private var btnNavSettings: LinearLayout? = null
    private var btnNavLogs: LinearLayout? = null
    private var lineHome: View? = null
    private var lineSettings: View? = null
    private var lineLogs: View? = null
    private var btnHeaderMicAi: ImageButton? = null

    private var speechRecognizer: SpeechRecognizer? = null
    private var isListeningVoice = false
    private var isLeavingScreen = false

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

    private val settingsUpdatedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (::prefs.isInitialized) {
                syncServicesWithCurrentPrefs()
            }
        }
    }

    private val micPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (isLeavingScreen || isFinishing) return@registerForActivityResult
        if (granted) {
            startVoiceListening()
        } else {
            Toast.makeText(
                this,
                "Απαιτείται άδεια μικροφώνου για φωνητικές εντολές",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private val speechIntentLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isListeningVoice = false
        updateHeaderMicVisualState(false)
        if (isLeavingScreen || isFinishing) return@registerForActivityResult

        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS).orEmpty()
            if (matches.isNotEmpty()) {
                handleSpokenMatches(matches)
            }
        }
    }

    override fun attachBaseContext(newBase: Context) {
        val savedLang = resolveSavedLanguageCode(newBase)
        val wrappedContext = wrapContextWithLocale(newBase, savedLang)
        super.attachBaseContext(wrappedContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        applySavedLanguage()
        super.onCreate(savedInstanceState)

        try {
            isLeavingScreen = false
            prefs = SecurityPreferences(this)
            val isCompleted = prefs.onboardingCompleted ||
                OnboardingPrefsHelper.isOnboardingCompleted(this)

            if (!isCompleted) {
                startActivity(Intent(this, OnboardingActivity::class.java))
                finish()
                return
            }

            if (!prefs.onboardingCompleted) {
                prefs.onboardingCompleted = true
            }
            OnboardingPrefsHelper.markOnboardingCompleted(this)

            setContentView(R.layout.activity_main)
            bindViews()
            setupViewPager()
            setupNavigationListeners()
            selectTab(0)
            syncStateOnEnter()
        } catch (e: Exception) {
            Log.e(tag, "Σφάλμα κατά την εκκίνηση της MainActivity", e)
            Toast.makeText(
                this,
                "Σφάλμα εκκίνησης: ${e.localizedMessage ?: e.javaClass.simpleName}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onStart() {
        super.onStart()
        isLeavingScreen = false
        val filter = IntentFilter("com.wezdragon.catchthief.SETTINGS_UPDATED")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(settingsUpdatedReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(settingsUpdatedReceiver, filter)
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
            unregisterReceiver(settingsUpdatedReceiver)
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        isLeavingScreen = true
        stopVoiceListeningQuietly()
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        isLeavingScreen = false
        try {
            if (::prefs.isInitialized) {
                syncStateOnEnter()
            }
            updateHeaderMicVisibility(viewPager?.currentItem ?: 0)
        } catch (e: Exception) {
            Log.e(tag, "Σφάλμα στο onResume", e)
        }
    }

    private fun resolveSavedLanguageCode(ctx: Context): String {
        val lockedLang = OnboardingPrefsHelper.getSelectedLanguage(ctx)
        if (lockedLang.isNotBlank()) return lockedLang

        val tempLang = ctx.getSharedPreferences("wezdragon_onboarding_runtime", Context.MODE_PRIVATE)
            .getString("temp_selected_language", null)
        return tempLang?.takeIf { it.isNotBlank() } ?: "el"
    }

    private fun wrapContextWithLocale(ctx: Context, langCode: String): Context {
        val locale = Locale.forLanguageTag(langCode)
        Locale.setDefault(locale)

        val config = Configuration(ctx.resources.configuration)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            config.setLocale(locale)
            config.setLocales(LocaleList(locale))
            return ctx.createConfigurationContext(config)
        } else {
            @Suppress("DEPRECATION")
            config.locale = locale
            @Suppress("DEPRECATION")
            ctx.resources.updateConfiguration(config, ctx.resources.displayMetrics)
            return ctx
        }
    }

    private fun applySavedLanguage() {
        val langCode = resolveSavedLanguageCode(this)
        LocaleHelper.setLocale(this, langCode)
    }

    private fun bindViews() {
        viewPager = findViewById(R.id.viewPager)
        btnNavHome = findViewById(R.id.btnNavHome)
        btnNavSettings = findViewById(R.id.btnNavSettings)
        btnNavLogs = findViewById(R.id.btnNavLogs)
        lineHome = findViewById(R.id.lineHome)
        lineSettings = findViewById(R.id.lineSettings)
        lineLogs = findViewById(R.id.lineLogs)

        val headerMicId = resources.getIdentifier("btnHeaderMicAi", "id", packageName)
        if (headerMicId != 0) {
            btnHeaderMicAi = findViewById(headerMicId)
            btnHeaderMicAi?.bringToFront()
        }
    }

    private fun setupViewPager() {
        val pager = viewPager ?: return

        val fragments: List<Fragment> = listOf(
            HomeFragment(),
            SettingsFragment(),
            EvidenceFragment()
        )

        pager.adapter = MainPagerAdapter(this, fragments)
        pager.offscreenPageLimit = fragments.size
        pager.isUserInputEnabled = true
    }

    private fun setupNavigationListeners() {
        btnNavHome?.setOnClickListener {
            selectTab(0)
        }
        btnNavSettings?.setOnClickListener {
            selectTab(1)
        }
        btnNavLogs?.setOnClickListener {
            selectTab(2)
        }
        btnHeaderMicAi?.setOnClickListener {
            if (isLeavingScreen) return@setOnClickListener
            if (isListeningVoice) {
                stopVoiceListeningQuietly()
            } else {
                triggerVoiceActivation()
            }
        }

        viewPager?.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                updateTabIndicators(position)
                updateHeaderMicVisibility(position)
            }
        })
    }

    fun selectTab(index: Int) {
        val safeIndex = index.coerceIn(0, 2)
        viewPager?.setCurrentItem(safeIndex, true)
        updateTabIndicators(safeIndex)
        updateHeaderMicVisibility(safeIndex)
    }

    private fun updateTabIndicators(selectedIndex: Int) {
        lineHome?.visibility = if (selectedIndex == 0) View.VISIBLE else View.INVISIBLE
        lineSettings?.visibility = if (selectedIndex == 1) View.VISIBLE else View.INVISIBLE
        lineLogs?.visibility = if (selectedIndex == 2) View.VISIBLE else View.INVISIBLE
    }

    private fun updateHeaderMicVisibility(selectedIndex: Int) {
        if (selectedIndex == 0) {
            stopVoiceListeningQuietly()
            btnHeaderMicAi?.visibility = View.GONE
        } else {
            btnHeaderMicAi?.visibility = View.VISIBLE
            btnHeaderMicAi?.bringToFront()
        }
    }

    private fun syncStateOnEnter() {
        try {
            UninstallActivity.isAuthorizedUninstall = false
            prefs.resetFailedAttempts()
            syncServicesWithCurrentPrefs()
        } catch (e: Exception) {
            Log.e(tag, "Σφάλμα στο syncStateOnEnter", e)
        }
    }

    private fun syncServicesWithCurrentPrefs() {
        if (prefs.isShieldActive) {
            startSecurityServices()
        } else {
            stopSecurityServices()
        }
    }

    fun hideOnboarding() {
        try {
            prefs.onboardingCompleted = true
        } catch (_: Exception) {
        }
        OnboardingPrefsHelper.markOnboardingCompleted(this)
        applySavedLanguage()

        val containerId = resources.getIdentifier("onboardingContainer", "id", packageName)
        if (containerId != 0) {
            findViewById<View>(containerId)?.visibility = View.GONE
        }

        if (!isFinishing) {
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
        }
    }

    fun setProtectionEnabled(enable: Boolean) {
        prefs.isShieldActive = enable
        prefs.isProtectionEnabled = enable
        syncServicesWithCurrentPrefs()
        notifySettingsChanged()
    }

    private fun notifySettingsChanged() {
        try {
            sendBroadcast(Intent("com.wezdragon.catchthief.SETTINGS_UPDATED").apply {
                setPackage(packageName)
            })
        } catch (_: Exception) {
        }
    }

    fun openUninstallScreen() {
        startActivity(Intent(this, UninstallActivity::class.java))
    }

    fun openHelpScreen() {
        startActivity(Intent(this, HelpActivity::class.java))
    }

    fun openAboutScreen() {
        startActivity(Intent(this, AboutActivity::class.java))
    }

    private fun resolveSpeechLanguageTag(): String {
        val savedCode = resolveSavedLanguageCode(this).lowercase(Locale.ROOT)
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
        if (isLeavingScreen || isFinishing) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        startVoiceListening()
    }

    private fun updateHeaderMicVisualState(listening: Boolean) {
        btnHeaderMicAi?.alpha = if (listening) 1.0f else 0.9f
        btnHeaderMicAi?.scaleX = if (listening) 1.12f else 1.0f
        btnHeaderMicAi?.scaleY = if (listening) 1.12f else 1.0f
    }

    private fun startVoiceListening() {
        if (isLeavingScreen || isFinishing) return
        val speechLangTag = resolveSpeechLanguageTag()
        val recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, speechLangTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, speechLangTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
        }

        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            try {
                destroySpeechRecognizer()
                val recognizer = SpeechRecognizer.createSpeechRecognizer(this)
                speechRecognizer = recognizer
                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        if (isLeavingScreen) return
                        isListeningVoice = true
                        updateHeaderMicVisualState(true)
                    }

                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        isListeningVoice = false
                        updateHeaderMicVisualState(false)
                    }

                    override fun onError(error: Int) {
                        isListeningVoice = false
                        updateHeaderMicVisualState(false)
                    }

                    override fun onResults(results: Bundle?) {
                        isListeningVoice = false
                        updateHeaderMicVisualState(false)
                        if (isLeavingScreen || isFinishing) return
                        val matches = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            .orEmpty()
                        if (matches.isNotEmpty()) {
                            handleSpokenMatches(matches)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })

                isListeningVoice = true
                updateHeaderMicVisualState(true)
                recognizer.startListening(recognizerIntent)
                return
            } catch (_: Exception) {
                isListeningVoice = false
                updateHeaderMicVisualState(false)
            }
        }

        try {
            isListeningVoice = true
            updateHeaderMicVisualState(true)
            speechIntentLauncher.launch(recognizerIntent)
        } catch (_: Exception) {
            isListeningVoice = false
            updateHeaderMicVisualState(false)
        }
    }

    private fun stopVoiceListeningQuietly() {
        isListeningVoice = false
        updateHeaderMicVisualState(false)
        destroySpeechRecognizer()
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
                "κλεισε", "σβησε", "βγαλε", "σταματα", "παυσε", "απενεργοποιηση",
                "off", "stop", "disable"
            )
        )
    }

    private fun updateSingleFeatureQuietly(
        turnOn: Boolean,
        toastOn: String,
        toastOff: String,
        setter: (SecurityPreferences, Boolean) -> Unit
    ) {
        setter(prefs, turnOn)
        notifySettingsChanged()
        Toast.makeText(this, if (turnOn) toastOn else toastOff, Toast.LENGTH_SHORT).show()
    }

    private fun handleSpokenMatches(rawMatches: List<String>) {
        if (isLeavingScreen || isFinishing) return
        val candidates = rawMatches.map { normalizeGreek(it) }
        val primarySpoken = rawMatches.firstOrNull().orEmpty()
        val turnOff = hasTurnOffIntent(candidates)

        val matchedCommand = VoiceFeatureCommand.values().firstOrNull { cmd ->
            matchesAnyToken(candidates, cmd.triggers)
        }

        if (matchedCommand != null) {
            updateSingleFeatureQuietly(
                turnOn = !turnOff,
                toastOn = matchedCommand.toastOn,
                toastOff = matchedCommand.toastOff,
                setter = matchedCommand.applyState
            )
            return
        }

        if (turnOff) {
            setProtectionEnabled(false)
            Toast.makeText(this, "⚠️ Ασπίδα: OFF", Toast.LENGTH_SHORT).show()
            return
        }

        when {
            matchesAnyToken(candidates, listOf("αρχικη", "home", "main")) -> selectTab(0)
            matchesAnyToken(candidates, listOf("ρυθμισεις", "settings")) -> selectTab(1)
            matchesAnyToken(candidates, listOf("evidence", "logs", "καταγραφικο", "ιστορικο")) -> selectTab(2)
            else -> {
                if (primarySpoken.isNotBlank()) {
                    Toast.makeText(this, primarySpoken, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun startSecurityServices() {
        startServiceSafely(
            Intent(this, SecurityService::class.java),
            foreground = true
        )

        if (prefs.locationEnabled && hasLocationPermission()) {
            val trackIntent = Intent(this, LocationTrackingService::class.java).apply {
                action = LocationTrackingService.ACTION_START_TRACKING
            }
            startServiceSafely(trackIntent, foreground = true)
        } else {
            stopLocationServiceSafely()
        }
    }

    private fun stopSecurityServices() {
        try {
            stopService(Intent(this, SecurityService::class.java))
        } catch (_: Exception) {
        }
        stopLocationServiceSafely()
    }

    private fun stopLocationServiceSafely() {
        try {
            val stopTrackIntent = Intent(this, LocationTrackingService::class.java).apply {
                action = LocationTrackingService.ACTION_STOP_TRACKING
            }
            stopService(stopTrackIntent)
        } catch (_: Exception) {
        }
    }

    private fun startServiceSafely(intent: Intent, foreground: Boolean) {
        try {
            if (foreground) {
                ContextCompat.startForegroundService(this, intent)
            } else {
                startService(intent)
            }
        } catch (e: Exception) {
            Log.e(tag, "Σφάλμα εκκίνησης υπηρεσίας", e)
            Toast.makeText(
                this,
                "Δεν ήταν δυνατή η εκκίνηση της υπηρεσίας ασφαλείας.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun hasLocationPermission(): Boolean {
        val fineGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fineGranted || coarseGranted
    }

    private class MainPagerAdapter(
        fragmentActivity: FragmentActivity,
        private val fragments: List<Fragment>
    ) : FragmentStateAdapter(fragmentActivity) {

        override fun getItemCount(): Int = fragments.size

        override fun createFragment(position: Int): Fragment {
            return fragments.getOrElse(position) { fragments.first() }
        }
    }
}