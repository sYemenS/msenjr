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
    val id: String, // Format: conv_${visitorUid}_${matchmakerId} or unified ${min}_${max}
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
    val senderRole: String, // "visitor" | "matchmaker" | "member" | "admin"
    val receiverId: String = "",
    val text: String,
    val imageUrl: String = "",
    val status: String = "sent", // "sending" | "sent" | "delivered" | "read"
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Shared codec for image messages so photo URLs survive even when a remote
 * table does not expose a dedicated `image_url` column.
 */
object ChatMessageCodec {
    const val IMAGE_PREFIX = "__img__:"
    const val PHOTO_PREVIEW_LABEL = "📷 صورة"

    fun encodeFallbackText(imageUrl: String, caption: String): String {
        val cleanUrl = imageUrl.trim()
        val cleanCaption = caption.trim()
        if (cleanUrl.isBlank()) return cleanCaption
        return if (cleanCaption.isBlank()) {
            "$IMAGE_PREFIX$cleanUrl"
        } else {
            "$IMAGE_PREFIX$cleanUrl\n$cleanCaption"
        }
    }

    fun decode(rawText: String, rawImageUrl: String): Pair<String, String> {
        val trimmedUrl = rawImageUrl.trim()
        val trimmedText = rawText.trim()
        if (trimmedText.startsWith(IMAGE_PREFIX)) {
            val newlineIdx = trimmedText.indexOf('\n')
            val embeddedUrl = if (newlineIdx >= 0) {
                trimmedText.substring(IMAGE_PREFIX.length, newlineIdx).trim()
            } else {
                trimmedText.substring(IMAGE_PREFIX.length).trim()
            }
            val caption = if (newlineIdx >= 0) {
                trimmedText.substring(newlineIdx + 1).trim()
            } else {
                ""
            }
            val finalUrl = trimmedUrl.ifBlank { embeddedUrl }
            return caption to finalUrl
        }
        return trimmedText to trimmedUrl
    }

    fun conversationPreview(text: String, imageUrl: String = ""): String {
        val (cleanText, cleanImage) = decode(text, imageUrl)
        return when {
            cleanImage.isNotBlank() && cleanText.isNotBlank() -> "$PHOTO_PREVIEW_LABEL $cleanText"
            cleanImage.isNotBlank() -> PHOTO_PREVIEW_LABEL
            else -> cleanText
        }
    }
}
