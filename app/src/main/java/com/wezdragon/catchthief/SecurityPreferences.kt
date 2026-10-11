package com.wezdragon.catchthief.data

import android.content.Context
import android.content.SharedPreferences

class SecurityPreferences(context: Context) {
    private val prefs: SharedPreferences = 
        context.getSharedPreferences("cybershield_prefs", Context.MODE_PRIVATE)

    // Triggers
    var failedAttempts: Int
        get() = prefs.getInt("failed_attempts", 1)
        set(v) = prefs.edit().putInt("failed_attempts", v).apply()

    var breakInEnabled: Boolean
        get() = prefs.getBoolean("break_in", false)
        set(v) = prefs.edit().putBoolean("break_in", v).apply()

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

    // Data Capture - Audio
    var audioRecordEnabled: Boolean
        get() = prefs.getBoolean("audio_record_enabled", false)
        set(v) = prefs.edit().putBoolean("audio_record_enabled", v).apply()

    var audioDurationSec: Int
        get() = prefs.getInt("audio_duration_sec", 20)
        set(v) = prefs.edit().putInt("audio_duration_sec", v).apply()

    // Data Capture - Pictures, Video & Location
    var pictureMode: String
        get() = prefs.getString("picture_mode", "2 μπροστινές, 2 πίσω") ?: "2 μπροστινές, 2 πίσω"
        set(v) = prefs.edit().putString("picture_mode", v).apply()

    var watermarkEnabled: Boolean
        get() = prefs.getBoolean("watermark", false)
        set(v) = prefs.edit().putBoolean("watermark", v).apply()

    var videoEnabled: Boolean
        get() = prefs.getBoolean("video_enabled", false)
        set(v) = prefs.edit().putBoolean("video_enabled", v).apply()

    var videoDurationSec: Int
        get() = prefs.getInt("video_duration_sec", 10)
        set(v) = prefs.edit().putInt("video_duration_sec", v).apply()

    var locationEnabled: Boolean
        get() = prefs.getBoolean("location_enabled", true)
        set(v) = prefs.edit().putBoolean("location_enabled", v).apply()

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