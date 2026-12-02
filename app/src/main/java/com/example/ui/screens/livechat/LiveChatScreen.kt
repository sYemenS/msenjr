package com.example.ui.screens.livechat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ActiveChatIdentity
import com.example.data.model.PrivateChatTarget
import com.example.data.model.PublicChatMessage
import com.example.data.model.containsDisallowedLiveChatLink
import com.example.ui.components.MatchmakerAvatar
import com.example.ui.components.OrbLoadingIndicator
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DividerLight
import com.example.ui.theme.GroomCardBorder
import com.example.ui.theme.InputBackground
import com.example.ui.theme.ModernPurple
import com.example.ui.theme.ModernPurpleDark
import com.example.ui.theme.ModernPurpleLight
import com.example.ui.theme.PastelDeleteBg
import com.example.ui.theme.PastelDeleteText
import com.example.ui.theme.PastelPrimaryBg
import com.example.ui.theme.PastelPrimaryBorder
import com.example.ui.theme.PastelPrimaryText
import com.example.ui.theme.PastelVerifyBg
import com.example.ui.theme.PastelVerifyBorder
import com.example.ui.theme.PastelVerifyText
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AppViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val QUICK_EMOJIS = listOf(
    "😊", "🌹", "❤️", "🤲", "👍", "✨", "🎉", "🙏", "🤝", "🌸", "💬", "😍", "🤍", "💐"
)

private const val LINK_BLOCKED_ALERT =
    "ممنوع إرسال الروابط في الدردشة المباشرة؛ يُسمح بالحروف والأرقام والإيموجي فقط"

@Composable
fun LiveChatScreen(
    viewModel: AppViewModel,
    onNavigateToLogin: () -> Unit,
    onNavigateToMessages: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val messages by viewModel.liveChatMessages.collectAsStateWithLifecycle()
    val identity by viewModel.activeChatIdentity.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoadingLiveChat.collectAsStateWithLifecycle()
    val isSending by viewModel.isSendingLiveChat.collectAsStateWithLifecycle()
    val liveChatError by viewModel.liveChatError.collectAsStateWithLifecycle()
    val showQuickLoginModal by viewModel.showQuickLoginModal.collectAsStateWithLifecycle()
    val isQuickLoginLoading by viewModel.isQuickLoginLoading.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    val remoteConfig by viewModel.appRemoteConfig.collectAsStateWithLifecycle()
    val isAdmin = session.role == com.example.data.model.UserRole.ADMIN

    var inputText by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<PublicChatMessage?>(null) }
    var showEmojiBar by remember { mutableStateOf(false) }
    var dismissedUpgradeBanner by remember { mutableStateOf(false) }
    var linkWarningText by remember { mutableStateOf<String?>(null) }
    var selectedProfileTarget by remember { mutableStateOf<PrivateChatTarget?>(null) }
    var pendingPrivateChatTarget by remember { mutableStateOf<PrivateChatTarget?>(null) }
    var messageToReport by remember { mutableStateOf<PublicChatMessage?>(null) }
    var messageToBlock by remember { mutableStateOf<PublicChatMessage?>(null) }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val showScrollToBottom by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 5 && lastVisible < total - 3
        }
    }

    // Trigger quick login ONCE for new users and start 3-second polling loop while open
    LaunchedEffect(Unit) {
        viewModel.onLiveChatTabEntered()
        while (true) {
            delay(3000L)
            viewModel.refreshLiveChatMessages(silent = true)
        }
    }

    // Auto-scroll smoothly to the latest message when messages update
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            val lastIndex = messages.lastIndex
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            if (lastIndex <= 3 || lastVisible >= lastIndex - 3) {
                listState.animateScrollToItem(lastIndex)
            }
        }
    }

    fun triggerSend() {
        if (identity == null) {
            viewModel.openQuickLoginModal()
            return
        }
        val textToSend = inputText.trim()
        if (textToSend.isBlank()) return

        // Strictly prohibit URLs / links in Live Chat (letters, numbers, emojis only)
        if (containsDisallowedLiveChatLink(textToSend)) {
            linkWarningText = LINK_BLOCKED_ALERT
            viewModel.sendLiveChatMessage(text = textToSend)
            return
        }

        linkWarningText = null
        val replyTarget = replyingTo
        viewModel.sendLiveChatMessage(
            text = textToSend,
            replyTo = replyTarget,
            onSent = {
                inputText = ""
                replyingTo = null
                showEmojiBar = false
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
            .imePadding()
            .testTag("live_chat_screen")
    ) {
        // 1. Clean Top Header Bar
        LiveChatHeader(
            identity = identity,
            messageCount = messages.size,
            isLoading = isLoading,
            onRefreshClick = { viewModel.refreshLiveChatMessages(silent = false) },
            onIdentityClick = {
                if (identity == null) viewModel.openQuickLoginModal()
                else if (identity?.isQuickGuest == true) onNavigateToLogin()
            }
        )

        // Connection Error Banner (if offline)
        AnimatedVisibility(visible = !liveChatError.isNullOrBlank()) {
            Surface(
                color = PastelDeleteBg,
                border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WifiOff,
                            contentDescription = null,
                            tint = PastelDeleteText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = liveChatError ?: "تعذر الاتصال بالإنترنت",
                            fontSize = 12.sp,
                            color = PastelDeleteText,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = "إعادة المحاولة",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = ModernPurple,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { viewModel.refreshLiveChatMessages(silent = false) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Discreet inline Admin Live Chat controls (only visible when logged in as Admin)
        if (isAdmin) {
            Surface(
                color = PastelPrimaryBg.copy(alpha = 0.75f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    com.example.ui.screens.admin.MiniActionChip(
                        label = if (remoteConfig.liveChatLocked) "فتح الدردشة" else "قفل الدردشة",
                        icon = if (remoteConfig.liveChatLocked) androidx.compose.material.icons.Icons.Rounded.LockOpen else androidx.compose.material.icons.Icons.Rounded.Lock,
                        bg = CardSurface,
                        border = PastelPrimaryBorder,
                        contentColor = PastelPrimaryText,
                        onClick = {
                            viewModel.adminUpdateRemoteConfig(
                                if (remoteConfig.liveChatLocked) "تم فتح الكتابة بالدردشة" else "تم قفل الكتابة بالدردشة"
                            ) { it.copy(liveChatLocked = !it.liveChatLocked) }
                        }
                    )
                    com.example.ui.screens.admin.MiniActionChip(
                        label = if (remoteConfig.liveChatEnabled) "إيقاف مؤقت" else "تفعيل الدردشة",
                        icon = androidx.compose.material.icons.Icons.Rounded.Block,
                        bg = CardSurface,
                        border = PastelPrimaryBorder,
                        contentColor = PastelPrimaryText,
                        onClick = {
                            viewModel.adminUpdateRemoteConfig(
                                if (remoteConfig.liveChatEnabled) "تم إيقاف الدردشة مؤقتاً" else "تم تفعيل الدردشة"
                            ) { it.copy(liveChatEnabled = !it.liveChatEnabled) }
                        }
                    )
                }
            }
        }

        // 2. Real-Time Message List (or neutral unavailable screen if disabled for non-admins)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                !remoteConfig.liveChatEnabled && !isAdmin -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Forum,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "الدردشة المباشرة غير متاحة حالياً",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "يرجى المحاولة لاحقاً، يمكنك الاستمرار في تصفح العروض والمراسلة الخاصة.",
                            fontSize = 12.5.sp,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                isLoading && messages.isEmpty() -> {
                    OrbLoadingIndicator(
                        label = "جاري تحميل رسائل الدردشة المباشرة...",
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                messages.isEmpty() -> {
                    LiveChatEmptyState(
                        hasIdentity = identity != null,
                        onStartChatClick = { viewModel.openQuickLoginModal() },
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("live_chat_messages_list")
                    ) {
                        items(
                            items = messages,
                            key = { it.id }
                        ) { msg ->
                            val isOwn = identity != null && msg.senderId == identity?.uid
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                LiveChatMessageCard(
                                    message = msg,
                                    isOwnMessage = isOwn,
                                    onAuthorClick = {
                                        if (!isOwn && msg.senderId.isNotBlank()) {
                                            selectedProfileTarget = PrivateChatTarget(
                                                userId = msg.senderId,
                                                displayName = msg.senderName,
                                                role = msg.senderRole,
                                                avatarUrl = msg.senderAvatar,
                                                gender = msg.senderGender,
                                                country = msg.senderCountry,
                                                sourceMessage = msg
                                            )
                                        }
                                    },
                                    onReplyClick = {
                                        if (identity == null) viewModel.openQuickLoginModal()
                                        else replyingTo = msg
                                    },
                                    onReportClick = { messageToReport = msg },
                                    onBlockClick = { messageToBlock = msg }
                                )
                                if (isAdmin) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        com.example.ui.screens.admin.MiniActionChip(
                                            label = "حذف للجميع",
                                            icon = androidx.compose.material.icons.Icons.Rounded.Delete,
                                            bg = PastelDeleteBg,
                                            border = com.example.ui.theme.PastelDeleteBorder,
                                            contentColor = PastelDeleteText,
                                            onClick = { viewModel.adminDeletePublicChatMessage(msg.id) }
                                        )
                                        if (!msg.isAdmin && msg.senderId.isNotBlank() && msg.senderId !in remoteConfig.bannedUserIds) {
                                            com.example.ui.screens.admin.MiniActionChip(
                                                label = "حظر العضو",
                                                icon = androidx.compose.material.icons.Icons.Rounded.Block,
                                                bg = com.example.ui.theme.PastelEditBg,
                                                border = com.example.ui.theme.PastelEditBorder,
                                                contentColor = com.example.ui.theme.PastelEditText,
                                                onClick = { viewModel.adminBanUserGlobally(msg.senderId, msg.senderName) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Floating scroll-to-bottom button when scrolled up away from newest messages
            androidx.compose.animation.AnimatedVisibility(
                visible = showScrollToBottom && messages.isNotEmpty(),
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(14.dp)
            ) {
                SmallFloatingActionButton(
                    onClick = {
                        coroutineScope.launch {
                            if (messages.isNotEmpty()) {
                                listState.animateScrollToItem(messages.lastIndex)
                            }
                        }
                    },
                    shape = CircleShape,
                    containerColor = CardSurface,
                    contentColor = ModernPurple,
                    modifier = Modifier.testTag("live_chat_scroll_bottom_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "النزول لآخر رسالة"
                    )
                }
            }
        }

        // 3. Dismissible Upgrade Banner for Quick-Access Users
        val showUpgradeBanner = identity?.isQuickGuest == true && !dismissedUpgradeBanner
        AnimatedVisibility(visible = showUpgradeBanner) {
            QuickGuestUpgradeBanner(
                onUpgradeClick = onNavigateToLogin,
                onDismiss = { dismissedUpgradeBanner = true }
            )
        }

        // 4. Bottom Input Bar (respects liveChatEnabled / liveChatLocked silently for non-admins)
        if (!isAdmin && (!remoteConfig.liveChatEnabled || remoteConfig.liveChatLocked)) {
            Surface(
                color = CardSurface,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (!remoteConfig.liveChatEnabled) "الدردشة المباشرة غير متاحة حالياً" else "المحادثة في وضع القراءة فقط حالياً",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                )
            }
        } else {
            LiveChatInputBar(
                inputText = inputText,
                onInputChange = { value ->
                    inputText = value
                    if (linkWarningText != null && !containsDisallowedLiveChatLink(value)) {
                        linkWarningText = null
                    }
                },
                hasIdentity = identity != null,
                replyingTo = replyingTo,
                onCancelReply = { replyingTo = null },
                linkWarningText = linkWarningText,
                onDismissLinkWarning = { linkWarningText = null },
                showEmojiBar = showEmojiBar,
                onToggleEmojiBar = { showEmojiBar = !showEmojiBar },
                onEmojiSelected = { emoji ->
                    if (identity == null) {
                        viewModel.openQuickLoginModal()
                    } else {
                        inputText += emoji
                    }
                },
                onRequestQuickLogin = { viewModel.openQuickLoginModal() },
                isSending = isSending,
                onSendClick = { triggerSend() }
            )
        }
    }

    // Message Author Mini-Profile Dialog with "دردشة خاصة" button
    selectedProfileTarget?.let { target ->
        ChatUserProfileDialog(
            target = target,
            onDismiss = { selectedProfileTarget = null },
            onStartPrivateChat = {
                selectedProfileTarget = null
                if (identity == null) {
                    pendingPrivateChatTarget = target
                    viewModel.openQuickLoginModal()
                } else {
                    viewModel.startOrOpenPrivateChatWithUser(
                        target = target,
                        onOpenChatScreen = onNavigateToMessages
                    )
                }
            },
            onReportClick = target.sourceMessage?.let { srcMsg ->
                {
                    selectedProfileTarget = null
                    messageToReport = srcMsg
                }
            },
            onBlockClick = target.sourceMessage?.let { srcMsg ->
                {
                    selectedProfileTarget = null
                    messageToBlock = srcMsg
                }
            }
        )
    }

    // Quick Login Dialog (One-time for new users)
    if (showQuickLoginModal) {
        QuickLoginDialog(
            isLoading = isQuickLoginLoading,
            onDismiss = {
                pendingPrivateChatTarget = null
                viewModel.dismissQuickLoginModal()
            },
            onSubmitNickname = { nickname, onError ->
                viewModel.completeQuickLogin(
                    nickname = nickname,
                    onError = onError,
                    onSuccess = {
                        val pending = pendingPrivateChatTarget
                        pendingPrivateChatTarget = null
                        if (pending != null) {
                            viewModel.startOrOpenPrivateChatWithUser(
                                target = pending,
                                onOpenChatScreen = onNavigateToMessages
                            )
                        }
                    }
                )
            }
        )
    }

    // Report Message Dialog
    messageToReport?.let { targetMsg ->
        ReportMessageDialog(
            message = targetMsg,
            onDismiss = { messageToReport = null },
            onConfirmReport = { reason ->
                viewModel.reportLiveChatMessage(targetMsg, reason)
                messageToReport = null
            }
        )
    }

    // Block User Confirmation Dialog
    messageToBlock?.let { targetMsg ->
        AlertDialog(
            onDismissRequest = { messageToBlock = null },
            containerColor = CardSurface,
            shape = RoundedCornerShape(24.dp),
            icon = {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(PastelDeleteBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Block,
                        contentDescription = "حظر",
                        tint = PastelDeleteText,
                        modifier = Modifier.size(22.dp)
                    )
                }
            },
            title = {
                Text(
                    text = "حظر المستخدم (${targetMsg.senderName})",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Text(
                    text = "هل أنت متأكد من رغبتك في حظر هذا المستخدم؟ سيتم إخفاء جميع رسائله عنك فوراً وحفظ الحظر في قاعدة البيانات.",
                    fontSize = 13.5.sp,
                    color = TextSecondary,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.blockLiveChatUser(
                            targetUserId = targetMsg.senderId,
                            targetUserName = targetMsg.senderName,
                            messageId = targetMsg.id
                        )
                        messageToBlock = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PastelDeleteText),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("confirm_block_button")
                ) {
                    Text("تأكيد الحظر", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { messageToBlock = null },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("إلغاء", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun LiveChatHeader(
    identity: ActiveChatIdentity?,
    messageCount: Int,
    isLoading: Boolean,
    onRefreshClick: () -> Unit,
    onIdentityClick: () -> Unit
) {
    Surface(
        color = CardSurface,
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(listOf(ModernPurple, ModernPurpleDark))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Forum,
                            contentDescription = "دردشة مباشرة",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "دردشة مباشرة",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = PastelVerifyBg,
                                border = BorderStroke(1.dp, PastelVerifyBorder.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF10B981))
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "مباشر",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PastelVerifyText
                                    )
                                }
                            }
                        }

                        Text(
                            text = if (identity != null) {
                                "مرحباً ${identity.displayName} • $messageCount رسالة"
                            } else {
                                "غرفة التواصل العام للأعضاء والخطابات"
                            },
                            fontSize = 11.5.sp,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable(onClick = onIdentityClick)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (identity == null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ModernPurpleLight,
                            border = BorderStroke(1.dp, GroomCardBorder),
                            modifier = Modifier
                                .clickable(onClick = onIdentityClick)
                                .testTag("header_quick_login_chip")
                        ) {
                            Text(
                                text = "دخول سريع",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = ModernPurple,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onRefreshClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("live_chat_refresh_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = ModernPurple,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "تحديث الرسائل",
                                tint = ModernPurple,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = DividerLight, thickness = 1.dp)
        }
    }
}

@Composable
private fun LiveChatMessageCard(
    message: PublicChatMessage,
    isOwnMessage: Boolean,
    onAuthorClick: () -> Unit,
    onReplyClick: () -> Unit,
    onReportClick: () -> Unit,
    onBlockClick: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val roleBorderColor = when {
        message.isAdmin -> ModernPurpleDark
        message.isMatchmaker -> PastelVerifyBorder
        isOwnMessage -> ModernPurple
        else -> GroomCardBorder
    }

    val cardBorderColor = when {
        isOwnMessage -> GroomCardBorder
        message.isMatchmaker -> PastelVerifyBorder.copy(alpha = 0.65f)
        message.isAdmin -> PastelPrimaryBorder.copy(alpha = 0.7f)
        else -> Color(0xFFE2E8F0)
    }

    val cardBgColor = if (isOwnMessage) Color(0xFFFAF8FF) else CardSurface

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBgColor),
        border = BorderStroke(1.dp, cardBorderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_chat_message_card_${message.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.Top
        ) {
            // RIGHT (Start in RTL): Clickable Circular Avatar + colored ring + small badge below
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !isOwnMessage, onClick = onAuthorClick)
                    .testTag("live_chat_avatar_${message.id}"),
                contentAlignment = Alignment.BottomCenter
            ) {
                if (message.senderAvatar.isNotBlank()) {
                    MatchmakerAvatar(
                        fullName = message.senderName,
                        avatarUrl = message.senderAvatar,
                        size = 44.dp,
                        fontSize = 16.sp,
                        borderWidth = 2.dp,
                        initialsCount = 1
                    )
                } else {
                    val avatarBg = when {
                        message.isAdmin -> PastelPrimaryBg
                        message.isMatchmaker -> PastelVerifyBg
                        else -> ModernPurpleLight
                    }
                    val avatarTextCol = when {
                        message.isAdmin -> ModernPurpleDark
                        message.isMatchmaker -> PastelVerifyText
                        else -> ModernPurple
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(avatarBg)
                            .border(2.dp, roleBorderColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = message.senderName.trim().take(1).ifBlank { "ع" },
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = avatarTextCol
                        )
                    }
                }

                // Small status/role badge at the bottom of the avatar
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .padding(1.5.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                message.isAdmin -> ModernPurpleDark
                                message.isMatchmaker -> Color(0xFF10B981)
                                else -> ModernPurple
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            message.isAdmin -> Icons.Filled.AdminPanelSettings
                            message.isMatchmaker -> Icons.Filled.Verified
                            else -> Icons.Filled.Person
                        },
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // CENTER: Clickable Sender Name + Role Badge + Quoted Reply + Text (No Images)
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = message.senderName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (!isOwnMessage) ModernPurpleDark else TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(enabled = !isOwnMessage, onClick = onAuthorClick)
                            .testTag("live_chat_sender_name_${message.id}")
                    )

                    RoleBadgePill(message = message)

                    Text(
                        text = if (message.isPending) "جاري الإرسال..." else formatChatTime(message.createdAtMillis),
                        fontSize = 10.5.sp,
                        color = TextMuted
                    )
                }

                // Quoted reply preview if replying to another message
                if (!message.replyToText.isNullOrBlank() || !message.replyToSender.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF3EEFF),
                        border = BorderStroke(1.dp, GroomCardBorder.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(26.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(ModernPurple)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                if (!message.replyToSender.isNullOrBlank()) {
                                    Text(
                                        text = "رداً على ${message.replyToSender}",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ModernPurple
                                    )
                                }
                                Text(
                                    text = message.replyToText ?: "",
                                    fontSize = 11.5.sp,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Message text content — explicit high-contrast dark ink on white card
                if (message.content.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = message.content,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF111827),
                        lineHeight = 22.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            // LEFT (End in RTL): Circular Reply button (↩) & Overflow Menu (⋮)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onReplyClick,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("reply_message_button_${message.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(ModernPurpleLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Reply,
                            contentDescription = "رد على الرسالة",
                            tint = ModernPurple,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (!isOwnMessage) {
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("more_message_button_${message.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "خيارات الرسالة",
                                tint = TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = CardSurface
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "عرض الملف / دردشة خاصة",
                                        fontSize = 13.sp,
                                        color = ModernPurple,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = null,
                                        tint = ModernPurple,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onAuthorClick()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "الإبلاغ عن الرسالة",
                                        fontSize = 13.sp,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Medium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Flag,
                                        contentDescription = null,
                                        tint = Color(0xFFD97706),
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onReportClick()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "حظر المستخدم",
                                        fontSize = 13.sp,
                                        color = PastelDeleteText,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Block,
                                        contentDescription = null,
                                        tint = PastelDeleteText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onBlockClick()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleBadgePill(message: PublicChatMessage) {
    val (bg, textCol) = when {
        message.isAdmin -> ModernPurpleDark to Color.White
        message.isMatchmaker -> PastelVerifyBg to PastelVerifyText
        else -> PastelPrimaryBg to PastelPrimaryText
    }
    Surface(
        shape = RoundedCornerShape(50.dp),
        color = bg
    ) {
        Text(
            text = message.roleBadgeLabel,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = textCol,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun QuickGuestUpgradeBanner(
    onUpgradeClick: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ModernPurpleLight,
        border = BorderStroke(1.dp, GroomCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clickable(onClick = onUpgradeClick)
            .testTag("quick_guest_upgrade_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "أكمل تسجيلك الآن — احتفظ باسمك واستمتع بجميع المزايا",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = ModernPurpleDark,
                    lineHeight = 16.sp
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "إخفاء الشريط",
                    tint = ModernPurple,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun LiveChatInputBar(
    inputText: String,
    onInputChange: (String) -> Unit,
    hasIdentity: Boolean,
    replyingTo: PublicChatMessage?,
    onCancelReply: () -> Unit,
    linkWarningText: String?,
    onDismissLinkWarning: () -> Unit,
    showEmojiBar: Boolean,
    onToggleEmojiBar: () -> Unit,
    onEmojiSelected: (String) -> Unit,
    onRequestQuickLogin: () -> Unit,
    isSending: Boolean,
    onSendClick: () -> Unit
) {
    val shakeOffset = remember { Animatable(0f) }
    val shakeScope = rememberCoroutineScope()

    fun triggerSendOrShake() {
        if (hasIdentity && inputText.isBlank()) {
            shakeScope.launch {
                val offsets = listOf(-14f, 14f, -10f, 10f, -6f, 6f, 0f)
                offsets.forEach { target ->
                    shakeOffset.animateTo(target, animationSpec = tween(durationMillis = 42))
                }
            }
        } else {
            onSendClick()
        }
    }

    Surface(
        color = CardSurface,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            // Link Blocking Alert Strip
            AnimatedVisibility(visible = !linkWarningText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PastelDeleteBg,
                    border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .testTag("live_chat_link_blocked_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = "تنبيه روابط",
                                tint = PastelDeleteText,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = linkWarningText.orEmpty(),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = PastelDeleteText,
                                lineHeight = 16.sp
                            )
                        }
                        IconButton(
                            onClick = onDismissLinkWarning,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "إغلاق التنبيه",
                                tint = PastelDeleteText,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            // Reply Preview Bar
            AnimatedVisibility(visible = replyingTo != null) {
                replyingTo?.let { target ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ModernPurpleLight,
                        border = BorderStroke(1.dp, GroomCardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "الرد على ${target.senderName}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ModernPurple
                                )
                                Text(
                                    text = target.content,
                                    fontSize = 12.sp,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = onCancelReply,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "إلغاء الرد",
                                    tint = ModernPurple,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Quick Emoji Strip
            AnimatedVisibility(visible = showEmojiBar) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QUICK_EMOJIS.forEach { emoji ->
                        Surface(
                            shape = CircleShape,
                            color = InputBackground,
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier
                                .size(38.dp)
                                .clickable { onEmojiSelected(emoji) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = emoji, fontSize = 18.sp)
                            }
                        }
                    }
                }
            }

            // Main Composer Row (Letters, Numbers, Emojis ONLY — NO image upload button)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Emoji toggle button
                IconButton(
                    onClick = onToggleEmojiBar,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("live_chat_emoji_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Mood,
                        contentDescription = "إيموجي",
                        tint = if (showEmojiBar) ModernPurple else TextMuted,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Text Field
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { value ->
                            if (!hasIdentity) {
                                onRequestQuickLogin()
                            } else if (value.length <= 1000) {
                                onInputChange(value)
                            }
                        },
                        textStyle = LocalTextStyle.current.copy(
                            color = Color(0xFF111827),
                            fontSize = 15.sp,
                            lineHeight = 22.sp
                        ),
                        placeholder = {
                            Text(
                                text = "اكتب هنا...",
                                fontSize = 14.sp,
                                color = Color(0xFF6B7280),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        maxLines = 4,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ModernPurple,
                            unfocusedBorderColor = Color(0xFFD8DEE9),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = InputBackground,
                            cursorColor = ModernPurple,
                            focusedTextColor = Color(0xFF111827),
                            unfocusedTextColor = Color(0xFF111827),
                            focusedPlaceholderColor = Color(0xFF6B7280),
                            unfocusedPlaceholderColor = Color(0xFF6B7280)
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { triggerSendOrShake() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("live_chat_message_input")
                    )

                    if (!hasIdentity) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clip(RoundedCornerShape(24.dp))
                                .clickable(onClick = onRequestQuickLogin)
                        )
                    }
                }

                // Circular Purple Send Button
                val canSend = !isSending && inputText.isNotBlank()
                Surface(
                    shape = CircleShape,
                    color = if (canSend || !hasIdentity) ModernPurple else ModernPurple.copy(alpha = 0.45f),
                    shadowElevation = if (canSend) 4.dp else 0.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !isSending, onClick = { triggerSendOrShake() })
                        .testTag("live_chat_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isSending) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "إرسال",
                                tint = Color.White,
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
private fun LiveChatEmptyState(
    hasIdentity: Boolean,
    onStartChatClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(ModernPurpleLight),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Forum,
                contentDescription = null,
                tint = ModernPurple,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "مرحباً بك في الدردشة المباشرة",
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "كن أول من يبدأ الحديث والتعارف الراقي مع الأعضاء والخطابات المعتمدات.",
            fontSize = 13.sp,
            color = TextMuted,
            textAlign = TextAlign.Center,
            lineHeight = 19.sp
        )
        if (!hasIdentity) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onStartChatClick,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ModernPurple),
                modifier = Modifier.height(48.dp)
            ) {
                Text("دخول سريع وبدء الدردشة", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun formatChatTime(timestampMillis: Long): String {
    return try {
        val sdf = SimpleDateFormat("hh:mm a", Locale("ar"))
        sdf.format(Date(timestampMillis))
    } catch (_: Exception) {
        ""
    }
}
