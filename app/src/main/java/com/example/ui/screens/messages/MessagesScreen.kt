package com.example.ui.screens.messages

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ActiveChatIdentity
import com.example.data.model.ChatMessageEntity
import com.example.data.model.ConversationEntity
import com.example.data.model.MatchmakerEntity
import com.example.data.model.UserRole
import com.example.data.model.UserSession
import com.example.ui.components.MatchmakerAvatar
import com.example.ui.components.ModernStatusDotBadge
import com.example.ui.components.modernInputColors
import com.example.ui.screens.livechat.QuickLoginDialog
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DividerLight
import com.example.ui.theme.InputBackground
import com.example.ui.theme.ModernPurple
import com.example.ui.theme.ModernPurpleDark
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
import com.example.ui.viewmodel.AppViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MessagesScreen(
    viewModel: AppViewModel,
    onNavigateToLogin: () -> Unit,
    onNavigateToDirectory: () -> Unit,
    onNavigateToFeed: () -> Unit,
    onOpenMatchmakerProfile: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    val activeIdentity by viewModel.activeChatIdentity.collectAsStateWithLifecycle()
    val currentMatchmaker by viewModel.currentMatchmaker.collectAsStateWithLifecycle()
    val conversations by viewModel.userConversations.collectAsStateWithLifecycle()
    val activeConversationId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val activeConversation by viewModel.activeConversation.collectAsStateWithLifecycle()
    val messages by viewModel.activeConversationMessages.collectAsStateWithLifecycle()
    val allMatchmakers by viewModel.allMatchmakers.collectAsStateWithLifecycle()
    val showQuickLoginModal by viewModel.showQuickLoginModal.collectAsStateWithLifecycle()
    val isQuickLoginLoading by viewModel.isQuickLoginLoading.collectAsStateWithLifecycle()

    val matchmakersMap = remember(allMatchmakers) {
        allMatchmakers.associateBy { it.id }
    }

    // Live Supabase polling for conversations list (works for both account users and quick-login users)
    LaunchedEffect(activeIdentity?.uid, activeConversationId) {
        if (activeIdentity != null && activeConversationId == null) {
            while (true) {
                viewModel.refreshPrivateConversationsFromSupabase()
                delay(3000L)
            }
        }
    }

    // Live Supabase polling for messages inside the currently open private conversation
    LaunchedEffect(activeConversationId) {
        if (activeConversationId != null) {
            while (true) {
                viewModel.refreshActivePrivateMessagesFromSupabase()
                delay(2500L)
            }
        }
    }

    // Intercept hardware Back when a chat room is open to return to the conversations list
    BackHandler(enabled = activeConversationId != null) {
        viewModel.closeActiveConversation()
    }

    if (activeConversationId != null) {
        val currentConv = activeConversation ?: conversations.firstOrNull { it.id == activeConversationId }
        ActiveChatRoomView(
            conversation = currentConv,
            messages = messages,
            session = session,
            activeIdentity = activeIdentity,
            matchmaker = currentConv?.let { matchmakersMap[it.matchmakerId] },
            onBack = { viewModel.closeActiveConversation() },
            onSendMessage = { text -> viewModel.sendChatMessage(text) },
            onOpenMatchmakerProfile = { mmId ->
                viewModel.closeActiveConversation()
                onOpenMatchmakerProfile(mmId)
            },
            modifier = modifier
        )
    } else {
        ConversationsListView(
            session = session,
            activeIdentity = activeIdentity,
            currentMatchmaker = currentMatchmaker,
            conversations = conversations,
            matchmakersMap = matchmakersMap,
            unreadResolver = { conv ->
                viewModel.unreadCountForUser(
                    conv = conv,
                    sess = session,
                    mm = currentMatchmaker,
                    myUid = activeIdentity?.uid.orEmpty()
                )
            },
            onConversationClick = { conv -> viewModel.openConversation(conv.id) },
            onNavigateToLogin = onNavigateToLogin,
            onQuickLoginClick = { viewModel.openQuickLoginModal() },
            onNavigateToDirectory = onNavigateToDirectory,
            onNavigateToFeed = onNavigateToFeed,
            modifier = modifier
        )
    }

    // Allow instant Quick Login directly from Messages screen for first-time guests
    if (showQuickLoginModal) {
        QuickLoginDialog(
            isLoading = isQuickLoginLoading,
            onDismiss = { viewModel.dismissQuickLoginModal() },
            onSubmitNickname = { nickname, onError ->
                viewModel.completeQuickLogin(
                    nickname = nickname,
                    onError = onError
                )
            }
        )
    }
}

@Composable
private fun ConversationsListView(
    session: UserSession,
    activeIdentity: ActiveChatIdentity?,
    currentMatchmaker: MatchmakerEntity?,
    conversations: List<ConversationEntity>,
    matchmakersMap: Map<Long, MatchmakerEntity>,
    unreadResolver: (ConversationEntity) -> Int,
    onConversationClick: (ConversationEntity) -> Unit,
    onNavigateToLogin: () -> Unit,
    onQuickLoginClick: () -> Unit,
    onNavigateToDirectory: () -> Unit,
    onNavigateToFeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isAuthorizedForMessaging = (activeIdentity != null && session.role != UserRole.ADMIN) ||
        session.role == UserRole.MATCHMAKER
    val myUid = activeIdentity?.uid.orEmpty()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
            .testTag("messages_screen")
    ) {
        // Header Bar
        Surface(
            color = CardSurface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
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
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(PastelPrimaryBg)
                                .border(1.2.dp, PastelPrimaryBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Chat,
                                contentDescription = null,
                                tint = ModernPurple,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = when (session.role) {
                                    UserRole.MATCHMAKER -> "مراسلات الأعضاء والباحثين"
                                    UserRole.ADMIN -> "المراسلات الخاصة"
                                    UserRole.VISITOR -> "المراسلات الخاصة"
                                },
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = when {
                                    session.role == UserRole.MATCHMAKER ->
                                        "المحادثات الواردة لحسابكِ (${currentMatchmaker?.fullName ?: session.matchmakerName ?: "الخطابة"}) لحظياً"
                                    session.isVerifiedVisitor ->
                                        "متصل بحسابك (${session.visitorName.ifBlank { session.visitorEmail }}) • سجل محفوظ"
                                    activeIdentity != null ->
                                        "متصل باسم (${activeIdentity.displayName}) • مراسلات فورية"
                                    session.role == UserRole.ADMIN ->
                                        "المحادثات مشفرة وخاصة بين الأطراف فقط"
                                    else ->
                                        "تواصل مباشر وفوري مع الخطابات والأعضاء داخل التطبيق"
                                },
                                fontSize = 11.5.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (isAuthorizedForMessaging) {
                        ModernStatusDotBadge(
                            text = "متصل لحظياً",
                            bgColor = PastelVerifyBg,
                            textColor = PastelVerifyText,
                            dotColor = PastelVerifyText
                        )
                    }
                }
                HorizontalDivider(color = DividerLight, thickness = 1.dp)
            }
        }

        if (session.role == UserRole.ADMIN) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = CardSurface),
                    border = BorderStroke(1.5.dp, PastelPrimaryBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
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
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = ModernPurple,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "المحادثات خاصة ومشفرة بين الأعضاء والخطابات",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "حرصاً على السرية التامة وخصوصية الأعضاء والخطابات، تتم المراسلات بشكل مباشر وخاص بين الأطراف فقط ولا تظهر في حساب الإدارة.",
                            fontSize = 13.sp,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            lineHeight = 20.sp
                        )
                    }
                }
            }
        } else if (!isAuthorizedForMessaging) {
            // Guest Gate Card (No email verification required — instant login or quick login)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = CardSurface),
                    border = BorderStroke(1.5.dp, PastelPrimaryBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("messages_auth_required_card")
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(PastelPrimaryBg)
                                .border(1.5.dp, PastelPrimaryBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Chat,
                                contentDescription = null,
                                tint = ModernPurple,
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "ميزة المراسلة المباشرة داخل التطبيق",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = InputBackground,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "سجّل دخولك أو اختر اسماً سريعاً في ثوانٍ لتتمكن من إرسال واستقبال الرسائل الخاصة مع الخطابات والأعضاء وحفظ محادثاتك.",
                                fontSize = 13.sp,
                                color = TextPrimary,
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(14.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Button(
                            onClick = onNavigateToLogin,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ModernPurple,
                                contentColor = Color.White
                            ),
                            border = BorderStroke(1.5.dp, ModernPurpleDark),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("go_to_email_login_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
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
                                .height(46.dp)
                                .testTag("messages_quick_login_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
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
        } else if (conversations.isEmpty()) {
            // Authorized user (account or quick-login) with no conversations yet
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
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(PastelPrimaryBg)
                                .border(1.5.dp, PastelPrimaryBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Chat,
                                contentDescription = null,
                                tint = ModernPurple,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = if (session.role == UserRole.MATCHMAKER) {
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
                            text = if (session.role == UserRole.MATCHMAKER) {
                                "عندما يقوم أي عضو بمراسلتكِ على أحد عروض الزواج أو من الدردشة المباشرة، ستظهر المحادثة هنا فوراً للرد عليه."
                            } else {
                                "يمكنك بدء محادثة خاصة بالضغط على اسم أي عضو في «دردشة مباشرة»، أو عبر زر مراسلة الخطابة في عروض الزواج ودليل الخطابات."
                            },
                            fontSize = 12.5.sp,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            lineHeight = 19.sp
                        )

                        if (session.role == UserRole.VISITOR) {
                            Spacer(modifier = Modifier.height(16.dp))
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
                                        .height(44.dp)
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
                                        .height(44.dp)
                                ) {
                                    Text("دليل الخطابات", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("conversations_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(conversations, key = { it.id }) { conv ->
                    val mm = matchmakersMap[conv.matchmakerId]
                    val unreadCount = unreadResolver(conv)
                    ConversationItemCard(
                        conversation = conv,
                        sessionRole = session.role,
                        myUid = myUid,
                        matchmaker = mm,
                        unreadCount = unreadCount,
                        onClick = { onConversationClick(conv) }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }
    }
}

@Composable
private fun ConversationItemCard(
    conversation: ConversationEntity,
    sessionRole: UserRole,
    myUid: String,
    matchmaker: MatchmakerEntity?,
    unreadCount: Int,
    onClick: () -> Unit
) {
    val timeText = remember(conversation.lastMessageAt) {
        val sdf = SimpleDateFormat("yyyy/MM/dd • hh:mm a", Locale("ar"))
        sdf.format(Date(conversation.lastMessageAt))
    }

    val isPeerChat = conversation.matchmakerId == 0L
    val iAmFirstParticipant = myUid.isNotBlank() && conversation.visitorUid == myUid

    val displayTitle = when {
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

    val subtitleInfo = when {
        isPeerChat -> "دردشة خاصة • تواصل مباشر"
        sessionRole == UserRole.VISITOR -> matchmaker?.city?.let { "خطّابة معتمدة • $it" } ?: "خطّابة معتمدة"
        else -> conversation.visitorEmail.ifBlank { "عضو في التطبيق" }
    }

    val showMatchmakerAvatar = !isPeerChat && sessionRole == UserRole.VISITOR

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (unreadCount > 0) Color(0xFFFAF8FF) else CardSurface
        ),
        border = BorderStroke(
            width = if (unreadCount > 0) 1.5.dp else 1.2.dp,
            color = if (unreadCount > 0) ModernPurple else CardBorder
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("conversation_card_${conversation.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (showMatchmakerAvatar) {
                    MatchmakerAvatar(
                        fullName = displayTitle,
                        avatarUrl = matchmaker?.avatarUrl ?: "",
                        size = 50.dp,
                        fontSize = 16.sp
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(PastelPrimaryBg)
                            .border(1.5.dp, PastelPrimaryBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = displayTitle.trim().take(1).ifBlank { "ع" },
                            color = ModernPurple,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = displayTitle,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!isPeerChat) {
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = null,
                                    tint = ModernPurple,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        if (unreadCount > 0) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFEF4444)
                            ) {
                                Text(
                                    text = unreadCount.toString(),
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = subtitleInfo,
                        fontSize = 11.5.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (!conversation.listingTitle.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = PastelPrimaryBg,
                            border = BorderStroke(1.dp, PastelPrimaryBorder)
                        ) {
                            Text(
                                text = "بخصوص: ${conversation.listingTitle}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = PastelPrimaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = InputBackground,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = conversation.lastMessage.ifBlank { "اضغط لبدء المحادثة وإرسال رسالتك..." },
                        fontSize = 12.5.sp,
                        color = if (unreadCount > 0) TextPrimary else TextSecondary,
                        fontWeight = if (unreadCount > 0) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = timeText,
                        fontSize = 10.sp,
                        color = TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveChatRoomView(
    conversation: ConversationEntity?,
    messages: List<ChatMessageEntity>,
    session: UserSession,
    activeIdentity: ActiveChatIdentity?,
    matchmaker: MatchmakerEntity?,
    onBack: () -> Unit,
    onSendMessage: (String) -> Unit,
    onOpenMatchmakerProfile: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var messageInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val myUid = activeIdentity?.uid.orEmpty()
    val isVisitorRole = session.role == UserRole.VISITOR
    val mySenderRole = if (isVisitorRole) "visitor" else "matchmaker"
    val isPeerChat = (conversation?.matchmakerId ?: 0L) == 0L
    val iAmFirstParticipant = myUid.isNotBlank() && conversation?.visitorUid == myUid

    val headerTitle = when {
        isPeerChat -> {
            if (iAmFirstParticipant) {
                conversation?.matchmakerName?.ifBlank { "عضو" } ?: "دردشة خاصة"
            } else {
                conversation?.visitorName?.ifBlank { "عضو" } ?: "دردشة خاصة"
            }
        }
        session.role == UserRole.VISITOR -> matchmaker?.fullName ?: conversation?.matchmakerName ?: "الخطّابة المعتمدة"
        session.role == UserRole.MATCHMAKER -> conversation?.visitorName ?: "عضو"
        else -> "${conversation?.visitorName ?: "زائر"} ⇄ ${conversation?.matchmakerName ?: "خطابة"}"
    }

    val headerSubtitle = when {
        isPeerChat -> "دردشة خاصة مباشرة • متصلة الآن"
        session.role == UserRole.VISITOR -> "خطّابة معتمدة • مراسلة فورية ومباشرة"
        session.role == UserRole.MATCHMAKER -> conversation?.visitorEmail?.ifBlank { "عضو في التطبيق" } ?: "عضو في التطبيق"
        else -> "إشراف الإدارة"
    }

    // Auto-scroll to newest message
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val quickReplies = remember(isVisitorRole, isPeerChat, conversation?.listingTitle) {
        when {
            isPeerChat -> listOf(
                "السلام عليكم ورحمة الله",
                "أهلاً بك، يسعدني التواصل معك",
                "هل يمكنني الاستفسار أكثر؟",
                "بارك الله فيك"
            )
            isVisitorRole -> {
                val listingRef = conversation?.listingTitle?.takeIf { it.isNotBlank() }
                listOfNotNull(
                    if (listingRef != null) "السلام عليكم، أرغب بالاستفسار عن العرض: ($listingRef)" else null,
                    "السلام عليكم ورحمة الله، أرغب بالتنسيق معكم لطلب زواج شرعي",
                    "هل العرض ما زال متاحاً للتوفيق؟",
                    "ما هي الشروط والتفاصيل المطلوبة؟",
                    "أرغب بالتنسيق للنظرة الشرعية والتواصل مع الأهل"
                )
            }
            else -> listOf(
                "وعليكم السلام ورحمة الله، أهلاً بك، نعم العرض متاح للتوفيق",
                "حياك الله، يرجى تزويدي بالعمر والمدينة والحالة الاجتماعية والمؤهل",
                "تم استلام استفسارك، وسأقوم بمراجعة التوافق والرد عليك بالتفاصيل",
                "يرجى ترك رقم التواصل لترتيب التفاصيل مع ولي الأمر"
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
            .imePadding()
            .testTag("active_chat_room_screen")
    ) {
        // Chat Top Bar
        Surface(
            color = CardSurface,
            shadowElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("chat_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "رجوع للمحادثات",
                                tint = ModernPurple
                            )
                        }

                        if (!isPeerChat && isVisitorRole) {
                            MatchmakerAvatar(
                                fullName = headerTitle,
                                avatarUrl = matchmaker?.avatarUrl ?: "",
                                size = 42.dp,
                                fontSize = 14.sp
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(PastelPrimaryBg)
                                    .border(1.2.dp, PastelPrimaryBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = headerTitle.trim().take(1).ifBlank { "ع" },
                                    color = ModernPurple,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = headerTitle,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!isPeerChat) {
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = null,
                                        tint = ModernPurple,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Text(
                                text = headerSubtitle,
                                fontSize = 11.sp,
                                color = PastelVerifyText,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!isPeerChat && isVisitorRole && conversation != null && conversation.matchmakerId > 0L) {
                        Surface(
                            onClick = { onOpenMatchmakerProfile(conversation.matchmakerId) },
                            shape = RoundedCornerShape(50.dp),
                            color = PastelPrimaryBg,
                            border = BorderStroke(1.dp, PastelPrimaryBorder)
                        ) {
                            Text(
                                text = "ملف الخطابة",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = PastelPrimaryText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Referenced Listing Banner (if conversation started on a specific marriage listing)
                if (!conversation?.listingTitle.isNullOrBlank()) {
                    Surface(
                        color = PastelPrimaryBg.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "📌 بخصوص عرض الزواج:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = ModernPurpleDark
                            )
                            Text(
                                text = conversation?.listingTitle ?: "",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                HorizontalDivider(color = DividerLight, thickness = 1.dp)
            }
        }

        // Messages Area
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PastelVerifyBg.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, PastelVerifyBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "🔒 هذه المحادثة خاصة ومشفرة ومحفوظة في حسابك، وتصل الرسائل للطرف الآخر في نفس اللحظة.",
                        fontSize = 11.5.sp,
                        color = PastelVerifyText,
                        textAlign = TextAlign.Center,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (messages.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "ابدأ المحادثة الآن",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "اكتب رسالتك بالأسفل أو اختر إحدى العبارات السريعة لإرسالها فوراً.",
                                fontSize = 12.sp,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    val isMine = if (myUid.isNotBlank() && msg.senderId.isNotBlank()) {
                        msg.senderId == myUid
                    } else {
                        msg.senderRole == mySenderRole
                    }
                    ChatMessageBubble(
                        message = msg,
                        isMine = isMine
                    )
                }
            }
        }

        // Quick Ready-Made Inquiry Chips + Message Input Composer
        Surface(
            color = CardSurface,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(color = DividerLight, thickness = 1.dp)

                // Quick Chips Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickReplies.forEach { chipText ->
                        Surface(
                            onClick = { onSendMessage(chipText) },
                            shape = RoundedCornerShape(50.dp),
                            color = PastelPrimaryBg,
                            border = BorderStroke(1.dp, PastelPrimaryBorder)
                        ) {
                            Text(
                                text = chipText,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PastelPrimaryText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Text Input Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp, top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = messageInput,
                        onValueChange = { messageInput = it },
                        placeholder = {
                            Text(
                                "اكتب رسالتك هنا...",
                                fontSize = 13.5.sp,
                                color = TextMuted
                            )
                        },
                        textStyle = LocalTextStyle.current.copy(color = TextPrimary, fontSize = 14.5.sp),
                        shape = RoundedCornerShape(22.dp),
                        colors = modernInputColors(),
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (messageInput.isNotBlank()) {
                                    onSendMessage(messageInput)
                                    messageInput = ""
                                }
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input")
                    )

                    Surface(
                        onClick = {
                            if (messageInput.isNotBlank()) {
                                onSendMessage(messageInput)
                                messageInput = ""
                            }
                        },
                        shape = CircleShape,
                        color = if (messageInput.isNotBlank()) ModernPurple else PastelPrimaryBg,
                        border = BorderStroke(
                            1.5.dp,
                            if (messageInput.isNotBlank()) ModernPurpleDark else PastelPrimaryBorder
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_send_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "إرسال الرسالة",
                                tint = if (messageInput.isNotBlank()) Color.White else ModernPurple,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessageEntity,
    isMine: Boolean
) {
    val timeFormatted = remember(message.createdAt) {
        val sdf = SimpleDateFormat("hh:mm a", Locale("ar"))
        sdf.format(Date(message.createdAt))
    }

    val statusLabel = when (message.status) {
        "read" -> "✓✓ مقروءة"
        "delivered" -> "✓✓ مستلمة"
        else -> "✓ مرسلة"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.Start else Arrangement.End
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isMine) 4.dp else 18.dp,
                bottomEnd = if (isMine) 18.dp else 4.dp
            ),
            color = if (isMine) ModernPurple else CardSurface,
            border = BorderStroke(
                width = 1.dp,
                color = if (isMine) ModernPurpleDark else CardBorder
            ),
            shadowElevation = 1.dp,
            modifier = Modifier.widthIn(min = 110.dp, max = 300.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (!isMine && message.senderName.isNotBlank()) {
                    Text(
                        text = message.senderName,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = ModernPurple
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }

                Text(
                    text = message.text,
                    fontSize = 14.sp,
                    color = if (isMine) Color.White else TextPrimary,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(
                        text = timeFormatted,
                        fontSize = 10.sp,
                        color = if (isMine) Color.White.copy(alpha = 0.8f) else TextMuted
                    )
                    if (isMine) {
                        Text(
                            text = statusLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (message.status == "read") Color(0xFFA7F3D0) else Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Simple Sign-In prompt shown ONLY when a completely unauthenticated guest (no account and no quick login)
 * tries to start a private conversation. Never blocks registered users or asks for email verification.
 */
@Composable
fun EmailVerificationRequiredDialog(
    onDismiss: () -> Unit,
    onNavigateToEmailLogin: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(PastelPrimaryBg)
                    .border(1.5.dp, PastelPrimaryBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Chat,
                    contentDescription = "تسجيل الدخول للمراسلة",
                    tint = ModernPurple,
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        title = {
            Text(
                text = "تسجيل الدخول لبدء المراسلة",
                fontSize = 16.5.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = InputBackground,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "يرجى تسجيل الدخول أو إنشاء حسابك فوراً لتتمكن من مراسلة الخطابات المعتمدات وحفظ سجل محادثاتك بأمان.",
                        fontSize = 13.5.sp,
                        color = TextPrimary,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onNavigateToEmailLogin,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ModernPurple,
                    contentColor = Color.White
                ),
                border = BorderStroke(1.5.dp, ModernPurpleDark),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("dialog_go_to_email_auth_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "تسجيل الدخول / إنشاء حساب فوري",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        },
        dismissButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PastelSecondaryBg,
                    contentColor = PastelSecondaryText
                ),
                border = BorderStroke(1.dp, PastelSecondaryBorder),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "إغلاق",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = PastelSecondaryText
                )
            }
        }
    )
}
