package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.MatchmakerReviewEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MatchmakerReviewDao {
    @Query("SELECT * FROM matchmaker_reviews WHERE matchmakerId = :matchmakerId ORDER BY createdAt DESC")
    fun getReviewsForMatchmaker(matchmakerId: Long): Flow<List<MatchmakerReviewEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReview(review: MatchmakerReviewEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(reviews: List<MatchmakerReviewEntity>)

    @Query("DELETE FROM matchmaker_reviews WHERE id = :id")
    suspend fun deleteReviewById(id: Long)

    @Query("SELECT AVG(rating) FROM matchmaker_reviews WHERE matchmakerId = :matchmakerId")
    suspend fun getAverageRating(matchmakerId: Long): Double?
}
