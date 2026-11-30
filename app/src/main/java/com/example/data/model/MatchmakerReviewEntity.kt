package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "matchmaker_reviews",
    indices = [Index(value = ["matchmakerId"])]
)
data class MatchmakerReviewEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val matchmakerId: Long,
    val reviewerName: String,
    val reviewerRole: String, // e.g., "عريس تم توفيقه", "عروس تم توفيقها", "ولي أمر", "استشارة زواج"
    val rating: Int, // 1 to 5
    val comment: String,
    val isVerified: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
