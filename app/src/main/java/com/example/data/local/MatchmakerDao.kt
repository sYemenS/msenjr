package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.MatchmakerEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MatchmakerDao {
    @Query("SELECT * FROM matchmakers ORDER BY rating DESC, createdAt DESC")
    fun getAllMatchmakers(): Flow<List<MatchmakerEntity>>

    @Query("SELECT * FROM matchmakers WHERE country = :country ORDER BY rating DESC")
    fun getMatchmakersByCountry(country: String): Flow<List<MatchmakerEntity>>

    @Query("SELECT * FROM matchmakers WHERE country = :country AND city = :city ORDER BY rating DESC")
    fun getMatchmakersByCountryAndCity(country: String, city: String): Flow<List<MatchmakerEntity>>

    @Query("SELECT * FROM matchmakers WHERE id = :id LIMIT 1")
    suspend fun getMatchmakerById(id: Long): MatchmakerEntity?

    @Query("SELECT * FROM matchmakers WHERE id = :id LIMIT 1")
    fun observeMatchmakerById(id: Long): Flow<MatchmakerEntity?>

    @Query("SELECT * FROM matchmakers WHERE username = :username LIMIT 1")
    suspend fun getMatchmakerByUsername(username: String): MatchmakerEntity?

    @Query("SELECT COUNT(*) FROM matchmakers")
    fun getMatchmakersCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatchmaker(matchmaker: MatchmakerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(matchmakers: List<MatchmakerEntity>)

    @Update
    suspend fun updateMatchmaker(matchmaker: MatchmakerEntity)

    @Delete
    suspend fun deleteMatchmaker(matchmaker: MatchmakerEntity)

    @Query("DELETE FROM matchmakers WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM matchmakers WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM matchmakers")
    suspend fun deleteAllMatchmakers()

    @Transaction
    suspend fun syncBatch(
        toUpsert: List<MatchmakerEntity>,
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
