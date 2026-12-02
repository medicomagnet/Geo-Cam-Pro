package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.GeoPhotoDao
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.location.GeocodingRepository
import com.example.domain.model.GeoPhoto
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GeoPhotoRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: GeoPhotoDao,
    private val geocodingRepository: GeocodingRepository
) {
    private val istZone: ZoneId = ZoneId.of("Asia/Kolkata")

    fun observeAllPhotos(): Flow<List<GeoPhoto>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeTodayCount(): Flow<Int> {
        val (start, end) = todayRangeMillis()
        return dao.observeCountInRange(start, end)
    }

    fun observeTodayRecent(limit: Int = 3): Flow<List<GeoPhoto>> {
        val (start, end) = todayRangeMillis()
        return dao.observeRecentInRange(start, end, limit).map { list -> list.map { it.toDomain() } }
    }

    fun observePendingAddressCount(): Flow<Int> = dao.observePendingAddressCount()

    fun observePhotoById(id: Long): Flow<GeoPhoto?> =
        dao.observeById(id).map { it?.toDomain() }

    suspend fun getPhotoById(id: Long): GeoPhoto? = dao.getById(id)?.toDomain()

    suspend fun insertPhoto(photo: GeoPhoto): Long = dao.insert(photo.toEntity())

    suspend fun deletePhoto(photo: GeoPhoto) {
        withContext(Dispatchers.IO) {
            try {
                context.contentResolver.delete(Uri.parse(photo.mediaStoreUri), null, null)
            } catch (_: SecurityException) {
                // Ignore if already deleted by user outside app
            } catch (_: Exception) {
                // Ignore MediaStore deletion errors and remove local index
            }
            dao.deleteById(photo.id)
        }
    }

    suspend fun deletePhotos(photos: List<GeoPhoto>) {
        if (photos.isEmpty()) return
        withContext(Dispatchers.IO) {
            photos.forEach { photo ->
                try {
                    context.contentResolver.delete(Uri.parse(photo.mediaStoreUri), null, null)
                } catch (_: Exception) {
                }
            }
            dao.deleteByIds(photos.map { it.id })
        }
    }

    suspend fun resolvePendingAddresses(): Int = withContext(Dispatchers.IO) {
        if (!geocodingRepository.isNetworkAvailable()) return@withContext 0
        val pending = dao.getPendingAddressPhotos()
        var resolvedCount = 0
        for (entity in pending) {
            val result = geocodingRepository.reverseGeocode(entity.latitude, entity.longitude)
            if (!result.isPending && result.addressLine.isNotBlank()) {
                dao.updateResolvedAddress(entity.id, result.addressLine, result.locality)
                resolvedCount++
            }
        }
        resolvedCount
    }

    private fun todayRangeMillis(): Pair<Long, Long> {
        val today = LocalDate.now(istZone)
        val start = today.atStartOfDay(istZone).toInstant().toEpochMilli()
        val end = today.plusDays(1).atStartOfDay(istZone).toInstant().toEpochMilli() - 1L
        return start to end
    }

    fun getIstLocalDate(epochMillis: Long): LocalDate =
        Instant.ofEpochMilli(epochMillis).atZone(istZone).toLocalDate()
}
