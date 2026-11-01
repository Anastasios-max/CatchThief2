package com.wezdragon.catchthief

import android.Manifest
import android.app.AlertDialog
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import java.io.File
import java.io.FileOutputStream

class SettingsFragment : Fragment() {

    private lateinit var prefs: SecurityPreferences

    private var tvFailedAttemptsValue: TextView? = null
    private var switchImmediateAlert: SwitchCompat? = null
    private var layoutImmediateAlertSettings: View? = null
    private var tvPhotoQualityValue: TextView? = null
    private var tvShotCombinationValue: TextView? = null
    private var tvPhotoRotationValue: TextView? = null
    private var tvCaptureDelayValue: TextView? = null
    private var seekBarVideoDuration: SeekBar? = null
    private var tvVideoDurationValue: TextView? = null
    private var switchContinuousGps: SwitchCompat? = null

    // Ενότητα 3: SMS Remote Alarm
    private var switchSmartTracking: SwitchCompat? = null
    private var layoutSmartTrackingSettings: View? = null
    private var etEmergencyPhoneNumber: EditText? = null
    private var btnSaveEmergencyPhone: Button? = null
    private var spinnerAlarmSound: Spinner? = null
    private var btnTestAlarmSound: Button? = null
    private var tvCustomAlarmName: TextView? = null

    private var switchBlockPowerMenu: SwitchCompat? = null
    private var switchBlockNotificationShade: SwitchCompat? = null
    private var switchFakeShutdown: SwitchCompat? = null
    private var switchPanicLock: SwitchCompat? = null

    // Ενότητα 5: Fake Screen & Auth UI (Τοπική παραβίαση)
    private var etFakeScreenMessage: EditText? = null
    private var btnPickFakeScreenImage: Button? = null
    private var btnSaveFakeScreenSettings: Button? = null
    private var tvFakeScreenImagePath: TextView? = null
    private var btnPickFakeScreenAudio: Button? = null
    private var tvFakeScreenAudioStatus: TextView? = null
    private var btnTestFakeScreenAudio: Button? = null
    private var tvAlarmDurationValue: TextView? = null
    private var rgAuthMethod: RadioGroup? = null
    private var rbPin: RadioButton? = null
    private var rbPassword: RadioButton? = null
    private var rbPattern: RadioButton? = null
    private var etAuthSecretValue: EditText? = null
    private var tvAuthStatusBadge: TextView? = null

    private var switchAdvancedRoot: SwitchCompat? = null

    private var etTelegramBotToken: EditText? = null
    private var etTelegramChatId: EditText? = null
    private var btnSaveTelegramOk: Button? = null

    // CyberShield Relay Hub
    private var viewNodeStatusPulse: View? = null
    private var tvRelayNodeHeader: TextView? = null
    private var tvSelectedGmail: TextView? = null
    private var btnGoogleAutoFill: Button? = null
    private var btnSendTestEmail: Button? = null
    private var tvEmailTestStatus: TextView? = null
    private var switchGmailDispatch: SwitchCompat? = null

    private var tvCurrentLanguage: TextView? = null
    private var btnSafeUninstall: Button? = null

    private var testMediaPlayer: MediaPlayer? = null
    private var currentlyTestingType: String? = null // "SMS" ή "SCREEN"

    private val COLOR_CYBER_BLUE = Color.parseColor("#00D2FF")
    private val COLOR_CYBER_GREEN = Color.parseColor("#00FF66")
    private val COLOR_WARNING_ORANGE = Color.parseColor("#FF9900")
    private val COLOR_ERROR_RED = Color.parseColor("#FF5252")
    private val COLOR_DISABLED_GRAY = Color.parseColor("#757575")
    private val COLOR_BLUE_TRACK = Color.parseColor("#4000D2FF")
    private val COLOR_GREEN_TRACK = Color.parseColor("#3300FFCC")

    private val attemptsList = arrayOf(
        "Απενεργοποίηση",
        "1η προσπάθεια",
        "2η προσπάθεια",
        "3η προσπάθεια",
        "4η προσπάθεια",
        "5η προσπάθεια",
        "6η προσπάθεια"
    )

    private val photoQualityOptions = arrayOf(
        "SD (480p) - Ταχεία αποστολή",
        "HD (720p) - Βασική ευκρίνεια",
        "Full HD (1080p) - Υψηλή ανάλυση",
        "Quad HD (2K) - Αυξημένη λεπτομέρεια",
        "Ultra HD (4K) - Μέγιστη διαύγεια",
        "8K Ultra Sharp (7680x4320) - Απόλυτη καθαρότητα"
    )

    private val shotComboOptions = arrayOf(
        "1 Μπροστά (Selfie)",
        "1 Πίσω",
        "1 Μπροστά & 1 Πίσω",
        "2 Μπροστά & 2 Πίσω",
        "1 Μπροστά & 3 Πίσω",
        "3 Μπροστά & 3 Πίσω",
        "2 Μπροστά & 4 Πίσω"
    )

    private val photoRotationOptions = arrayOf("0° (Κανονική)", "90°", "180° (Ανάποδα)", "270°")

    private val captureDelayOptions = arrayOf(
        "0.5s (Ταχύτατο)",
        "1.0s (Καθαρό)",
        "1.5s (Ισορροπημένο - Προτεινόμενο)",
        "2.0s (Βαθύς Φωτισμός)",
        "3.0s (Πλήρης Σταθεροποίηση)"
    )

    private val alarmDurationOptions = arrayOf("30 δευτερόλεπτα", "1 λεπτό", "2 λεπτά (Προεπιλογή)", "5 λεπτά")
    private val alarmDurationValues = intArrayOf(30, 60, 120, 300)

    private val alarmSoundNames = arrayOf(
        "🗣️ Voice Security Warning",
        "⚡ Nikkolaos Door Alarm",
        "🚨 Outlaw Alarm Loop",
        "🧨 Sirena Explosio Mina"
    )

    private val globalLanguages = arrayOf(
        "🇬🇷 Ελληνικά" to "el",
        "🇺🇸 English (US)" to "en",
        "🇬🇧 English (UK)" to "en-GB",
        "🇩🇪 Deutsch" to "de",
        "🇫🇷 Français" to "fr",
        "🇮🇹 Italiano" to "it",
        "🇪🇸 Español" to "es",
        "🇵🇹 Português (PT)" to "pt",
        "🇧🇷 Português (BR)" to "pt-BR",
        "🇷🇺 Русский" to "ru",
        "🇨🇳 简体中文 (Chinese Simp)" to "zh-CN",
        "🇹🇼 繁體中文 (Chinese Trad)" to "zh-TW",
        "🇯🇵 日本語 (Japanese)" to "ja",
        "🇰🇷 한국어 (Korean)" to "ko",
        "🇸🇦 العربية (Arabic)" to "ar",
        "🇹🇷 Türkçe" to "tr",
        "🇳🇱 Nederlands" to "nl",
        "🇵🇱 Polski" to "pl",
        "🇸🇪 Svenska" to "sv",
        "🇳🇴 Norsk" to "no",
        "🇩🇰 Dansk" to "da",
        "🇫🇮 Suomi" to "fi",
        "🇨🇿 Čeština" to "cs",
        "🇷🇴 Română" to "ro",
        "🇭🇺 Magyar" to "hu",
        "🇺🇦 Українська" to "uk",
        "🇮🇱 עברית (Hebrew)" to "iw",
        "🇮🇳 हिन्दी (Hindi)" to "hi",
        "🇮🇩 Bahasa Indonesia" to "id",
        "🇻🇳 Tiếng Việt" to "vi",
        "🇹🇭 ไทย (Thai)" to "th",
        "🇲🇾 Bahasa Melayu" to "ms",
        "🇵🇭 Filipino (Tagalog)" to "tl",
        "🇧🇬 Български" to "bg",
        "🇭🇷 Hrvatski" to "hr",
        "🇷🇸 Српски (Serbian)" to "sr",
        "🇸🇰 Slovenčina" to "sk",
        "🇸🇮 Slovenščina" to "sl",
        "🇱🇹 Lietuvių" to "lt",
        "🇱🇻 Latviešu" to "lv",
        "🇪🇪 Eesti" to "et",
        "🇮🇷 فارسی (Persian)" to "fa",
        "🇮🇸 Íslenska" to "is",
        "🇦🇱 Shqip" to "sq",
        "🇲🇰 Македонски" to "mk",
        "🇧🇦 Bosanski" to "bs",
        "🇦🇲 Հայերεν (Armenian)" to "hy",
        "🇬🇪 ქართული (Georgian)" to "ka",
        "🇦🇿 Azərbaycan" to "az",
        "🇰🇿 Қαзақша" to "kk"
    )

    private fun applySwitchTheme(switchCompat: SwitchCompat?) {
        switchCompat ?: return
        val isChecked = switchCompat.isChecked
        switchCompat.thumbTintList = ColorStateList.valueOf(if (isChecked) COLOR_CYBER_GREEN else COLOR_CYBER_BLUE)
        switchCompat.trackTintList = ColorStateList.valueOf(if (isChecked) COLOR_GREEN_TRACK else COLOR_BLUE_TRACK)
    }

    private val googleSignInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            val email = account?.email
            if (!email.isNullOrBlank()) {
                prefs.targetEmail = email
                prefs.senderEmail = email
                validateGoogleNodeStatus()
                Toast.makeText(requireContext(), "🛡️ Node Linked: $email", Toast.LENGTH_SHORT).show()
            }
        } catch (e: ApiException) {
            Toast.makeText(requireContext(), "❌ G-Auth Error: ${e.statusCode} (${e.localizedMessage})", Toast.LENGTH_LONG).show()
            validateGoogleNodeStatus()
        }
    }

    private val fakeScreenAudioPickerLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            try {
                val inputStream = requireContext().contentResolver.openInputStream(it)
                val targetFile = File(requireContext().filesDir, "fake_screen_audio.mp3")
                val outputStream = FileOutputStream(targetFile)
                inputStream?.copyTo(outputStream)
                inputStream?.close()
                outputStream.close()

                prefs.fakeScreenAudioUri = targetFile.absolutePath
                val fileName = getFileNameFromUri(it) ?: "fake_screen_audio.mp3"
                tvFakeScreenAudioStatus?.text = "Ήχος Σειρήνας: $fileName"
                tvFakeScreenAudioStatus?.setTextColor(COLOR_CYBER_BLUE)
                Toast.makeText(requireContext(), "✅ Ο ήχος σειρήνας οθόνης αποθηκεύτηκε!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "❌ Σφάλμα ήχου: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val fakeScreenImagePickerLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            try {
                val inputStream = requireContext().contentResolver.openInputStream(it)
                val targetFile = File(requireContext().filesDir, "fake_screen_bg.jpg")
                val outputStream = FileOutputStream(targetFile)
                inputStream?.copyTo(outputStream)
                inputStream?.close()
                outputStream.close()

                prefs.fakeScreenImagePath = targetFile.absolutePath
                tvFakeScreenImagePath?.text = targetFile.name
                Toast.makeText(requireContext(), "✅ Η εικόνα αποθηκεύτηκε!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "❌ Σφάλμα εικόνας: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val securityPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val audioGranted = perms[Manifest.permission.RECORD_AUDIO] == true
        val cameraGranted = perms[Manifest.permission.CAMERA] == true
        if (audioGranted && cameraGranted) {
            prefs.immediateAlertEnabled = true
            switchImmediateAlert?.setOnCheckedChangeListener(null)
            switchImmediateAlert?.isChecked = true
            applySwitchTheme(switchImmediateAlert)
            attachImmediateAlertListener()
            layoutImmediateAlertSettings?.visibility = View.VISIBLE
        } else {
            prefs.immediateAlertEnabled = false
            switchImmediateAlert?.setOnCheckedChangeListener(null)
            switchImmediateAlert?.isChecked = false
            applySwitchTheme(switchImmediateAlert)
            attachImmediateAlertListener()
            layoutImmediateAlertSettings?.visibility = View.GONE
        }
    }

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val fineGranted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (fineGranted || coarseGranted) {
            prefs.locationEnabled = true
            switchContinuousGps?.setOnCheckedChangeListener(null)
            switchContinuousGps?.isChecked = true
            applySwitchTheme(switchContinuousGps)
            attachContinuousGpsListener()
            Toast.makeText(requireContext(), "🛰️ GPS Tracking ενεργό", Toast.LENGTH_SHORT).show()
        } else {
            prefs.locationEnabled = false
            switchContinuousGps?.setOnCheckedChangeListener(null)
            switchContinuousGps?.isChecked = false
            applySwitchTheme(switchContinuousGps)
            attachContinuousGpsListener()
            Toast.makeText(requireContext(), "⚠️ Απαιτείται άδεια τοποθεσίας", Toast.LENGTH_SHORT).show()
        }
    }

    private val smsPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val receiveSms = perms[Manifest.permission.RECEIVE_SMS] == true
        val readSms = perms[Manifest.permission.READ_SMS] == true
        val sendSms = perms[Manifest.permission.SEND_SMS] == true
        val phoneState = perms[Manifest.permission.READ_PHONE_STATE] == true

        if (receiveSms && readSms) {
            prefs.smartTrackingEnabled = true
            switchSmartTracking?.isChecked = true
            layoutSmartTrackingSettings?.visibility = View.VISIBLE
            Toast.makeText(requireContext(), "🛡️ Έξυπνος Εντοπισμός SMS Ενεργός", Toast.LENGTH_SHORT).show()
        } else {
            prefs.smartTrackingEnabled = false
            switchSmartTracking?.isChecked = false
            layoutSmartTrackingSettings?.visibility = View.GONE
            Toast.makeText(requireContext(), "⚠️ Απαιτούνται άδειες SMS για απομακρυσμένες εντολές", Toast.LENGTH_LONG).show()
        }
        applySwitchTheme(switchSmartTracking)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val root = inflater.inflate(R.layout.fragment_settings, container, false)
        prefs = SecurityPreferences(requireContext())

        // 1. Triggers
        tvFailedAttemptsValue = root.findViewById(R.id.tvFailedAttemptsValue)
        updateFailedAttemptsDisplay()
        root.findViewById<View>(R.id.rowFailedAttempts)?.setOnClickListener { showFailedAttemptsDialog() }

        // 2. Immediate Alert Settings (Camera/Audio)
        switchImmediateAlert = root.findViewById(R.id.switchImmediateAlert)
        layoutImmediateAlertSettings = root.findViewById(R.id.layoutImmediateAlertSettings)
        tvPhotoQualityValue = root.findViewById(R.id.tvPhotoQualityValue)
        tvShotCombinationValue = root.findViewById(R.id.tvShotCombinationValue)
        tvPhotoRotationValue = root.findViewById(R.id.tvPhotoRotationValue)
        tvCaptureDelayValue = root.findViewById(R.id.tvCaptureDelayValue)
        seekBarVideoDuration = root.findViewById(R.id.seekBarVideoDuration)
        tvVideoDurationValue = root.findViewById(R.id.tvVideoDurationValue)
        switchContinuousGps = root.findViewById(R.id.switchContinuousGps)

        switchImmediateAlert?.isChecked = prefs.immediateAlertEnabled
        applySwitchTheme(switchImmediateAlert)
        layoutImmediateAlertSettings?.visibility = if (prefs.immediateAlertEnabled) View.VISIBLE else View.GONE
        attachImmediateAlertListener()

        updateCameraDisplays()
        root.findViewById<View>(R.id.rowPhotoQuality)?.setOnClickListener { showPhotoQualityDialog() }
        root.findViewById<View>(R.id.rowShotCombination)?.setOnClickListener { showShotCombinationDialog() }
        root.findViewById<View>(R.id.rowPhotoRotation)?.setOnClickListener { showPhotoRotationDialog() }
        root.findViewById<View>(R.id.rowCaptureDelay)?.setOnClickListener { showCaptureDelayDialog() }

        val currentDuration = prefs.videoDurationSec.coerceIn(5, 20)
        seekBarVideoDuration?.progress = currentDuration - 5
        tvVideoDurationValue?.text = "$currentDuration s"
        seekBarVideoDuration?.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val sec = progress + 5
                prefs.videoDurationSec = sec
                tvVideoDurationValue?.text = "$sec s"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // 3. Continuous GPS
        switchContinuousGps?.isChecked = prefs.locationEnabled
        applySwitchTheme(switchContinuousGps)
        attachContinuousGpsListener()

        // 4. Remote SMS Smart Tracking & Emergency Phone
        switchSmartTracking = root.findViewById(R.id.switchSmartTracking)
        layoutSmartTrackingSettings = root.findViewById(R.id.layoutSmartTrackingSettings)
        etEmergencyPhoneNumber = root.findViewById(R.id.etEmergencyPhoneNumber)
        btnSaveEmergencyPhone = root.findViewById(R.id.btnSaveEmergencyPhone)
        spinnerAlarmSound = root.findViewById(R.id.spinnerAlarmSound)
        btnTestAlarmSound = root.findViewById(R.id.btnTestAlarmSound)
        tvCustomAlarmName = root.findViewById(R.id.tvCustomAlarmName)

        val soundAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, alarmSoundNames)
        spinnerAlarmSound?.adapter = soundAdapter
        val savedIndex = prefs.alarmSoundIndex.coerceIn(0, alarmSoundNames.size - 1)
        spinnerAlarmSound?.setSelection(savedIndex, false)
        tvCustomAlarmName?.text = "Ήχος Προεπιλογής: ${alarmSoundNames[savedIndex]}"

        spinnerAlarmSound?.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                prefs.alarmSoundIndex = position
                tvCustomAlarmName?.text = "Ήχος Προεπιλογής: ${alarmSoundNames[position]}"
                stopAudioPlayback()
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        btnTestAlarmSound?.setOnClickListener {
            if (currentlyTestingType == "SMS") {
                stopAudioPlayback()
            } else {
                playSmsSirenTest()
            }
        }

        switchSmartTracking?.isChecked = prefs.smartTrackingEnabled
        applySwitchTheme(switchSmartTracking)
        layoutSmartTrackingSettings?.visibility = if (prefs.smartTrackingEnabled) View.VISIBLE else View.GONE

        switchSmartTracking?.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                val hasReceive = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
                val hasRead = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
                val hasSend = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
                val hasPhoneState = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED

                if (hasReceive && hasRead && hasSend && hasPhoneState) {
                    prefs.smartTrackingEnabled = true
                    layoutSmartTrackingSettings?.visibility = View.VISIBLE
                } else {
                    smsPermissionsLauncher.launch(
                        arrayOf(
                            Manifest.permission.RECEIVE_SMS,
                            Manifest.permission.READ_SMS,
                            Manifest.permission.SEND_SMS,
                            Manifest.permission.READ_PHONE_STATE
                        )
                    )
                }
            } else {
                prefs.smartTrackingEnabled = false
                layoutSmartTrackingSettings?.visibility = View.GONE
            }
            applySwitchTheme(switchSmartTracking)
        }

        etEmergencyPhoneNumber?.setText(prefs.emergencyPhoneNumber)
        btnSaveEmergencyPhone?.setOnClickListener {
            val phoneInput = etEmergencyPhoneNumber?.text?.toString()?.trim() ?: ""
            val cleanPhone = phoneInput.replace(" ", "").replace("-", "")
            if (!cleanPhone.matches(Regex("^(\\+)?[0-9]{10,15}\$"))) {
                Toast.makeText(requireContext(), "⚠️ Εισάγετε τουλάχιστον 10 ψηφία.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            AlertDialog.Builder(requireContext())
                .setTitle("🛡️ Επιβεβαίωση Αριθμού & Κλείδωμα SIM")
                .setMessage("Ο αριθμός $cleanPhone θα οριστεί ως τηλέφωνο έκτακτης ανάγκης.\n\nΕπιβεβαιώνετε;")
                .setPositiveButton("ΕΠΙΒΕΒΑΙΩΣΗ") { _, _ ->
                    prefs.emergencyPhoneNumber = cleanPhone
                    val simHelper = SimSecurityHelper(requireContext())
                    prefs.savedSimId = simHelper.generateCurrentSimFingerprint()
                    hideKeyboard()
                    Toast.makeText(requireContext(), "✅ Ο αριθμός αποθηκεύτηκε και η SIM κλειδώθηκε!", Toast.LENGTH_LONG).show()
                }
                .setNegativeButton("ΑΚΥΡΟ", null)
                .show()
        }

        // 5. System Protection Switches
        switchBlockPowerMenu = root.findViewById(R.id.switchBlockPowerMenu)
        switchBlockNotificationShade = root.findViewById(R.id.switchBlockNotificationShade)
        switchFakeShutdown = root.findViewById(R.id.switchFakeShutdown)
        switchPanicLock = root.findViewById(R.id.switchPanicLock)

        switchBlockPowerMenu?.setOnCheckedChangeListener(null)
        switchBlockPowerMenu?.isChecked = prefs.blockPowerMenu
        applySwitchTheme(switchBlockPowerMenu)
        switchBlockPowerMenu?.setOnCheckedChangeListener { _, isChecked ->
            prefs.blockPowerMenu = isChecked
            applySwitchTheme(switchBlockPowerMenu)
        }

        switchBlockNotificationShade?.setOnCheckedChangeListener(null)
        switchBlockNotificationShade?.isChecked = prefs.blockNotificationShade
        applySwitchTheme(switchBlockNotificationShade)
        switchBlockNotificationShade?.setOnCheckedChangeListener { _, isChecked ->
            prefs.blockNotificationShade = isChecked
            applySwitchTheme(switchBlockNotificationShade)
        }

        switchFakeShutdown?.setOnCheckedChangeListener(null)
        switchFakeShutdown?.isChecked = prefs.fakeShutdownEnabled
        applySwitchTheme(switchFakeShutdown)
        switchFakeShutdown?.setOnCheckedChangeListener { _, isChecked ->
            prefs.fakeShutdownEnabled = isChecked
            applySwitchTheme(switchFakeShutdown)
        }

        switchPanicLock?.setOnCheckedChangeListener(null)
        switchPanicLock?.isChecked = prefs.panicLockEnabled
        applySwitchTheme(switchPanicLock)
        switchPanicLock?.setOnCheckedChangeListener { _, isChecked ->
            prefs.panicLockEnabled = isChecked
            applySwitchTheme(switchPanicLock)
            if (isChecked) {
                Toast.makeText(requireContext(), "🚨 Η Λειτουργία Πανικού ορίστηκε σε αναμονή", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), "🟢 Η Λειτουργία Πανικού απενεργοποιήθηκε", Toast.LENGTH_SHORT).show()
            }
        }

        // 6. Fake Screen & Auth UI (Αυτή είναι η σειρήνα/εικόνα που χτυπάει στην άμεση παραβίαση)
        etFakeScreenMessage = root.findViewById(R.id.etFakeScreenMessage)
        btnPickFakeScreenImage = root.findViewById(R.id.btnPickFakeScreenImage)
        btnSaveFakeScreenSettings = root.findViewById(R.id.btnSaveFakeScreenSettings)
        tvFakeScreenImagePath = root.findViewById(R.id.tvFakeScreenImagePath)
        btnPickFakeScreenAudio = root.findViewById(R.id.btnPickFakeScreenAudio)
        tvFakeScreenAudioStatus = root.findViewById(R.id.tvFakeScreenAudioStatus)
        btnTestFakeScreenAudio = root.findViewById(R.id.btnTestFakeScreenAudio)
        tvAlarmDurationValue = root.findViewById(R.id.tvAlarmDurationValue)
        rgAuthMethod = root.findViewById(R.id.rgAuthMethod)
        rbPin = root.findViewById(R.id.rbPin)
        rbPassword = root.findViewById(R.id.rbPassword)
        rbPattern = root.findViewById(R.id.rbPattern)
        etAuthSecretValue = root.findViewById(R.id.etAuthSecretValue)
        tvAuthStatusBadge = root.findViewById(R.id.tvAuthSecretValue)

        etFakeScreenMessage?.setText(prefs.fakeScreenMessage)
        if (prefs.fakeScreenImagePath.isNotBlank()) {
            tvFakeScreenImagePath?.text = File(prefs.fakeScreenImagePath).name
        }
        if (prefs.fakeScreenAudioUri.isNotBlank()) {
            val f = File(prefs.fakeScreenAudioUri)
            tvFakeScreenAudioStatus?.text = "Ήχος Σειρήνας: ${f.name}"
            tvFakeScreenAudioStatus?.setTextColor(COLOR_CYBER_BLUE)
        } else {
            tvFakeScreenAudioStatus?.text = "Ήχος Σειρήνας: Προεπιλογή (Default Sirena)"
            tvFakeScreenAudioStatus?.setTextColor(COLOR_DISABLED_GRAY)
        }

        updateAlarmDurationDisplay()
        root.findViewById<View>(R.id.rowAlarmDuration)?.setOnClickListener { showAlarmDurationDialog() }
        setupAuthMethodUi()

        btnPickFakeScreenImage?.setOnClickListener { fakeScreenImagePickerLauncher.launch("image/*") }
        btnPickFakeScreenAudio?.setOnClickListener { fakeScreenAudioPickerLauncher.launch("audio/*") }

        btnTestFakeScreenAudio?.setOnClickListener {
            if (currentlyTestingType == "SCREEN") {
                stopAudioPlayback()
            } else {
                playScreenSirenTest()
            }
        }

        btnSaveFakeScreenSettings?.setOnClickListener {
            prefs.fakeScreenMessage = etFakeScreenMessage?.text?.toString()?.trim() ?: ""

            val selectedMethod = when (rgAuthMethod?.checkedRadioButtonId) {
                R.id.rbPassword -> "PASSWORD"
                R.id.rbPattern -> "PATTERN"
                else -> "PIN"
            }
            prefs.authMethod = selectedMethod

            if (selectedMethod != "PATTERN") {
                val secretVal = etAuthSecretValue?.text?.toString()?.trim() ?: ""
                if (secretVal.isNotEmpty()) {
                    prefs.authSecret = secretVal
                }
            }

            hideKeyboard()
            setupAuthMethodUi()
            Toast.makeText(requireContext(), "🛡️ Οι ρυθμίσεις οθόνης & σειρήνας αποθηκεύτηκαν!", Toast.LENGTH_SHORT).show()
        }

        // 7. Advanced Root / Shizuku Hook
        switchAdvancedRoot = root.findViewById(R.id.switchAdvancedRoot)
        switchAdvancedRoot?.setOnCheckedChangeListener(null)
        switchAdvancedRoot?.isChecked = prefs.advancedRootHooksEnabled
        applySwitchTheme(switchAdvancedRoot)
        switchAdvancedRoot?.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                if (checkRootOrShizukuAccess()) {
                    prefs.advancedRootHooksEnabled = true
                    applySwitchTheme(switchAdvancedRoot)
                    Toast.makeText(requireContext(), "⚡ Deep Root Hooks Ενεργά!", Toast.LENGTH_SHORT).show()
                } else {
                    switchAdvancedRoot?.isChecked = false
                    prefs.advancedRootHooksEnabled = false
                    applySwitchTheme(switchAdvancedRoot)
                    Toast.makeText(requireContext(), "⚠️ Δεν εντοπίστηκε Root ή Shizuku service.", Toast.LENGTH_LONG).show()
                }
            } else {
                prefs.advancedRootHooksEnabled = false
                applySwitchTheme(switchAdvancedRoot)
            }
        }

        // 8. Telegram Link
        etTelegramBotToken = root.findViewById(R.id.etTelegramBotToken)
        etTelegramChatId = root.findViewById(R.id.etTelegramChatId)
        btnSaveTelegramOk = root.findViewById(R.id.btnSaveTelegramOk)

        etTelegramBotToken?.setText(prefs.telegramBotToken)
        etTelegramChatId?.setText(prefs.telegramChatId)

        btnSaveTelegramOk?.setOnClickListener {
            prefs.telegramBotToken = etTelegramBotToken?.text?.toString()?.trim() ?: ""
            prefs.telegramChatId = etTelegramChatId?.text?.toString()?.trim() ?: ""
            hideKeyboard()
            Toast.makeText(requireContext(), "✅ Telegram Link Αποθηκεύτηκε", Toast.LENGTH_SHORT).show()
        }

        // 9. CyberShield Relay Hub
        viewNodeStatusPulse = root.findViewById(R.id.viewNodeStatusPulse)
        tvRelayNodeHeader = root.findViewById(R.id.tvRelayNodeHeader)
        tvSelectedGmail = root.findViewById(R.id.tvSelectedGmail)
        btnGoogleAutoFill = root.findViewById(R.id.btnGoogleAutoFill)
        btnSendTestEmail = root.findViewById(R.id.btnSendTestEmail)
        tvEmailTestStatus = root.findViewById(R.id.tvEmailTestStatus)
        switchGmailDispatch = root.findViewById(R.id.switchGmailDispatch)

        validateGoogleNodeStatus()

        btnGoogleAutoFill?.setOnClickListener { openGoogleAccountPicker() }

        btnSendTestEmail?.setOnClickListener {
            val target = prefs.targetEmail
            if (target.isBlank() || target == "wezdragon.security@gmail.com") {
                tvEmailTestStatus?.setTextColor(COLOR_ERROR_RED)
                tvEmailTestStatus?.text = "[ERR: NO ACTIVE NODE]"
                Toast.makeText(requireContext(), "⚠️ Επιλέξτε πρώτα έναν λογαριασμό Google Relay!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            tvEmailTestStatus?.setTextColor(COLOR_CYBER_BLUE)
            tvEmailTestStatus?.text = "[TRANSMITTING TELEMETRY...]"

            GmailDispatcher(requireContext()).sendTestEmail(target) { success, _ ->
                if (success) {
                    tvEmailTestStatus?.setTextColor(COLOR_CYBER_GREEN)
                    tvEmailTestStatus?.text = "[PING SUCCESS // 200 OK]"
                    Toast.makeText(requireContext(), "🛡️ CyberShield Test Telemetry Verified!", Toast.LENGTH_SHORT).show()
                } else {
                    tvEmailTestStatus?.setTextColor(COLOR_ERROR_RED)
                    tvEmailTestStatus?.text = "[DISPATCH FAILED // TIMEOUT]"
                    Toast.makeText(requireContext(), "❌ Αποτυχία αποστολής δοκιμής", Toast.LENGTH_SHORT).show()
                }
            }
        }

        switchGmailDispatch?.setOnCheckedChangeListener(null)
        switchGmailDispatch?.isChecked = prefs.gmailDispatchEnabled
        applySwitchTheme(switchGmailDispatch)
        switchGmailDispatch?.setOnCheckedChangeListener { _, isChecked ->
            prefs.gmailDispatchEnabled = isChecked
            applySwitchTheme(switchGmailDispatch)
        }

        // 10. General & Language
        tvCurrentLanguage = root.findViewById(R.id.tvCurrentLanguage)
        btnSafeUninstall = root.findViewById(R.id.btnSafeUninstall)
        val currentLangName = globalLanguages.find { it.second == prefs.appLanguage }?.first ?: "🇬🇷 Ελληνικά"
        tvCurrentLanguage?.text = currentLangName

        root.findViewById<View>(R.id.rowAppLanguage)?.setOnClickListener { showLanguageDialog() }
        btnSafeUninstall?.setOnClickListener { showCustomUninstallDialog() }

        return root
    }

    private fun attachImmediateAlertListener() {
        switchImmediateAlert?.setOnCheckedChangeListener { _, isChecked ->
            applySwitchTheme(switchImmediateAlert)
            if (isChecked) {
                securityPermissionsLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA))
            } else {
                prefs.immediateAlertEnabled = false
                layoutImmediateAlertSettings?.visibility = View.GONE
            }
        }
    }

    private fun attachContinuousGpsListener() {
        switchContinuousGps?.setOnCheckedChangeListener { _, isChecked ->
            applySwitchTheme(switchContinuousGps)
            if (isChecked) {
                val fine = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                val coarse = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (fine || coarse) {
                    prefs.locationEnabled = true
                } else {
                    locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                }
            } else {
                prefs.locationEnabled = false
            }
        }
    }

    private fun playSmsSirenTest() {
        stopAudioPlayback()
        val rawRes = getRawSoundResource(prefs.alarmSoundIndex)
        try {
            testMediaPlayer = MediaPlayer.create(requireContext(), rawRes)?.apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .build()
                )
                isLooping = false
                setOnCompletionListener { stopAudioPlayback() }
                start()
            }
            currentlyTestingType = "SMS"
            btnTestAlarmSound?.text = "⏹️ ΔΙΑΚΟΠΗ ΔΟΚΙΜΗΣ"
        } catch (_: Exception) {
            Toast.makeText(requireContext(), "⚠️ Αποτυχία αναπαραγωγής ήχου SMS", Toast.LENGTH_SHORT).show()
        }
    }

    private fun playScreenSirenTest() {
        stopAudioPlayback()
        val customPath = prefs.fakeScreenAudioUri
        try {
            if (customPath.isNotBlank() && File(customPath).exists()) {
                testMediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .build()
                    )
                    setDataSource(customPath)
                    prepare()
                    isLooping = false
                    setOnCompletionListener { stopAudioPlayback() }
                    start()
                }
            } else {
                val fallbackRes = getRawSoundResource(3) // Προεπιλογή Sirena Explosio Mina (index 3)
                testMediaPlayer = MediaPlayer.create(requireContext(), fallbackRes)?.apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .build()
                    )
                    isLooping = false
                    setOnCompletionListener { stopAudioPlayback() }
                    start()
                }
            }
            currentlyTestingType = "SCREEN"
            btnTestFakeScreenAudio?.text = "⏹️ ΔΙΑΚΟΠΗ ΔΟΚΙΜΗΣ"
        } catch (_: Exception) {
            Toast.makeText(requireContext(), "⚠️ Αποτυχία αναπαραγωγής σειρήνας οθόνης", Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopAudioPlayback() {
        try {
            testMediaPlayer?.stop()
            testMediaPlayer?.release()
        } catch (_: Exception) {}
        testMediaPlayer = null
        currentlyTestingType = null
        btnTestAlarmSound?.text = "ΔΟΚΙΜΗ ΣΕΙΡΗΝΑΣ SMS"
        btnTestFakeScreenAudio?.text = "ΔΟΚΙΜΗ ΣΕΙΡΗΝΑΣ ΟΘΟΝΗΣ"
    }

    private fun getRawSoundResource(index: Int): Int {
        val soundName = when (index) {
            0 -> "hello_mother_fucker"
            1 -> "nikkolaus_dsidoor_alarm_useskeyh2170"
            2 -> "outlawsoftware_alarm_loop_4_v2"
            3 -> "sirena_explosio_mina"
            else -> "sirena_explosio_mina"
        }
        val resId = resources.getIdentifier(soundName, "raw", requireContext().packageName)
        return if (resId != 0) resId else resources.getIdentifier("sirena_explosio_mina", "raw", requireContext().packageName)
    }

    private fun setupAuthMethodUi() {
        rgAuthMethod?.setOnCheckedChangeListener(null)

        when (prefs.authMethod) {
            "PASSWORD" -> {
                rbPassword?.isChecked = true
                etAuthSecretValue?.visibility = View.VISIBLE
                etAuthSecretValue?.hint = "Ορίστε Κωδικό Πρόσβασης"
                etAuthSecretValue?.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
                etAuthSecretValue?.setText(prefs.authSecret)
            }
            "PATTERN" -> {
                rbPattern?.isChecked = true
                etAuthSecretValue?.visibility = View.GONE
            }
            else -> {
                rbPin?.isChecked = true
                etAuthSecretValue?.visibility = View.VISIBLE
                etAuthSecretValue?.hint = "Ορίστε 4ψήφιο PIN"
                etAuthSecretValue?.inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
                etAuthSecretValue?.setText(prefs.authSecret)
            }
        }

        rgAuthMethod?.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.rbPin -> {
                    etAuthSecretValue?.visibility = View.VISIBLE
                    etAuthSecretValue?.hint = "Ορίστε 4ψήφιο PIN"
                    etAuthSecretValue?.inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
                    etAuthSecretValue?.setText(if (prefs.authMethod == "PIN") prefs.authSecret else "")
                }
                R.id.rbPassword -> {
                    etAuthSecretValue?.visibility = View.VISIBLE
                    etAuthSecretValue?.hint = "Ορίστε Κωδικό Πρόσβασης"
                    etAuthSecretValue?.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
                    etAuthSecretValue?.setText(if (prefs.authMethod == "PASSWORD") prefs.authSecret else "")
                }
                R.id.rbPattern -> {
                    etAuthSecretValue?.visibility = View.GONE
                    showPatternSetupDialog()
                }
            }
        }
    }

    private fun validateGoogleNodeStatus() {
        val target = prefs.targetEmail
        val account = GoogleSignIn.getLastSignedInAccount(requireContext())
        val isScopeGranted = account?.grantedScopes?.contains(Scope("https://www.googleapis.com/auth/gmail.send")) == true
        val isTokenValid = account != null && !account.isExpired && isScopeGranted

        if (target.isNotBlank() && target != "wezdragon.security@gmail.com" && isTokenValid) {
            viewNodeStatusPulse?.setBackgroundResource(R.drawable.dot_status_cyan)
            tvRelayNodeHeader?.text = "NODE STATUS: VERIFIED & ACTIVE"
            tvRelayNodeHeader?.setTextColor(COLOR_CYBER_GREEN)
            tvSelectedGmail?.text = target
            tvSelectedGmail?.setTextColor(Color.WHITE)
            btnGoogleAutoFill?.text = "ΑΛΛΑΓΗ"
        } else if (target.isNotBlank() && !isTokenValid) {
            viewNodeStatusPulse?.setBackgroundResource(R.drawable.dot_status_gray)
            tvRelayNodeHeader?.text = "NODE STATUS: TOKEN EXPIRED / RE-AUTH"
            tvRelayNodeHeader?.setTextColor(COLOR_WARNING_ORANGE)
            tvSelectedGmail?.text = target
            tvSelectedGmail?.setTextColor(COLOR_WARNING_ORANGE)
            btnGoogleAutoFill?.text = "ΣΥΝΔΕΣΗ"
        } else {
            viewNodeStatusPulse?.setBackgroundResource(R.drawable.dot_status_gray)
            tvRelayNodeHeader?.text = "NODE STATUS: DISCONNECTED"
            tvRelayNodeHeader?.setTextColor(COLOR_DISABLED_GRAY)
            tvSelectedGmail?.text = "Κανένας κόμβος συνδεδεμένος"
            tvSelectedGmail?.setTextColor(Color.parseColor("#90A4AE"))
            btnGoogleAutoFill?.text = "ΣΥΝΔΕΣΗ"
        }
    }

    private fun checkRootOrShizukuAccess(): Boolean {
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("which", "su"))
            val exitCode = process.waitFor()
            exitCode == 0
        } catch (_: Exception) {
            false
        }
    }

    private fun showPatternSetupDialog() {
        val patternView = CyberPatternView(requireContext()).apply {
            layoutParams = ViewGroup.LayoutParams(700, 700)
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("🛡️ Ορισμός Μοτίβου Ασφαλείας")
            .setMessage("Σχεδιάστε το μοτίβο που θα ξεκλειδώνει τη συσκευή:")
            .setView(patternView)
            .setNegativeButton("Άκυρο", null)
            .create()

        patternView.onPatternCompleteListener = { drawnPattern ->
            if (drawnPattern.length >= 3) {
                prefs.authSecret = drawnPattern
                prefs.authMethod = "PATTERN"
                setupAuthMethodUi()
                Toast.makeText(requireContext(), "✅ Το μοτίβο αποθηκεύτηκε επιτυχώς!", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            } else {
                patternView.showPatternError()
                Toast.makeText(requireContext(), "⚠️ Συνδέστε τουλάχιστον 3 σημεία", Toast.LENGTH_SHORT).show()
            }
        }

        dialog.show()
    }

    private fun openGoogleAccountPicker() {
        try {
            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken("81848906673-138u1k819k37fegm9r5p60g4m68kf44l.apps.googleusercontent.com")
                .requestEmail()
                .requestScopes(Scope("https://www.googleapis.com/auth/gmail.send"))
                .build()

            val client = GoogleSignIn.getClient(requireActivity(), gso)
            client.signOut().addOnCompleteListener {
                googleSignInLauncher.launch(client.signInIntent)
            }
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "❌ G-Auth Intent Error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun getFileNameFromUri(uri: Uri): String? {
        var result: String? = null
        if (uri.scheme == "content") {
            try {
                requireContext().contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIndex != -1) result = cursor.getString(nameIndex)
                    }
                }
            } catch (_: Exception) {}
        }
        if (result == null) {
            result = uri.path
            val cut = result?.lastIndexOf('/')
            if (cut != null && cut != -1) result = result?.substring(cut + 1)
        }
        return result
    }

    private fun updateFailedAttemptsDisplay() {
        val count = prefs.failedAttemptsThreshold
        if (count <= 0) {
            tvFailedAttemptsValue?.text = "Απενεργοποίηση"
            tvFailedAttemptsValue?.setTextColor(COLOR_DISABLED_GRAY)
        } else {
            tvFailedAttemptsValue?.text = "$count προσπάθειες"
            tvFailedAttemptsValue?.setTextColor(COLOR_CYBER_GREEN)
        }
    }

    private fun updateCameraDisplays() {
        tvPhotoQualityValue?.text = photoQualityOptions.getOrElse(prefs.photoQuality) { photoQualityOptions[4] }
        tvShotCombinationValue?.text = shotComboOptions.getOrElse(prefs.pictureModeIndex) { shotComboOptions[2] }
        tvPhotoRotationValue?.text = photoRotationOptions.getOrElse(prefs.photoRotationIndex) { photoRotationOptions[0] }
        tvCaptureDelayValue?.text = captureDelayOptions.getOrElse(prefs.captureDelaySec) { captureDelayOptions[2] }
    }

    private fun updateAlarmDurationDisplay() {
        val text = when (prefs.alarmDurationSec) {
            30 -> "30 δευτερόλεπτα"
            60 -> "1 λεπτό"
            300 -> "5 λεπτά"
            else -> "2 λεπτά (Προεπιλογή)"
        }
        tvAlarmDurationValue?.text = text
    }

    private fun showAlarmDurationDialog() {
        val currentDuration = prefs.alarmDurationSec
        val selectedIndex = alarmDurationValues.indexOf(currentDuration).let { if (it != -1) it else 2 }

        AlertDialog.Builder(requireContext())
            .setTitle("⏱️ Διάρκεια Συναγερμού")
            .setSingleChoiceItems(alarmDurationOptions, selectedIndex) { dialog, which ->
                prefs.alarmDurationSec = alarmDurationValues[which]
                updateAlarmDurationDisplay()
                dialog.dismiss()
            }
            .setNegativeButton("Ακύρωση", null)
            .show()
    }

    private fun showFailedAttemptsDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Όριο αποτυχημένων προσπαθειών")
            .setItems(attemptsList) { _, which ->
                prefs.failedAttemptsThreshold = which
                updateFailedAttemptsDisplay()
            }
            .show()
    }

    private fun showPhotoQualityDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Ποιότητα Φωτογραφίας")
            .setItems(photoQualityOptions) { _, which ->
                prefs.photoQuality = which
                updateCameraDisplays()
            }
            .show()
    }

    private fun showShotCombinationDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Αλληλουχία & Πλήθος Λήψεων")
            .setItems(shotComboOptions) { _, which ->
                prefs.pictureModeIndex = which
                updateCameraDisplays()
            }
            .show()
    }

    private fun showPhotoRotationDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Περιστροφή Φωτογραφίας")
            .setItems(photoRotationOptions) { _, which ->
                prefs.photoRotationIndex = which
                updateCameraDisplays()
            }
            .show()
    }

    private fun showCaptureDelayDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Χρόνος Σταθεροποίησης Κλείστρου")
            .setItems(captureDelayOptions) { _, which ->
                prefs.captureDelaySec = which
                updateCameraDisplays()
            }
            .show()
    }

    private fun showLanguageDialog() {
        val langNames = globalLanguages.map { it.first }.toTypedArray()
        AlertDialog.Builder(requireContext())
            .setTitle("Επιλογή Γλώσσας")
            .setItems(langNames) { _, which ->
                val selectedPair = globalLanguages[which]
                prefs.appLanguage = selectedPair.second
                tvCurrentLanguage?.text = selectedPair.first
            }
            .show()
    }

    private fun showCustomUninstallDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("⚠️ Ασφαλής Απεγκατάσταση")
            .setMessage("Απενεργοποίηση δικαιωμάτων διαχειριστή πριν την απεγκατάσταση.")
            .setPositiveButton("Απενεργοποίηση") { _, _ ->
                val dpm = requireContext().getSystemService(Context.DEVICE_POLICY_SERVICE) as android.app.admin.DevicePolicyManager
                val compName = android.content.ComponentName(requireContext(), MyAdminReceiver::class.java)
                dpm.removeActiveAdmin(compName)
            }
            .setNegativeButton("Άκυρο", null)
            .show()
    }

    private fun hideKeyboard() {
        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        view?.let { imm.hideSoftInputFromWindow(it.windowToken, 0) }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        stopAudioPlayback()
    }
}