package com.wezdragon.catchthief

import android.app.ActivityOptions
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.core.app.NotificationCompat

object FakeShutdownLauncher {

    private const val CHANNEL_ID = "fake_shutdown_priority_channel"
    private const val NOTIFICATION_ID = 9901

    fun launch(context: Context) {
        val intent = Intent(context, FakeShutdownActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            )
        }

        // 1. Direct launch με συμβατότητα για Android 14+ (API 34+) χωρίς να απαιτείται compileSdk 34
        try {
            val bundle = createBackgroundLaunchBundle()
            if (bundle != null) {
                context.startActivity(intent, bundle)
            } else {
                context.startActivity(intent)
            }
        } catch (_: Exception) {
            try {
                context.startActivity(intent)
            } catch (_: Exception) {
            }
        }

        // 2. Εφεδρική εκκίνηση μέσω High-Priority Full-Screen Intent (για κλειδωμένη οθόνη Samsung)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || !Settings.canDrawOverlays(context)) {
            triggerFullScreenNotificationFallback(context, intent)
        }
    }

    private fun createBackgroundLaunchBundle(): Bundle? {
        if (Build.VERSION.SDK_INT < 34) return null
        return try {
            val options = ActivityOptions.makeBasic()
            val method = ActivityOptions::class.java.getMethod(
                "setPendingIntentBackgroundActivityStartMode",
                Int::class.javaPrimitiveType
            )
            // MODE_BACKGROUND_ACTIVITY_START_ALLOWED = 1
            method.invoke(options, 1)
            options.toBundle()
        } catch (_: Exception) {
            null
        }
    }

    private fun triggerFullScreenNotificationFallback(context: Context, intent: Intent) {
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "System Power Guard",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    setSound(null, null)
                    enableVibration(false)
                }
                nm.createNotificationChannel(channel)
            }

            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0

            val fullScreenPendingIntent = PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                intent,
                flags
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_power_off)
                .setContentTitle("Απενεργοποίηση...")
                .setContentText("Γίνεται τερματισμός λειτουργίας")
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setFullScreenIntent(fullScreenPendingIntent, true)
                .setAutoCancel(true)
                .build()

            nm.notify(NOTIFICATION_ID, notification)
        } catch (_: Exception) {
        }
    }
}
