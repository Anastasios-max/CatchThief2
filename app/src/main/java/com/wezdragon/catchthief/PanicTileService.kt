package com.wezdragon.catchthief

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.util.Log
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat

@RequiresApi(Build.VERSION_CODES.N)
class PanicTileService : TileService() {

    private val TAG = "PanicTileService"
    private lateinit var prefs: SecurityPreferences

    override fun onCreate() {
        super.onCreate()
        prefs = SecurityPreferences(this)
    }

    override fun onStartListening() {
        super.onStartListening()
        // Συγχρονισμός εμφάνισης πλακιδίου με την πραγματική κατάσταση
        refreshTileState(prefs.isProtectionEnabled)
    }

    override fun onClick() {
        super.onClick()

        // Εναλλαγή κατάστασης (Toggle)
        val newState = !prefs.isProtectionEnabled
        prefs.isProtectionEnabled = newState

        if (newState) {
            // 1. Μήνυμα ενεργοποίησης διαχειριστή
            Toast.makeText(
                this,
                "CyberShield Guard: Η μυστική προστασία τέθηκε σε πλήρη ετοιμότητα.",
                Toast.LENGTH_LONG
            ).show()

            // 2. Εκκίνηση υπηρεσίας επιτήρησης
            startProtectionService()
        } else {
            // 1. Μήνυμα απενεργοποίησης διαχειριστή
            Toast.makeText(
                this,
                "CyberShield Guard: Η προστασία απενεργοποιήθηκε από τον διαχειριστή.",
                Toast.LENGTH_LONG
            ).show()

            // 2. Τερματισμός υπηρεσίας
            stopProtectionService()
        }

        // Ενημέρωση του γραφικού και των χρωμάτων
        refreshTileState(newState)
    }

    private fun refreshTileState(isEnabled: Boolean) {
        val tile = qsTile ?: return

        // Επιλογή χρωμάτων: Πράσινο για ενεργό, Κόκκινο για ανενεργό
        val colorHex = if (isEnabled) 0xFF00E676.toInt() else 0xFFFF1744.toInt()
        val statusText = if (isEnabled) "Ενεργό" else "Ανενεργό"
        val subtitleText = if (isEnabled) "ΠΡΟΣΤΑΣΙΑ ΕΝΕΡΓΗ" else "ΠΡΟΣΤΑΣΙΑ ΑΝΕΝΕΡΓΗ"

        tile.state = if (isEnabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "Shield Guard"

        // Δημιουργία έγχρωμου Icon ώστε να φαίνεται έντονα το πράσινο/κόκκινο
        val coloredIcon = createColoredTileIcon(R.drawable.ic_tile_shield, colorHex)
        if (coloredIcon != null) {
            tile.icon = coloredIcon
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = subtitleText
        }

        tile.updateTile()
        Log.d(TAG, "Tile updated: $statusText ($colorHex)")
    }

    /**
     * Δημιουργεί εικονίδιο με σταθερό χρώμα (tinted bitmap) ώστε να ξεχωρίζει
     * καθαρά το πράσινο και το κόκκινο μέσα στο quick settings panel.
     */
    private fun createColoredTileIcon(drawableRes: Int, color: Int): Icon? {
        val drawable = ContextCompat.getDrawable(this, drawableRes) ?: return null
        val bitmap = Bitmap.createBitmap(
            drawable.intrinsicWidth.coerceAtLeast(96),
            drawable.intrinsicHeight.coerceAtLeast(96),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.colorFilter = PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN)
        drawable.draw(canvas)
        return Icon.createWithBitmap(bitmap)
    }

    private fun startProtectionService() {
        try {
            val intent = Intent(this, SecurityService::class.java).apply {
                action = "ACTION_START_PROTECTION"
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα εκκίνησης προστασίας: ${e.message}")
        }
    }

    private fun stopProtectionService() {
        try {
            val intent = Intent(this, SecurityService::class.java).apply {
                action = "ACTION_STOP_PROTECTION"
            }
            startService(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Σφάλμα τερματισμού προστασίας: ${e.message}")
        }
    }
}
