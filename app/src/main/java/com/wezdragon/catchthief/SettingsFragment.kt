package com.wezdragon.catchthief

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SwitchCompat
import androidx.fragment.app.Fragment
import com.wezdragon.catchthief.data.SecurityPreferences

class SettingsFragment : Fragment() {

    private lateinit var tvLanguageSub: TextView
    private lateinit var prefs: SecurityPreferences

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
        "SD (480p) - Ελαφρύ & Γρήγορο",
        "HD (720p) - Ισορροπημένο",
        "Full HD (1080p) - Υψηλή Ευκρίνεια",
        "Ultra HD (4K) - Μέγιστη Καθαρότητα"
    )

    private val shotCombinationOptions = arrayOf(
        "1 Εμπρόσθια (Selfie)",
        "1 Εμπρόσθια + 1 Οπίσθια",
        "2 Εμπρόσθιες + 2 Οπίσθιες",
        "3 Εμπρόσθιες + 2 Οπίσθιες"
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val root = inflater.inflate(R.layout.fragment_settings, container, false)
        prefs = SecurityPreferences(requireContext())

        // --- 1. Triggers ---
        // Ρύθμιση Ορίου Αποτυχημένων Προσπαθειών (1 έως 6)
        val rowFailedAttempts: View? = root.findViewById(R.id.rowFailedAttempts)
        val tvFailedAttemptsValue: TextView? = root.findViewById(R.id.tvFailedAttemptsValue)

        fun updateFailedAttemptsText(threshold: Int) {
            tvFailedAttemptsValue?.text = if (threshold == 1) {
                "1 προσπάθεια (Άμεση καταγραφή)"
            } else {
                "$threshold προσπάθειες"
            }
        }

        updateFailedAttemptsText(prefs.failedAttemptsThreshold)

        rowFailedAttempts?.setOnClickListener {
            val attemptOptions = arrayOf(
                "1 προσπάθεια (Άμεση καταγραφή)",
                "2 προσπάθειες",
                "3 προσπάθειες",
                "4 προσπάθειες",
                "5 προσπάθειες",
                "6 προσπάθειες"
            )

            val currentSelected = (prefs.failedAttemptsThreshold - 1).coerceIn(0, 5)

            AlertDialog.Builder(requireContext())
                .setTitle("Όριο αποτυχημένων προσπαθειών")
                .setSingleChoiceItems(attemptOptions, currentSelected) { dialog, which ->
                    val newThreshold = which + 1
                    prefs.failedAttemptsThreshold = newThreshold
                    updateFailedAttemptsText(newThreshold)
                    dialog.dismiss()
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
        }

        // Break-in Switch
        val switchBreakIn: SwitchCompat? = root.findViewById(R.id.switchBreakIn)
        switchBreakIn?.isChecked = prefs.breakInEnabled
        switchBreakIn?.setOnCheckedChangeListener { _, isChecked ->
            prefs.breakInEnabled = isChecked
        }

        // --- 2. Άμεση Ειδοποίηση (Master Switch & Sub-settings) ---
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
        }

        // Spinners Setup
        val qualityAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, photoQualityOptions)
        spinnerPhotoQuality.adapter = qualityAdapter
        spinnerPhotoQuality.setSelection(prefs.photoQuality)
        spinnerPhotoQuality.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p0: AdapterView<*>?, p1: View?, pos: Int, p3: Long) {
                prefs.photoQuality = pos
            }
            override fun onNothingSelected(p0: AdapterView<*>?) {}
        }

        val shotsAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, shotCombinationOptions)
        spinnerShotCombination.adapter = shotsAdapter
        spinnerShotCombination.setSelection(prefs.pictureModeIndex)
        spinnerShotCombination.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p0: AdapterView<*>?, p1: View?, pos: Int, p3: Long) {
                prefs.pictureModeIndex = pos
                prefs.pictureMode = shotCombinationOptions[pos]
            }
            override fun onNothingSelected(p0: AdapterView<*>?) {}
        }

        // SeekBar Video Duration
        val currentDuration = prefs.videoDurationSec
        seekBarVideoDuration.progress = (currentDuration - 5).coerceIn(0, 15)
        tvVideoDurationValue.text = "$currentDuration δευτερόλεπτα (με ταυτόχρονη καταγραφή ήχου MP4)"

        seekBarVideoDuration.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                val sec = progress + 5
                tvVideoDurationValue.text = "$sec δευτερόλεπτα (με ταυτόχρονη καταγραφή ήχου MP4)"
                prefs.videoDurationSec = sec
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        // GPS Toggle
        switchContinuousGps.isChecked = prefs.locationEnabled
        switchContinuousGps.setOnCheckedChangeListener { _, isChecked ->
            prefs.locationEnabled = isChecked
        }

        // --- 3. Στοιχεία Πελάτη (Email, Telegram, Drive) ---
        val etTargetEmail: EditText = root.findViewById(R.id.etTargetEmail)
        val etSenderEmail: EditText = root.findViewById(R.id.etSenderEmail)
        val etTelegramBotToken: EditText = root.findViewById(R.id.etTelegramBotToken)
        val etTelegramChatId: EditText = root.findViewById(R.id.etTelegramChatId)
        val btnConnectGoogleDrive: Button = root.findViewById(R.id.btnConnectGoogleDrive)
        val tvGoogleAccountStatus: TextView = root.findViewById(R.id.tvGoogleAccountStatus)
        val btnSaveDeliveryCredentials: Button = root.findViewById(R.id.btnSaveDeliveryCredentials)

        val tvEmailSummary: TextView = root.findViewById(R.id.tvEmailSummary)
        val tvGoogleDriveSummary: TextView = root.findViewById(R.id.tvGoogleDriveSummary)

        // Φόρτωση τιμών
        etTargetEmail.setText(prefs.targetEmail)
        etSenderEmail.setText(prefs.senderEmail)
        etTelegramBotToken.setText(prefs.telegramBotToken)
        etTelegramChatId.setText(prefs.telegramChatId)

        tvEmailSummary.text = if (prefs.targetEmail.isNotEmpty()) prefs.targetEmail else "Not set"
        if (prefs.gdriveAccount.isNotEmpty()) {
            tvGoogleAccountStatus.text = prefs.gdriveAccount
            tvGoogleDriveSummary.text = prefs.gdriveAccount
        } else {
            tvGoogleAccountStatus.text = "Μη συνδεδεμένος λογαριασμός"
            tvGoogleDriveSummary.text = "Not set"
        }

        // Αποθήκευση στοιχείων πελάτη
        btnSaveDeliveryCredentials.setOnClickListener {
            val target = etTargetEmail.text.toString().trim()
            val sender = etSenderEmail.text.toString().trim()
            val token = etTelegramBotToken.text.toString().trim()
            val chatId = etTelegramChatId.text.toString().trim()

            prefs.targetEmail = target
            prefs.senderEmail = sender
            prefs.telegramBotToken = token
            prefs.telegramChatId = chatId

            tvEmailSummary.text = if (target.isNotEmpty()) target else "Not set"
            Toast.makeText(requireContext(), "Οι ρυθμίσεις παραλήπτη αποθηκεύτηκαν!", Toast.LENGTH_SHORT).show()
        }

        btnConnectGoogleDrive.setOnClickListener {
            Toast.makeText(requireContext(), "Εκκίνηση εξουσιοδότησης Google Drive...", Toast.LENGTH_SHORT).show()
        }

        // --- 4. Γλώσσα & Σύστημα ---
        val btnSelectLanguage: View = root.findViewById(R.id.btnSelectLanguage)
        tvLanguageSub = root.findViewById(R.id.tvLanguageSub)
        updateCurrentLanguageLabel()
        btnSelectLanguage.setOnClickListener { showLanguageDialog() }

        val btnUninstall: View? = root.findViewById(R.id.rowUninstall)
        btnUninstall?.setOnClickListener {
            val intent = Intent(requireContext(), UninstallActivity::class.java)
            startActivity(intent)
        }

        // --- 5. Δοκιμαστικό Test Alert ---
        val btnTestAlert: Button? = root.findViewById(R.id.btnTestAlert)
        btnTestAlert?.setOnClickListener {
            if (prefs.telegramBotToken.isBlank() && prefs.targetEmail.isBlank()) {
                Toast.makeText(requireContext(), "Ορίστε πρώτα Telegram Token ή Email!", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            Toast.makeText(requireContext(), "Δοκιμή: Άμεση αποστολή πλήρους πακέτου...", Toast.LENGTH_SHORT).show()
            val engine = EvidenceCaptureEngine(requireContext())
            engine.startFullCaptureSequence(object : EvidenceCaptureEngine.CaptureCallback {
                override fun onComplete(capturedFiles: List<java.io.File>) {
                    val dispatcher = TelegramDispatcher(requireContext())
                    dispatcher.dispatchAllEvidence(
                        files = capturedFiles,
                        alertText = "🚨 TEST: Ενεργοποιήθηκε η Άμεση Ειδοποίηση!\nΑρχεία: ${capturedFiles.size}",
                        latitude = null,
                        longitude = null
                    )
                }
                override fun onError(e: Exception) {
                    Toast.makeText(requireContext(), "Σφάλμα λήψης: ${e.message}", Toast.LENGTH_LONG).show()
                }
            })
        }

        return root
    }

    private fun updateCurrentLanguageLabel() {
        val currentLang = LocaleHelper.getLanguage(requireContext())
        val index = languageCodes.indexOf(currentLang)
        tvLanguageSub.text = if (index != -1) languageDisplayNames[index] else "Προεπιλογή συστήματος ⚙️"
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