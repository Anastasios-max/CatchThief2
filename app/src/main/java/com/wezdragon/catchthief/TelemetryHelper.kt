package com.wezdragon.catchthief

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DeviceTelemetry(
    val timestamp: String,
    val batteryPercent: Int,
    val isCharging: Boolean,
    val networkType: String,
    val deviceModel: String,
    val androidVersion: String,
    val failedAttempts: Int
)

class TelemetryHelper(private val context: Context) {

    fun collectTelemetry(failedAttempts: Int = 1): DeviceTelemetry {
        val timeStamp = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date())
        
        // 1. Στάθμη & Κατάσταση Μπαταρίας
        val batteryStatus: Intent? = IntentFilter(Intent.ACTION_BATTERY_CHANGED).let { filter ->
            context.registerReceiver(null, filter)
        }
        val level: Int = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale: Int = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPct = if (level >= 0 && scale > 0) ((level / scale.toFloat()) * 100).toInt() else -1

        val status: Int = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL

        // 2. Τύπος Δικτύου (Wi-Fi / Δεδομένα)
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = connectivityManager?.activeNetwork
        val caps = connectivityManager?.getNetworkCapabilities(activeNetwork)
        val networkType = when {
            caps == null -> "Χωρίς Σύνδεση"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi Συνδεδεμένο"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Δεδομένα Κινητής (4G/5G)"
            else -> "Άλλο Δίκτυο"
        }

        return DeviceTelemetry(
            timestamp = timeStamp,
            batteryPercent = batteryPct,
            isCharging = isCharging,
            networkType = networkType,
            deviceModel = "${Build.MANUFACTURER.uppercase(Locale.ROOT)} ${Build.MODEL}",
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            failedAttempts = failedAttempts
        )
    }
}
