package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.GeoPhoto
import com.example.domain.model.WatermarkTemplate

@Entity(tableName = "geo_photos")
data class GeoPhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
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
    val templateUsed: String
)

fun GeoPhotoEntity.toDomain(): GeoPhoto = GeoPhoto(
    id = id,
    mediaStoreUri = mediaStoreUri,
    displayName = displayName,
    latitude = latitude,
    longitude = longitude,
    accuracyMeters = accuracyMeters,
    address = address,
    locality = locality,
    customNote = customNote,
    captureTimeMillis = captureTimeMillis,
    gpsTimeMillis = gpsTimeMillis,
    isAddressPending = isAddressPending,
    isMockLocation = isMockLocation,
    isClockMismatch = isClockMismatch,
    widthPx = widthPx,
    heightPx = heightPx,
    fileSizeBytes = fileSizeBytes,
    templateUsed = WatermarkTemplate.fromKey(templateUsed)
)

fun GeoPhoto.toEntity(): GeoPhotoEntity = GeoPhotoEntity(
    id = id,
    mediaStoreUri = mediaStoreUri,
    displayName = displayName,
    latitude = latitude,
    longitude = longitude,
    accuracyMeters = accuracyMeters,
    address = address,
    locality = locality,
    customNote = customNote,
    captureTimeMillis = captureTimeMillis,
    gpsTimeMillis = gpsTimeMillis,
    isAddressPending = isAddressPending,
    isMockLocation = isMockLocation,
    isClockMismatch = isClockMismatch,
    widthPx = widthPx,
    heightPx = heightPx,
    fileSizeBytes = fileSizeBytes,
    templateUsed = templateUsed.storageKey
)
