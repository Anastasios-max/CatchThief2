package com.wezdragon.catchthief

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.util.Log

class LocationHelper(private val context: Context) {

    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    interface LocationResultListener {
        fun onLocationObtained(location: Location?)
    }

    @SuppressLint("MissingPermission")
    fun fetchBestLocation(listener: LocationResultListener) {
        var bestLocation: Location? = null

        // 1. Άμεση ανάκτηση τελευταίου γνωστού στίγματος (GPS ή Network)
        try {
            val lastGps = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            val lastNet = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)

            bestLocation = when {
                lastGps != null && lastNet != null -> if (lastGps.accuracy <= lastNet.accuracy) lastGps else lastNet
                lastGps != null -> lastGps
                else -> lastNet
            }
        } catch (e: Exception) {
            Log.e("LocationHelper", "Σφάλμα κατά την ανάκτηση LastKnownLocation: ${e.message}")
        }

        // Αν έχουμε ήδη πολύ καλό στίγμα (< 20 μέτρα), το επιστρέφουμε άμεσα
        if (bestLocation != null && bestLocation.accuracy < 20f) {
            listener.onLocationObtained(bestLocation)
            return
        }

        // 2. Αίτημα για φρέσκο στίγμα υψηλής ακρίβειας
        val locationListener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                locationManager.removeUpdates(this)
                listener.onLocationObtained(location)
            }
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }

        try {
            val isGpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
            val isNetEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)

            if (isGpsEnabled) {
                locationManager.requestSingleUpdate(LocationManager.GPS_PROVIDER, locationListener, Looper.getMainLooper())
            } else if (isNetEnabled) {
                locationManager.requestSingleUpdate(LocationManager.NETWORK_PROVIDER, locationListener, Looper.getMainLooper())
            } else {
                // Αν δεν υπάρχει κανένας πάροχος ενεργός, επιστρέφουμε ό,τι είχαμε
                listener.onLocationObtained(bestLocation)
            }
        } catch (e: Exception) {
            Log.e("LocationHelper", "Σφάλμα στο requestSingleUpdate: ${e.message}")
            listener.onLocationObtained(bestLocation)
        }
    }
}
