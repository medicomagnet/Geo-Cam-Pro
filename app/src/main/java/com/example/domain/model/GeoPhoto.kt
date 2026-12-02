package com.example.domain.model

data class GeoPhoto(
    val id: Long,
    val mediaStoreUri: String,
    val displayName: String,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val address: String,
    val locality: String,
    val customNote: String,
    val captureTimeMillis: Long,
    val gpsTimeMillis: Long,
    val isAddressPending: Boolean,
    val isMockLocation: Boolean,
    val isClockMismatch: Boolean,
    val widthPx: Int,
    val heightPx: Int,
    val fileSizeBytes: Long,
    val templateUsed: WatermarkTemplate
)
