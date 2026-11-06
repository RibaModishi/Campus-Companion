package com.example.campus_companion_prog.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

data class DeviceCoordinates(
    val latitude: Double,
    val longitude: Double
)

/**
 * Reads the device's current GPS/network location for live weather.
 * Returns null when permission is missing or location cannot be resolved.
 */
class DeviceLocationProvider(context: Context) {

    private val appContext = context.applicationContext
    private val client = LocationServices.getFusedLocationProviderClient(appContext)

    fun hasPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun currentCoordinates(): DeviceCoordinates? {
        if (!hasPermission()) {
            Log.w(TAG, "Location permission not granted")
            return null
        }
        return try {
            val last = withTimeoutOrNull(2_500) { client.lastLocation.await() }
            val fresh = if (last == null || isStale(last)) {
                withTimeoutOrNull(6_000) {
                    val token = CancellationTokenSource()
                    try {
                        client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, token.token)
                            .await()
                    } finally {
                        token.cancel()
                    }
                }
            } else {
                last
            }
            val location = fresh ?: last
            if (location == null) {
                Log.w(TAG, "No device location available")
                null
            } else {
                Log.i(TAG, "Device location lat=${location.latitude} lon=${location.longitude}")
                DeviceCoordinates(location.latitude, location.longitude)
            }
        } catch (ex: Exception) {
            Log.w(TAG, "Failed to read device location: ${ex.message}")
            null
        }
    }

    private fun isStale(location: Location): Boolean {
        val ageMs = System.currentTimeMillis() - location.time
        return ageMs > 5 * 60 * 1000L
    }

    companion object {
        private const val TAG = "DeviceLocationProvider"
    }
}
