package com.astrava.explorer.core.sensor

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

data class ObserverLocation(
    val latitude: Double,
    val longitude: Double,
    val label: String,
    val isLiveGps: Boolean,
)

@Singleton
class LocationProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isLocationEnabled(): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchBestLocation(
        manualLat: Double?,
        manualLon: Double?,
        manualLabel: String?,
    ): ObserverLocation {
        if (!hasLocationPermission() || !isLocationEnabled()) {
            return manualFallback(manualLat, manualLon, manualLabel)
        }
        val live: Location? = suspendCancellableCoroutine { cont ->
            fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                .addOnSuccessListener { loc ->
                    if (cont.isActive) cont.resume(loc)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        }
        return if (live != null) {
            ObserverLocation(
                latitude = live.latitude,
                longitude = live.longitude,
                label = "${"%.2f".format(live.latitude)}°, ${"%.2f".format(live.longitude)}°",
                isLiveGps = true,
            )
        } else {
            manualFallback(manualLat, manualLon, manualLabel)
        }
    }

    private fun manualFallback(lat: Double?, lon: Double?, label: String?): ObserverLocation =
        if (lat != null && lon != null) {
            ObserverLocation(lat, lon, label ?: "Custom Location", isLiveGps = false)
        } else {
            ObserverLocation(37.7749, -122.4194, "San Francisco (Default)", isLiveGps = false)
        }
}
