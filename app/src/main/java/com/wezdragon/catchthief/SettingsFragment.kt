package com.wezdragon.catchthief

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AlertDialog
import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.provider.Settings
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityManager
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.Executors

class SettingsFragment : Fragment() {

    private lateinit var prefs: SecurityPreferences
    private val ioExecutor = Executors.newSingleThreadExecutor()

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

    private var switchAdvancedRoot: SwitchCompat? = null

    private var etTelegramBotToken: EditText? = null
    private var etTelegramChatId: EditText? = null
    private var btnSaveTelegramOk: Button? = null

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
    private var currentlyTestingType: String? = null

    // Ενιαία Ματ Χρωματική Παλέτα (Obsidian & Brushed Gold)
    private val COLOR_MATTE_GOLD = Color.parseColor("#D4AF37")
    private val COLOR_MATTE_GOLD_TRACK = Color.parseColor("#47D4AF37")
    private val COLOR_MATTE_GRAY = Color.parseColor("#686E7A")
    private val COLOR_MATTE_TRACK_OFF = Color.parseColor("#24FFFFFF")
    private val COLOR_MATTE_TEXT_PRIMARY = Color.parseColor("#E6E8EC")
    private val COLOR_MATTE_TEXT_SECONDARY = Color.parseColor("#9AA0AC")
    private val COLOR_MATTE_ONLINE = Color.parseColor("#38A876")
    private val COLOR_MATTE_WARNING = Color.parseColor("#C88A2E")
    private val COLOR_MATTE_CRIMSON = Color.parseColor("#CF4A5C")

    private val alarmDurationValues = intArrayOf(30, 60, 120, 300)

    private val alarmRawResourceCandidates = arrayOf(
        arrayOf("voice_security_warning", "alarm_voice", "security_warning"),
        arrayOf("nikkolaos_door_alarm", "door_alarm", "nikkolaos_alarm"),
        arrayOf("outlaw_alarm_loop", "outlaw_alarm", "alarm_loop"),
        arrayOf("sirena_explosio_mina", "explosio_mina", "sirena_mina")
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
        "🇦🇲 Հայերեն (Armenian)" to "hy",
        "🇬🇪 ქართული (Georgian)" to "ka",
        "🇦🇿 Azərbaycan" to "az",
        "🇰🇿 Қазақша" to "kk"
    )

    private val externalPrefsSyncReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (isAdded && ::prefs.isInitialized) {
                syncAllUiFromPrefs()
            }
        }
    }

    private fun showFeedback(msg: String) {
        val ctx = context ?: return
        activity?.runOnUiThread {
            Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
        }
    }

    private fun activateShieldAndSyncServices(ensureShieldOn: Boolean = false) {
        val ctx = context ?: return
        if (ensureShieldOn && !prefs.isShieldActive) {
            prefs.isShieldActive = true
            prefs.isProtectionEnabled = true
        }
        try {
            val intent = Intent(SecurityService.ACTION_SETTINGS_UPDATED).apply {
                setPackage(ctx.packageName)
            }
            ctx.sendBroadcast(intent)
        } catch (_: Exception) {
        }

        if (prefs.isShieldActive || prefs.isProtectionEnabled) {
            try {
                val secIntent = Intent(ctx, SecurityService::class.java).apply {
                    action = SecurityService.ACTION_START_SHIELD
                }
                ContextCompat.startForegroundService(ctx, secIntent)
            } catch (_: Exception) {
            }
        }

        if (prefs.locationEnabled) {
            try {
                val locIntent = Intent(ctx, LocationTrackingService::class.java).apply {
                    action = LocationTrackingService.ACTION_START_TRACKING
                }
                ContextCompat.startForegroundService(ctx, locIntent)
            } catch (_: Exception) {
            }
        }
    }

    private fun makeRowClickable(row: View?, action: () -> Unit) {
        row ?: return
        row.isClickable = true
        row.isFocusable = true
        if (row is ViewGroup) {
            row.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
            for (i in 0 until row.childCount) {
                val child = row.getChildAt(i)
                child.isClickable = false
                child.isFocusable = false
            }
        }
        row.setOnClickListener { action() }
    }

    private fun preventParentSwipeOnTouch(view: View?) {
        view?.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN,
                MotionEvent.ACTION_MOVE -> {
                    v.parent?.requestDisallowInterceptTouchEvent(true)
                }
                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL -> {
                    v.parent?.requestDisallowInterceptTouchEvent(false)
                }
            }
            false
        }
    }

    private fun bindSwitchRowToggle(switchCompat: SwitchCompat?) {
        switchCompat ?: return
        switchCompat.isClickable = true
        switchCompat.isFocusable = true
    }

    private fun resetButtonOnTextChange(editText: EditText?, button: Button?, defaultText: String) {
        editText?.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (button?.text != defaultText) {
                    button?.text = defaultText
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun getActiveLangCode(ctx: Context = requireContext()): String {
        val saved = OnboardingPrefsHelper.getSelectedLanguage(ctx)
        if (saved.isNotBlank()) return saved
        val temp = ctx.getSharedPreferences("wezdragon_onboarding_runtime", Context.MODE_PRIVATE)
            .getString("temp_selected_language", "el")
        return temp?.takeIf { it.isNotBlank() } ?: "el"
    }

    private fun isGreek(ctx: Context = requireContext()): Boolean {
        return getActiveLangCode(ctx).lowercase(Locale.ROOT).startsWith("el")
    }

    private fun tr(resName: String, elFallback: String, enFallback: String): String {
        val ctx = context ?: return if (isGreek()) elFallback else enFallback
        val resId = ctx.resources.getIdentifier(resName, "string", ctx.packageName)
        if (resId != 0) {
            val str = ctx.getString(resId)
            if (str.isNotBlank()) return str
        }
        return if (isGreek(ctx)) elFallback else enFallback
    }

    private fun getAttemptsList(): Array<String> = if (isGreek()) {
        arrayOf(
            "Απενεργοποίηση",
            "1η προσπάθεια",
            "2η προσπάθεια",
            "3η προσπάθεια",
            "4η προσπάθεια",
            "5η προσπάθεια",
            "6η προσπάθεια"
        )
    } else {
        arrayOf(
            "Disabled",
            "1st attempt",
            "2nd attempt",
            "3rd attempt",
            "4th attempt",
            "5th attempt",
            "6th attempt"
        )
    }

    private fun getPhotoQualityOptions(): Array<String> = if (isGreek()) {
        arrayOf(
            "SD (480p) - Ταχεία αποστολή",
            "HD (720p) - Βασική ευκρίνεια",
            "Full HD (1080p) - Υψηλή ανάλυση",
            "Quad HD (2K) - Αυξημένη λεπτομέρεια",
            "Ultra HD (4K) - Μέγιστη διαύγεια",
            "8K Ultra Sharp (7680x4320) - Απόλυτη καθαρότητα"
        )
    } else {
        arrayOf(
            "SD (480p) - Fast upload",
            "HD (720p) - Standard clarity",
            "Full HD (1080p) - High resolution",
            "Quad HD (2K) - Enhanced detail",
            "Ultra HD (4K) - Maximum clarity",
            "8K Ultra Sharp (7680x4320) - Ultimate sharpness"
        )
    }

    private fun getShotComboOptions(): Array<String> = if (isGreek()) {
        arrayOf(
            "1 Μπροστά (Selfie)",
            "1 Πίσω",
            "1 Μπροστά & 1 Πίσω",
            "2 Μπροστά & 2 Πίσω",
            "1 Μπροστά & 3 Πίσω",
            "3 Μπροστά & 3 Πίσω",
            "2 Μπροστά & 4 Πίσω"
        )
    } else {
        arrayOf(
            "1 Front (Selfie)",
            "1 Rear",
            "1 Front & 1 Rear",
            "2 Front & 2 Rear",
            "1 Front & 3 Rear",
            "3 Front & 3 Rear",
            "2 Front & 4 Rear"
        )
    }

    private fun getPhotoRotationOptions(): Array<String> = if (isGreek()) {
        arrayOf("0° (Κανονική)", "90°", "180° (Ανάποδα)", "270°")
    } else {
        arrayOf("0° (Normal)", "90°", "180° (Upside Down)", "270°")
    }

    private fun getCaptureDelayOptions(): Array<String> = if (isGreek()) {
        arrayOf(
            "0.5s (Ταχύτατο)",
            "1.0s (Καθαρό)",
            "1.5s (Ισορροπημένο - Προτεινόμενο)",
            "2.0s (Βαθύς Φωτισμός)",
            "3.0s (Πλήρης Σταθεροποίηση)"
        )
    } else {
        arrayOf(
            "0.5s (Fastest)",
            "1.0s (Clear)",
            "1.5s (Balanced - Recommended)",
            "2.0s (Deep Lighting)",
            "3.0s (Full Stabilization)"
        )
    }

    private fun getAlarmDurationOptions(): Array<String> = if (isGreek()) {
        arrayOf("30 δευτερόλεπτα", "1 λεπτό", "2 λεπτά (Προεπιλογή)", "5 λεπτά")
    } else {
        arrayOf("30 seconds", "1 minute", "2 minutes (Default)", "5 minutes")
    }

    private fun getAlarmSoundNames(): Array<String> = arrayOf(
        "Voice Security Warning",
        "Nikkolaos Door Alarm",
        "Outlaw Alarm Loop",
        "Sirena Explosio Mina"
    )

    private fun applySwitchTheme(switchCompat: SwitchCompat?) {
        switchCompat ?: return
        val isChecked = switchCompat.isChecked
        switchCompat.thumbTintList = ColorStateList.valueOf(if (isChecked) COLOR_MATTE_GOLD else COLOR_MATTE_GRAY)
        switchCompat.trackTintList = ColorStateList.valueOf(if (isChecked) COLOR_MATTE_GOLD_TRACK else COLOR_MATTE_TRACK_OFF)
    }

    private fun hasAllSmsPermissions(ctx: Context): Boolean {
        val perms = arrayOf(
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.READ_SMS,
            Manifest.permission.SEND_SMS,
            Manifest.permission.READ_PHONE_STATE
        )
        return perms.all {
            ContextCompat.checkSelfPermission(ctx, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun isAccessibilityServiceEnabled(ctx: Context): Boolean {
        if (CyberAccessibilityService.isServiceConnected) return true
        val am = ctx.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager ?: return false
        val enabledServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        return enabledServices.any {
            it.resolveInfo?.serviceInfo?.packageName == ctx.packageName
        }
    }

    private fun canDrawOverlays(ctx: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(ctx)
        } else {
            true
        }
    }

    private fun isDeviceAdminActive(ctx: Context): Boolean {
        val dpm = ctx.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager ?: return false
        val admins = dpm.activeAdmins ?: return false
        return admins.any { it.packageName == ctx.packageName }
    }

    private fun promptOverlayPermission() {
        val ctx = context ?: return
        AlertDialog.Builder(ctx)
            .setTitle("Απαιτείται Εμφάνιση Πάνω Από Εφαρμογές")
            .setMessage(
                "Για να εμφανίζεται η Ψεύτικη Απενεργοποίηση (Fake Shutdown) ακαριαία πάνω από την οθόνη κλειδώματος ή το μενού της Samsung, ενεργοποιήστε την άδεια «Εμφάνιση στην κορυφή» για το CyberShield."
            )
            .setPositiveButton("Άνοιγμα Ρυθμίσεων") { _, _ ->
                try {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${ctx.packageName}")
                    )
                    startActivity(intent)
                } catch (_: Exception) {
                }
            }
            .setNegativeButton("Αργότερα", null)
            .show()
    }

    private fun promptAccessibilityPermission() {
        val ctx = context ?: return
        AlertDialog.Builder(ctx)
            .setTitle(tr("dialog_accessibility_title", "Απαιτείται Υπηρεσία Προσβασιμότητας", "Accessibility Service Required"))
            .setMessage(
                tr(
                    "dialog_accessibility_msg",
                    "Για να μπλοκάρεται το μενού απενεργοποίησης, η κουρτίνα ειδοποιήσεων και η ψεύτικη απενεργοποίηση, ενεργοποιήστε την υπηρεσία του Cyber Shield στις Ρυθμίσεις Προσβασιμότητας (Εγκατεστημένες εφαρμογές -> Cyber Shield).",
                    "To block the power menu, notification shade, and fake shutdown, enable Cyber Shield in Accessibility Settings (Installed apps -> Cyber Shield)."
                )
            )
            .setPositiveButton(tr("btn_open_settings", "Άνοιγμα Ρυθμίσεων", "Open Settings")) { _, _ ->
                try {
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                } catch (_: Exception) {
                }
            }
            .setNegativeButton(tr("btn_later", "Αργότερα", "Later"), null)
            .show()
    }

    private fun promptRestrictedSmsSettings() {
        val ctx = context ?: return
        AlertDialog.Builder(ctx)
            .setTitle("Περιορισμένες Ρυθμίσεις Android (SMS)")
            .setMessage(
                "Το Android μπλοκάρει τις άδειες SMS σε εφαρμογές εκτός Play Store.\n\n" +
                    "1. Πατήστε 'Ρυθμίσεις Εφαρμογής'\n" +
                    "2. Πατήστε τις 3 τελείες (⋮) πάνω δεξιά\n" +
                    "3. Επιλέξτε 'Να επιτρέπονται οι περιορισμένες ρυθμίσεις'\n" +
                    "4. Επιστρέψτε και ενεργοποιήστε ξανά τον διακόπτη SMS."
            )
            .setPositiveButton("Ρυθμίσεις Εφαρμογής") { _, _ ->
                try {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", ctx.packageName, null)
                    }
                    startActivity(intent)
                } catch (_: Exception) {
                }
            }
            .setNegativeButton("Ακύρωση", null)
            .show()
    }

    private fun isRootOrShizukuAvailable(ctx: Context): Boolean {
        val suPaths = arrayOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/su/bin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su"
        )
        if (suPaths.any { File(it).exists() }) return true

        return try {
            ctx.packageManager.getPackageInfo("moe.shizuku.privileged.api", 0)
            true
        } catch (_: Exception) {
            false
        }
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
                prefs.gdriveAccount = email
                prefs.gmailDispatchEnabled = true
                prefs.googleDriveSyncEnabled = true
                switchGmailDispatch?.isChecked = true
                applySwitchTheme(switchGmailDispatch)
                validateGoogleNodeStatus()
                activateShieldAndSyncServices(ensureShieldOn = false)
                showFeedback("Συνδέθηκε: $email")
            }
        } catch (e: ApiException) {
            showFeedback("Σφάλμα Google Sign-In: ${e.statusCode}")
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
                prefs.customAlarmSoundUri = targetFile.absolutePath
                val fileName = getFileNameFromUri(it) ?: "fake_screen_audio.mp3"
                val prefix = tr("siren_sound_label", "Ήχος Σειρήνας", "Siren Sound")
                tvFakeScreenAudioStatus?.text = "$prefix: $fileName"
                tvFakeScreenAudioStatus?.setTextColor(COLOR_MATTE_GOLD)
                activateShieldAndSyncServices(ensureShieldOn = false)
                showFeedback(tr("toast_siren_saved", "Ο ήχος σειρήνας αποθηκεύτηκε", "Siren sound saved"))
            } catch (e: Exception) {
                showFeedback("Error: ${e.message}")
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
                tvFakeScreenImagePath?.text = "Επιλεγμένη εικόνα: ${targetFile.name}"
                tvFakeScreenImagePath?.setTextColor(COLOR_MATTE_GOLD)
                activateShieldAndSyncServices(ensureShieldOn = false)
                showFeedback(tr("toast_image_saved", "Η εικόνα ψεύτικης οθόνης αποθηκεύτηκε", "Fake screen image saved"))
            } catch (e: Exception) {
                showFeedback("Error: ${e.message}")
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
            activateShieldAndSyncServices(ensureShieldOn = true)
            showFeedback("Άμεση ειδοποίηση παραβίασης ενεργή")
        } else {
            prefs.immediateAlertEnabled = false
            switchImmediateAlert?.setOnCheckedChangeListener(null)
            switchImmediateAlert?.isChecked = false
            applySwitchTheme(switchImmediateAlert)
            attachImmediateAlertListener()
            layoutImmediateAlertSettings?.visibility = View.GONE
            activateShieldAndSyncServices(ensureShieldOn = false)
            showFeedback("Απαιτούνται άδειες Κάμερας & Μικροφώνου")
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
            activateShieldAndSyncServices(ensureShieldOn = true)
            showFeedback("Συνεχής Εντοπισμός GPS ενεργός")
        } else {
            prefs.locationEnabled = false
            switchContinuousGps?.setOnCheckedChangeListener(null)
            switchContinuousGps?.isChecked = false
            applySwitchTheme(switchContinuousGps)
            attachContinuousGpsListener()
            activateShieldAndSyncServices(ensureShieldOn = false)
            showFeedback("Απαιτείται άδεια τοποθεσίας")
        }
    }

    private val smsPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val allGranted = perms.values.all { it }
        if (allGranted) {
            prefs.smartTrackingEnabled = true
            switchSmartTracking?.setOnCheckedChangeListener(null)
            switchSmartTracking?.isChecked = true
            applySwitchTheme(switchSmartTracking)
            attachSmartTrackingListener()
            layoutSmartTrackingSettings?.visibility = View.VISIBLE
            activateShieldAndSyncServices(ensureShieldOn = true)
            showFeedback("Έξυπνος Εντοπισμός SMS ενεργός")
        } else {
            prefs.smartTrackingEnabled = false
            switchSmartTracking?.setOnCheckedChangeListener(null)
            switchSmartTracking?.isChecked = false
            applySwitchTheme(switchSmartTracking)
            attachSmartTrackingListener()
            layoutSmartTrackingSettings?.visibility = View.GONE
            activateShieldAndSyncServices(ensureShieldOn = false)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                promptRestrictedSmsSettings()
            } else {
                showFeedback("Απαιτούνται όλες οι άδειες SMS & Τηλεφώνου")
            }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val root = inflater.inflate(R.layout.fragment_settings, container, false)
        prefs = SecurityPreferences(requireContext())

        bindAndSetupFailedAttempts(root)
        bindAndSetupImmediateAlert(root)
        bindAndSetupGpsAndSms(root)
        bindAndSetupDeviceProtection(root)
        bindAndSetupFakeScreenAndAuth(root)
        bindAndSetupCloudAndTelegram(root)
        bindAndSetupLanguageAndUninstall(root)

        return root
    }

    override fun onStart() {
        super.onStart()
        val ctx = context ?: return
        val filter = IntentFilter(SecurityService.ACTION_SETTINGS_UPDATED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ctx.registerReceiver(externalPrefsSyncReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            ctx.registerReceiver(externalPrefsSyncReceiver, filter)
        }
    }

    override fun onStop() {
        super.onStop()
        try {
            context?.unregisterReceiver(externalPrefsSyncReceiver)
        } catch (_: Exception) {
        }
    }

    private fun bindAndSetupFailedAttempts(root: View) {
        tvFailedAttemptsValue = root.findViewById(R.id.tvFailedAttemptsValue)
        updateFailedAttemptsDisplay()
        makeRowClickable(root.findViewById(R.id.rowFailedAttempts)) {
            showFailedAttemptsDialog()
        }
    }

    private fun bindAndSetupImmediateAlert(root: View) {
        switchImmediateAlert = root.findViewById(R.id.switchImmediateAlert)
        layoutImmediateAlertSettings = root.findViewById(R.id.layoutImmediateAlertSettings)
        tvPhotoQualityValue = root.findViewById(R.id.tvPhotoQualityValue)
        tvShotCombinationValue = root.findViewById(R.id.tvShotCombinationValue)
        tvPhotoRotationValue = root.findViewById(R.id.tvPhotoRotationValue)
        tvCaptureDelayValue = root.findViewById(R.id.tvCaptureDelayValue)
        seekBarVideoDuration = root.findViewById(R.id.seekBarVideoDuration)
        tvVideoDurationValue = root.findViewById(R.id.tvVideoDurationValue)

        switchImmediateAlert?.isChecked = prefs.immediateAlertEnabled
        applySwitchTheme(switchImmediateAlert)
        layoutImmediateAlertSettings?.visibility = if (prefs.immediateAlertEnabled) View.VISIBLE else View.GONE
        attachImmediateAlertListener()
        bindSwitchRowToggle(switchImmediateAlert)

        updateCameraDisplays()
        makeRowClickable(root.findViewById(R.id.rowPhotoQuality)) { showPhotoQualityDialog() }
        makeRowClickable(root.findViewById(R.id.rowShotCombination)) { showShotCombinationDialog() }
        makeRowClickable(root.findViewById(R.id.rowPhotoRotation)) { showPhotoRotationDialog() }
        makeRowClickable(root.findViewById(R.id.rowCaptureDelay)) { showCaptureDelayDialog() }

        preventParentSwipeOnTouch(seekBarVideoDuration)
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
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                activateShieldAndSyncServices(ensureShieldOn = false)
                showFeedback("Διάρκεια βίντεο: ${prefs.videoDurationSec}s")
            }
        })
    }

    private fun bindAndSetupGpsAndSms(root: View) {
        switchContinuousGps = root.findViewById(R.id.switchContinuousGps)
        switchContinuousGps?.isChecked = prefs.locationEnabled
        applySwitchTheme(switchContinuousGps)
        attachContinuousGpsListener()
        bindSwitchRowToggle(switchContinuousGps)

        switchSmartTracking = root.findViewById(R.id.switchSmartTracking)
        layoutSmartTrackingSettings = root.findViewById(R.id.layoutSmartTrackingSettings)
        etEmergencyPhoneNumber = root.findViewById(R.id.etEmergencyPhoneNumber)
        btnSaveEmergencyPhone = root.findViewById(R.id.btnSaveEmergencyPhone)
        spinnerAlarmSound = root.findViewById(R.id.spinnerAlarmSound)
        btnTestAlarmSound = root.findViewById(R.id.btnTestAlarmSound)
        tvCustomAlarmName = root.findViewById(R.id.tvCustomAlarmName)

        etEmergencyPhoneNumber?.setText(prefs.emergencyPhoneNumber)
        resetButtonOnTextChange(etEmergencyPhoneNumber, btnSaveEmergencyPhone, "ΚΑΤΟΧΥΡΩΣΗ ΑΡΙΘΜΟΥ SOS")
        btnSaveEmergencyPhone?.setOnClickListener {
            val phone = etEmergencyPhoneNumber?.text?.toString()?.trim().orEmpty()
            if (phone.isBlank()) {
                etEmergencyPhoneNumber?.error = "Εισάγετε αριθμό τηλεφώνου"
                showFeedback("Εισάγετε έναν έγκυρο αριθμό SOS")
                return@setOnClickListener
            }
            etEmergencyPhoneNumber?.error = null
            prefs.emergencyPhoneNumber = phone
            btnSaveEmergencyPhone?.text = "ΚΑΤΟΧΥΡΩΘΗΚΕ ($phone)"
            activateShieldAndSyncServices(ensureShieldOn = false)
            showFeedback("Ο αριθμός SOS αποθηκεύτηκε: $phone")
        }

        val soundNames = getAlarmSoundNames()
        val soundAdapter = object : ArrayAdapter<String>(
            requireContext(),
            android.R.layout.simple_spinner_item,
            soundNames
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = super.getView(position, convertView, parent) as TextView
                v.setTextColor(COLOR_MATTE_TEXT_PRIMARY)
                v.textSize = 14f
                v.setPadding(16, 18, 16, 18)
                return v
            }

            override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = super.getDropDownView(position, convertView, parent) as TextView
                v.setBackgroundColor(Color.parseColor("#13161D"))
                v.setTextColor(if (position == prefs.alarmSoundIndex) COLOR_MATTE_GOLD else COLOR_MATTE_TEXT_PRIMARY)
                v.textSize = 14f
                v.setPadding(24, 22, 24, 22)
                return v
            }
        }
        spinnerAlarmSound?.adapter = soundAdapter
        val savedIndex = prefs.alarmSoundIndex.coerceIn(0, soundNames.size - 1)
        spinnerAlarmSound?.setSelection(savedIndex, false)
        val defaultSoundPrefix = tr("default_sound_prefix", "Επιλεγμένος Ήχος", "Selected Sound")
        tvCustomAlarmName?.text = "$defaultSoundPrefix: ${soundNames[savedIndex]}"

        spinnerAlarmSound?.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                prefs.alarmSoundIndex = position
                tvCustomAlarmName?.text = "$defaultSoundPrefix: ${soundNames[position]}"
                stopAudioPlayback()
                activateShieldAndSyncServices(ensureShieldOn = false)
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
        attachSmartTrackingListener()
        bindSwitchRowToggle(switchSmartTracking)
    }

    private fun attachSmartTrackingListener() {
        switchSmartTracking?.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                if (hasAllSmsPermissions(requireContext())) {
                    prefs.smartTrackingEnabled = true
                    layoutSmartTrackingSettings?.visibility = View.VISIBLE
                    activateShieldAndSyncServices(ensureShieldOn = true)
                    showFeedback("Εντολές SMS ενεργοποιήθηκαν")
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
                activateShieldAndSyncServices(ensureShieldOn = false)
                showFeedback("Εντολές SMS απενεργοποιήθηκαν")
            }
            applySwitchTheme(switchSmartTracking)
        }
    }

    private fun bindAndSetupDeviceProtection(root: View) {
        switchBlockPowerMenu = root.findViewById(R.id.switchBlockPowerMenu)
        switchBlockNotificationShade = root.findViewById(R.id.switchBlockNotificationShade)
        switchFakeShutdown = root.findViewById(R.id.switchFakeShutdown)
        switchPanicLock = root.findViewById(R.id.switchPanicLock)
        switchAdvancedRoot = root.findViewById(R.id.switchAdvancedRoot)

        bindSwitchRowToggle(switchBlockPowerMenu)
        bindSwitchRowToggle(switchBlockNotificationShade)
        bindSwitchRowToggle(switchFakeShutdown)
        bindSwitchRowToggle(switchPanicLock)
        bindSwitchRowToggle(switchAdvancedRoot)

        attachDeviceProtectionListeners()
    }

    private fun attachDeviceProtectionListeners() {
        switchBlockPowerMenu?.setOnCheckedChangeListener(null)
        switchBlockPowerMenu?.isChecked = prefs.blockPowerMenu
        applySwitchTheme(switchBlockPowerMenu)
        switchBlockPowerMenu?.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked && !isAccessibilityServiceEnabled(requireContext())) {
                prefs.blockPowerMenu = false
                switchBlockPowerMenu?.setOnCheckedChangeListener(null)
                switchBlockPowerMenu?.isChecked = false
                applySwitchTheme(switchBlockPowerMenu)
                attachDeviceProtectionListeners()
                promptAccessibilityPermission()
                return@setOnCheckedChangeListener
            }
            prefs.blockPowerMenu = isChecked
            if (!isChecked && prefs.fakeShutdownEnabled) {
                prefs.fakeShutdownEnabled = false
                switchFakeShutdown?.setOnCheckedChangeListener(null)
                switchFakeShutdown?.isChecked = false
                applySwitchTheme(switchFakeShutdown)
                attachDeviceProtectionListeners()
            }
            applySwitchTheme(switchBlockPowerMenu)
            activateShieldAndSyncServices(ensureShieldOn = isChecked)
            if (isChecked) showFeedback("Μπλοκάρισμα Power Menu ενεργό")
        }

        switchBlockNotificationShade?.setOnCheckedChangeListener(null)
        switchBlockNotificationShade?.isChecked = prefs.blockNotificationShade
        applySwitchTheme(switchBlockNotificationShade)
        switchBlockNotificationShade?.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked && !isAccessibilityServiceEnabled(requireContext())) {
                prefs.blockNotificationShade = false
                switchBlockNotificationShade?.setOnCheckedChangeListener(null)
                switchBlockNotificationShade?.isChecked = false
                applySwitchTheme(switchBlockNotificationShade)
                attachDeviceProtectionListeners()
                promptAccessibilityPermission()
                return@setOnCheckedChangeListener
            }
            prefs.blockNotificationShade = isChecked
            applySwitchTheme(switchBlockNotificationShade)
            activateShieldAndSyncServices(ensureShieldOn = isChecked)
            if (isChecked) showFeedback("Μπλοκάρισμα Κουρτίνας Ειδοποιήσεων ενεργό")
        }

        switchFakeShutdown?.setOnCheckedChangeListener(null)
        switchFakeShutdown?.isChecked = prefs.fakeShutdownEnabled
        applySwitchTheme(switchFakeShutdown)
        switchFakeShutdown?.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked && !isAccessibilityServiceEnabled(requireContext())) {
                prefs.fakeShutdownEnabled = false
                switchFakeShutdown?.setOnCheckedChangeListener(null)
                switchFakeShutdown?.isChecked = false
                applySwitchTheme(switchFakeShutdown)
                attachDeviceProtectionListeners()
                promptAccessibilityPermission()
                return@setOnCheckedChangeListener
            }
            if (isChecked && !canDrawOverlays(requireContext())) {
                prefs.fakeShutdownEnabled = false
                switchFakeShutdown?.setOnCheckedChangeListener(null)
                switchFakeShutdown?.isChecked = false
                applySwitchTheme(switchFakeShutdown)
                attachDeviceProtectionListeners()
                promptOverlayPermission()
                return@setOnCheckedChangeListener
            }
            prefs.fakeShutdownEnabled = isChecked
            if (isChecked) {
                prefs.blockPowerMenu = true
                switchBlockPowerMenu?.setOnCheckedChangeListener(null)
                switchBlockPowerMenu?.isChecked = true
                applySwitchTheme(switchBlockPowerMenu)
                attachDeviceProtectionListeners()
                showFeedback("Ψεύτικη Απενεργοποίηση ενεργή")
            }
            applySwitchTheme(switchFakeShutdown)
            activateShieldAndSyncServices(ensureShieldOn = isChecked)
        }

        switchPanicLock?.setOnCheckedChangeListener(null)
        switchPanicLock?.isChecked = prefs.panicLockEnabled
        applySwitchTheme(switchPanicLock)
        switchPanicLock?.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked && !isDeviceAdminActive(requireContext())) {
                prefs.panicLockEnabled = false
                switchPanicLock?.setOnCheckedChangeListener(null)
                switchPanicLock?.isChecked = false
                applySwitchTheme(switchPanicLock)
                attachDeviceProtectionListeners()
                showFeedback("Ενεργοποιήστε πρώτα τον Διαχειριστή Συσκευής από την Αρχική")
                return@setOnCheckedChangeListener
            }
            prefs.panicLockEnabled = isChecked
            applySwitchTheme(switchPanicLock)
            activateShieldAndSyncServices(ensureShieldOn = isChecked)
            if (isChecked) showFeedback("Κλείδωμα Πανικού (Panic Lock) ενεργό")
        }

        switchAdvancedRoot?.setOnCheckedChangeListener(null)
        switchAdvancedRoot?.isChecked = prefs.advancedRootHooksEnabled
        applySwitchTheme(switchAdvancedRoot)
        switchAdvancedRoot?.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked && !isRootOrShizukuAvailable(requireContext())) {
                prefs.advancedRootHooksEnabled = false
                switchAdvancedRoot?.setOnCheckedChangeListener(null)
                switchAdvancedRoot?.isChecked = false
                applySwitchTheme(switchAdvancedRoot)
                attachDeviceProtectionListeners()
                activateShieldAndSyncServices(ensureShieldOn = false)
                showFeedback("Δεν εντοπίστηκε Root ή Shizuku στη συσκευή")
            } else {
                prefs.advancedRootHooksEnabled = isChecked
                applySwitchTheme(switchAdvancedRoot)
                activateShieldAndSyncServices(ensureShieldOn = false)
                if (isChecked) showFeedback("Root / Shizuku Hooks ενεργά")
            }
        }
    }

    private fun bindAndSetupFakeScreenAndAuth(root: View) {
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

        etFakeScreenMessage?.setText(prefs.fakeScreenMessage)
        resetButtonOnTextChange(etFakeScreenMessage, btnSaveFakeScreenSettings, "ΑΠΟΘΗΚΕΥΣΗ ΡΥΘΜΙΣΕΩΝ ΟΘΟΝΗΣ")
        resetButtonOnTextChange(etAuthSecretValue, btnSaveFakeScreenSettings, "ΑΠΟΘΗΚΕΥΣΗ ΡΥΘΜΙΣΕΩΝ ΟΘΟΝΗΣ")

        if (prefs.fakeScreenImagePath.isNotBlank() && File(prefs.fakeScreenImagePath).exists()) {
            tvFakeScreenImagePath?.text = "Επιλεγμένη εικόνα: ${File(prefs.fakeScreenImagePath).name}"
            tvFakeScreenImagePath?.setTextColor(COLOR_MATTE_GOLD)
        } else {
            tvFakeScreenImagePath?.text = "Καμία εικόνα επιλεγμένη (Προεπιλογή Συστήματος)"
            tvFakeScreenImagePath?.setTextColor(COLOR_MATTE_TEXT_SECONDARY)
        }

        if (prefs.fakeScreenAudioUri.isNotBlank() && File(prefs.fakeScreenAudioUri).exists()) {
            val prefix = tr("siren_sound_label", "Ήχος Σειρήνας", "Siren Sound")
            tvFakeScreenAudioStatus?.text = "$prefix: ${File(prefs.fakeScreenAudioUri).name}"
            tvFakeScreenAudioStatus?.setTextColor(COLOR_MATTE_GOLD)
        } else {
            tvFakeScreenAudioStatus?.text = "Προεπιλεγμένος ήχος σειρήνας"
            tvFakeScreenAudioStatus?.setTextColor(COLOR_MATTE_TEXT_SECONDARY)
        }

        btnPickFakeScreenImage?.setOnClickListener {
            fakeScreenImagePickerLauncher.launch("image/*")
        }

        btnPickFakeScreenAudio?.setOnClickListener {
            fakeScreenAudioPickerLauncher.launch("audio/*")
        }

        btnTestFakeScreenAudio?.setOnClickListener {
            if (currentlyTestingType == "FAKE_SCREEN") {
                stopAudioPlayback()
            } else {
                playFakeScreenAudioTest()
            }
        }

        updateAlarmDurationDisplay()
        makeRowClickable(root.findViewById(R.id.rowAlarmDuration)) {
            showAlarmDurationDialog()
        }

        when (prefs.authMethod) {
            "PASSWORD" -> {
                rbPassword?.isChecked = true
                etAuthSecretValue?.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                etAuthSecretValue?.hint = "Εισάγετε κωδικό απασφάλισης"
            }
            "PATTERN" -> {
                rbPattern?.isChecked = true
                etAuthSecretValue?.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
                etAuthSecretValue?.hint = "Ακολουθία μοτίβου (π.χ. 14789)"
            }
            else -> {
                rbPin?.isChecked = true
                etAuthSecretValue?.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
                etAuthSecretValue?.hint = "Εισάγετε PIN (4-8 ψηφία)"
            }
        }
        etAuthSecretValue?.setText(prefs.authSecret)

        rgAuthMethod?.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.rbPassword -> {
                    prefs.authMethod = "PASSWORD"
                    etAuthSecretValue?.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                    etAuthSecretValue?.hint = "Εισάγετε κωδικό απασφάλισης"
                }
                R.id.rbPattern -> {
                    prefs.authMethod = "PATTERN"
                    etAuthSecretValue?.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
                    etAuthSecretValue?.hint = "Ακολουθία μοτίβου (π.χ. 14789)"
                }
                else -> {
                    prefs.authMethod = "PIN"
                    etAuthSecretValue?.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
                    etAuthSecretValue?.hint = "Εισάγετε PIN (4-8 ψηφία)"
                }
            }
            activateShieldAndSyncServices(ensureShieldOn = false)
        }

        btnSaveFakeScreenSettings?.setOnClickListener {
            val msg = etFakeScreenMessage?.text?.toString()?.trim().orEmpty()
            val secret = etAuthSecretValue?.text?.toString()?.trim().orEmpty()
            if (secret.isNotBlank() && secret.length < 4) {
                etAuthSecretValue?.error = "Τουλάχιστον 4 χαρακτήρες/ψηφία"
                showFeedback("Ο κωδικός πρέπει να έχει τουλάχιστον 4 χαρακτήρες")
                return@setOnClickListener
            }
            etAuthSecretValue?.error = null
            prefs.fakeScreenMessage = msg
            if (secret.isNotBlank()) {
                prefs.authSecret = secret
            }
            btnSaveFakeScreenSettings?.text = "ΟΙ ΡΥΘΜΙΣΕΙΣ ΑΠΟΘΗΚΕΥΤΗΚΑΝ"
            activateShieldAndSyncServices(ensureShieldOn = false)
            showFeedback("Οι ρυθμίσεις οθόνης & κωδικού αποθηκεύτηκαν")
        }
    }

    private fun bindAndSetupCloudAndTelegram(root: View) {
        etTelegramBotToken = root.findViewById(R.id.etTelegramBotToken)
        etTelegramChatId = root.findViewById(R.id.etTelegramChatId)
        btnSaveTelegramOk = root.findViewById(R.id.btnSaveTelegramOk)

        viewNodeStatusPulse = root.findViewById(R.id.viewNodeStatusPulse)
        tvRelayNodeHeader = root.findViewById(R.id.tvRelayNodeHeader)
        tvSelectedGmail = root.findViewById(R.id.tvSelectedGmail)
        btnGoogleAutoFill = root.findViewById(R.id.btnGoogleAutoFill)
        btnSendTestEmail = root.findViewById(R.id.btnSendTestEmail)
        tvEmailTestStatus = root.findViewById(R.id.tvEmailTestStatus)
        switchGmailDispatch = root.findViewById(R.id.switchGmailDispatch)

        etTelegramBotToken?.setText(prefs.telegramBotToken)
        etTelegramChatId?.setText(prefs.telegramChatId)
        resetButtonOnTextChange(etTelegramBotToken, btnSaveTelegramOk, "ΑΠΟΘΗΚΕΥΣΗ TELEGRAM")
        resetButtonOnTextChange(etTelegramChatId, btnSaveTelegramOk, "ΑΠΟΘΗΚΕΥΣΗ TELEGRAM")

        btnSaveTelegramOk?.setOnClickListener {
            val token = etTelegramBotToken?.text?.toString()?.trim().orEmpty()
            val chatId = etTelegramChatId?.text?.toString()?.trim().orEmpty()
            if (token.isBlank() || chatId.isBlank()) {
                showFeedback("Συμπληρώστε Bot Token και Chat ID")
                return@setOnClickListener
            }
            prefs.telegramBotToken = token
            prefs.telegramChatId = chatId
            btnSaveTelegramOk?.text = "TELEGRAM ΑΠΟΘΗΚΕΥΤΗΚΕ"
            activateShieldAndSyncServices(ensureShieldOn = false)
            showFeedback("Τα στοιχεία Telegram αποθηκεύτηκαν")
        }

        validateGoogleNodeStatus()

        btnGoogleAutoFill?.setOnClickListener {
            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .build()
            val client = GoogleSignIn.getClient(requireActivity(), gso)
            googleSignInLauncher.launch(client.signInIntent)
        }

        switchGmailDispatch?.isChecked = prefs.gmailDispatchEnabled
        applySwitchTheme(switchGmailDispatch)
        bindSwitchRowToggle(switchGmailDispatch)
        switchGmailDispatch?.setOnCheckedChangeListener { _, isChecked ->
            prefs.gmailDispatchEnabled = isChecked
            applySwitchTheme(switchGmailDispatch)
            validateGoogleNodeStatus()
            activateShieldAndSyncServices(ensureShieldOn = false)
            showFeedback(if (isChecked) "Αποστολή Gmail ενεργή" else "Αποστολή Gmail ανενεργή")
        }

        btnSendTestEmail?.setOnClickListener {
            val target = prefs.targetEmail.ifBlank { prefs.senderEmail }
            if (target.isBlank()) {
                tvEmailTestStatus?.text = "Συνδέστε πρώτα λογαριασμό Gmail"
                tvEmailTestStatus?.setTextColor(COLOR_MATTE_WARNING)
                showFeedback("Συνδέστε πρώτα λογαριασμό Gmail")
                return@setOnClickListener
            }

            btnSendTestEmail?.isEnabled = false
            tvEmailTestStatus?.text = "Αποστολή δοκιμαστικού email προς $target..."
            tvEmailTestStatus?.setTextColor(COLOR_MATTE_GOLD)

            val appCtx = requireContext().applicationContext
            ioExecutor.execute {
                try {
                    GmailDispatcher(appCtx).sendEvidence(
                        emptyList(),
                        "Cyber Shield Telemetry Test — Ο κόμβος ειδοποιήσεων λειτουργεί κανονικά."
                    )
                    activity?.runOnUiThread {
                        if (!isAdded) return@runOnUiThread
                        btnSendTestEmail?.isEnabled = true
                        tvEmailTestStatus?.text = "Το δοκιμαστικό email στάλθηκε προς $target"
                        tvEmailTestStatus?.setTextColor(COLOR_MATTE_ONLINE)
                        showFeedback("Επιτυχής αποστολή Email στο $target")
                    }
                } catch (e: Exception) {
                    activity?.runOnUiThread {
                        if (!isAdded) return@runOnUiThread
                        btnSendTestEmail?.isEnabled = true
                        tvEmailTestStatus?.text = "Αποτυχία αποστολής: ${e.localizedMessage ?: "Σφάλμα δικτύου"}"
                        tvEmailTestStatus?.setTextColor(COLOR_MATTE_CRIMSON)
                        showFeedback("Αποτυχία αποστολής email")
                    }
                }
            }
        }
    }

    private fun bindAndSetupLanguageAndUninstall(root: View) {
        tvCurrentLanguage = root.findViewById(R.id.tvCurrentLanguage)
        btnSafeUninstall = root.findViewById(R.id.btnSafeUninstall)

        updateCurrentLanguageDisplay()
        makeRowClickable(root.findViewById(R.id.rowAppLanguage)) {
            showGlobalLanguageDialog()
        }

        btnSafeUninstall?.setOnClickListener {
            (activity as? MainActivity)?.openUninstallScreen()
        }
    }

    private fun updateCurrentLanguageDisplay() {
        val currentCode = getActiveLangCode()
        val matched = globalLanguages.firstOrNull {
            it.second.equals(currentCode, ignoreCase = true) ||
                it.second.substringBefore("-").equals(currentCode.substringBefore("-"), ignoreCase = true)
        }
        tvCurrentLanguage?.text = matched?.first ?: "🇬🇷 Ελληνικά"
    }

    private fun showGlobalLanguageDialog() {
        val ctx = context ?: return
        val currentCode = getActiveLangCode(ctx)
        val labels = globalLanguages.map { it.first }.toTypedArray()
        val checkedIndex = globalLanguages.indexOfFirst {
            it.second.equals(currentCode, ignoreCase = true) ||
                it.second.substringBefore("-").equals(currentCode.substringBefore("-"), ignoreCase = true)
        }.coerceAtLeast(0)

        AlertDialog.Builder(ctx)
            .setTitle(tr("dialog_select_language_title", "Επιλογή Γλώσσας Εφαρμογής (50 Γλώσσες)", "Select App Language (50 Languages)"))
            .setSingleChoiceItems(labels, checkedIndex) { dialog, which ->
                val selectedPair = globalLanguages[which]
                val newLangCode = selectedPair.second

                prefs.appLanguage = newLangCode
                OnboardingPrefsHelper.lockLanguage(ctx, newLangCode)
                ctx.getSharedPreferences("wezdragon_onboarding_runtime", Context.MODE_PRIVATE)
                    .edit()
                    .putString("temp_selected_language", newLangCode)
                    .apply()

                tvCurrentLanguage?.text = selectedPair.first
                LocaleHelper.applyAppLocale(ctx, newLangCode)

                dialog.dismiss()
                showFeedback(selectedPair.first)

                activity?.let { act ->
                    val restartIntent = Intent(act, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    act.startActivity(restartIntent)
                    act.finish()
                }
            }
            .setNegativeButton(tr("btn_cancel", "Ακύρωση", "Cancel"), null)
            .show()
    }

    private fun syncAllUiFromPrefs() {
        updateCurrentLanguageDisplay()
        validateGoogleNodeStatus()
        updateFailedAttemptsDisplay()
        updateCameraDisplays()
        updateAlarmDurationDisplay()

        switchContinuousGps?.setOnCheckedChangeListener(null)
        switchContinuousGps?.isChecked = prefs.locationEnabled
        applySwitchTheme(switchContinuousGps)
        attachContinuousGpsListener()

        switchImmediateAlert?.setOnCheckedChangeListener(null)
        switchImmediateAlert?.isChecked = prefs.immediateAlertEnabled
        applySwitchTheme(switchImmediateAlert)
        layoutImmediateAlertSettings?.visibility = if (prefs.immediateAlertEnabled) View.VISIBLE else View.GONE
        attachImmediateAlertListener()

        switchSmartTracking?.setOnCheckedChangeListener(null)
        switchSmartTracking?.isChecked = prefs.smartTrackingEnabled
        applySwitchTheme(switchSmartTracking)
        layoutSmartTrackingSettings?.visibility = if (prefs.smartTrackingEnabled) View.VISIBLE else View.GONE
        attachSmartTrackingListener()

        attachDeviceProtectionListeners()

        switchGmailDispatch?.setOnCheckedChangeListener(null)
        switchGmailDispatch?.isChecked = prefs.gmailDispatchEnabled
        applySwitchTheme(switchGmailDispatch)
    }

    override fun onResume() {
        super.onResume()
        syncAllUiFromPrefs()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        stopAudioPlayback()
    }

    override fun onDestroy() {
        super.onDestroy()
        ioExecutor.shutdownNow()
    }

    private fun stopAudioPlayback() {
        try {
            testMediaPlayer?.run {
                if (isPlaying) stop()
                release()
            }
        } catch (_: Exception) {
        }
        testMediaPlayer = null
        currentlyTestingType = null
        btnTestAlarmSound?.text = "ΔΟΚΙΜΗ ΣΕΙΡΗΝΑΣ SMS"
        btnTestFakeScreenAudio?.text = "ΔΟΚΙΜΗ ΣΕΙΡΗΝΑΣ ΟΘΟΝΗΣ"
    }

    private fun resolveRawAlarmUri(ctx: Context, index: Int): Uri? {
        val candidates = alarmRawResourceCandidates.getOrNull(index) ?: return null
        for (resName in candidates) {
            val resId = ctx.resources.getIdentifier(resName, "raw", ctx.packageName)
            if (resId != 0) {
                return Uri.parse("android.resource://${ctx.packageName}/$resId")
            }
        }
        return null
    }

    private fun playSmsSirenTest() {
        stopAudioPlayback()
        currentlyTestingType = "SMS"
        val ctx = requireContext()
        try {
            val selectedIdx = prefs.alarmSoundIndex.coerceIn(0, alarmRawResourceCandidates.size - 1)
            val uri = resolveRawAlarmUri(ctx, selectedIdx)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

            testMediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(ctx, uri)
                setOnCompletionListener { stopAudioPlayback() }
                prepare()
                start()
            }
            btnTestAlarmSound?.text = "ΔΙΑΚΟΠΗ ΔΟΚΙΜΗΣ"
        } catch (_: Exception) {
            currentlyTestingType = null
        }
        val soundName = getAlarmSoundNames().getOrElse(prefs.alarmSoundIndex) { "" }
        showFeedback("Δοκιμή: $soundName")
    }

    private fun playFakeScreenAudioTest() {
        stopAudioPlayback()
        currentlyTestingType = "FAKE_SCREEN"
        val customPath = prefs.fakeScreenAudioUri
        if (customPath.isNotBlank() && File(customPath).exists()) {
            try {
                testMediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(customPath)
                    setOnCompletionListener { stopAudioPlayback() }
                    prepare()
                    start()
                }
                btnTestFakeScreenAudio?.text = "ΔΙΑΚΟΠΗ ΔΟΚΙΜΗΣ"
                showFeedback("Αναπαραγωγή ήχου σειρήνας")
                return
            } catch (_: Exception) {
            }
        }
        playSmsSirenTest()
        if (currentlyTestingType == "SMS") {
            currentlyTestingType = "FAKE_SCREEN"
            btnTestAlarmSound?.text = "ΔΟΚΙΜΗ ΣΕΙΡΗΝΑΣ SMS"
            btnTestFakeScreenAudio?.text = "ΔΙΑΚΟΠΗ ΔΟΚΙΜΗΣ"
        }
    }

    private fun getFileNameFromUri(uri: Uri): String? {
        requireContext().contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex >= 0 && cursor.moveToFirst()) {
                return cursor.getString(nameIndex)
            }
        }
        return null
    }

    private fun updateFailedAttemptsDisplay() {
        val list = getAttemptsList()
        val idx = prefs.failedAttemptsThreshold.coerceIn(0, list.size - 1)
        tvFailedAttemptsValue?.text = list[idx]
        tvFailedAttemptsValue?.setTextColor(
            if (idx == 0) COLOR_MATTE_GRAY else COLOR_MATTE_GOLD
        )
    }

    private fun showFailedAttemptsDialog() {
        val ctx = context ?: return
        val list = getAttemptsList()
        val currentIdx = prefs.failedAttemptsThreshold.coerceIn(0, list.size - 1)
        AlertDialog.Builder(ctx)
            .setTitle("Όριο Αποτυχημένων Προσπαθειών")
            .setSingleChoiceItems(list, currentIdx) { dialog, which ->
                prefs.failedAttemptsThreshold = which
                updateFailedAttemptsDisplay()
                activateShieldAndSyncServices(ensureShieldOn = which > 0)
                showFeedback("Όριο προσπαθειών: ${list[which]}")
                dialog.dismiss()
            }
            .setNegativeButton("Ακύρωση", null)
            .show()
    }

    private fun updateCameraDisplays() {
        val qList = getPhotoQualityOptions()
        tvPhotoQualityValue?.text = qList[prefs.photoQuality.coerceIn(0, qList.size - 1)]

        val cList = getShotComboOptions()
        tvShotCombinationValue?.text = cList[prefs.pictureModeIndex.coerceIn(0, cList.size - 1)]

        val rList = getPhotoRotationOptions()
        tvPhotoRotationValue?.text = rList[prefs.photoRotationIndex.coerceIn(0, rList.size - 1)]

        val dList = getCaptureDelayOptions()
        tvCaptureDelayValue?.text = dList[prefs.captureDelaySec.coerceIn(0, dList.size - 1)]
    }

    private fun showPhotoQualityDialog() {
        val ctx = context ?: return
        val list = getPhotoQualityOptions()
        AlertDialog.Builder(ctx)
            .setTitle("Ποιότητα Φωτογραφίας")
            .setSingleChoiceItems(list, prefs.photoQuality.coerceIn(0, list.size - 1)) { dialog, which ->
                prefs.photoQuality = which
                updateCameraDisplays()
                activateShieldAndSyncServices(ensureShieldOn = false)
                dialog.dismiss()
            }
            .setNegativeButton("Ακύρωση", null)
            .show()
    }

    private fun showShotCombinationDialog() {
        val ctx = context ?: return
        val list = getShotComboOptions()
        AlertDialog.Builder(ctx)
            .setTitle("Συνδυασμός Λήψεων")
            .setSingleChoiceItems(list, prefs.pictureModeIndex.coerceIn(0, list.size - 1)) { dialog, which ->
                prefs.pictureModeIndex = which
                updateCameraDisplays()
                activateShieldAndSyncServices(ensureShieldOn = false)
                dialog.dismiss()
            }
            .setNegativeButton("Ακύρωση", null)
            .show()
    }

    private fun showPhotoRotationDialog() {
        val ctx = context ?: return
        val list = getPhotoRotationOptions()
        AlertDialog.Builder(ctx)
            .setTitle("Περιστροφή Φωτογραφίας")
            .setSingleChoiceItems(list, prefs.photoRotationIndex.coerceIn(0, list.size - 1)) { dialog, which ->
                prefs.photoRotationIndex = which
                updateCameraDisplays()
                activateShieldAndSyncServices(ensureShieldOn = false)
                dialog.dismiss()
            }
            .setNegativeButton("Ακύρωση", null)
            .show()
    }

    private fun showCaptureDelayDialog() {
        val ctx = context ?: return
        val list = getCaptureDelayOptions()
        AlertDialog.Builder(ctx)
            .setTitle("Καθυστέρηση Λήψης")
            .setSingleChoiceItems(list, prefs.captureDelaySec.coerceIn(0, list.size - 1)) { dialog, which ->
                prefs.captureDelaySec = which
                updateCameraDisplays()
                activateShieldAndSyncServices(ensureShieldOn = false)
                dialog.dismiss()
            }
            .setNegativeButton("Ακύρωση", null)
            .show()
    }

    private fun updateAlarmDurationDisplay() {
        val options = getAlarmDurationOptions()
        val idx = alarmDurationValues.indexOf(prefs.alarmDurationSec).let { if (it >= 0) it else 2 }
        tvAlarmDurationValue?.text = options[idx]
    }

    private fun showAlarmDurationDialog() {
        val ctx = context ?: return
        val options = getAlarmDurationOptions()
        val currentIdx = alarmDurationValues.indexOf(prefs.alarmDurationSec).let { if (it >= 0) it else 2 }
        AlertDialog.Builder(ctx)
            .setTitle("Διάρκεια Συναγερμού")
            .setSingleChoiceItems(options, currentIdx) { dialog, which ->
                prefs.alarmDurationSec = alarmDurationValues[which]
                updateAlarmDurationDisplay()
                activateShieldAndSyncServices(ensureShieldOn = false)
                dialog.dismiss()
            }
            .setNegativeButton("Ακύρωση", null)
            .show()
    }

    private fun attachImmediateAlertListener() {
        switchImmediateAlert?.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                val hasCam = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                val hasMic = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                if (hasCam && hasMic) {
                    prefs.immediateAlertEnabled = true
                    layoutImmediateAlertSettings?.visibility = View.VISIBLE
                    activateShieldAndSyncServices(ensureShieldOn = true)
                    showFeedback("Άμεση ειδοποίηση παραβίασης ενεργή")
                } else {
                    securityPermissionsLauncher.launch(
                        arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                    )
                }
            } else {
                prefs.immediateAlertEnabled = false
                layoutImmediateAlertSettings?.visibility = View.GONE
                activateShieldAndSyncServices(ensureShieldOn = false)
            }
            applySwitchTheme(switchImmediateAlert)
        }
    }

    private fun attachContinuousGpsListener() {
        switchContinuousGps?.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                val hasFine = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                val hasCoarse = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (hasFine || hasCoarse) {
                    prefs.locationEnabled = true
                    activateShieldAndSyncServices(ensureShieldOn = true)
                    showFeedback("Συνεχής Εντοπισμός GPS ενεργός")
                } else {
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            } else {
                prefs.locationEnabled = false
                try {
                    context?.stopService(Intent(requireContext(), LocationTrackingService::class.java))
                } catch (_: Exception) {
                }
                activateShieldAndSyncServices(ensureShieldOn = false)
            }
            applySwitchTheme(switchContinuousGps)
        }
    }

    private fun validateGoogleNodeStatus() {
        val email = prefs.targetEmail.ifBlank { prefs.senderEmail }
        if (email.isNotBlank()) {
            tvSelectedGmail?.text = email
            tvSelectedGmail?.setTextColor(COLOR_MATTE_GOLD)
            viewNodeStatusPulse?.backgroundTintList = ColorStateList.valueOf(COLOR_MATTE_ONLINE)
            tvRelayNodeHeader?.text = "NODE STATUS: ONLINE"
            tvRelayNodeHeader?.setTextColor(COLOR_MATTE_GOLD)
        } else {
            tvSelectedGmail?.text = "Κανένας κόμβος συνδεδεμένος"
            tvSelectedGmail?.setTextColor(COLOR_MATTE_GRAY)
            viewNodeStatusPulse?.backgroundTintList = ColorStateList.valueOf(COLOR_MATTE_CRIMSON)
            tvRelayNodeHeader?.text = "NODE STATUS: DISCONNECTED"
            tvRelayNodeHeader?.setTextColor(COLOR_MATTE_GRAY)
        }
    }
}