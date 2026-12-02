package com.example.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.example.domain.model.GpsLocationSnapshot
import com.example.domain.model.GpsSignalState
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.math.abs

@Singleton
class LocationRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fusedLocationClient: FusedLocationProviderClient,
    private val geocodingRepository: GeocodingRepository
) {
    companion object {
        private const val MAX_LOCATION_AGE_MS = 60_000L
        private const val MAX_CLOCK_DRIFT_MS = 5 * 60 * 1000L
        private const val GEOCODE_MIN_DISTANCE_M = 25f
        private const val GEOCODE_MIN_INTERVAL_MS = 15_000L
    }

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

    @SuppressLint("MissingPermission")
    fun observeLocationUpdates(
        intervalMs: Long = 2000L,
        refreshTrigger: Flow<Unit>? = null
    ): Flow<GpsSignalState> = callbackFlow {
        if (!hasLocationPermission()) {
            trySend(GpsSignalState.PermissionDenied)
            close()
            return@callbackFlow
        }

        trySend(GpsSignalState.Searching)

        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMs)
            .setMinUpdateIntervalMillis(1000L)
            .setMaxUpdateDelayMillis(intervalMs + 500L)
            .setWaitForAccurateLocation(false)
            .build()

        // Verify device GPS / location settings
        val settingsRequest = LocationSettingsRequest.Builder()
            .addLocationRequest(locationRequest)
            .setAlwaysShow(true)
            .build()

        runCatching {
            LocationServices.getSettingsClient(context)
                .checkLocationSettings(settingsRequest)
                .addOnFailureListener { exception ->
                    if (exception is ResolvableApiException) {
                        trySend(GpsSignalState.GpsDisabled(exception))
                    }
                }
        }

        var lastGeocodedLocation: Location? = null
        var lastGeocodeTimeMs = 0L
        var cachedAddress = ""
        var cachedLocality = ""
        var cachedPending = true

        suspend fun processLocation(location: Location, forceGeocode: Boolean = false) {
            if (isLocationStale(location)) {
                return
            }

            val nowWall = System.currentTimeMillis()
            val movedMeters = lastGeocodedLocation?.distanceTo(location) ?: Float.MAX_VALUE
            val shouldGeocode = forceGeocode ||
                lastGeocodedLocation == null ||
                movedMeters >= GEOCODE_MIN_DISTANCE_M ||
                (nowWall - lastGeocodeTimeMs) >= GEOCODE_MIN_INTERVAL_MS ||
                (cachedPending && geocodingRepository.isNetworkAvailable())

            if (shouldGeocode) {
                val geo = geocodingRepository.reverseGeocode(location.latitude, location.longitude)
                cachedAddress = geo.addressLine
                cachedLocality = geo.locality
                cachedPending = geo.isPending
                lastGeocodedLocation = location
                lastGeocodeTimeMs = nowWall
            }

            trySend(
                GpsSignalState.Ready(
                    buildSnapshot(
                        location = location,
                        addressLine = cachedAddress,
                        locality = cachedLocality,
                        isAddressPending = cachedPending
                    )
                )
            )
        }

        // Check lastLocation ONLY if fresh (<= 60s old)
        runCatching {
            fusedLocationClient.lastLocation.addOnSuccessListener { cached ->
                if (cached != null && !isLocationStale(cached)) {
                    launch { processLocation(cached) }
                }
            }
        }

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val latest = result.lastLocation ?: return
                launch { processLocation(latest) }
            }
        }

        runCatching {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                callback,
                Looper.getMainLooper()
            )
        }

        val refreshJob = refreshTrigger?.let { trigger ->
            launch {
                trigger.collect {
                    val fresh = fetchCurrentLocationOnce()
                    if (fresh != null) {
                        processLocation(fresh, forceGeocode = true)
                    } else {
                        lastGeocodedLocation?.let { processLocation(it, forceGeocode = true) }
                    }
                }
            }
        }

        awaitClose {
            refreshJob?.cancel()
            fusedLocationClient.removeLocationUpdates(callback)
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocationOnce(): Location? {
        if (!hasLocationPermission()) return null
        return suspendCancellableCoroutine { cont ->
            val cts = CancellationTokenSource()
            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                .addOnSuccessListener { loc ->
                    if (cont.isActive) {
                        cont.resume(loc?.takeIf { !isLocationStale(it) })
                    }
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
            cont.invokeOnCancellation { cts.cancel() }
        }
    }

    fun isLocationStale(location: Location): Boolean {
        val elapsedAgeMs = (SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos) / 1_000_000L
        return elapsedAgeMs > MAX_LOCATION_AGE_MS
    }

    fun buildSnapshot(
        location: Location,
        addressLine: String,
        locality: String,
        isAddressPending: Boolean
    ): GpsLocationSnapshot {
        val systemNow = System.currentTimeMillis()
        val gpsTime = location.time
        val drift = abs(systemNow - gpsTime)
        val isMock = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            location.isMock
        } else {
            @Suppress("DEPRECATION")
            location.isFromMockProvider
        }
        return GpsLocationSnapshot(
            latitude = location.latitude,
            longitude = location.longitude,
            altitudeMeters = if (location.hasAltitude()) location.altitude else null,
            accuracyMeters = location.accuracy,
            provider = location.provider ?: "fused",
            captureUtcMillis = systemNow,
            gpsSatelliteUtcMillis = gpsTime,
            isMockLocation = isMock,
            isClockMismatch = gpsTime > 0L && drift > MAX_CLOCK_DRIFT_MS,
            clockDriftMillis = drift,
            addressLine = addressLine,
            locality = locality,
            isAddressPending = isAddressPending,
            isStale = isLocationStale(location)
        )
    }
}
