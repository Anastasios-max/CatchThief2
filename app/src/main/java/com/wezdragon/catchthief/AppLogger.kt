package com.wezdragon.catchthief

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AppLogger {

    fun log(context: Context, message: String) {
        try {
            val timeStamp = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            val logMessage = "[$timeStamp] $message\n"
            
            // Αποθήκευση σε αρχείο txt στην εσωτερική μνήμη της εφαρμογής
            val logFile = File(context.filesDir, "app_debug_logs.txt")
            logFile.appendText(logMessage)
        } catch (_: Exception) {}
    }

    fun getLogs(context: Context): String {
        return try {
            val logFile = File(context.filesDir, "app_debug_logs.txt")
            if (logFile.exists()) logFile.readText() else "Δεν υπάρχουν ακόμη καταγεγραμμένα logs."
        } catch (e: Exception) {
            "Σφάλμα ανάγνωσης logs: ${e.message}"
        }
    }

    fun clearLogs(context: Context) {
        try {
            val logFile = File(context.filesDir, "app_debug_logs.txt")
            if (logFile.exists()) logFile.delete()
        } catch (_: Exception) {}
    }

    fun showToast(context: Context, msg: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }
}
