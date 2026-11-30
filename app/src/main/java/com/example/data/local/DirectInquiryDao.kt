package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.DirectInquiryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DirectInquiryDao {
    @Query("SELECT * FROM direct_inquiries WHERE matchmakerId = :matchmakerId ORDER BY createdAt DESC")
    fun getInquiriesForMatchmaker(matchmakerId: Long): Flow<List<DirectInquiryEntity>>

    @Query("SELECT * FROM direct_inquiries WHERE id IN (:ids) ORDER BY createdAt DESC")
    fun getInquiriesByIds(ids: List<Long>): Flow<List<DirectInquiryEntity>>

    @Query("SELECT * FROM direct_inquiries ORDER BY createdAt DESC")
    fun getAllInquiriesAdmin(): Flow<List<DirectInquiryEntity>>

    @Query("SELECT COUNT(*) FROM direct_inquiries")
    fun getInquiriesCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInquiry(inquiry: DirectInquiryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(inquiries: List<DirectInquiryEntity>)

    @Update
    suspend fun updateInquiry(inquiry: DirectInquiryEntity)

    @Query("UPDATE direct_inquiries SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Delete
    suspend fun deleteInquiry(inquiry: DirectInquiryEntity)

    @Query("DELETE FROM direct_inquiries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM direct_inquiries")
    suspend fun deleteAllInquiries()
}
