package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "conversations",
    indices = [
        Index(value = ["visitorUid"]),
        Index(value = ["matchmakerId"]),
        Index(value = ["matchmakerUsername"])
    ]
)
data class ConversationEntity(
    @PrimaryKey
    val id: String, // Format: conv_${visitorUid}_${matchmakerId}
    val visitorUid: String,
    val visitorName: String,
    val visitorEmail: String,
    val matchmakerId: Long,
    val matchmakerUsername: String,
    val matchmakerName: String,
    val listingId: Long? = null,
    val listingTitle: String? = null,
    val lastMessage: String = "",
    val lastMessageAt: Long = System.currentTimeMillis(),
    val unreadByVisitor: Int = 0,
    val unreadByMatchmaker: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "chat_messages",
    indices = [Index(value = ["conversationId"])]
)
data class ChatMessageEntity(
    @PrimaryKey
    val id: String,
    val conversationId: String,
    val senderId: String,
    val senderName: String,
    val senderRole: String, // "visitor" | "matchmaker"
    val receiverId: String = "",
    val text: String,
    val status: String = "sent", // "sent" | "delivered" | "read"
    val createdAt: Long = System.currentTimeMillis()
)
