package com.example.connectivity

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NavPoint(val lat: Double, val lon: Double)

data class NavigationState(
    val hasPermission: Boolean = false,
    val hasFix: Boolean = false,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val bearingDeg: Float = 0f,
    val gpsSpeedKmh: Int = 0,
    val trail: List<NavPoint> = emptyList()
)

class NavigationLocationProvider(private val context: Context) : LocationListener {
    private val locationManager =
        context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    private val _state = MutableStateFlow(NavigationState(hasPermission = checkPermission()))
    val state: StateFlow<NavigationState> = _state.asStateFlow()

    private var isListening = false

    fun checkPermission(): Boolean {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    fun startIfPermitted() {
        val perm = checkPermission()
        _state.value = _state.value.copy(hasPermission = perm)
        val lm = locationManager ?: return
        if (!perm || isListening) return

        isListening = true
        val provider = if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            LocationManager.GPS_PROVIDER
        } else {
            LocationManager.NETWORK_PROVIDER
        }

        runCatching {
            lm.getLastKnownLocation(provider)?.let { onLocationChanged(it) }
            lm.requestLocationUpdates(
                provider,
                1500L,
                2f,
                this,
                Looper.getMainLooper()
            )
        }
    }

    fun stop() {
        if (!isListening) return
        isListening = false
        runCatching { locationManager?.removeUpdates(this) }
    }

    override fun onLocationChanged(location: Location) {
        val pt = NavPoint(location.latitude, location.longitude)
        val updatedTrail = (_state.value.trail + pt).takeLast(120)
        _state.value = _state.value.copy(
            hasPermission = true,
            hasFix = true,
            latitude = location.latitude,
            longitude = location.longitude,
            bearingDeg = if (location.hasBearing()) location.bearing else _state.value.bearingDeg,
            gpsSpeedKmh = if (location.hasSpeed()) (location.speed * 3.6f).toInt() else 0,
            trail = updatedTrail
        )
    }
}
