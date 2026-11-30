package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "matchmakers",
    indices = [Index(value = ["username"], unique = true)]
)
data class MatchmakerEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val username: String, // Unique username created strictly by Admin
    val password: String, // Password assigned strictly by Admin
    val fullName: String, // e.g., أم فهد، أم خالد
    val country: String, // e.g., السعودية، الإمارات، الكويت
    val city: String, // e.g., الرياض، دبي، العاصمة
    val phone: String, // e.g., +966501234567
    val whatsapp: String, // e.g., +966501234567
    val bio: String, // Description & experience
    val isVerified: Boolean = true, // Approved by administration
    val consultationFee: String = "سعي ميسر عند التوفيق بالحلال",
    val rating: Double = 4.9,
    val totalSuccessMatches: Int = 12,
    val avatarUrl: String = "", // Profile photo (Base64 data URI or URL)
    val createdAt: Long = System.currentTimeMillis()
)
