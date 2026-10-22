package com.wezdragon.catchthief

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.provider.Settings
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.wezdragon.catchthief.data.SecurityPreferences
import com.wezdragon.catchthief.services.CyberAccessibilityService

class SettingsFragment : Fragment() {

    private lateinit var tvLanguageSub: TextView
    private lateinit var prefs: SecurityPreferences
    private lateinit var tvCustomSoundPath: TextView

    private var switchBlockPowerRef: SwitchCompat? = null
    private var switchBlockQuickSettingsRef: SwitchCompat? = null

    // Permissions για Φωτογραφία και Ήχο
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val audioGranted = permissions[Manifest.permission.RECORD_AUDIO] ?: false
        val cameraGranted = permissions[Manifest.permission.CAMERA] ?: false

        if (!audioGranted || !cameraGranted) {
            Toast.makeText(
                requireContext(),
                "Camera & Microphone permissions required!",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // Permission για Τοποθεσία GPS
    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val fineLocation = perms[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseLocation = perms[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false

        if (!fineLocation && !coarseLocation) {
            Toast.makeText(
                requireContext(),
                "Location permission required for GPS Tracking!",
                Toast.LENGTH_LONG
            ).show()
            prefs.locationEnabled = false
        }
    }

    // Επιλογή Custom Ήχου
    private val soundPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { selectedUri ->
            try {
                requireContext().contentResolver.takePersistableUriPermission(
                    selectedUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {}

            val fileName = getFileNameFromUri(selectedUri) ?: "Custom Audio"
            prefs.customAlarmSoundUri = selectedUri.toString()
            prefs.customAlarmSoundName = fileName
            tvCustomSoundPath.text = "📂 $fileName"
            Toast.makeText(requireContext(), fileName, Toast.LENGTH_SHORT).show()
        }
    }

    // Permissions για Offline SMS Tracking
    private var trackingSwitchRef: SwitchCompat? = null
    private val smsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val smsSend = perms[Manifest.permission.SEND_SMS] ?: false
        val smsReceive = perms[Manifest.permission.RECEIVE_SMS] ?: false
        val phoneState = perms[Manifest.permission.READ_PHONE_STATE] ?: false

        if (!smsSend || !smsReceive || !phoneState) {
            Toast.makeText(
                requireContext(),
                "SMS & Phone State permissions required!",
                Toast.LENGTH_LONG
            ).show()
            trackingSwitchRef?.isChecked = false
            prefs.smartTrackingEnabled = false
        }
    }

    private val languageDisplayNames = arrayOf(
        "Προεπιλογή συστήματος ⚙️", "Ελληνικά 🇬🇷", "English 🇬🇧", "Deutsch 🇩🇪", "Français 🇫🇷",
        "Español 🇪🇸", "Italiano 🇮🇹", "Português 🇵🇹", "Русский 🇷🇺", "Polski 🇵🇱",
        "Shqip 🇦🇱", "Türkçe 🇹🇷", "中文 🇨🇳", "العربية 🇸🇦", "Azərbaycan 🇦🇿",
        "বাংলা 🇧🇩", "Bahasa Indonesia 🇮🇩", "فارسی 🇮🇷", "हिन्दी 🇮🇳", "日本語 🇯🇵",
        "한국어 🇰🇷", "Dansk 🇩🇰", "Nederlands 🇳🇱", "ไทย 🇹🇭", "Українська 🇺🇦",
        "Tiếng Việt 🇻🇳", "Svenska 🇸🇪", "Čeština 🇨🇿", "Eesti 🇪🇪", "Suomi 🇫🇮",
        "Hrvatski 🇭🇷", "Magyar 🇭🇺", "עברית 🇮🇱", "ქართული 🇬🇪", "Bahasa Melayu 🇲🇾",
        "Norsk 🇳🇴", "தமிழ் 🇮🇳", "తెలుగు 🇮🇳", "اردو 🇵🇰"
    )

    private val languageCodes = arrayOf(
        "system", "el", "en", "de", "fr", "es", "it", "pt", "ru", "pl",
        "sq", "tr", "zh", "ar", "az", "bn", "in", "fa", "hi", "ja",
        "ko", "da", "nl", "th", "uk", "vi", "sv", "cs", "et", "fi",
        "hr", "hu", "iw", "ka", "ms", "nb", "ta", "te", "ur"
    )

    private val photoQualityOptions = arrayOf(
        "SD (480p)",
        "HD (720p)",
        "Full HD (1080p)",
        "Ultra HD (4K)"
    )

    private val alarmSoundOptions = arrayOf(
        "🚨 Alarm Siren 1",
        "🔊 Police Horn",
        "⚠️ Cyber Warning Alarm",
        "📢 Siren 2"
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val root = inflater.inflate(R.layout.fragment_settings, container, false)
        prefs = SecurityPreferences(requireContext())

        val shotCombinationOptions = arrayOf(
            getString(R.string.camera_front),
            "${getString(R.string.camera_front)} + ${getString(R.string.camera_back)}",
            getString(R.string.camera_both)
        )

        // --- TRIGGERS ---
        val rowFailedAttempts: View? = root.findViewById(R.id.rowFailedAttempts)
        val tvFailedAttemptsValue: TextView? = root.findViewById(R.id.tvFailedAttemptsValue)

        fun updateFailedAttemptsText(threshold: Int) {
            tvFailedAttemptsValue?.text = if (threshold == 1) {
                getString(R.string.desc_failed_attempts_default)
            } else {
                "$threshold ${getString(R.string.title_failed_attempts)}"
            }
        }

        updateFailedAttemptsText(prefs.failedAttemptsThreshold)

        rowFailedAttempts?.setOnClickListener {
            val attemptOptions = Array(6) { index ->
                val count = index + 1
                if (count == 1) getString(R.string.desc_failed_attempts_default) else "$count ${getString(R.string.title_failed_attempts)}"
            }

            val currentSelected = (prefs.failedAttemptsThreshold - 1).coerceIn(0, 5)

            AlertDialog.Builder(requireContext())
                .setTitle(getString(R.string.title_failed_attempts))
                .setSingleChoiceItems(attemptOptions, currentSelected) { dialog, which ->
                    val newThreshold = which + 1
                    prefs.failedAttemptsThreshold = newThreshold
                    updateFailedAttemptsText(newThreshold)
                    dialog.dismiss()
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
        }

        // --- 1. ΑΜΕΣΗ ΕΙΔΟΠΟΙΗΣΗ (IMMEDIATE ALERT) ---
        val switchImmediateAlert: SwitchCompat = root.findViewById(R.id.switchImmediateAlert)
        val layoutSettings: View = root.findViewById(R.id.layoutImmediateAlertSettings)
        val spinnerPhotoQuality: Spinner = root.findViewById(R.id.spinnerPhotoQuality)
        val spinnerShotCombination: Spinner = root.findViewById(R.id.spinnerShotCombination)
        val seekBarVideoDuration: SeekBar = root.findViewById(R.id.seekBarVideoDuration)
        val tvVideoDurationValue: TextView = root.findViewById(R.id.tvVideoDurationValue)
        val switchContinuousGps: SwitchCompat = root.findViewById(R.id.switchContinuousGps)

        val isAlertEnabled = prefs.immediateAlertEnabled
        switchImmediateAlert.isChecked = isAlertEnabled
        layoutSettings.visibility = if (isAlertEnabled) View.VISIBLE else View.GONE

        switchImmediateAlert.setOnCheckedChangeListener { _, isChecked ->
            prefs.immediateAlertEnabled = isChecked
            layoutSettings.visibility = if (isChecked) View.VISIBLE else View.GONE
            if (isChecked) {
                checkAndRequestSecurityPermissions()
            }
        }

        val qualityAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, photoQualityOptions)
        spinnerPhotoQuality.adapter = qualityAdapter
        spinnerPhotoQuality.setSelection(prefs.photoQuality.coerceIn(0, photoQualityOptions.size - 1))
        spinnerPhotoQuality.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p0: AdapterView<*>?, p1: View?, pos: Int, p3: Long) {
                prefs.photoQuality = pos
            }
            override fun onNothingSelected(p0: AdapterView<*>?) {}
        }

        val shotsAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, shotCombinationOptions)
        spinnerShotCombination.adapter = shotsAdapter
        spinnerShotCombination.setSelection(prefs.pictureModeIndex.coerceIn(0, shotCombinationOptions.size - 1))
        spinnerShotCombination.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p0: AdapterView<*>?, p1: View?, pos: Int, p3: Long) {
                prefs.pictureModeIndex = pos
                prefs.pictureMode = shotCombinationOptions[pos]
            }
            override fun onNothingSelected(p0: AdapterView<*>?) {}
        }

        val currentDuration = prefs.videoDurationSec
        seekBarVideoDuration.progress = (currentDuration - 5).coerceIn(0, 15)
        tvVideoDurationValue.text = "$currentDuration s"

        seekBarVideoDuration.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                val sec = progress + 5
                tvVideoDurationValue.text = "$sec s"
                prefs.videoDurationSec = sec
                prefs.audioDurationSec = sec
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        switchContinuousGps.isChecked = prefs.locationEnabled
        switchContinuousGps.setOnCheckedChangeListener { _, isChecked ->
            prefs.locationEnabled = isChecked
            if (isChecked) {
                checkAndRequestLocationPermission()
            }
        }

        // Ρυθμίσεις Παραλήπτη & Συνδέσεων
        val etTargetEmail: EditText = root.findViewById(R.id.etTargetEmail)
        val etSenderEmail: EditText = root.findViewById(R.id.etSenderEmail)
        val etSenderEmailPassword: EditText = root.findViewById(R.id.etSenderEmailPassword)
        val etTelegramBotToken: EditText = root.findViewById(R.id.etTelegramBotToken)
        val etTelegramChatId: EditText = root.findViewById(R.id.etTelegramChatId)
        val btnConnectGoogleDrive: Button = root.findViewById(R.id.btnConnectGoogleDrive)
        val tvGoogleAccountStatus: TextView = root.findViewById(R.id.tvGoogleAccountStatus)
        val switchGoogleDriveSync: SwitchCompat = root.findViewById(R.id.switchGoogleDriveSync)
        val btnSaveDeliveryCredentials: Button = root.findViewById(R.id.btnSaveDeliveryCredentials)

        etTargetEmail.setText(prefs.targetEmail)
        etSenderEmail.setText(prefs.senderEmail)
        etSenderEmailPassword.setText(prefs.senderEmailPassword)
        etTelegramBotToken.setText(prefs.telegramBotToken)
        etTelegramChatId.setText(prefs.telegramChatId)
        switchGoogleDriveSync.isChecked = prefs.googleDriveSyncEnabled

        if (prefs.gdriveAccount.isNotEmpty()) {
            tvGoogleAccountStatus.text = prefs.gdriveAccount
        } else {
            tvGoogleAccountStatus.text = getString(R.string.gdrive_not_connected)
        }

        switchGoogleDriveSync.setOnCheckedChangeListener { _, isChecked ->
            prefs.googleDriveSyncEnabled = isChecked
            if (isChecked && prefs.gdriveAccount.isBlank()) {
                Toast.makeText(requireContext(), getString(R.string.gdrive_not_connected), Toast.LENGTH_SHORT).show()
            }
        }

        btnSaveDeliveryCredentials.setOnClickListener {
            prefs.targetEmail = etTargetEmail.text.toString().trim()
            prefs.senderEmail = etSenderEmail.text.toString().trim()
            prefs.senderEmailPassword = etSenderEmailPassword.text.toString().trim()
            prefs.telegramBotToken = etTelegramBotToken.text.toString().trim()
            prefs.telegramChatId = etTelegramChatId.text.toString().trim()
            Toast.makeText(requireContext(), getString(R.string.toast_saved), Toast.LENGTH_SHORT).show()
        }

        btnConnectGoogleDrive.setOnClickListener {
            val input = EditText(requireContext()).apply {
                hint = "Google Apps Script Web App URL"
                setText(prefs.gdriveAccount)
            }

            AlertDialog.Builder(requireContext())
                .setTitle(getString(R.string.label_gdrive_settings))
                .setView(input)
                .setPositiveButton(getString(R.string.btn_ok)) { _, _ ->
                    val url = input.text.toString().trim()
                    prefs.gdriveAccount = url
                    prefs.googleDriveSyncEnabled = url.isNotBlank()
                    switchGoogleDriveSync.isChecked = url.isNotBlank()
                    tvGoogleAccountStatus.text = if (url.isNotBlank()) url else getString(R.string.gdrive_not_connected)
                    Toast.makeText(requireContext(), getString(R.string.toast_saved), Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton(getString(R.string.btn_cancel), null)
                .show()
        }

        // --- 2. ΕΞΥΠΝΟΣ ΕΝΤΟΠΙΣΜΟΣ (SMART TRACKING) ---
        val switchSmartTracking: SwitchCompat = root.findViewById(R.id.switchSmartTracking)
        val layoutSmartTrackingSettings: View = root.findViewById(R.id.layoutSmartTrackingSettings)
        val spinnerAlarmSound: Spinner = root.findViewById(R.id.spinnerAlarmSound)
        val btnPickCustomSound: Button = root.findViewById(R.id.btnPickCustomSound)
        tvCustomSoundPath = root.findViewById(R.id.tvCustomAlarmName)
        val etEmergencyPhone: EditText = root.findViewById(R.id.etEmergencyPhoneNumber)
        val btnTestAlarmSound: Button = root.findViewById(R.id.btnTestAlarmSound)

        val isTrackingEnabled = prefs.smartTrackingEnabled
        switchSmartTracking.isChecked = isTrackingEnabled
        layoutSmartTrackingSettings.visibility = if (isTrackingEnabled) View.VISIBLE else View.GONE
        etEmergencyPhone.setText(prefs.emergencyPhoneNumber)

        etEmergencyPhone.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                prefs.emergencyPhoneNumber = s?.toString()?.trim() ?: ""
            }
        })

        if (!prefs.customAlarmSoundUri.isNullOrEmpty() && prefs.customAlarmSoundName.isNotEmpty()) {
            tvCustomSoundPath.text = "📂 ${prefs.customAlarmSoundName}"
        } else {
            tvCustomSoundPath.text = getString(R.string.not_set)
        }

        switchSmartTracking.setOnCheckedChangeListener { _, isChecked ->
            prefs.smartTrackingEnabled = isChecked
            layoutSmartTrackingSettings.visibility = if (isChecked) View.VISIBLE else View.GONE
            if (isChecked) {
                checkAndRequestSmsPermissions(switchSmartTracking)
            }
        }

        val alarmAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, alarmSoundOptions)
        spinnerAlarmSound.adapter = alarmAdapter
        spinnerAlarmSound.setSelection(prefs.alarmSoundIndex.coerceIn(0, alarmSoundOptions.size - 1))

        var isSpinnerInitialLoad = true
        spinnerAlarmSound.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p0: AdapterView<*>?, p1: View?, pos: Int, p3: Long) {
                if (isSpinnerInitialLoad) {
                    isSpinnerInitialLoad = false
                    return
                }
                prefs.alarmSoundIndex = pos
                prefs.customAlarmSoundUri = ""
                prefs.customAlarmSoundName = ""
                tvCustomSoundPath.text = getString(R.string.not_set)
            }
            override fun onNothingSelected(p0: AdapterView<*>?) {}
        }

        btnPickCustomSound.setOnClickListener {
            soundPickerLauncher.launch(arrayOf("audio/*"))
        }

        btnTestAlarmSound.setOnClickListener {
            if (AlarmPlayer.isPlaying()) {
                AlarmPlayer.stopAlarm(requireContext())
                btnTestAlarmSound.text = getString(R.string.btn_test_alarm_sound)
                btnTestAlarmSound.setBackgroundColor(Color.parseColor("#00FFCC"))
            } else {
                AlarmPlayer.startAlarm(requireContext())
                btnTestAlarmSound.text = getString(R.string.btn_cancel)
                btnTestAlarmSound.setBackgroundColor(Color.parseColor("#FF5252"))
            }
        }

        // --- 3. ΠΡΟΣΤΑΣΙΑ HARDWARE & FAKE SHUTDOWN ---
        val switchBlockPower: SwitchCompat = root.findViewById(R.id.switchBlockPower)
        val switchBlockQuickSettings: SwitchCompat = root.findViewById(R.id.switchBlockQuickSettings)
        val switchFakeShutdown: SwitchCompat? = root.findViewById(R.id.switchFakeShutdown)
        
        switchBlockPowerRef = switchBlockPower
        switchBlockQuickSettingsRef = switchBlockQuickSettings

        val a11yActive = isAccessibilityEnabled()
        switchBlockPower.isChecked = prefs.blockPowerMenu && a11yActive
        switchBlockQuickSettings.isChecked = prefs.blockNotificationShade && a11yActive
        switchFakeShutdown?.isChecked = prefs.fakeShutdownEnabled

        switchBlockPower.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                if (!isAccessibilityEnabled()) {
                    showAccessibilityPromptDialog(switchBlockPower)
                } else {
                    prefs.blockPowerMenu = true
                }
            } else {
                prefs.blockPowerMenu = false
            }
        }

        switchBlockQuickSettings.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                if (!isAccessibilityEnabled()) {
                    showAccessibilityPromptDialog(switchBlockQuickSettings)
                } else {
                    prefs.blockNotificationShade = true
                }
            } else {
                prefs.blockNotificationShade = false
            }
        }

        switchFakeShutdown?.setOnCheckedChangeListener { _, isChecked ->
            prefs.fakeShutdownEnabled = isChecked
        }

        // --- 4. ΣΥΣΤΗΜΑ & ΔΟΚΙΜΕΣ ---
        val btnSelectLanguage: View = root.findViewById(R.id.btnSelectLanguage)
        tvLanguageSub = root.findViewById(R.id.tvCurrentLanguage)
        updateCurrentLanguageLabel()
        
        btnSelectLanguage.setOnClickListener { showLanguageDialog() }

        val btnUninstall: View? = root.findViewById(R.id.btnUninstall)
        btnUninstall?.setOnClickListener {
            val intent = Intent(requireContext(), UninstallActivity::class.java)
            startActivity(intent)
        }

        val btnTestAlert: Button? = root.findViewById(R.id.btnTestAlert)
        btnTestAlert?.setOnClickListener {
            if (prefs.telegramBotToken.isBlank() && prefs.targetEmail.isBlank()) {
                Toast.makeText(requireContext(), "Configure Telegram Token or Email first!", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            checkAndRequestSecurityPermissions()

            val engine = EvidenceCaptureEngine(requireContext())
            engine.startFullCaptureSequence(object : EvidenceCaptureEngine.CaptureCallback {
                override fun onComplete(capturedFiles: List<java.io.File>) {
                    activity?.runOnUiThread {
                        val dispatcher = TelegramDispatcher(requireContext())
                        dispatcher.dispatchAllEvidence(
                            files = capturedFiles,
                            alertText = "🚨 TEST: CyberShield Alert Active!\nFiles: ${capturedFiles.size}",
                            latitude = null,
                            longitude = null
                        )
                        Toast.makeText(requireContext(), "${capturedFiles.size} files sent!", Toast.LENGTH_SHORT).show()
                    }
                }
                override fun onError(e: Exception) {
                    activity?.runOnUiThread {
                        Toast.makeText(requireContext(), "Capture Error: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            })
        }

        return root
    }

    override fun onResume() {
        super.onResume()
        val a11yActive = isAccessibilityEnabled()

        if (!a11yActive) {
            prefs.blockPowerMenu = false
            prefs.blockNotificationShade = false
            switchBlockPowerRef?.isChecked = false
            switchBlockQuickSettingsRef?.isChecked = false
        } else {
            switchBlockPowerRef?.isChecked = prefs.blockPowerMenu
            switchBlockQuickSettingsRef?.isChecked = prefs.blockNotificationShade
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        if (AlarmPlayer.isPlaying()) {
            AlarmPlayer.stopAlarm(requireContext())
        }
    }

    // --- Βοηθητικές Μέθοδοι Accessibility ---
    private fun isAccessibilityEnabled(): Boolean {
        val expectedServiceName = "${requireContext().packageName}/${CyberAccessibilityService::class.java.canonicalName}"
        val enabledServices = Settings.Secure.getString(
            requireContext().contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val colonSplitter = TextUtils.SimpleStringSplitter(':')
        colonSplitter.setString(enabledServices)

        while (colonSplitter.hasNext()) {
            val componentName = colonSplitter.next()
            if (componentName.equals(expectedServiceName, ignoreCase = true)) {
                return true
            }
        }
        return false
    }

    private fun showAccessibilityPromptDialog(fallbackSwitch: SwitchCompat) {
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.dialog_accessibility_title))
            .setMessage(getString(R.string.dialog_accessibility_desc))
            .setPositiveButton(getString(R.string.btn_goto_settings)) { _, _ ->
                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                startActivity(intent)
            }
            .setNegativeButton(getString(R.string.btn_cancel)) { dialog, _ ->
                fallbackSwitch.isChecked = false
                dialog.dismiss()
            }
            .setCancelable(false)
            .show()
    }

    // --- Βοηθητικές Μέθοδοι Permissions & Αρχείων ---
    private fun checkAndRequestSecurityPermissions() {
        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.CAMERA)
        }
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.RECORD_AUDIO)
        }
        if (needed.isNotEmpty()) {
            permissionLauncher.launch(needed.toTypedArray())
        }
    }

    private fun checkAndRequestLocationPermission() {
        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (needed.isNotEmpty()) {
            locationPermissionLauncher.launch(needed.toTypedArray())
        }
    }

    private fun checkAndRequestSmsPermissions(switch: SwitchCompat) {
        trackingSwitchRef = switch
        val needed = mutableListOf<String>()

        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.SEND_SMS)
        }
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECEIVE_SMS) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.RECEIVE_SMS)
        }
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.READ_PHONE_STATE)
        }

        if (needed.isNotEmpty()) {
            smsPermissionLauncher.launch(needed.toTypedArray())
        }
    }

    private fun getFileNameFromUri(uri: Uri): String? {
        var name: String? = null
        val cursor = requireContext().contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index != -1) {
                    name = it.getString(index)
                }
            }
        }
        return name
    }

    // --- Επιλογή Γλώσσας ---
    private fun updateCurrentLanguageLabel() {
        val savedLang = prefs.appLanguage
        val index = languageCodes.indexOf(savedLang)
        if (index != -1 && index < languageDisplayNames.size) {
            tvLanguageSub.text = languageDisplayNames[index]
        } else {
            tvLanguageSub.text = languageDisplayNames[0]
        }
    }

    private fun showLanguageDialog() {
        val currentLang = prefs.appLanguage
        val selectedIndex = languageCodes.indexOf(currentLang).let { if (it == -1) 0 else it }

        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.label_app_language))
            .setSingleChoiceItems(languageDisplayNames, selectedIndex) { dialog, which ->
                val newLangCode = languageCodes[which]
                prefs.appLanguage = newLangCode
                LocaleHelper.setLocale(requireContext(), newLangCode)
                updateCurrentLanguageLabel()
                dialog.dismiss()
                activity?.recreate()
            }
            .setNegativeButton(getString(R.string.btn_cancel), null)
            .show()
    }
}