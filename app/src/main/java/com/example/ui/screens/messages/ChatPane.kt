package com.example.ui.screens.messages

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ActiveChatIdentity
import com.example.data.model.ChatMessageEntity
import com.example.data.model.ConversationEntity
import com.example.data.model.MatchmakerEntity
import com.example.data.model.UserRole
import com.example.data.model.UserSession
import com.example.ui.components.ReportContentDialog
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DividerLight
import com.example.ui.theme.ModernPurple
import com.example.ui.theme.PastelPrimaryBg
import com.example.ui.theme.PastelPrimaryBorder
import com.example.ui.theme.PastelPrimaryText
import com.example.ui.theme.PastelVerifyBg
import com.example.ui.theme.PastelVerifyBorder
import com.example.ui.theme.PastelVerifyText
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun ChatPane(
    conversation: ConversationEntity?,
    messages: List<ChatMessageEntity>,
    session: UserSession,
    activeIdentity: ActiveChatIdentity?,
    matchmaker: MatchmakerEntity?,
    isOtherTyping: Boolean,
    isUploadingImage: Boolean,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onTypingChanged: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onSendImage: (Uri, String) -> Unit,
    onOpenMatchmakerProfile: (Long) -> Unit,
    onReportPartner: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val convId = conversation?.id.orEmpty()
    var messageInput by rememberSaveable(convId) { mutableStateOf("") }
    var activePreviewImage by remember { mutableStateOf<ChatImagePreviewData?>(null) }
    var showReportDialog by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val myUid = activeIdentity?.uid.orEmpty()
    val mySenderRole = if (session.role == UserRole.VISITOR) "visitor" else "matchmaker"

    val display = remember(conversation, session.role, myUid, matchmaker) {
        conversation?.let {
            resolveConversationDisplay(it, session.role, myUid, matchmaker)
        } ?: ConversationDisplayInfo(
            title = "المحادثة",
            subtitle = "دردشة خاصة مباشرة",
            avatarUrl = "",
            isPeerChat = true,
            isVerifiedMatchmaker = false,
            matchmakerIdForProfile = null
        )
    }

    val dayGroups = remember(messages) { groupMessagesByDay(messages) }

    // Count total items in LazyColumn for smooth scrolling to bottom
    val totalLazyItems = remember(dayGroups, isOtherTyping) {
        val base = 1 // Privacy header
        val content = if (dayGroups.isEmpty()) {
            1 // Empty prompt card
        } else {
            dayGroups.sumOf { 1 + it.messages.size }
        }
        val typingSlot = if (isOtherTyping) 1 else 0
        base + content + typingSlot
    }

    val showScrollToBottom by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 4 && lastVisible < total - 3
        }
    }

    // Scroll to bottom when switching conversations, receiving new messages, or when typing starts
    LaunchedEffect(convId, messages.size, isOtherTyping) {
        if (totalLazyItems > 0 && !showScrollToBottom) {
            listState.animateScrollToItem(totalLazyItems - 1)
        }
    }

    LaunchedEffect(convId) {
        if (totalLazyItems > 0) {
            listState.scrollToItem(totalLazyItems - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ChatCanvasBackground)
            .imePadding()
            .testTag("active_chat_room")
    ) {
        // Top Header Bar
        Surface(
            color = CardSurface,
            shadowElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showBackButton) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("chat_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "العودة لقائمة المحادثات",
                                tint = TextPrimary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .let { base ->
                                val profileId = display.matchmakerIdForProfile
                                if (profileId != null) {
                                    base.clickable { onOpenMatchmakerProfile(profileId) }
                                } else {
                                    base
                                }
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ChatUserAvatar(
                            name = display.title,
                            avatarUrl = display.avatarUrl,
                            size = 44.dp,
                            fontSize = 15.sp,
                            showVerifiedBadge = display.isVerifiedMatchmaker
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = display.title,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (display.isVerifiedMatchmaker) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = "خطّابة معتمدة",
                                        tint = ModernPurple,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            AnimatedContent(
                                targetState = isOtherTyping,
                                label = "header_typing_subtitle"
                            ) { typing ->
                                if (typing) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        TypingDotsIndicator(dotColor = ModernPurple, dotSize = 5.dp)
                                        Text(
                                            text = "يكتب الآن...",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ModernPurple,
                                            maxLines = 1
                                        )
                                    }
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(ChatOnlineGreen)
                                        )
                                        Text(
                                            text = display.subtitle,
                                            fontSize = 12.sp,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val matchmakerId = display.matchmakerIdForProfile
                    if (matchmakerId != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = PastelPrimaryBg,
                            border = BorderStroke(1.dp, PastelPrimaryBorder),
                            modifier = Modifier
                                .clickable { onOpenMatchmakerProfile(matchmakerId) }
                                .testTag("chat_open_matchmaker_profile_btn")
                        ) {
                            Text(
                                text = "ملف الخطّابة",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = PastelPrimaryText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }

                    if (conversation != null) {
                        IconButton(
                            onClick = { showReportDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("chat_report_partner_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Flag,
                                contentDescription = "الإبلاغ عن المحادثة",
                                tint = TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Pinned listing reference bar if conversation started from a listing
                if (!conversation?.listingTitle.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(PastelPrimaryBg.copy(alpha = 0.5f))
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkBorder,
                            contentDescription = null,
                            tint = ModernPurple,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "بخصوص العرض: ${conversation?.listingTitle}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PastelPrimaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                HorizontalDivider(color = DividerLight, thickness = 1.dp)
            }
        }

        // Messages List Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("chat_messages_list"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Privacy notice chip
                item(key = "privacy_notice") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PastelVerifyBg.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, PastelVerifyBorder.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = PastelVerifyText,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = "محادثة خاصة ومباشرة بينكما، وتصل الرسائل والصور فوراً.",
                                fontSize = 11.5.sp,
                                color = PastelVerifyText,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                if (dayGroups.isEmpty()) {
                    item(key = "empty_thread_card") {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = CardSurface),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp, horizontal = 8.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "ابدأ المحادثة مع ${display.title}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "اكتب رسالتك بالأسفل أو اختر عبارة جاهزة أو أرسل صورة للبدء فوراً.",
                                    fontSize = 12.5.sp,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 19.sp
                                )
                            }
                        }
                    }
                } else {
                    dayGroups.forEach { group ->
                        item(key = "day_${group.dayKey}") {
                            DaySeparatorChip(label = group.dayLabel)
                        }

                        itemsIndexed(
                            items = group.messages,
                            key = { _, msg -> msg.id }
                        ) { index, msg ->
                            val isMine = isMessageMine(msg, myUid, mySenderRole)
                            val prev = group.messages.getOrNull(index - 1)
                            val prevIsMine = prev?.let { isMessageMine(it, myUid, mySenderRole) }
                            val isFirstInCluster = prev == null || prevIsMine != isMine ||
                                (msg.createdAt - prev.createdAt) > 5 * 60_000L

                            ChatMessageBubble(
                                message = msg,
                                isMine = isMine,
                                isFirstInCluster = isFirstInCluster,
                                onImageClick = { preview -> activePreviewImage = preview },
                                modifier = Modifier.padding(top = if (isFirstInCluster && index > 0) 4.dp else 0.dp)
                            )
                        }
                    }
                }

                if (isOtherTyping) {
                    item(key = "typing_indicator_bubble") {
                        TypingIndicatorBubble(
                            modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                        )
                    }
                }
            }

            // Floating scroll-to-bottom button when scrolled up
            androidx.compose.animation.AnimatedVisibility(
                visible = showScrollToBottom,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(14.dp)
            ) {
                SmallFloatingActionButton(
                    onClick = {
                        scope.launch {
                            if (totalLazyItems > 0) {
                                listState.animateScrollToItem(totalLazyItems - 1)
                            }
                        }
                    },
                    shape = CircleShape,
                    containerColor = CardSurface,
                    contentColor = ModernPurple,
                    modifier = Modifier.testTag("chat_scroll_to_bottom_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "النزول لآخر رسالة"
                    )
                }
            }
        }

        // Composer Bar
        ChatComposer(
            text = messageInput,
            isUploadingImage = isUploadingImage,
            showQuickReplies = messages.isEmpty(),
            onTextChange = { updated ->
                messageInput = updated
                onTypingChanged(updated)
            },
            onSendText = {
                val trimmed = messageInput.trim()
                if (trimmed.isNotEmpty()) {
                    messageInput = ""
                    onSendMessage(trimmed)
                }
            },
            onImageSelected = { uri ->
                val caption = messageInput.trim()
                if (caption.isNotEmpty()) {
                    messageInput = ""
                }
                onSendImage(uri, caption)
            }
        )
    }

    // Full-screen pinch-to-zoom image viewer
    activePreviewImage?.let { previewData ->
        ChatImageViewerDialog(
            data = previewData,
            onDismiss = { activePreviewImage = null }
        )
    }

    // Report partner dialog (adapted for safe respectful matchmaking)
    if (showReportDialog) {
        ReportContentDialog(
            targetName = display.title,
            onDismiss = { showReportDialog = false },
            onSubmitReason = { reason ->
                showReportDialog = false
                onReportPartner(reason)
            }
        )
    }
}

private fun isMessageMine(
    msg: ChatMessageEntity,
    myUid: String,
    mySenderRole: String
): Boolean {
    return if (myUid.isNotBlank() && msg.senderId.isNotBlank()) {
        msg.senderId == myUid
    } else {
        msg.senderRole == mySenderRole
    }
}
