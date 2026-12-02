package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GeoPhotoDao {

    @Query("SELECT * FROM geo_photos ORDER BY captureTimeMillis DESC")
    fun observeAll(): Flow<List<GeoPhotoEntity>>

    @Query(
        """
        SELECT * FROM geo_photos
        WHERE captureTimeMillis >= :startMillis AND captureTimeMillis <= :endMillis
        ORDER BY captureTimeMillis DESC
        """
    )
    fun observeInDateRange(startMillis: Long, endMillis: Long): Flow<List<GeoPhotoEntity>>

    @Query(
        """
        SELECT COUNT(*) FROM geo_photos
        WHERE captureTimeMillis >= :dayStartMillis AND captureTimeMillis <= :dayEndMillis
        """
    )
    fun observeCountInRange(dayStartMillis: Long, dayEndMillis: Long): Flow<Int>

    @Query(
        """
        SELECT * FROM geo_photos
        WHERE captureTimeMillis >= :dayStartMillis AND captureTimeMillis <= :dayEndMillis
        ORDER BY captureTimeMillis DESC
        LIMIT :limit
        """
    )
    fun observeRecentInRange(
        dayStartMillis: Long,
        dayEndMillis: Long,
        limit: Int = 3
    ): Flow<List<GeoPhotoEntity>>

    @Query("SELECT * FROM geo_photos WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<GeoPhotoEntity?>

    @Query("SELECT * FROM geo_photos WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): GeoPhotoEntity?

    @Query("SELECT * FROM geo_photos WHERE isAddressPending = 1 ORDER BY captureTimeMillis DESC")
    suspend fun getPendingAddressPhotos(): List<GeoPhotoEntity>

    @Query("SELECT COUNT(*) FROM geo_photos WHERE isAddressPending = 1")
    fun observePendingAddressCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(photo: GeoPhotoEntity): Long

    @Query(
        """
        UPDATE geo_photos
        SET address = :address, locality = :locality, isAddressPending = 0
        WHERE id = :id
        """
    )
    suspend fun updateResolvedAddress(id: Long, address: String, locality: String)

    @Query("DELETE FROM geo_photos WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM geo_photos WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)
}
