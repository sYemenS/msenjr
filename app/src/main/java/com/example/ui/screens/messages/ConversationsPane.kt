package com.example.ui.screens.messages

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ActiveChatIdentity
import com.example.data.model.ConversationEntity
import com.example.data.model.MatchmakerEntity
import com.example.data.model.UserRole
import com.example.data.model.UserSession
import com.example.data.model.normalizeArabicText
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DividerLight
import com.example.ui.theme.InputBackground
import com.example.ui.theme.ModernPurple
import com.example.ui.theme.ModernPurpleDark
import com.example.ui.theme.PastelDeleteBg
import com.example.ui.theme.PastelDeleteBorder
import com.example.ui.theme.PastelDeleteText
import com.example.ui.theme.PastelPrimaryBg
import com.example.ui.theme.PastelPrimaryBorder
import com.example.ui.theme.PastelPrimaryText
import com.example.ui.theme.PastelSecondaryBg
import com.example.ui.theme.PastelSecondaryBorder
import com.example.ui.theme.PastelSecondaryText
import com.example.ui.theme.PastelVerifyBg
import com.example.ui.theme.PastelVerifyBorder
import com.example.ui.theme.PastelVerifyText
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private enum class ConversationFilter {
    ALL,
    UNREAD,
    ARCHIVED
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationsPane(
    session: UserSession,
    activeIdentity: ActiveChatIdentity?,
    conversations: List<ConversationEntity>,
    selectedConversationId: String?,
    matchmakersMap: Map<Long, MatchmakerEntity>,
    unreadResolver: (ConversationEntity) -> Int,
    onConversationClick: (ConversationEntity) -> Unit,
    onNavigateToLogin: () -> Unit,
    onQuickLoginClick: () -> Unit,
    onNavigateToDirectory: () -> Unit,
    onNavigateToFeed: () -> Unit,
    archivedConversationIds: Set<String> = emptySet(),
    onArchiveConversation: (String) -> Unit = {},
    onUnarchiveConversation: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isAuthorizedForMessaging = (activeIdentity != null && session.role != UserRole.ADMIN) ||
        session.role == UserRole.MATCHMAKER
    val myUid = activeIdentity?.uid.orEmpty()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(ConversationFilter.ALL) }
    var pendingArchiveConversation by remember { mutableStateOf<ConversationEntity?>(null) }

    val activeConversations = remember(conversations, archivedConversationIds) {
        conversations.filter { it.id !in archivedConversationIds }
    }
    val archivedConversations = remember(conversations, archivedConversationIds) {
        conversations.filter { it.id in archivedConversationIds }
    }

    val totalUnread = remember(activeConversations, session, myUid) {
        activeConversations.sumOf { unreadResolver(it) }
    }

    val filteredConversations = remember(
        activeConversations,
        archivedConversations,
        searchQuery,
        selectedFilter,
        matchmakersMap,
        session.role,
        myUid
    ) {
        val normalizedQuery = normalizeArabicText(searchQuery)
        val baseList = when (selectedFilter) {
            ConversationFilter.ARCHIVED -> archivedConversations
            ConversationFilter.UNREAD -> activeConversations.filter { unreadResolver(it) > 0 }
            ConversationFilter.ALL -> activeConversations
        }
        baseList.filter { conv ->
            if (normalizedQuery.isBlank()) return@filter true

            val display = resolveConversationDisplay(
                conversation = conv,
                sessionRole = session.role,
                myUid = myUid,
                matchmaker = matchmakersMap[conv.matchmakerId]
            )
            val preview = formatConversationPreview(conv.lastMessage)
            normalizeArabicText(display.title).contains(normalizedQuery) ||
                normalizeArabicText(preview).contains(normalizedQuery) ||
                normalizeArabicText(conv.listingTitle.orEmpty()).contains(normalizedQuery)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
            .testTag("messages_screen")
    ) {
        // Modern Header + Search & Filter Bar
        Surface(
            color = CardSurface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(PastelPrimaryBg)
                                .border(1.3.dp, PastelPrimaryBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Forum,
                                contentDescription = "المحادثات الخاصة",
                                tint = ModernPurple,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "المحادثات",
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TextPrimary,
                                    maxLines = 1
                                )
                                if (totalUnread > 0) {
                                    UnreadCountBadge(count = totalUnread)
                                }
                            }
                            Text(
                                text = when {
                                    session.role == UserRole.MATCHMAKER -> "رسائل الأعضاء الواردة إليكِ"
                                    activeIdentity != null -> "مرحباً ${activeIdentity.displayName} • محادثاتك المباشرة"
                                    else -> "تواصل خاص ومباشر بكل خصوصية"
                                },
                                fontSize = 12.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (isAuthorizedForMessaging) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = PastelVerifyBg,
                            border = BorderStroke(1.dp, PastelVerifyBorder.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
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
                                    text = "متصل",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PastelVerifyText
                                )
                            }
                        }
                    }
                }

                // Live Search & Filter Chips (only when user is authorized and has conversations)
                if (isAuthorizedForMessaging && conversations.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = InputBackground,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (searchQuery.isNotBlank()) ModernPurple.copy(alpha = 0.55f) else CardBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "بحث في المحادثات",
                                    tint = TextMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "ابحث بالاسم أو نص الرسالة...",
                                            fontSize = 13.5.sp,
                                            color = TextMuted
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            fontSize = 14.sp,
                                            color = TextPrimary
                                        ),
                                        cursorBrush = SolidColor(ModernPurple),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("conversations_search_input")
                                    )
                                }
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("conversations_search_clear_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "مسح البحث",
                                            tint = TextMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterPillChip(
                            label = "الكل (${activeConversations.size})",
                            selected = selectedFilter == ConversationFilter.ALL,
                            onClick = { selectedFilter = ConversationFilter.ALL },
                            testTag = "filter_all_conversations"
                        )
                        FilterPillChip(
                            label = if (totalUnread > 0) "غير مقروءة ($totalUnread)" else "غير مقروءة",
                            selected = selectedFilter == ConversationFilter.UNREAD,
                            onClick = { selectedFilter = ConversationFilter.UNREAD },
                            testTag = "filter_unread_conversations"
                        )
                        if (archivedConversations.isNotEmpty() || selectedFilter == ConversationFilter.ARCHIVED) {
                            FilterPillChip(
                                label = "المؤرشفة (${archivedConversations.size})",
                                selected = selectedFilter == ConversationFilter.ARCHIVED,
                                onClick = { selectedFilter = ConversationFilter.ARCHIVED },
                                testTag = "filter_archived_conversations"
                            )
                        }
                    }
                }

                HorizontalDivider(color = DividerLight, thickness = 1.dp)
            }
        }

        // Body States
        when {
            session.role == UserRole.ADMIN && activeIdentity == null -> {
                AdminPrivacyNoticeCard()
            }
            !isAuthorizedForMessaging -> {
                GuestMessagingPromptCard(
                    onNavigateToLogin = onNavigateToLogin,
                    onQuickLoginClick = onQuickLoginClick
                )
            }
            conversations.isEmpty() -> {
                EmptyConversationsCard(
                    isMatchmaker = session.role == UserRole.MATCHMAKER,
                    isVisitor = session.role == UserRole.VISITOR,
                    onNavigateToFeed = onNavigateToFeed,
                    onNavigateToDirectory = onNavigateToDirectory
                )
            }
            filteredConversations.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = if (selectedFilter == ConversationFilter.UNREAD) {
                                "لا توجد رسائل غير مقروءة"
                            } else {
                                "لا توجد محادثات مطابقة لبحثك"
                            },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Button(
                            onClick = {
                                searchQuery = ""
                                selectedFilter = ConversationFilter.ALL
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PastelPrimaryBg,
                                contentColor = PastelPrimaryText
                            ),
                            border = BorderStroke(1.dp, PastelPrimaryBorder),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                        ) {
                            Text("عرض جميع المحادثات", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("conversations_list"),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)
                ) {
                    items(filteredConversations, key = { it.id }) { conv ->
                        val mm = matchmakersMap[conv.matchmakerId]
                        val unreadCount = unreadResolver(conv)
                        val isSelected = selectedConversationId == conv.id
                        val isArchivedTab = selectedFilter == ConversationFilter.ARCHIVED

                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (value == SwipeToDismissBoxValue.EndToStart) {
                                    if (isArchivedTab) {
                                        onUnarchiveConversation(conv.id)
                                    } else {
                                        pendingArchiveConversation = conv
                                    }
                                    false
                                } else {
                                    false
                                }
                            }
                        )

                        SwipeToDismissBox(
                            state = dismissState,
                            enableDismissFromStartToEnd = false,
                            enableDismissFromEndToStart = true,
                            backgroundContent = {
                                val bgColor = if (isArchivedTab) PastelVerifyBg else PastelDeleteBg
                                val borderColor = if (isArchivedTab) PastelVerifyBorder else PastelDeleteBorder
                                val fgColor = if (isArchivedTab) PastelVerifyText else PastelDeleteText
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = bgColor,
                                    border = BorderStroke(1.dp, borderColor),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp, vertical = 5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 20.dp),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (isArchivedTab) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                            contentDescription = if (isArchivedTab) "استعادة المحادثة" else "أرشفة المحادثة",
                                            tint = fgColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isArchivedTab) "استعادة" else "أرشفة",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = fgColor
                                        )
                                    }
                                }
                            },
                            content = {
                                ConversationListItemRow(
                                    conversation = conv,
                                    sessionRole = session.role,
                                    myUid = myUid,
                                    matchmaker = mm,
                                    unreadCount = unreadCount,
                                    isSelected = isSelected,
                                    onClick = { onConversationClick(conv) }
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    // Confirmation dialog before archiving a conversation (keeps all DB records intact)
    pendingArchiveConversation?.let { targetConv ->
        val targetDisplay = resolveConversationDisplay(
            conversation = targetConv,
            sessionRole = session.role,
            myUid = myUid,
            matchmaker = matchmakersMap[targetConv.matchmakerId]
        )
        AlertDialog(
            onDismissRequest = { pendingArchiveConversation = null },
            containerColor = CardSurface,
            shape = RoundedCornerShape(22.dp),
            icon = {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(PastelDeleteBg)
                        .border(1.2.dp, PastelDeleteBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Archive,
                        contentDescription = "أرشفة المحادثة",
                        tint = PastelDeleteText,
                        modifier = Modifier.size(24.dp)
                    )
                }
            },
            title = {
                Text(
                    text = "أرشفة المحادثة مع ${targetDisplay.title}؟",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Text(
                    text = "سيتم نقل المحادثة إلى قسم «المؤرشفة» لتنظيم صندوق الرسائل، ويمكنك استعادتها بالكامل في أي وقت دون فقدان أي رسالة.",
                    fontSize = 13.sp,
                    color = TextSecondary,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onArchiveConversation(targetConv.id)
                        pendingArchiveConversation = null
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PastelDeleteText,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .height(46.dp)
                        .testTag("confirm_archive_conversation_btn")
                ) {
                    Text("أرشفة المحادثة", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Button(
                    onClick = { pendingArchiveConversation = null },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PastelSecondaryBg,
                        contentColor = PastelSecondaryText
                    ),
                    border = BorderStroke(1.dp, PastelSecondaryBorder),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    modifier = Modifier.height(46.dp)
                ) {
                    Text("إلغاء", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun FilterPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) ModernPurple else InputBackground,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) ModernPurpleDark else CardBorder
        ),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else TextSecondary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun ConversationListItemRow(
    conversation: ConversationEntity,
    sessionRole: UserRole,
    myUid: String,
    matchmaker: MatchmakerEntity?,
    unreadCount: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val display = remember(conversation, sessionRole, myUid, matchmaker) {
        resolveConversationDisplay(conversation, sessionRole, myUid, matchmaker)
    }
    val timeLabel = remember(conversation.lastMessageAt) {
        formatConversationListTime(conversation.lastMessageAt)
    }
    val previewText = remember(conversation.lastMessage) {
        formatConversationPreview(conversation.lastMessage)
    }

    val containerBg = when {
        isSelected -> PastelPrimaryBg.copy(alpha = 0.72f)
        unreadCount > 0 -> CardSurface
        else -> CardSurface
    }
    val borderStroke = when {
        isSelected -> BorderStroke(1.5.dp, ModernPurple)
        unreadCount > 0 -> BorderStroke(1.2.dp, PastelPrimaryBorder)
        else -> BorderStroke(1.dp, CardBorder.copy(alpha = 0.7f))
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerBg,
        border = borderStroke,
        shadowElevation = if (unreadCount > 0 || isSelected) 2.dp else 0.5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("conversation_card_${conversation.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ChatUserAvatar(
                name = display.title,
                avatarUrl = display.avatarUrl,
                size = 52.dp,
                fontSize = 17.sp,
                showVerifiedBadge = display.isVerifiedMatchmaker
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = display.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (display.isVerifiedMatchmaker) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "موثّقة",
                                tint = ModernPurple,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = timeLabel,
                        fontSize = 11.sp,
                        fontWeight = if (unreadCount > 0) FontWeight.Bold else FontWeight.Normal,
                        color = if (unreadCount > 0) ModernPurple else TextMuted
                    )
                }

                if (!conversation.listingTitle.isNullOrBlank()) {
                    Text(
                        text = "بخصوص: ${conversation.listingTitle}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PastelPrimaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = previewText,
                        fontSize = 13.sp,
                        color = if (unreadCount > 0) TextPrimary else TextSecondary,
                        fontWeight = if (unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (unreadCount > 0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        UnreadCountBadge(count = unreadCount)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminPrivacyNoticeCard() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            border = BorderStroke(1.5.dp, CardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(PastelVerifyBg)
                        .border(1.5.dp, PastelVerifyBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = PastelVerifyText,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "خصوصية المحادثات محفوظة بالكامل",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "المحادثات الخاصة بين الأعضاء والخطابات مشفرة ومحصورة بين طرفي المحادثة فقط ولا يمكن للإدارة الاطلاع عليها.",
                    fontSize = 13.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )
            }
        }
    }
}

@Composable
private fun GuestMessagingPromptCard(
    onNavigateToLogin: () -> Unit,
    onQuickLoginClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            border = BorderStroke(1.5.dp, CardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(PastelPrimaryBg)
                        .border(1.5.dp, PastelPrimaryBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChatBubbleOutline,
                        contentDescription = null,
                        tint = ModernPurple,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "ابدأ مراسلاتك الخاصة فوراً",
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "سجّل دخولك أو أنشئ حسابك الفوري لمراسلة الخطابات المعتمدات والأعضاء وتبادل الرسائل والصور بكل خصوصية وأمان.",
                    fontSize = 13.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onNavigateToLogin,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ModernPurple,
                        contentColor = Color.White
                    ),
                    border = BorderStroke(1.5.dp, ModernPurpleDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("messages_login_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "تسجيل الدخول / إنشاء حساب فوري",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onQuickLoginClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PastelPrimaryBg,
                        contentColor = PastelPrimaryText
                    ),
                    border = BorderStroke(1.2.dp, PastelPrimaryBorder),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("messages_quick_login_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = ModernPurple,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "دخول سريع باسم مستعار",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = PastelPrimaryText
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyConversationsCard(
    isMatchmaker: Boolean,
    isVisitor: Boolean,
    onNavigateToFeed: () -> Unit,
    onNavigateToDirectory: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            border = BorderStroke(1.5.dp, CardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(PastelPrimaryBg)
                        .border(1.5.dp, PastelPrimaryBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Forum,
                        contentDescription = null,
                        tint = ModernPurple,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = if (isMatchmaker) {
                        "لا توجد محادثات واردة حتى الآن"
                    } else {
                        "لا توجد محادثات خاصة حالياً"
                    },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (isMatchmaker) {
                        "عندما يراسلكِ أي عضو على أحد عروض الزواج أو من الدردشة المباشرة، ستظهر المحادثة هنا فوراً للرد عليه."
                    } else {
                        "ابدأ محادثة خاصة بالضغط على اسم أي عضو في «دردشة مباشرة»، أو عبر زر مراسلة الخطابة في عروض الزواج ودليل الخطابات."
                    },
                    fontSize = 12.5.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )

                if (isVisitor) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onNavigateToFeed,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ModernPurple,
                                contentColor = Color.White
                            ),
                            border = BorderStroke(1.5.dp, ModernPurpleDark),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("empty_go_to_feed_btn")
                        ) {
                            Text("عروض الزواج", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = onNavigateToDirectory,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PastelPrimaryBg,
                                contentColor = PastelPrimaryText
                            ),
                            border = BorderStroke(1.5.dp, ModernPurple),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("empty_go_to_directory_btn")
                        ) {
                            Text("دليل الخطابات", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
