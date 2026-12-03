package com.example.ui.screens.messages

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Scale
import com.example.data.model.ChatMessageCodec
import com.example.data.model.ChatMessageEntity
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.InputBackground
import com.example.ui.theme.ModernPurple
import com.example.ui.theme.ModernPurpleDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@Composable
fun ChatMessageBubble(
    message: ChatMessageEntity,
    isMine: Boolean,
    isFirstInCluster: Boolean = true,
    onImageClick: (ChatImagePreviewData) -> Unit,
    modifier: Modifier = Modifier
) {
    val (decodedText, decodedImageUrl) = remember(message.text, message.imageUrl) {
        ChatMessageCodec.decode(message.text, message.imageUrl)
    }
    val hasImage = decodedImageUrl.isNotBlank()
    val hasText = decodedText.isNotBlank()
    val timeText = remember(message.createdAt) { formatMessageTime(message.createdAt) }
    val context = LocalContext.current

    // In Arabic RTL layout: Start = right side (my outgoing messages), End = left side (incoming messages)
    val bubbleShape = if (isMine) {
        RoundedCornerShape(
            topStart = if (isFirstInCluster) 4.dp else 18.dp,
            topEnd = 18.dp,
            bottomStart = 18.dp,
            bottomEnd = 18.dp
        )
    } else {
        RoundedCornerShape(
            topStart = 18.dp,
            topEnd = if (isFirstInCluster) 4.dp else 18.dp,
            bottomStart = 18.dp,
            bottomEnd = 18.dp
        )
    }

    val bubbleContainerColor = if (isMine) ModernPurple else CardSurface
    val bubbleBorder = if (isMine) {
        BorderStroke(1.dp, ModernPurpleDark.copy(alpha = 0.65f))
    } else {
        BorderStroke(1.dp, CardBorder)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_message_bubble_${message.id}"),
        horizontalArrangement = if (isMine) Arrangement.Start else Arrangement.End
    ) {
        Surface(
            shape = bubbleShape,
            color = bubbleContainerColor,
            border = bubbleBorder,
            shadowElevation = if (isMine) 2.dp else 1.dp,
            modifier = Modifier.widthIn(min = 84.dp, max = 304.dp)
        ) {
            Column(
                modifier = Modifier.padding(
                    start = if (hasImage) 5.dp else 13.dp,
                    end = if (hasImage) 5.dp else 13.dp,
                    top = if (hasImage) 5.dp else 9.dp,
                    bottom = if (hasImage && !hasText) 5.dp else 8.dp
                )
            ) {
                // Sender label on incoming first bubble in cluster
                if (!isMine && isFirstInCluster && message.senderName.isNotBlank()) {
                    Text(
                        text = message.senderName,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = ModernPurple,
                        modifier = Modifier.padding(
                            start = if (hasImage) 8.dp else 0.dp,
                            end = if (hasImage) 8.dp else 0.dp,
                            top = if (hasImage) 4.dp else 0.dp,
                            bottom = 4.dp
                        )
                    )
                }

                // Image attachment with tap-to-zoom full screen
                if (hasImage) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isMine) ModernPurpleDark.copy(alpha = 0.3f) else InputBackground)
                            .clickable {
                                onImageClick(
                                    ChatImagePreviewData(
                                        imageUrl = decodedImageUrl,
                                        senderName = if (isMine) "أنت" else message.senderName,
                                        timestampText = timeText,
                                        caption = decodedText
                                    )
                                )
                            }
                            .testTag("chat_photo_${message.id}")
                    ) {
                        val chatThumbRequest = remember(decodedImageUrl, context) {
                            ImageRequest.Builder(context)
                                .data(decodedImageUrl)
                                .crossfade(true)
                                .size(640)
                                .scale(Scale.FILL)
                                .precision(Precision.INEXACT)
                                .memoryCachePolicy(CachePolicy.ENABLED)
                                .diskCachePolicy(CachePolicy.ENABLED)
                                .build()
                        }
                        SubcomposeAsyncImage(
                            model = chatThumbRequest,
                            contentDescription = "صورة مرسلة في المحادثة",
                            contentScale = ContentScale.Crop,
                            loading = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(4f / 3f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = if (isMine) Color.White else ModernPurple,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            },
                            error = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(4f / 3f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BrokenImage,
                                        contentDescription = "تعذر تحميل الصورة",
                                        tint = if (isMine) Color.White.copy(alpha = 0.7f) else TextMuted,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                        )

                        // Floating timestamp & read receipt pill overlay for photo-only bubbles
                        if (!hasText) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f))
                                        )
                                    )
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.align(Alignment.CenterEnd),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = timeText,
                                        fontSize = 10.5.sp,
                                        color = Color.White,
                                        fontWeight = FontWeight.Medium
                                    )
                                    if (isMine) {
                                        MessageReceiptIcon(
                                            status = message.status,
                                            isOnDarkBubble = true
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Message text or photo caption
                if (hasText) {
                    if (hasImage) {
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    Text(
                        text = decodedText,
                        fontSize = 14.5.sp,
                        lineHeight = 21.sp,
                        color = if (isMine) Color.White else TextPrimary,
                        modifier = Modifier.padding(horizontal = if (hasImage) 7.dp else 0.dp)
                    )
                }

                // Meta row (timestamp + read ticks) for text or captioned-photo bubbles
                if (hasText || !hasImage) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .align(Alignment.End)
                            .padding(horizontal = if (hasImage) 7.dp else 0.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = timeText,
                            fontSize = 10.5.sp,
                            color = if (isMine) Color.White.copy(alpha = 0.8f) else TextMuted
                        )
                        if (isMine) {
                            MessageReceiptIcon(
                                status = message.status,
                                isOnDarkBubble = true
                            )
                        }
                    }
                }
            }
        }
    }
}
