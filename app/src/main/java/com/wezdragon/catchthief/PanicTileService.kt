package com.wezdragon.catchthief

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat

@RequiresApi(Build.VERSION_CODES.N)
class PanicTileService : TileService() {

    private lateinit var prefs: SecurityPreferences

    override fun onCreate() {
        super.onCreate()
        prefs = SecurityPreferences(this)
    }

    override fun onStartListening() {
        super.onStartListening()
        if (!::prefs.isInitialized) {
            prefs = SecurityPreferences(this)
        }
        updateTileState(prefs.isShieldActive)
    }

    override fun onClick() {
        super.onClick()
        if (!::prefs.isInitialized) {
            prefs = SecurityPreferences(this)
        }

        val nextState = !prefs.isShieldActive
        prefs.isShieldActive = nextState
        updateTileState(nextState)

        if (nextState) {
            startProtectionServices()
        } else {
            stopProtectionServices()
        }
    }

    private fun updateTileState(isActive: Boolean) {
        val tile = qsTile ?: return
        tile.state = if (isActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "Shield Guard"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (isActive) "Active" else "Standby"
        }
        tile.updateTile()
    }

    private fun startProtectionServices() {
        try {
            ContextCompat.startForegroundService(
                this,
                Intent(this, SecurityService::class.java)
            )
        } catch (_: Exception) {
        }

        val shouldTrackLocation = prefs.userFear != "PRIVACY"
        if (shouldTrackLocation && hasLocationPermission()) {
            try {
                ContextCompat.startForegroundService(
                    this,
                    Intent(this, LocationTrackingService::class.java)
                )
            } catch (_: Exception) {
            }
        }
    }

    private fun stopProtectionServices() {
        try {
            stopService(Intent(this, SecurityService::class.java))
        } catch (_: Exception) {
        }

        try {
            stopService(Intent(this, LocationTrackingService::class.java))
        } catch (_: Exception) {
        }
    }

    private fun hasLocationPermission(): Boolean {
        val fineGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fineGranted || coarseGranted
    }
}
