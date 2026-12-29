package com.geomineral.ai.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat

data class GpsCoordinate(
    val latitude: Double,
    val longitude: Double
) {
    fun format(): String = String.format(java.util.Locale.US, "%.6f, %.6f", latitude, longitude)
}

object LocationHelper {

    fun getLastKnownCoordinate(context: Context): GpsCoordinate? {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasFine && !hasCoarse) return null

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = lm.getProviders(true)
        var best: Location? = null
        for (provider in providers) {
            try {
                val loc = lm.getLastKnownLocation(provider) ?: continue
                if (best == null || loc.accuracy < best.accuracy) {
                    best = loc
                }
            } catch (_: SecurityException) {
                // Ignore if provider not permitted
            }
        }
        return best?.let { GpsCoordinate(it.latitude, it.longitude) }
    }
}
