package com.example.ui.screens.messages

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.MatchmakerAvatar
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ModernPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

val ChatReadReceiptBlue = Color(0xFF53BDEB)
val ChatCanvasBackground = Color(0xFFF1EFF8)
val ChatOnlineGreen = Color(0xFF10B981)

@Composable
fun ChatUserAvatar(
    name: String,
    avatarUrl: String = "",
    size: Dp = 48.dp,
    fontSize: TextUnit = 16.sp,
    showVerifiedBadge: Boolean = false,
    showOnlineDot: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (avatarUrl.isNotBlank()) {
            MatchmakerAvatar(
                fullName = name,
                avatarUrl = avatarUrl,
                size = size,
                fontSize = fontSize
            )
        } else {
            val bgColor = avatarColorForName(name)
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(bgColor.copy(alpha = 0.14f))
                    .border(1.4.dp, bgColor.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = chatInitials(name),
                    color = bgColor,
                    fontSize = fontSize,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        if (showOnlineDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(CardSurface)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(ChatOnlineGreen)
            )
        } else if (showVerifiedBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(17.dp)
                    .clip(CircleShape)
                    .background(CardSurface)
                    .padding(1.5.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = "حساب موثّق",
                    tint = ModernPurple,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
fun UnreadCountBadge(
    count: Int,
    containerColor: Color = ModernPurple,
    modifier: Modifier = Modifier
) {
    if (count <= 0) return
    val label = if (count > 99) "99+" else count.toString()
    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor,
        modifier = modifier
            .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = label,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
fun TypingDotsIndicator(
    dotColor: Color = ModernPurple,
    dotSize: Dp = 6.5.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "typing_dots_transition")
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(3) { index ->
            val progress by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 520),
                    repeatMode = RepeatMode.Reverse,
                    initialStartOffset = StartOffset(index * 160)
                ),
                label = "typing_dot_$index"
            )
            Box(
                modifier = Modifier
                    .offset(y = (-3.5f * progress).dp)
                    .alpha(0.35f + 0.65f * progress)
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
    }
}

@Composable
fun TypingIndicatorBubble(
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_typing_indicator"),
        horizontalArrangement = Arrangement.End
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 4.dp,
                bottomStart = 18.dp,
                bottomEnd = 18.dp
            ),
            color = CardSurface,
            border = BorderStroke(1.dp, CardBorder),
            shadowElevation = 1.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TypingDotsIndicator(dotColor = ModernPurple)
                Text(
                    text = "يكتب الآن...",
                    fontSize = 11.5.sp,
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun DaySeparatorChip(
    label: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = CardSurface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, CardBorder.copy(alpha = 0.85f)),
            shadowElevation = 1.dp
        ) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun MessageReceiptIcon(
    status: String,
    isOnDarkBubble: Boolean = true,
    modifier: Modifier = Modifier
) {
    val defaultTint = if (isOnDarkBubble) Color.White.copy(alpha = 0.82f) else TextMuted
    when (status) {
        "sending" -> Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = "جاري الإرسال",
            tint = defaultTint,
            modifier = modifier.size(14.dp)
        )
        "sent" -> Icon(
            imageVector = Icons.Rounded.Done,
            contentDescription = "تم الإرسال",
            tint = defaultTint,
            modifier = modifier.size(15.dp)
        )
        "delivered" -> Icon(
            imageVector = Icons.Rounded.DoneAll,
            contentDescription = "تم التسليم",
            tint = defaultTint,
            modifier = modifier.size(15.dp)
        )
        "read" -> Icon(
            imageVector = Icons.Rounded.DoneAll,
            contentDescription = "تمت القراءة",
            tint = ChatReadReceiptBlue,
            modifier = modifier.size(15.dp)
        )
        else -> Icon(
            imageVector = Icons.Rounded.Done,
            contentDescription = "تم الإرسال",
            tint = defaultTint,
            modifier = modifier.size(15.dp)
        )
    }
}
