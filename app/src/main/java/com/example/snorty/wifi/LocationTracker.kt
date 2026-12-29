package com.example.snorty.wifi

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.snorty.logic.SnortyLogic
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class GpsCoordinate(
    val lat: Double = SnortyLogic.DEFAULT_LAT,
    val lng: Double = SnortyLogic.DEFAULT_LNG,
    val hasRealFix: Boolean = false
)

/**
 * Tracks live GPS coordinates using FusedLocationProviderClient for Wardrive AP pinning.
 */
class LocationTracker(private val context: Context) {

    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context.applicationContext)

    private val _coordinate = MutableStateFlow(GpsCoordinate())
    val coordinate: StateFlow<GpsCoordinate> = _coordinate.asStateFlow()

    private var callback: LocationCallback? = null

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun hasWifiScanPermissions(): Boolean {
        val hasLocation = hasLocationPermission()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val nearby = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.NEARBY_WIFI_DEVICES
            ) == PackageManager.PERMISSION_GRANTED
            hasLocation && nearby
        } else {
            hasLocation
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshLastLocation() {
        if (!hasLocationPermission()) return
        try {
            fusedClient.lastLocation.addOnSuccessListener { loc: Location? ->
                if (loc != null) {
                    _coordinate.value = GpsCoordinate(
                        lat = loc.latitude,
                        lng = loc.longitude,
                        hasRealFix = true
                    )
                }
            }
        } catch (_: Throwable) {
            // Gracefully ignore when Play Services location is unavailable
        }
    }

    @SuppressLint("MissingPermission")
    fun startUpdates(intervalMs: Long) {
        if (!hasLocationPermission()) return
        stopUpdates()
        refreshLastLocation()
        try {
            val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMs)
                .setMinUpdateIntervalMillis((intervalMs / 2L).coerceAtLeast(1000L))
                .build()
            val cb = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    val loc = result.lastLocation ?: return
                    _coordinate.value = GpsCoordinate(
                        lat = loc.latitude,
                        lng = loc.longitude,
                        hasRealFix = true
                    )
                }
            }
            callback = cb
            fusedClient.requestLocationUpdates(request, cb, Looper.getMainLooper())
        } catch (_: Throwable) {
            // Ignore when Play Services is absent
        }
    }

    fun stopUpdates() {
        val cb = callback ?: return
        try {
            fusedClient.removeLocationUpdates(cb)
        } catch (_: Throwable) {
        } finally {
            callback = null
        }
    }

    companion object {
        fun isSystemLocationEnabled(context: Context): Boolean {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                lm.isLocationEnabled
            } else {
                @Suppress("DEPRECATION")
                val mode = Settings.Secure.getInt(
                    context.contentResolver,
                    Settings.Secure.LOCATION_MODE,
                    Settings.Secure.LOCATION_MODE_OFF
                )
                mode != Settings.Secure.LOCATION_MODE_OFF
            }
        }

        fun openLocationSettings(context: Context) {
            val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
