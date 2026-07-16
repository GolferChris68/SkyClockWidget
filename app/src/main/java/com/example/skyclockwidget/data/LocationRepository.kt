package com.example.skyclockwidget.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

data class DeviceLocation(
    val latitude: Double,
    val longitude: Double,
    val label: String,
)

class LocationRepository(private val context: Context) {

    private val fusedClient by lazy {
        LocationServices.getFusedLocationProviderClient(context)
    }

    private val locationManager by lazy {
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    }

    fun hasLocationPermission(): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    fun isLocationEnabled(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            locationManager.isLocationEnabled
        } else {
            @Suppress("DEPRECATION")
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
    }

    /**
     * Resolves a location. Prefer calling from a foreground context after permission grant;
     * background WorkManager may return null without ACCESS_BACKGROUND_LOCATION.
     */
    suspend fun getCurrentLocation(): DeviceLocation? {
        if (!hasLocationPermission()) return null

        val location = resolveLocation() ?: return null
        val label = reverseGeocode(location.latitude, location.longitude)
        return DeviceLocation(location.latitude, location.longitude, label)
    }

    @SuppressLint("MissingPermission")
    private suspend fun resolveLocation(): Location? {
        // 1) Fresh fused fix (short timeout — may fail in background workers)
        val fusedCurrent = withTimeoutOrNull(12_000L) {
            try {
                val request = CurrentLocationRequest.Builder()
                    .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                    .setMaxUpdateAgeMillis(5 * 60 * 1000L)
                    .setDurationMillis(10_000L)
                    .build()
                fusedClient.getCurrentLocation(request, null).await()
            } catch (_: Exception) {
                null
            }
        }
        if (fusedCurrent != null) return fusedCurrent

        // 2) Fused last known
        val fusedLast = try {
            fusedClient.lastLocation.await()
        } catch (_: Exception) {
            null
        }
        if (fusedLast != null) return fusedLast

        // 3) Platform last-known from any provider
        val platformLast = bestLastKnownFromLocationManager()
        if (platformLast != null) return platformLast

        // 4) Active single update (works best while app is foreground)
        if (!isLocationEnabled()) return null
        return withTimeoutOrNull(15_000L) { awaitSingleLocationUpdate() }
    }

    @SuppressLint("MissingPermission")
    private fun bestLastKnownFromLocationManager(): Location? {
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        )
        return providers
            .mapNotNull { provider ->
                try {
                    if (locationManager.isProviderEnabled(provider)) {
                        locationManager.getLastKnownLocation(provider)
                    } else {
                        null
                    }
                } catch (_: Exception) {
                    null
                }
            }
            .maxByOrNull { it.time }
    }

    @SuppressLint("MissingPermission")
    private suspend fun awaitSingleLocationUpdate(): Location? {
        return suspendCancellableCoroutine { cont ->
            val finished = AtomicBoolean(false)

            fun complete(location: Location?) {
                if (finished.compareAndSet(false, true)) {
                    if (cont.isActive) cont.resume(location)
                }
            }

            val callback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    fusedClient.removeLocationUpdates(this)
                    complete(result.lastLocation)
                }
            }

            try {
                val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1_000L)
                    .setMaxUpdates(1)
                    .setDurationMillis(14_000L)
                    .build()
                fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
                cont.invokeOnCancellation {
                    fusedClient.removeLocationUpdates(callback)
                }
            } catch (_: Exception) {
                complete(null)
            }
        }
    }

    private fun reverseGeocode(latitude: Double, longitude: Double): String {
        return try {
            if (!android.location.Geocoder.isPresent()) {
                return context.getString(com.example.skyclockwidget.R.string.near_you)
            }
            val geocoder = android.location.Geocoder(context, java.util.Locale.getDefault())
            @Suppress("DEPRECATION")
            val results = geocoder.getFromLocation(latitude, longitude, 1)
            val address = results?.firstOrNull()
            when {
                address == null -> context.getString(com.example.skyclockwidget.R.string.near_you)
                !address.locality.isNullOrBlank() && !address.adminArea.isNullOrBlank() ->
                    "${address.locality}, ${address.adminArea}"
                !address.locality.isNullOrBlank() -> address.locality!!
                !address.subAdminArea.isNullOrBlank() -> address.subAdminArea!!
                !address.adminArea.isNullOrBlank() -> address.adminArea!!
                else -> context.getString(com.example.skyclockwidget.R.string.near_you)
            }
        } catch (_: Exception) {
            context.getString(com.example.skyclockwidget.R.string.near_you)
        }
    }
}
