package com.example.ui.screens.messages

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.livechat.QuickLoginDialog
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DividerLight
import com.example.ui.theme.InputBackground
import com.example.ui.theme.ModernPurple
import com.example.ui.theme.ModernPurpleDark
import com.example.ui.theme.PastelPrimaryBg
import com.example.ui.theme.PastelPrimaryBorder
import com.example.ui.theme.PastelSecondaryBg
import com.example.ui.theme.PastelSecondaryBorder
import com.example.ui.theme.PastelSecondaryText
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AppViewModel
import kotlinx.coroutines.delay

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
    val isOtherTyping by viewModel.isOtherParticipantTyping.collectAsStateWithLifecycle()
    val isUploadingImage by viewModel.isUploadingChatImage.collectAsStateWithLifecycle()
    val allMatchmakers by viewModel.allMatchmakers.collectAsStateWithLifecycle()
    val showQuickLoginModal by viewModel.showQuickLoginModal.collectAsStateWithLifecycle()
    val isQuickLoginLoading by viewModel.isQuickLoginLoading.collectAsStateWithLifecycle()
    val archivedConversationIds by viewModel.archivedConversationIds.collectAsStateWithLifecycle()

    val matchmakersMap = remember(allMatchmakers) {
        allMatchmakers.associateBy { it.id }
    }

    // Live Supabase polling for conversations list
    LaunchedEffect(activeIdentity?.uid, activeConversationId) {
        if (activeIdentity != null && activeConversationId == null) {
            while (true) {
                viewModel.refreshPrivateConversationsFromSupabase()
                delay(3000L)
            }
        }
    }

    // Live Supabase polling for active private conversation messages & typing status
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

    val currentConv = activeConversation ?: conversations.firstOrNull { it.id == activeConversationId }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isSplitLayout = maxWidth >= 760.dp

        if (isSplitLayout) {
            // Wide / Tablet / Foldable: Two-pane master-detail layout
            Row(modifier = Modifier.fillMaxSize()) {
                ConversationsPane(
                    session = session,
                    activeIdentity = activeIdentity,
                    conversations = conversations,
                    selectedConversationId = activeConversationId,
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
                    archivedConversationIds = archivedConversationIds,
                    onArchiveConversation = { id -> viewModel.archiveConversation(id) },
                    onUnarchiveConversation = { id -> viewModel.unarchiveConversation(id) },
                    modifier = Modifier
                        .width(348.dp)
                        .fillMaxHeight()
                )

                VerticalDivider(color = DividerLight, thickness = 1.dp)

                if (activeConversationId != null && currentConv != null) {
                    ChatPane(
                        conversation = currentConv,
                        messages = messages,
                        session = session,
                        activeIdentity = activeIdentity,
                        matchmaker = matchmakersMap[currentConv.matchmakerId],
                        isOtherTyping = isOtherTyping,
                        isUploadingImage = isUploadingImage,
                        showBackButton = false,
                        onBack = { viewModel.closeActiveConversation() },
                        onTypingChanged = { text -> viewModel.onChatTypingChanged(text) },
                        onSendMessage = { text -> viewModel.sendChatMessage(text) },
                        onSendImage = { uri, caption -> viewModel.sendChatImageMessage(uri, caption) },
                        onOpenMatchmakerProfile = { mmId ->
                            viewModel.closeActiveConversation()
                            onOpenMatchmakerProfile(mmId)
                        },
                        onReportPartner = { reason ->
                            val display = resolveConversationDisplay(
                                conversation = currentConv,
                                sessionRole = session.role,
                                myUid = activeIdentity?.uid.orEmpty(),
                                matchmaker = matchmakersMap[currentConv.matchmakerId]
                            )
                            val targetUid = if (currentConv.visitorUid == activeIdentity?.uid) {
                                currentConv.matchmakerUsername.ifBlank { "matchmaker_${currentConv.matchmakerId}" }
                            } else {
                                currentConv.visitorUid
                            }
                            viewModel.reportPrivateConversation(
                                conversationId = currentConv.id,
                                targetUserId = targetUid,
                                targetUserName = display.title,
                                reason = reason
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                } else {
                    EmptySplitChatPlaceholder(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        } else {
            // Compact Phone: Conversations list -> Active Chat thread
            if (activeConversationId != null) {
                ChatPane(
                    conversation = currentConv,
                    messages = messages,
                    session = session,
                    activeIdentity = activeIdentity,
                    matchmaker = currentConv?.let { matchmakersMap[it.matchmakerId] },
                    isOtherTyping = isOtherTyping,
                    isUploadingImage = isUploadingImage,
                    showBackButton = true,
                    onBack = { viewModel.closeActiveConversation() },
                    onTypingChanged = { text -> viewModel.onChatTypingChanged(text) },
                    onSendMessage = { text -> viewModel.sendChatMessage(text) },
                    onSendImage = { uri, caption -> viewModel.sendChatImageMessage(uri, caption) },
                    onOpenMatchmakerProfile = { mmId ->
                        viewModel.closeActiveConversation()
                        onOpenMatchmakerProfile(mmId)
                    },
                    onReportPartner = { reason ->
                        currentConv?.let { conv ->
                            val display = resolveConversationDisplay(
                                conversation = conv,
                                sessionRole = session.role,
                                myUid = activeIdentity?.uid.orEmpty(),
                                matchmaker = matchmakersMap[conv.matchmakerId]
                            )
                            val targetUid = if (conv.visitorUid == activeIdentity?.uid) {
                                conv.matchmakerUsername.ifBlank { "matchmaker_${conv.matchmakerId}" }
                            } else {
                                conv.visitorUid
                            }
                            viewModel.reportPrivateConversation(
                                conversationId = conv.id,
                                targetUserId = targetUid,
                                targetUserName = display.title,
                                reason = reason
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                ConversationsPane(
                    session = session,
                    activeIdentity = activeIdentity,
                    conversations = conversations,
                    selectedConversationId = null,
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
                    archivedConversationIds = archivedConversationIds,
                    onArchiveConversation = { id -> viewModel.archiveConversation(id) },
                    onUnarchiveConversation = { id -> viewModel.unarchiveConversation(id) },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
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
private fun EmptySplitChatPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(ChatCanvasBackground),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(PastelPrimaryBg)
                    .border(1.5.dp, PastelPrimaryBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Forum,
                    contentDescription = null,
                    tint = ModernPurple,
                    modifier = Modifier.size(34.dp)
                )
            }
            Text(
                text = "اختر محادثة لعرض الرسائل",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = "جميع رسائلك الخاصة وصورك محفوظة ومتزامنة فورياً بين الطرفين.",
                fontSize = 13.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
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
                    imageVector = Icons.Rounded.Chat,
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
                    imageVector = Icons.Rounded.Person,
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
