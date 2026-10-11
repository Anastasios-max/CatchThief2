package com.wezdragon.cybershield.utils // Προσάρμοσε το package αν διαφέρει

import android.content.Context
import android.content.SharedPreferences

class SettingsManager(context: Context) {

    private val prefs: SharedPreferences = 
        context.getSharedPreferences("cybershield_prefs", Context.MODE_PRIVATE)

    companion object {
        // --- 1. ΕΝΕΡΓΟΠΟΙΗΤΕΣ (TRIGGERS) ---
        private const val KEY_FAILED_ATTEMPTS_LIMIT = "failed_attempts_limit"
        private const val KEY_BREAK_IN_ENABLED = "break_in_enabled"
        private const val KEY_EXP_POWER_MENU_TRIGGER = "exp_power_menu_trigger"
        private const val KEY_EXP_BLOCK_POWER_OFF = "exp_block_power_off"
        private const val KEY_EXP_QUICK_SETTINGS_TRIGGER = "exp_quick_settings_trigger"
        private const val KEY_EXP_BLOCK_QUICK_SETTINGS = "exp_block_quick_settings"

        // --- 2. ΛΗΨΗ ΔΕΔΟΜΕΝΩΝ (DATA CAPTURE) ---
        // Εικόνες
        private const val KEY_PICTURES_ENABLED = "pictures_enabled"
        private const val KEY_PICTURE_CAPTURE_MODE = "picture_capture_mode"
        private const val KEY_WATERMARK_DISABLED = "watermark_disabled"
        private const val KEY_PICTURE_COMPRESSION = "picture_compression"
        private const val KEY_PICTURE_ROTATION = "picture_rotation"
        private const val KEY_BLACK_PICTURE_DELAY_MS = "black_picture_delay_ms"

        // Βίντεο
        private const val KEY_VIDEO_ENABLED = "video_enabled"
        private const val KEY_VIDEO_LENGTH_SEC = "video_length_sec"
        private const val KEY_VIDEO_QUALITY = "video_quality"
        private const val KEY_VIDEO_START_DELAY_SEC = "video_start_delay_sec"
        private const val KEY_VIDEO_MAX_SIZE_MB = "video_max_size_mb"

        // Τοποθεσία
        private const val KEY_LOCATION_ENABLED = "location_enabled"

        // --- 3. ΠΑΡΑΔΟΣΗ ΔΕΔΟΜΕΝΩΝ (DATA DELIVERY) ---
        // Email
        private const val KEY_EMAIL_ENABLED = "email_enabled"
        private const val KEY_EMAIL_RECIPIENT = "email_recipient"
        private const val KEY_CUSTOM_EMAIL_SUBJECT_ENABLED = "custom_email_subject_enabled"
        private const val KEY_CUSTOM_EMAIL_SUBJECT_TEXT = "custom_email_subject_text"

        // Google Drive & Cloud
        private const val KEY_GDRIVE_ENABLED = "gdrive_enabled"
        private const val KEY_GDRIVE_UPLOAD_PICTURES = "gdrive_upload_pictures"
        private const val KEY_GDRIVE_UPLOAD_VIDEOS = "gdrive_upload_videos"
        private const val KEY_TELEGRAM_ENABLED = "telegram_enabled"

        // --- 4. ΑΠΟΚΡΙΣΗ ΣΥΣΚΕΥΗΣ (DEVICE RESPONSE) ---
        // Ειδοποιήσεις
        private const val KEY_HIDE_NOTIF_LOCKSCREEN = "hide_notif_lockscreen"

        // Ηχητικός Συναγερμός
        private const val KEY_SOUND_ALARM_ENABLED = "sound_alarm_enabled"
        private const val KEY_SELECTED_ALARM_SOUND = "selected_alarm_sound"
        private const val KEY_ALARM_START_DELAY_SEC = "alarm_start_delay_sec"
        private const val KEY_ALARM_SILENCE_AFTER_SEC = "alarm_silence_after_sec"

        // Μήνυμα & Fake Screen
        private const val KEY_SHOW_MESSAGE_ENABLED = "show_message_enabled"
        private const val KEY_LOCKSCREEN_MESSAGE_TEXT = "lockscreen_message_text"
        private const val KEY_FAKE_HOME_SCREEN_ENABLED = "fake_home_screen_enabled"
        private const val KEY_FAKE_HOME_SCREEN_TRIGGER_ON_TOUCH = "fake_home_screen_trigger_on_touch"

        // --- 5. ΑΣΦΑΛΕΙΑ ΕΦΑΡΜΟΓΗΣ (SECURITY) ---
        private const val KEY_APP_LOCK_ENABLED = "app_lock_enabled"
        private const val KEY_APP_LOCK_PATTERN = "app_lock_pattern"
        private const val KEY_APP_LOCK_BIOMETRIC = "app_lock_biometric"
        private const val KEY_DISGUISE_APP_ENABLED = "disguise_app_enabled"
    }

    // ==========================================
    // GETTERS & SETTERS
    // ==========================================

    // --- 1. ΕΝΕΡΓΟΠΟΙΗΤΕΣ ---
    var failedAttemptsLimit: Int
        get() = prefs.getInt(KEY_FAILED_ATTEMPTS_LIMIT, 1)
        set(value) = prefs.edit().putInt(KEY_FAILED_ATTEMPTS_LIMIT, value).apply()

    var isBreakInEnabled: Boolean
        get() = prefs.getBoolean(KEY_BREAK_IN_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_BREAK_IN_ENABLED, value).apply()

    var isExpPowerMenuTriggerEnabled: Boolean
        get() = prefs.getBoolean(KEY_EXP_POWER_MENU_TRIGGER, false)
        set(value) = prefs.edit().putBoolean(KEY_EXP_POWER_MENU_TRIGGER, value).apply()

    var isExpBlockPowerOffEnabled: Boolean
        get() = prefs.getBoolean(KEY_EXP_BLOCK_POWER_OFF, false)
        set(value) = prefs.edit().putBoolean(KEY_EXP_BLOCK_POWER_OFF, value).apply()

    var isExpQuickSettingsTriggerEnabled: Boolean
        get() = prefs.getBoolean(KEY_EXP_QUICK_SETTINGS_TRIGGER, false)
        set(value) = prefs.edit().putBoolean(KEY_EXP_QUICK_SETTINGS_TRIGGER, value).apply()

    var isExpBlockQuickSettingsEnabled: Boolean
        get() = prefs.getBoolean(KEY_EXP_BLOCK_QUICK_SETTINGS, false)
        set(value) = prefs.edit().putBoolean(KEY_EXP_BLOCK_QUICK_SETTINGS, value).apply()

    // --- 2. ΛΗΨΗ ΔΕΔΟΜΕΝΩΝ: ΦΩΤΟΓΡΑΦΙΕΣ ---
    var isPicturesEnabled: Boolean
        get() = prefs.getBoolean(KEY_PICTURES_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_PICTURES_ENABLED, value).apply()

    // 0: 1 Front, 1: 2 Front, 2: 1 Front / 1 Back, 3: 2 Front / 2 Back, 4: 3 Front / 1 Back
    var pictureCaptureMode: Int
        get() = prefs.getInt(KEY_PICTURE_CAPTURE_MODE, 1) // default 2 front
        set(value) = prefs.edit().putInt(KEY_PICTURE_CAPTURE_MODE, value).apply()

    var isWatermarkDisabled: Boolean
        get() = prefs.getBoolean(KEY_WATERMARK_DISABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_WATERMARK_DISABLED, value).apply()

    var pictureCompression: String
        get() = prefs.getString(KEY_PICTURE_COMPRESSION, "AUTO") ?: "AUTO"
        set(value) = prefs.edit().putString(KEY_PICTURE_COMPRESSION, value).apply()

    var pictureRotation: Int
        get() = prefs.getInt(KEY_PICTURE_ROTATION, -1) // -1 για Auto
        set(value) = prefs.edit().putInt(KEY_PICTURE_ROTATION, value).apply()

    var blackPictureDelayMs: Int
        get() = prefs.getInt(KEY_BLACK_PICTURE_DELAY_MS, 400)
        set(value) = prefs.edit().putInt(KEY_BLACK_PICTURE_DELAY_MS, value).apply()

    // --- 2. ΛΗΨΗ ΔΕΔΟΜΕΝΩΝ: ΒΙΝΤΕΟ ---
    var isVideoEnabled: Boolean
        get() = prefs.getBoolean(KEY_VIDEO_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_VIDEO_ENABLED, value).apply()

    var videoLengthSec: Int
        get() = prefs.getInt(KEY_VIDEO_LENGTH_SEC, 10)
        set(value) = prefs.edit().putInt(KEY_VIDEO_LENGTH_SEC, value).apply()

    var videoQuality: String
        get() = prefs.getString(KEY_VIDEO_QUALITY, "FHD") ?: "FHD" // SD, HD, FHD, UHD
        set(value) = prefs.edit().putString(KEY_VIDEO_QUALITY, value).apply()

    var videoStartDelaySec: Int
        get() = prefs.getInt(KEY_VIDEO_START_DELAY_SEC, 0)
        set(value) = prefs.edit().putInt(KEY_VIDEO_START_DELAY_SEC, value).apply()

    var videoMaxSizeMb: Int
        get() = prefs.getInt(KEY_VIDEO_MAX_SIZE_MB, 20)
        set(value) = prefs.edit().putInt(KEY_VIDEO_MAX_SIZE_MB, value).apply()

    // --- 2. ΛΗΨΗ ΔΕΔΟΜΕΝΩΝ: ΤΟΠΟΘΕΣΙΑ ---
    var isLocationEnabled: Boolean
        get() = prefs.getBoolean(KEY_LOCATION_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_LOCATION_ENABLED, value).apply()

    // --- 3. ΠΑΡΑΔΟΣΗ ΔΕΔΟΜΕΝΩΝ ---
    var isEmailEnabled: Boolean
        get() = prefs.getBoolean(KEY_EMAIL_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_EMAIL_ENABLED, value).apply()

    var emailRecipient: String
        get() = prefs.getString(KEY_EMAIL_RECIPIENT, "") ?: ""
        set(value) = prefs.edit().putString(KEY_EMAIL_RECIPIENT, value).apply()

    var isCustomEmailSubjectEnabled: Boolean
        get() = prefs.getBoolean(KEY_CUSTOM_EMAIL_SUBJECT_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_CUSTOM_EMAIL_SUBJECT_ENABLED, value).apply()

    var customEmailSubjectText: String
        get() = prefs.getString(KEY_CUSTOM_EMAIL_SUBJECT_TEXT, "CyberShield Alert: Device activity detected") 
            ?: "CyberShield Alert: Device activity detected"
        set(value) = prefs.edit().putString(KEY_CUSTOM_EMAIL_SUBJECT_TEXT, value).apply()

    var isGDriveEnabled: Boolean
        get() = prefs.getBoolean(KEY_GDRIVE_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_GDRIVE_ENABLED, value).apply()

    var isGDriveUploadPictures: Boolean
        get() = prefs.getBoolean(KEY_GDRIVE_UPLOAD_PICTURES, true)
        set(value) = prefs.edit().putBoolean(KEY_GDRIVE_UPLOAD_PICTURES, value).apply()

    var isGDriveUploadVideos: Boolean
        get() = prefs.getBoolean(KEY_GDRIVE_UPLOAD_VIDEOS, true)
        set(value) = prefs.edit().putBoolean(KEY_GDRIVE_UPLOAD_VIDEOS, value).apply()

    var isTelegramEnabled: Boolean
        get() = prefs.getBoolean(KEY_TELEGRAM_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_TELEGRAM_ENABLED, value).apply()

    // --- 4. ΑΠΟΚΡΙΣΗ ΣΥΣΚΕΥΗΣ ---
    var isHideNotifLockscreenEnabled: Boolean
        get() = prefs.getBoolean(KEY_HIDE_NOTIF_LOCKSCREEN, true)
        set(value) = prefs.edit().putBoolean(KEY_HIDE_NOTIF_LOCKSCREEN, value).apply()

    var isSoundAlarmEnabled: Boolean
        get() = prefs.getBoolean(KEY_SOUND_ALARM_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_SOUND_ALARM_ENABLED, value).apply()

    var selectedAlarmSound: String
        get() = prefs.getString(KEY_SELECTED_ALARM_SOUND, "Fire Alarm 1") ?: "Fire Alarm 1"
        set(value) = prefs.edit().putString(KEY_SELECTED_ALARM_SOUND, value).apply()

    var alarmStartDelaySec: Int
        get() = prefs.getInt(KEY_ALARM_START_DELAY_SEC, 0)
        set(value) = prefs.edit().putInt(KEY_ALARM_START_DELAY_SEC, value).apply()

    var alarmSilenceAfterSec: Int
        get() = prefs.getInt(KEY_ALARM_SILENCE_AFTER_SEC, 60) // 60s = 1 λεπτό
        set(value) = prefs.edit().putInt(KEY_ALARM_SILENCE_AFTER_SEC, value).apply()

    var isShowMessageEnabled: Boolean
        get() = prefs.getBoolean(KEY_SHOW_MESSAGE_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_MESSAGE_ENABLED, value).apply()

    var lockscreenMessageText: String
        get() = prefs.getString(KEY_LOCKSCREEN_MESSAGE_TEXT, "Παρακαλώ επιστρέψτε αυτή τη συσκευή στον κάτοχο.") 
            ?: "Παρακαλώ επιστρέψτε αυτή τη συσκευή στον κάτοχο."
        set(value) = prefs.edit().putString(KEY_LOCKSCREEN_MESSAGE_TEXT, value).apply()

    var isFakeHomeScreenEnabled: Boolean
        get() = prefs.getBoolean(KEY_FAKE_HOME_SCREEN_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_FAKE_HOME_SCREEN_ENABLED, value).apply()

    var isFakeHomeScreenTriggerOnTouch: Boolean
        get() = prefs.getBoolean(KEY_FAKE_HOME_SCREEN_TRIGGER_ON_TOUCH, false)
        set(value) = prefs.edit().putBoolean(KEY_FAKE_HOME_SCREEN_TRIGGER_ON_TOUCH, value).apply()

    // --- 5. ΑΣΦΑΛΕΙΑ ΕΦΑΡΜΟΓΗΣ ---
    var isAppLockEnabled: Boolean
        get() = prefs.getBoolean(KEY_APP_LOCK_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_APP_LOCK_ENABLED, value).apply()

    var appLockPattern: String
        get() = prefs.getString(KEY_APP_LOCK_PATTERN, "") ?: ""
        set(value) = prefs.edit().putString(KEY_APP_LOCK_PATTERN, value).apply()

    var isBiometricEnabled: Boolean
        get() = prefs.getBoolean(KEY_APP_LOCK_BIOMETRIC, false)
        set(value) = prefs.edit().putBoolean(KEY_APP_LOCK_BIOMETRIC, value).apply()

    var isDisguiseAppEnabled: Boolean
        get() = prefs.getBoolean(KEY_DISGUISE_APP_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_DISGUISE_APP_ENABLED, value).apply()
}
