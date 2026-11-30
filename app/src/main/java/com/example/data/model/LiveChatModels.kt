package com.example.data.model

/**
 * Identity representing the active user inside Live Chat and Private Messaging.
 */
data class ActiveChatIdentity(
    val uid: String,
    val displayName: String,
    val role: String, // "member" | "matchmaker" | "admin"
    val avatarUrl: String = "",
    val gender: String = "",
    val country: String = "",
    val isQuickGuest: Boolean = false
)

/**
 * Persisted lightweight identity for users who enter Live Chat via "دخول سريع".
 */
data class QuickChatUser(
    val uid: String,
    val displayName: String
)

/**
 * Represents a message in Supabase `public_chat_messages`.
 */
data class PublicChatMessage(
    val id: String,
    val senderId: String,
    val senderName: String,
    val senderRole: String = "member", // "member" | "matchmaker" | "admin"
    val senderAvatar: String = "",
    val senderGender: String = "",
    val senderCountry: String = "",
    val content: String = "",
    val replyToId: String? = null,
    val replyToSender: String? = null,
    val replyToText: String? = null,
    val createdAtIso: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val isPending: Boolean = false
) {
    val roleBadgeLabel: String
        get() = when (senderRole.lowercase()) {
            "admin", "إدارة" -> "إدارة"
            "matchmaker", "خطابة", "الخطابة" -> "خطابة"
            else -> "عضو"
        }

    val isAdmin: Boolean
        get() = senderRole.equals("admin", ignoreCase = true) || senderRole == "إدارة"

    val isMatchmaker: Boolean
        get() = senderRole.equals("matchmaker", ignoreCase = true) || senderRole == "خطابة"
}

/**
 * Target user data when tapping a message author to view their profile or start a private chat.
 */
data class PrivateChatTarget(
    val userId: String,
    val displayName: String,
    val role: String = "member",
    val avatarUrl: String = "",
    val gender: String = "",
    val country: String = "",
    val sourceMessage: PublicChatMessage? = null
)

/**
 * Validates whether a message contains any disallowed URL or link pattern in Live Chat.
 */
fun containsDisallowedLiveChatLink(rawText: String): Boolean {
    if (rawText.isBlank()) return false
    val lower = rawText.lowercase()
    val blockedTokens = listOf(
        "http://",
        "https://",
        "www.",
        ".com",
        ".net",
        ".org",
        ".io",
        ".me",
        ".sa",
        ".co",
        "wa.me",
        "t.me",
        "youtu.be",
        "bit.ly"
    )
    if (blockedTokens.any { lower.contains(it) }) return true

    // Also catch obfuscated domain links like example.com/path or domain . com
    val urlPattern = Regex(
        pattern = """(?i)(https?://|www\.|wa\.me|t\.me|youtu\.be|bit\.ly|\b[a-z0-9-]+\s*\.\s*(com|net|org|io|me|sa|co)\b)"""
    )
    return urlPattern.containsMatchIn(lower)
}
