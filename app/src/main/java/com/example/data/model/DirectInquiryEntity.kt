package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "direct_inquiries",
    foreignKeys = [
        ForeignKey(
            entity = MatchmakerEntity::class,
            parentColumns = ["id"],
            childColumns = ["matchmakerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["matchmakerId"])]
)
data class DirectInquiryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val matchmakerId: Long, // Matchmaker receiving this request
    val listingId: Long? = null, // Optional listing if responding to a specific listing
    val senderName: String,
    val senderPhone: String,
    val senderGender: String, // "رجل" / "امرأة"
    val senderAge: Int,
    val senderCountry: String,
    val senderCity: String,
    val senderMaritalStatus: String,
    val specificationsRequested: String, // Full matrimonial requirements
    val notes: String = "",
    val status: String = "جديد", // "جديد", "قيد المتابعة", "تم التواصل", "مكتمل"
    val createdAt: Long = System.currentTimeMillis()
)
