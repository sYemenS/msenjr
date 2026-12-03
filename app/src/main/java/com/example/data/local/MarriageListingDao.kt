package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.ListingWithMatchmaker
import com.example.data.model.MarriageListingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MarriageListingDao {
    @Transaction
    @Query("SELECT * FROM marriage_listings WHERE isActive = 1 ORDER BY createdAt DESC")
    fun getAllActiveListingsWithMatchmaker(): Flow<List<ListingWithMatchmaker>>

    @Transaction
    @Query("SELECT * FROM marriage_listings ORDER BY createdAt DESC")
    fun getAllListingsAdminWithMatchmaker(): Flow<List<ListingWithMatchmaker>>

    @Transaction
    @Query("SELECT * FROM marriage_listings WHERE matchmakerId = :matchmakerId ORDER BY createdAt DESC")
    fun getListingsByMatchmaker(matchmakerId: Long): Flow<List<ListingWithMatchmaker>>

    @Transaction
    @Query("SELECT * FROM marriage_listings WHERE id = :id LIMIT 1")
    fun getListingByIdWithMatchmaker(id: Long): Flow<ListingWithMatchmaker?>

    @Query("SELECT COUNT(*) FROM marriage_listings WHERE isActive = 1")
    fun getActiveListingsCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertListing(listing: MarriageListingEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(listings: List<MarriageListingEntity>)

    @Update
    suspend fun updateListing(listing: MarriageListingEntity)

    @Delete
    suspend fun deleteListing(listing: MarriageListingEntity)

    @Query("DELETE FROM marriage_listings WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM marriage_listings WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM marriage_listings WHERE matchmakerId = :matchmakerId")
    suspend fun deleteByMatchmakerId(matchmakerId: Long)

    @Query("DELETE FROM marriage_listings")
    suspend fun deleteAllListings()

    @Query("UPDATE marriage_listings SET isActive = :isActive WHERE id = :id")
    suspend fun toggleActive(id: Long, isActive: Boolean)

    @Query("SELECT * FROM marriage_listings WHERE matchmakerId = :matchmakerId AND isActive = 1")
    suspend fun getActiveListingsByMatchmakerSync(matchmakerId: Long): List<MarriageListingEntity>

    @Transaction
    suspend fun syncBatch(
        toUpsert: List<MarriageListingEntity>,
        toDeleteIds: List<Long> = emptyList()
    ) {
        if (toUpsert.isNotEmpty()) {
            insertAll(toUpsert)
        }
        if (toDeleteIds.isNotEmpty()) {
            toDeleteIds.distinct().chunked(500).forEach { chunk ->
                deleteByIds(chunk)
            }
        }
    }
}
