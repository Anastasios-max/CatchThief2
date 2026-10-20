package com.wezdragon.catchthief.data

import android.content.Context
import android.content.SharedPreferences

class SecurityPreferences(context: Context) {
    private val prefs: SharedPreferences = 
        context.getSharedPreferences("cybershield_prefs", Context.MODE_PRIVATE)

    // Triggers & Counters
    var failedAttemptsThreshold: Int
        get() = prefs.getInt("failed_attempts_threshold", 1)
        set(v) = prefs.edit().putInt("failed_attempts_threshold", v).apply()

    var currentFailedAttempts: Int
        get() = prefs.getInt("current_failed_attempts", 0)
        set(v) = prefs.edit().putInt("current_failed_attempts", v).apply()

    fun incrementFailedAttempts(): Int {
        val next = currentFailedAttempts + 1
        currentFailedAttempts = next
        return next
    }

    fun resetFailedAttempts() {
        currentFailedAttempts = 0
    }

    var breakInEnabled: Boolean
        get() = prefs.getBoolean("break_in", true)
        set(v) = prefs.edit().putBoolean("break_in", v).apply()

    // Master Switch Άμεσης Ειδοποίησης
    var immediateAlertEnabled: Boolean
        get() = prefs.getBoolean("alert_immediate_enabled", true)
        set(v) = prefs.edit().putBoolean("alert_immediate_enabled", v).apply()

    var blockPowerMenu: Boolean
        get() = prefs.getBoolean("block_power_menu", false)
        set(v) = prefs.edit().putBoolean("block_power_menu", v).apply()

    var blockNotificationShade: Boolean
        get() = prefs.getBoolean("block_notification_shade", false)
        set(v) = prefs.edit().putBoolean("block_notification_shade", v).apply()

    // SIM Card Monitor
    var simCheckEnabled: Boolean
        get() = prefs.getBoolean("sim_check_enabled", false)
        set(v) = prefs.edit().putBoolean("sim_check_enabled", v).apply()

    var lastSimSerial: String
        get() = prefs.getString("last_sim_serial", "") ?: ""
        set(v) = prefs.edit().putString("last_sim_serial", v).apply()

    // Data Capture - Audio & Video
    var audioRecordEnabled: Boolean
        get() = prefs.getBoolean("audio_record_enabled", true)
        set(v) = prefs.edit().putBoolean("audio_record_enabled", v).apply()

    var videoEnabled: Boolean
        get() = prefs.getBoolean("video_enabled", true)
        set(v) = prefs.edit().putBoolean("video_enabled", v).apply()

    var videoDurationSec: Int
        get() = prefs.getInt("video_duration_sec", 10) // 5 έως 20 δευτερόλεπτα
        set(v) = prefs.edit().putInt("video_duration_sec", v.coerceIn(5, 20)).apply()

    // Data Capture - Photo & Location
    var photoQuality: Int
        get() = prefs.getInt("alert_photo_quality", 3) // 0: SD, 1: HD, 2: FHD, 3: UHD
        set(v) = prefs.edit().putInt("alert_photo_quality", v).apply()

    var pictureModeIndex: Int
        get() = prefs.getInt("picture_mode_index", 1)
        set(v) = prefs.edit().putInt("picture_mode_index", v).apply()

    var pictureMode: String
        get() = prefs.getString("picture_mode", "1 Εμπρόσθια + 1 Οπίσθια") ?: "1 Εμπρόσθια + 1 Οπίσθια"
        set(v) = prefs.edit().putString("picture_mode", v).apply()

    var watermarkEnabled: Boolean
        get() = prefs.getBoolean("watermark", false)
        set(v) = prefs.edit().putBoolean("watermark", v).apply()

    var locationEnabled: Boolean
        get() = prefs.getBoolean("location_enabled", true)
        set(v) = prefs.edit().putBoolean("location_enabled", v).apply()

    // Remote Alerts (Email, Telegram, Drive)
    var targetEmail: String
        get() = prefs.getString("user_target_email", "") ?: ""
        set(v) = prefs.edit().putString("user_target_email", v).apply()

    var senderEmail: String
        get() = prefs.getString("user_sender_email", "") ?: ""
        set(v) = prefs.edit().putString("user_sender_email", v).apply()

    var telegramBotToken: String
        get() = prefs.getString("telegram_bot_token", "") ?: ""
        set(v) = prefs.edit().putString("telegram_bot_token", v).apply()

    var telegramChatId: String
        get() = prefs.getString("telegram_chat_id", "") ?: ""
        set(v) = prefs.edit().putString("telegram_chat_id", v).apply()

    var gdriveAccount: String
        get() = prefs.getString("user_gdrive_account", "") ?: ""
        set(v) = prefs.edit().putString("user_gdrive_account", v).apply()

    // Device Response & Security
    var soundAlarmEnabled: Boolean
        get() = prefs.getBoolean("sound_alarm_enabled", false)
        set(v) = prefs.edit().putBoolean("sound_alarm_enabled", v).apply()

    var selectedAlarmTone: String
        get() = prefs.getString("selected_alarm_tone", "Fire Alarm 1") ?: "Fire Alarm 1"
        set(v) = prefs.edit().putString("selected_alarm_tone", v).apply()

    var lockMessage: String
        get() = prefs.getString("lock_message", "Παρακαλώ επιστρέψτε το τηλέφωνο στον κάτοχο.") ?: ""
        set(v) = prefs.edit().putString("lock_message", v).apply()

    var fakeHomeEnabled: Boolean
        get() = prefs.getBoolean("fake_home_enabled", false)
        set(v) = prefs.edit().putBoolean("fake_home_enabled", v).apply()

    var isDisguised: Boolean
        get() = prefs.getBoolean("is_disguised", false)
        set(v) = prefs.edit().putBoolean("is_disguised", v).apply()

    var appLanguage: String
        get() = prefs.getString("app_language", "el") ?: "el"
        set(v) = prefs.edit().putString("app_language", v).apply()
}
