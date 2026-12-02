package com.example.domain.model

import com.google.android.gms.common.api.ResolvableApiException

enum class AccuracyTier {
    HIGH,       // < 15m
    MODERATE,   // 15m - 40m
    WEAK,       // > 40m
    UNKNOWN
}

data class GpsLocationSnapshot(
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double?,
    val accuracyMeters: Float,
    val provider: String,
    val captureUtcMillis: Long,
    val gpsSatelliteUtcMillis: Long,
    val isMockLocation: Boolean,
    val isClockMismatch: Boolean,
    val clockDriftMillis: Long,
    val addressLine: String,
    val locality: String,
    val isAddressPending: Boolean,
    val isStale: Boolean
) {
    val accuracyTier: AccuracyTier
        get() = when {
            accuracyMeters <= 0f -> AccuracyTier.UNKNOWN
            accuracyMeters < 15f -> AccuracyTier.HIGH
            accuracyMeters <= 40f -> AccuracyTier.MODERATE
            else -> AccuracyTier.WEAK
        }
}

sealed interface GpsSignalState {
    data object Searching : GpsSignalState
    data object PermissionDenied : GpsSignalState
    data class GpsDisabled(val resolvableException: ResolvableApiException? = null) : GpsSignalState
    data class Ready(val snapshot: GpsLocationSnapshot) : GpsSignalState
}
