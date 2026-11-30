package com.wezdragon.catchthief

import android.content.Context
import android.content.SharedPreferences

class SecurityPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("cyber_shield_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_FEAR = "user_fear"
        private const val KEY_PROTECTION_ENABLED = "is_protection_enabled"
        private const val KEY_FAILED_ATTEMPTS_THRESHOLD = "failed_attempts_threshold"
        private const val KEY_CURRENT_FAILED_ATTEMPTS = "current_failed_attempts"
        private const val KEY_IMMEDIATE_ALERT_ENABLED = "immediate_alert_enabled"
        private const val KEY_LOCATION_ENABLED = "location_enabled"
        private const val KEY_SMART_TRACKING_ENABLED = "smart_tracking_enabled"
        private const val KEY_EMERGENCY_PHONE = "emergency_phone_number"
        private const val KEY_EMERGENCY_EMAIL = "emergency_email"
        private const val KEY_SAVED_SIM_ID = "saved_sim_id"
        private const val KEY_ALARM_SOUND_INDEX = "alarm_sound_index"
        private const val KEY_CUSTOM_ALARM_URI = "custom_alarm_sound_uri"
        private const val KEY_ALARM_DURATION_SEC = "alarm_duration_sec"
        private const val KEY_PHOTO_QUALITY = "photo_quality"
        private const val KEY_PICTURE_MODE_INDEX = "picture_mode_index"
        private const val KEY_PHOTO_ROTATION_INDEX = "photo_rotation_index"
        private const val KEY_CAPTURE_DELAY_SEC = "capture_delay_sec"
        private const val KEY_VIDEO_DURATION_SEC = "video_duration_sec"
        private const val KEY_AUDIO_DURATION_SEC = "audio_duration_sec"
        private const val KEY_VIDEO_ENABLED = "video_enabled"
        private const val KEY_AUDIO_RECORD_ENABLED = "audio_record_enabled"
        private const val KEY_BLOCK_POWER_MENU = "block_power_menu"
        private const val KEY_BLOCK_NOTIFICATION_SHADE = "block_notification_shade"
        private const val KEY_FAKE_SHUTDOWN_ENABLED = "fake_shutdown_enabled"
        private const val KEY_PANIC_LOCK_ENABLED = "panic_lock_enabled"
        private const val KEY_BIOMETRIC_LOCK_ENABLED = "biometric_lock_enabled"
        private const val KEY_REMOTE_WIPE_ENABLED = "remote_wipe_enabled"
        private const val KEY_IS_DISGUISED = "is_disguised"
        private const val KEY_TARGET_EMAIL = "target_email"
        private const val KEY_SENDER_EMAIL = "sender_email"
        private const val KEY_SENDER_EMAIL_PASS = "sender_email_password"
        private const val KEY_GDRIVE_ACCOUNT = "gdrive_account"
        private const val KEY_GDRIVE_SYNC_ENABLED = "google_drive_sync_enabled"
        private const val KEY_TELEGRAM_TOKEN = "telegram_bot_token"
        private const val KEY_TELEGRAM_CHAT_ID = "telegram_chat_id"
        private const val KEY_GMAIL_DISPATCH_ENABLED = "gmail_dispatch_enabled"
        private const val KEY_ADVANCED_ROOT_HOOKS = "advanced_root_hooks"
        private const val KEY_PENDING_BREACH_CAPTURE = "pending_breach_capture"
        private const val KEY_APP_LANGUAGE = "app_language"
        private const val KEY_FAKE_SCREEN_MESSAGE = "fake_screen_message"
        private const val KEY_FAKE_SCREEN_IMAGE_PATH = "fake_screen_image_path"
        private const val KEY_FAKE_SCREEN_AUDIO_URI = "fake_screen_audio_uri"
        private const val KEY_AUTH_METHOD = "auth_method"
        private const val KEY_AUTH_SECRET = "auth_secret"
        private const val KEY_LAST_EMAIL_TELEMETRY_TIME = "last_email_telemetry_time"
        private const val KEY_TILE_ADDED = "tile_added"
        private const val KEY_AI_SMART_FILTER = "ai_smart_filter"

        private const val DEFAULT_PIN = "1234"
    }

    var onboardingCompleted: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, value).apply()

    var userName: String?
        get() = prefs.getString(KEY_USER_NAME, "")
        set(value) = prefs.edit().putString(KEY_USER_NAME, value ?: "").apply()

    var userFear: String?
        get() = prefs.getString(KEY_USER_FEAR, "")
        set(value) = prefs.edit().putString(KEY_USER_FEAR, value ?: "").apply()

    var isProtectionEnabled: Boolean
        get() = prefs.getBoolean(KEY_PROTECTION_ENABLED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_PROTECTION_ENABLED, value).commit()
        }

    var isShieldActive: Boolean
        get() = isProtectionEnabled
        set(value) {
            isProtectionEnabled = value
        }

    var failedAttemptsThreshold: Int
        get() = prefs.getInt(KEY_FAILED_ATTEMPTS_THRESHOLD, 1)
        set(value) = prefs.edit().putInt(KEY_FAILED_ATTEMPTS_THRESHOLD, value).apply()

    var currentFailedAttempts: Int
        get() = prefs.getInt(KEY_CURRENT_FAILED_ATTEMPTS, 0)
        set(value) = prefs.edit().putInt(KEY_CURRENT_FAILED_ATTEMPTS, value).apply()

    fun incrementFailedAttempts(): Int {
        val nextValue = currentFailedAttempts + 1
        currentFailedAttempts = nextValue
        return nextValue
    }

    fun resetFailedAttempts() {
        prefs.edit().putInt(KEY_CURRENT_FAILED_ATTEMPTS, 0).commit()
    }

    var immediateAlertEnabled: Boolean
        get() = prefs.getBoolean(KEY_IMMEDIATE_ALERT_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_IMMEDIATE_ALERT_ENABLED, value).apply()

    var locationEnabled: Boolean
        get() = prefs.getBoolean(KEY_LOCATION_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_LOCATION_ENABLED, value).apply()

    var smartTrackingEnabled: Boolean
        get() = prefs.getBoolean(KEY_SMART_TRACKING_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_SMART_TRACKING_ENABLED, value).apply()

    var emergencyPhoneNumber: String
        get() = prefs.getString(KEY_EMERGENCY_PHONE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_EMERGENCY_PHONE, value).apply()

    var emergencyEmail: String
        get() = prefs.getString(KEY_EMERGENCY_EMAIL, targetEmail) ?: targetEmail
        set(value) = prefs.edit().putString(KEY_EMERGENCY_EMAIL, value).apply()

    var savedSimId: String
        get() = prefs.getString(KEY_SAVED_SIM_ID, "") ?: ""
        set(value) = prefs.edit().putString(KEY_SAVED_SIM_ID, value).apply()

    var alarmSoundIndex: Int
        get() = prefs.getInt(KEY_ALARM_SOUND_INDEX, 0)
        set(value) = prefs.edit().putInt(KEY_ALARM_SOUND_INDEX, value).apply()

    var customAlarmSoundUri: String
        get() = prefs.getString(KEY_CUSTOM_ALARM_URI, "") ?: ""
        set(value) = prefs.edit().putString(KEY_CUSTOM_ALARM_URI, value).apply()

    var alarmDurationSec: Int
        get() = prefs.getInt(KEY_ALARM_DURATION_SEC, 120)
        set(value) = prefs.edit().putInt(KEY_ALARM_DURATION_SEC, value).apply()

    var photoQuality: Int
        get() = prefs.getInt(KEY_PHOTO_QUALITY, 3)
        set(value) = prefs.edit().putInt(KEY_PHOTO_QUALITY, value).apply()

    var pictureModeIndex: Int
        get() = prefs.getInt(KEY_PICTURE_MODE_INDEX, 1)
        set(value) = prefs.edit().putInt(KEY_PICTURE_MODE_INDEX, value).apply()

    var photoRotationIndex: Int
        get() = prefs.getInt(KEY_PHOTO_ROTATION_INDEX, 0)
        set(value) = prefs.edit().putInt(KEY_PHOTO_ROTATION_INDEX, value).apply()

    var captureDelaySec: Int
        get() = prefs.getInt(KEY_CAPTURE_DELAY_SEC, 1)
        set(value) = prefs.edit().putInt(KEY_CAPTURE_DELAY_SEC, value).apply()

    var videoDurationSec: Int
        get() = prefs.getInt(KEY_VIDEO_DURATION_SEC, 10)
        set(value) = prefs.edit().putInt(KEY_VIDEO_DURATION_SEC, value).apply()

    var audioDurationSec: Int
        get() = prefs.getInt(KEY_AUDIO_DURATION_SEC, 10)
        set(value) = prefs.edit().putInt(KEY_AUDIO_DURATION_SEC, value).apply()

    var videoEnabled: Boolean
        get() = prefs.getBoolean(KEY_VIDEO_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_VIDEO_ENABLED, value).apply()

    var audioRecordEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUDIO_RECORD_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_AUDIO_RECORD_ENABLED, value).apply()

    var blockPowerMenu: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_POWER_MENU, false)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_POWER_MENU, value).apply()

    var blockNotificationShade: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_NOTIFICATION_SHADE, false)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_NOTIFICATION_SHADE, value).apply()

    var fakeShutdownEnabled: Boolean
        get() = prefs.getBoolean(KEY_FAKE_SHUTDOWN_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_FAKE_SHUTDOWN_ENABLED, value).apply()

    var panicLockEnabled: Boolean
        get() = prefs.getBoolean(KEY_PANIC_LOCK_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_PANIC_LOCK_ENABLED, value).apply()

    var biometricLockEnabled: Boolean
        get() = prefs.getBoolean(KEY_BIOMETRIC_LOCK_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_BIOMETRIC_LOCK_ENABLED, value).apply()

    var remoteWipeEnabled: Boolean
        get() = prefs.getBoolean(KEY_REMOTE_WIPE_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_REMOTE_WIPE_ENABLED, value).apply()

    var isDisguised: Boolean
        get() = prefs.getBoolean(KEY_IS_DISGUISED, false)
        set(value) = prefs.edit().putBoolean(KEY_IS_DISGUISED, value).apply()

    var targetEmail: String
        get() = prefs.getString(KEY_TARGET_EMAIL, "wezdragon.security@gmail.com")
            ?: "wezdragon.security@gmail.com"
        set(value) = prefs.edit().putString(KEY_TARGET_EMAIL, value).apply()

    var senderEmail: String
        get() = prefs.getString(KEY_SENDER_EMAIL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_SENDER_EMAIL, value).apply()

    var senderEmailPassword: String
        get() = prefs.getString(KEY_SENDER_EMAIL_PASS, "") ?: ""
        set(value) = prefs.edit().putString(KEY_SENDER_EMAIL_PASS, value).apply()

    var gdriveAccount: String
        get() = prefs.getString(KEY_GDRIVE_ACCOUNT, "") ?: ""
        set(value) = prefs.edit().putString(KEY_GDRIVE_ACCOUNT, value).apply()

    var googleDriveSyncEnabled: Boolean
        get() = prefs.getBoolean(KEY_GDRIVE_SYNC_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_GDRIVE_SYNC_ENABLED, value).apply()

    var telegramBotToken: String
        get() = prefs.getString(KEY_TELEGRAM_TOKEN, "") ?: ""
        set(value) = prefs.edit().putString(KEY_TELEGRAM_TOKEN, value).apply()

    var telegramChatId: String
        get() = prefs.getString(KEY_TELEGRAM_CHAT_ID, "") ?: ""
        set(value) = prefs.edit().putString(KEY_TELEGRAM_CHAT_ID, value).apply()

    var gmailDispatchEnabled: Boolean
        get() = prefs.getBoolean(KEY_GMAIL_DISPATCH_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_GMAIL_DISPATCH_ENABLED, value).apply()

    var advancedRootHooksEnabled: Boolean
        get() = prefs.getBoolean(KEY_ADVANCED_ROOT_HOOKS, false)
        set(value) = prefs.edit().putBoolean(KEY_ADVANCED_ROOT_HOOKS, value).apply()

    var pendingBreachCapture: Boolean
        get() = prefs.getBoolean(KEY_PENDING_BREACH_CAPTURE, false)
        set(value) = prefs.edit().putBoolean(KEY_PENDING_BREACH_CAPTURE, value).apply()

    var appLanguage: String
        get() = prefs.getString(KEY_APP_LANGUAGE, "el") ?: "el"
        set(value) = prefs.edit().putString(KEY_APP_LANGUAGE, value).apply()

    var fakeScreenMessage: String
        get() = prefs.getString(KEY_FAKE_SCREEN_MESSAGE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_FAKE_SCREEN_MESSAGE, value).apply()

    var fakeScreenImagePath: String
        get() = prefs.getString(KEY_FAKE_SCREEN_IMAGE_PATH, "") ?: ""
        set(value) = prefs.edit().putString(KEY_FAKE_SCREEN_IMAGE_PATH, value).apply()

    var fakeScreenAudioUri: String
        get() = prefs.getString(KEY_FAKE_SCREEN_AUDIO_URI, "") ?: ""
        set(value) = prefs.edit().putString(KEY_FAKE_SCREEN_AUDIO_URI, value).apply()

    var authMethod: String
        get() = prefs.getString(KEY_AUTH_METHOD, "PIN") ?: "PIN"
        set(value) = prefs.edit().putString(KEY_AUTH_METHOD, value).apply()

    var authSecret: String
        get() = prefs.getString(KEY_AUTH_SECRET, DEFAULT_PIN) ?: DEFAULT_PIN
        set(value) = prefs.edit().putString(KEY_AUTH_SECRET, value).apply()

    var userPin: String
        get() = authSecret
        set(value) {
            authSecret = value
        }

    fun hasCustomUserPin(): Boolean {
        return authSecret.isNotBlank() && authSecret != DEFAULT_PIN
    }

    var lastEmailTelemetryTime: Long
        get() = prefs.getLong(KEY_LAST_EMAIL_TELEMETRY_TIME, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_EMAIL_TELEMETRY_TIME, value).apply()

    var tileAdded: Boolean
        get() = prefs.getBoolean(KEY_TILE_ADDED, false)
        set(value) = prefs.edit().putBoolean(KEY_TILE_ADDED, value).apply()

    var aiSmartFilter: Boolean
        get() = prefs.getBoolean(KEY_AI_SMART_FILTER, true)
        set(value) = prefs.edit().putBoolean(KEY_AI_SMART_FILTER, value).apply()

    fun getString(key: String, defaultValue: String = ""): String =
        prefs.getString(key, defaultValue) ?: defaultValue

    fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    fun getBoolean(key: String, defaultValue: Boolean = false): Boolean =
        prefs.getBoolean(key, defaultValue)

    fun putBoolean(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }
}