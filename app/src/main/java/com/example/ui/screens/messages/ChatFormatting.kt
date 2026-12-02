package com.example.ui.screens.messages

import androidx.compose.ui.graphics.Color
import com.example.data.model.ChatMessageCodec
import com.example.data.model.ChatMessageEntity
import com.example.data.model.ConversationEntity
import com.example.data.model.MatchmakerEntity
import com.example.data.model.UserRole
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

data class ChatDayGroup(
    val dayKey: String,
    val dayLabel: String,
    val messages: List<ChatMessageEntity>
)

data class ConversationDisplayInfo(
    val title: String,
    val subtitle: String,
    val avatarUrl: String,
    val isPeerChat: Boolean,
    val isVerifiedMatchmaker: Boolean,
    val matchmakerIdForProfile: Long?
)

private val ArabicLocale = Locale("ar")

private val AvatarPalette = listOf(
    Color(0xFF6C2BD9), // Royal Purple
    Color(0xFF0D9488), // Teal
    Color(0xFF2563EB), // Cobalt Blue
    Color(0xFFD97706), // Warm Amber
    Color(0xFFDB2777), // Rose
    Color(0xFF059669), // Emerald
    Color(0xFF4F46E5), // Indigo
    Color(0xFF9333EA)  // Violet
)

fun avatarColorForName(name: String): Color {
    val clean = name.trim()
    if (clean.isEmpty()) return AvatarPalette[0]
    val idx = abs(clean.hashCode()) % AvatarPalette.size
    return AvatarPalette[idx]
}

fun chatInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "ع"
        parts.size == 1 -> parts[0].take(2)
        else -> "${parts[0].first()}${parts[1].first()}"
    }
}

fun formatMessageTime(epochMillis: Long): String {
    if (epochMillis <= 0L) return ""
    val sdf = SimpleDateFormat("hh:mm a", ArabicLocale)
    return sdf.format(Date(epochMillis))
}

fun formatConversationListTime(epochMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    if (epochMillis <= 0L) return ""
    val target = Calendar.getInstance().apply { timeInMillis = epochMillis }
    val now = Calendar.getInstance().apply { timeInMillis = nowMillis }

    if (isSameDay(target, now)) {
        return SimpleDateFormat("hh:mm a", ArabicLocale).format(Date(epochMillis))
    }

    val yesterday = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
    if (isSameDay(target, yesterday)) {
        return "أمس"
    }

    val diffDays = ((nowMillis - epochMillis) / (24L * 60L * 60L * 1000L)).toInt()
    if (diffDays in 2..6) {
        return SimpleDateFormat("EEEE", ArabicLocale).format(Date(epochMillis))
    }

    return SimpleDateFormat("dd/MM/yyyy", ArabicLocale).format(Date(epochMillis))
}

fun arabicDayLabel(epochMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    val target = Calendar.getInstance().apply { timeInMillis = epochMillis }
    val now = Calendar.getInstance().apply { timeInMillis = nowMillis }
    if (isSameDay(target, now)) return "اليوم"

    val yesterday = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
    if (isSameDay(target, yesterday)) return "أمس"

    return if (target.get(Calendar.YEAR) == now.get(Calendar.YEAR)) {
        SimpleDateFormat("d MMMM", ArabicLocale).format(Date(epochMillis))
    } else {
        SimpleDateFormat("d MMMM yyyy", ArabicLocale).format(Date(epochMillis))
    }
}

fun groupMessagesByDay(messages: List<ChatMessageEntity>): List<ChatDayGroup> {
    if (messages.isEmpty()) return emptyList()
    val now = System.currentTimeMillis()
    val cal = Calendar.getInstance()
    val grouped = LinkedHashMap<String, MutableList<ChatMessageEntity>>()
    val labels = HashMap<String, String>()

    for (msg in messages) {
        cal.timeInMillis = msg.createdAt
        val key = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
        val list = grouped.getOrPut(key) { mutableListOf() }
        list.add(msg)
        if (!labels.containsKey(key)) {
            labels[key] = arabicDayLabel(msg.createdAt, now)
        }
    }

    return grouped.map { (key, list) ->
        ChatDayGroup(
            dayKey = key,
            dayLabel = labels[key] ?: "",
            messages = list
        )
    }
}

fun formatConversationPreview(lastMessage: String): String {
    val decoded = ChatMessageCodec.conversationPreview(lastMessage)
    return decoded.ifBlank { "اضغط لبدء المحادثة..." }
}

fun resolveConversationDisplay(
    conversation: ConversationEntity,
    sessionRole: UserRole,
    myUid: String,
    matchmaker: MatchmakerEntity?
): ConversationDisplayInfo {
    val isPeerChat = conversation.matchmakerId == 0L
    val iAmFirstParticipant = myUid.isNotBlank() && conversation.visitorUid == myUid

    val title = when {
        isPeerChat -> {
            if (iAmFirstParticipant) {
                conversation.matchmakerName.ifBlank { "عضو" }
            } else {
                conversation.visitorName.ifBlank { "عضو" }
            }
        }
        sessionRole == UserRole.VISITOR -> {
            matchmaker?.fullName ?: conversation.matchmakerName.ifBlank { "الخطّابة المعتمدة" }
        }
        sessionRole == UserRole.MATCHMAKER -> {
            conversation.visitorName.ifBlank { "عضو باحث عن زواج" }
        }
        else -> "${conversation.visitorName} ⇄ ${conversation.matchmakerName}"
    }

    val subtitle = when {
        isPeerChat -> "دردشة خاصة مباشرة"
        sessionRole == UserRole.VISITOR -> {
            val city = matchmaker?.city?.takeIf { it.isNotBlank() }
            if (city != null) "خطّابة معتمدة • $city" else "خطّابة معتمدة"
        }
        else -> conversation.visitorEmail.ifBlank { "عضو مسجّل في التطبيق" }
    }

    val showMatchmakerPhoto = !isPeerChat && sessionRole == UserRole.VISITOR
    val avatarUrl = if (showMatchmakerPhoto) matchmaker?.avatarUrl.orEmpty() else ""
    val profileId = if (!isPeerChat && sessionRole == UserRole.VISITOR && conversation.matchmakerId > 0L) {
        conversation.matchmakerId
    } else {
        null
    }

    return ConversationDisplayInfo(
        title = title,
        subtitle = subtitle,
        avatarUrl = avatarUrl,
        isPeerChat = isPeerChat,
        isVerifiedMatchmaker = !isPeerChat,
        matchmakerIdForProfile = profileId
    )
}

private fun isSameDay(a: Calendar, b: Calendar): Boolean {
    return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
        a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
}
