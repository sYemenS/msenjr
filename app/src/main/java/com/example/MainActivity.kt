package com.example

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ListingWithMatchmaker
import com.example.data.model.LocalAppName
import com.example.data.model.UserRole
import com.example.ui.components.GuidelinesDialog
import com.example.ui.components.KhatabaFeePaymentConfirmedDialog
import com.example.ui.components.shareListing
import com.example.ui.screens.admin.AdminDashboardScreen
import com.example.ui.screens.auth.LoginScreen
import com.example.ui.screens.directory.DirectoryScreen
import com.example.ui.screens.feed.FeedScreen
import com.example.ui.screens.feed.ListingDetailDialog
import com.example.ui.screens.livechat.LiveChatScreen
import com.example.ui.screens.matchmaker.MatchmakerDashboardScreen
import com.example.ui.screens.matchmaker.MatchmakerProfileScreen
import com.example.ui.screens.messages.EmailVerificationRequiredDialog
import com.example.ui.screens.messages.MessagesScreen
import com.example.ui.screens.user.FavoritesAndRequestsScreen
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ModernPurple
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.PastelPrimaryBg
import com.example.ui.theme.TextMuted
import com.example.ui.viewmodel.AppViewModel
import kotlinx.coroutines.flow.collectLatest

enum class ScreenTab {
    FEED,
    DIRECTORY,
    LIVE_CHAT,
    MESSAGES,
    MY_REQUESTS,
    DASHBOARD_OR_LOGIN
}

data class NavHistoryEntry(
    val tab: ScreenTab,
    val matchmakerId: Long = -1L
)

class MainActivity : ComponentActivity() {

    private val viewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        // Modern Android 15 (SDK 35) compatible cutout & system bar icon appearance
        // (replaces deprecated setStatusBarColor, setNavigationBarColor, and LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
        }
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        setContent {
            val dynamicAppName by viewModel.appName.collectAsStateWithLifecycle()
            MyApplicationTheme {
                // Ensure RTL layout for Arabic and provide dynamic App Name across all screens
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalAppName provides dynamicAppName
                ) {
                    ArabMatchmakerApp(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun ArabMatchmakerApp(viewModel: AppViewModel) {
    val context = LocalContext.current
    val session by viewModel.session.collectAsStateWithLifecycle()
    val bookmarkedIds by viewModel.bookmarkedIds.collectAsStateWithLifecycle()
    val submittedInquiries by viewModel.mySubmittedInquiries.collectAsStateWithLifecycle()
    val feeBillingState by viewModel.playBillingManager.feeUiState.collectAsStateWithLifecycle()
    val totalUnreadMessages by viewModel.totalUnreadMessagesCount.collectAsStateWithLifecycle()
    val activeConversationId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val showEmailVerificationDialog by viewModel.showEmailVerificationRequiredDialog.collectAsStateWithLifecycle()
    val showQuickLoginModal by viewModel.showQuickLoginModal.collectAsStateWithLifecycle()
    val remoteConfig by viewModel.appRemoteConfig.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Automatically direct logged-in Matchmaker or Admin to their dashboard on app launch
    var currentTab by remember {
        mutableStateOf(
            if (session.role == UserRole.MATCHMAKER || session.role == UserRole.ADMIN) {
                ScreenTab.DASHBOARD_OR_LOGIN
            } else {
                ScreenTab.FEED
            }
        )
    }
    var selectedListingItem by remember { mutableStateOf<ListingWithMatchmaker?>(null) }
    var viewingMatchmakerId by remember { mutableLongStateOf(-1L) }
    var showGuidelinesDialog by remember { mutableStateOf(false) }

    // Navigation history stack for hardware Back button support across tabs and sub-screens
    val navigationHistory = remember { mutableStateListOf<NavHistoryEntry>() }

    fun navigateToTab(targetTab: ScreenTab) {
        if (targetTab != ScreenTab.MESSAGES && activeConversationId != null) {
            viewModel.closeActiveConversation()
        }
        if (viewingMatchmakerId == -1L && currentTab == targetTab) return
        if (targetTab == ScreenTab.FEED) {
            navigationHistory.clear()
        } else {
            val currentEntry = NavHistoryEntry(currentTab, viewingMatchmakerId)
            navigationHistory.removeAll { it.tab == targetTab && it.matchmakerId == -1L }
            if (navigationHistory.lastOrNull() != currentEntry) {
                navigationHistory.add(currentEntry)
            }
        }
        viewingMatchmakerId = -1L
        currentTab = targetTab
    }

    fun openMatchmakerProfile(matchmakerId: Long) {
        if (viewingMatchmakerId == matchmakerId) return
        val currentEntry = NavHistoryEntry(currentTab, viewingMatchmakerId)
        if (navigationHistory.lastOrNull() != currentEntry) {
            navigationHistory.add(currentEntry)
        }
        viewingMatchmakerId = matchmakerId
    }

    fun navigateBackFromSubScreen() {
        val lastIndex = navigationHistory.indexOfLast { it.matchmakerId != viewingMatchmakerId }
        if (lastIndex >= 0) {
            val prev = navigationHistory.removeAt(lastIndex)
            while (navigationHistory.size > lastIndex) {
                navigationHistory.removeAt(navigationHistory.lastIndex)
            }
            currentTab = prev.tab
            viewingMatchmakerId = prev.matchmakerId
        } else {
            viewingMatchmakerId = -1L
        }
    }

    // Hardware Back Button handler: closes open modals, sub-screens, or returns to previous tab/Home screen.
    // Only allows exiting the app when already at the Root/Home Screen (ScreenTab.FEED) with nothing open.
    val canInterceptBack = showQuickLoginModal ||
        showEmailVerificationDialog ||
        feeBillingState.showConfirmationDialog ||
        showGuidelinesDialog ||
        selectedListingItem != null ||
        (currentTab == ScreenTab.MESSAGES && activeConversationId != null) ||
        viewingMatchmakerId != -1L ||
        navigationHistory.isNotEmpty() ||
        currentTab != ScreenTab.FEED

    BackHandler(enabled = canInterceptBack) {
        when {
            showQuickLoginModal -> {
                viewModel.dismissQuickLoginModal()
            }
            showEmailVerificationDialog -> {
                viewModel.dismissEmailVerificationRequiredDialog()
            }
            feeBillingState.showConfirmationDialog -> {
                viewModel.playBillingManager.dismissFeeConfirmationDialog()
            }
            showGuidelinesDialog -> {
                showGuidelinesDialog = false
            }
            selectedListingItem != null -> {
                selectedListingItem = null
            }
            currentTab == ScreenTab.MESSAGES && activeConversationId != null -> {
                viewModel.closeActiveConversation()
            }
            navigationHistory.isNotEmpty() -> {
                val previous = navigationHistory.removeAt(navigationHistory.lastIndex)
                currentTab = previous.tab
                viewingMatchmakerId = previous.matchmakerId
            }
            viewingMatchmakerId != -1L -> {
                viewingMatchmakerId = -1L
            }
            currentTab != ScreenTab.FEED -> {
                currentTab = ScreenTab.FEED
            }
        }
    }

    // Listen for snackbar notifications
    LaunchedEffect(Unit) {
        viewModel.messageEvents.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(feeBillingState.statusMessage) {
        val statusMsg = feeBillingState.statusMessage
        if (!statusMsg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(statusMsg)
            viewModel.playBillingManager.clearFeeStatusMessage()
        }
    }

    // Hide the floating bottom bar when inside an active chat conversation, matchmaker profile,
    // or while the soft keyboard (IME) is open inside LIVE_CHAT or MESSAGES
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val isInsideActiveChat = currentTab == ScreenTab.MESSAGES && activeConversationId != null
    val hideBottomBarForKeyboard = isImeVisible &&
        (currentTab == ScreenTab.LIVE_CHAT || currentTab == ScreenTab.MESSAGES)
    val shouldShowFloatingBottomBar = viewingMatchmakerId == -1L &&
        !isInsideActiveChat &&
        !hideBottomBarForKeyboard

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = AppBackground,
        contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (shouldShowFloatingBottomBar) {
                ModernFloatingBottomBar(
                    currentTab = currentTab,
                    sessionRole = session.role,
                    unreadMessagesCount = totalUnreadMessages,
                    savedItemsCount = bookmarkedIds.size + submittedInquiries.size,
                    onTabSelected = { targetTab -> navigateToTab(targetTab) }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            if (viewingMatchmakerId != -1L) {
                // Matchmaker Profile Screen
                MatchmakerProfileScreen(
                    matchmakerId = viewingMatchmakerId,
                    viewModel = viewModel,
                    onBack = { navigateBackFromSubScreen() },
                    onListingSelected = { item -> selectedListingItem = item },
                    onNavigateToMessages = {
                        viewingMatchmakerId = -1L
                        navigateToTab(ScreenTab.MESSAGES)
                    }
                )
            } else {
                when (currentTab) {
                    ScreenTab.FEED -> {
                        FeedScreen(
                            viewModel = viewModel,
                            onListingSelected = { item -> selectedListingItem = item },
                            onMatchmakerSelected = { mmId -> openMatchmakerProfile(mmId) },
                            onNavigateToDirectory = { navigateToTab(ScreenTab.DIRECTORY) },
                            onNavigateToMessages = { navigateToTab(ScreenTab.MESSAGES) },
                            onOpenGuidelines = { showGuidelinesDialog = true }
                        )
                    }

                    ScreenTab.DIRECTORY -> {
                        DirectoryScreen(
                            viewModel = viewModel,
                            onMatchmakerSelected = { mmId -> openMatchmakerProfile(mmId) },
                            onNavigateToMessages = { navigateToTab(ScreenTab.MESSAGES) }
                        )
                    }

                    ScreenTab.LIVE_CHAT -> {
                        LiveChatScreen(
                            viewModel = viewModel,
                            onNavigateToLogin = { navigateToTab(ScreenTab.DASHBOARD_OR_LOGIN) },
                            onNavigateToMessages = { navigateToTab(ScreenTab.MESSAGES) }
                        )
                    }

                    ScreenTab.MESSAGES -> {
                        MessagesScreen(
                            viewModel = viewModel,
                            onNavigateToLogin = { navigateToTab(ScreenTab.DASHBOARD_OR_LOGIN) },
                            onNavigateToDirectory = { navigateToTab(ScreenTab.DIRECTORY) },
                            onNavigateToFeed = { navigateToTab(ScreenTab.FEED) },
                            onOpenMatchmakerProfile = { mmId -> openMatchmakerProfile(mmId) }
                        )
                    }

                    ScreenTab.MY_REQUESTS -> {
                        FavoritesAndRequestsScreen(
                            viewModel = viewModel,
                            onNavigateToFeed = { navigateToTab(ScreenTab.FEED) },
                            onNavigateToDirectory = { navigateToTab(ScreenTab.DIRECTORY) },
                            onViewMatchmakerProfile = { mmId -> openMatchmakerProfile(mmId) },
                            onNavigateToMessages = { navigateToTab(ScreenTab.MESSAGES) }
                        )
                    }

                    ScreenTab.DASHBOARD_OR_LOGIN -> {
                        when (session.role) {
                            UserRole.ADMIN -> {
                                AdminDashboardScreen(viewModel = viewModel)
                            }
                            UserRole.MATCHMAKER -> {
                                MatchmakerDashboardScreen(viewModel = viewModel)
                            }
                            UserRole.VISITOR -> {
                                LoginScreen(
                                    viewModel = viewModel,
                                    onLoginSuccess = {
                                        if (viewModel.session.value.role == UserRole.VISITOR) {
                                            navigateToTab(ScreenTab.FEED)
                                        } else {
                                            currentTab = ScreenTab.DASHBOARD_OR_LOGIN
                                        }
                                    },
                                    onNavigateToMessages = {
                                        navigateToTab(ScreenTab.MESSAGES)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Full Listing Detail Modal Dialog
            selectedListingItem?.let { item ->
                val isFav = bookmarkedIds.contains(item.listing.id)
                ListingDetailDialog(
                    item = item,
                    isBookmarked = isFav,
                    onToggleBookmark = { viewModel.toggleBookmark(item.listing.id) },
                    onShare = { shareListing(context, item) },
                    onDismiss = { selectedListingItem = null },
                    onViewMatchmakerProfile = { mmId ->
                        selectedListingItem = null
                        openMatchmakerProfile(mmId)
                    },
                    onInAppChatClick = item.matchmaker?.let { mm ->
                        {
                            viewModel.startOrOpenConversationWithMatchmaker(
                                matchmaker = mm,
                                listing = item.listing,
                                onOpenChatScreen = {
                                    selectedListingItem = null
                                    viewingMatchmakerId = -1L
                                    navigateToTab(ScreenTab.MESSAGES)
                                }
                            )
                        }
                    }
                )
            }

            // Guidelines Dialog
            if (showGuidelinesDialog) {
                GuidelinesDialog(
                    onDismiss = { showGuidelinesDialog = false },
                    customGuidelinesText = remoteConfig.customGuidelinesText
                )
            }

            // Maintenance Mode Overlay (non-admin users only; Admin retains full control)
            if (remoteConfig.maintenanceMode &&
                session.role != UserRole.ADMIN &&
                currentTab != ScreenTab.DASHBOARD_OR_LOGIN
            ) {
                Surface(
                    color = AppBackground,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = CardSurface,
                            border = BorderStroke(1.5.dp, ModernPurple.copy(alpha = 0.25f)),
                            shadowElevation = 3.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = ModernPurple,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = "تحديثات وتحسينات جارية",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = com.example.ui.theme.TextPrimary
                                )
                                Text(
                                    text = remoteConfig.maintenanceMessage.ifBlank {
                                        "نعمل حالياً على تحديث وتحسين خدمات التطبيق، يرجى المحاولة بعد قليل."
                                    },
                                    fontSize = 13.5.sp,
                                    color = com.example.ui.theme.TextSecondary,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    lineHeight = 21.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "دخول الحساب",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ModernPurple,
                                    modifier = Modifier
                                        .clickable { navigateToTab(ScreenTab.DASHBOARD_OR_LOGIN) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Email Verification Required Dialog when unverified visitor taps "💬 مراسلة الخطابة داخل التطبيق"
            if (showEmailVerificationDialog) {
                EmailVerificationRequiredDialog(
                    onDismiss = { viewModel.dismissEmailVerificationRequiredDialog() },
                    onNavigateToEmailLogin = {
                        viewModel.dismissEmailVerificationRequiredDialog()
                        selectedListingItem = null
                        viewingMatchmakerId = -1L
                        navigateToTab(ScreenTab.DASHBOARD_OR_LOGIN)
                    }
                )
            }

            // Matchmaker Fee Payment Confirmation Dialog (Google Play Billing - khataba_fee)
            if (feeBillingState.showConfirmationDialog) {
                KhatabaFeePaymentConfirmedDialog(
                    matchmakerName = feeBillingState.confirmedMatchmakerName,
                    matchmakerWhatsapp = feeBillingState.confirmedMatchmakerWhatsapp,
                    orderId = feeBillingState.confirmedOrderId,
                    onDismiss = {
                        viewModel.playBillingManager.dismissFeeConfirmationDialog()
                    }
                )
            }
        }
    }
}

/**
 * Modern Floating Bottom Bar:
 * - RoundedCornerShape(28.dp)
 * - Horizontal margin 14.dp, bottom margin 10.dp above system navigation bar
 * - Pure white background (#FFFFFF), shadowElevation = 12.dp, 1.dp border (#E2E8F0)
 * - 5 balanced RTL tabs with soft purple pill (#EDE9FE) and #6C2BD9 icon/text when selected
 */
@Composable
fun ModernFloatingBottomBar(
    currentTab: ScreenTab,
    sessionRole: UserRole,
    unreadMessagesCount: Int,
    savedItemsCount: Int,
    onTabSelected: (ScreenTab) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 14.dp, end = 14.dp, bottom = 10.dp, top = 4.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = CardSurface, // Pure White #FFFFFF
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("main_bottom_nav")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. عروض الزواج
                val isFeedSelected = currentTab == ScreenTab.FEED
                FloatingBottomNavItem(
                    label = "عروض الزواج",
                    icon = if (isFeedSelected) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    selected = isFeedSelected,
                    badgeCount = 0,
                    badgeColor = ModernPurple,
                    onClick = { onTabSelected(ScreenTab.FEED) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_tab_feed")
                )

                // 2. دليل الخطابات
                val isDirSelected = currentTab == ScreenTab.DIRECTORY
                FloatingBottomNavItem(
                    label = "دليل الخطابات",
                    icon = if (isDirSelected) Icons.Filled.People else Icons.Outlined.PeopleOutline,
                    selected = isDirSelected,
                    badgeCount = 0,
                    badgeColor = ModernPurple,
                    onClick = { onTabSelected(ScreenTab.DIRECTORY) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_tab_directory")
                )

                // 3. دردشة مباشرة (directly next to دليل الخطابات)
                val isLiveChatSelected = currentTab == ScreenTab.LIVE_CHAT
                FloatingBottomNavItem(
                    label = "دردشة مباشرة",
                    icon = if (isLiveChatSelected) Icons.Filled.Forum else Icons.Outlined.Forum,
                    selected = isLiveChatSelected,
                    badgeCount = 0,
                    badgeColor = ModernPurple,
                    onClick = { onTabSelected(ScreenTab.LIVE_CHAT) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_tab_live_chat")
                )

                // 4. المراسلات (with Red Badge #EF4444 for unread incoming messages)
                val isMessagesSelected = currentTab == ScreenTab.MESSAGES
                FloatingBottomNavItem(
                    label = "المراسلات",
                    icon = if (isMessagesSelected) Icons.Filled.Chat else Icons.Outlined.ChatBubbleOutline,
                    selected = isMessagesSelected,
                    badgeCount = unreadMessagesCount,
                    badgeColor = Color(0xFFEF4444),
                    onClick = { onTabSelected(ScreenTab.MESSAGES) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_tab_messages")
                )

                // 5. المفضلة وطلباتي
                val isRequestsSelected = currentTab == ScreenTab.MY_REQUESTS
                FloatingBottomNavItem(
                    label = "المفضلة",
                    icon = if (isRequestsSelected) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    selected = isRequestsSelected,
                    badgeCount = savedItemsCount,
                    badgeColor = ModernPurple,
                    onClick = { onTabSelected(ScreenTab.MY_REQUESTS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_tab_my_requests")
                )

                // 6. حسابي / الإدارة
                val isRoleSelected = currentTab == ScreenTab.DASHBOARD_OR_LOGIN
                val (roleLabel, roleIcon) = when (sessionRole) {
                    UserRole.ADMIN -> "الإدارة" to (if (isRoleSelected) Icons.Filled.AdminPanelSettings else Icons.Outlined.AdminPanelSettings)
                    UserRole.MATCHMAKER -> "حسابي" to (if (isRoleSelected) Icons.Filled.AccountCircle else Icons.Outlined.AccountCircle)
                    UserRole.VISITOR -> "حسابي" to (if (isRoleSelected) Icons.Filled.AccountCircle else Icons.Outlined.AccountCircle)
                }

                FloatingBottomNavItem(
                    label = roleLabel,
                    icon = roleIcon,
                    selected = isRoleSelected,
                    badgeCount = 0,
                    badgeColor = ModernPurple,
                    onClick = { onTabSelected(ScreenTab.DASHBOARD_OR_LOGIN) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_tab_role")
                )
            }
        }
    }
}

@Composable
private fun FloatingBottomNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    badgeCount: Int,
    badgeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .padding(vertical = 3.dp, horizontal = 1.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50.dp))
                .background(if (selected) PastelPrimaryBg else Color.Transparent)
                .padding(horizontal = 9.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            BadgedBox(
                badge = {
                    if (badgeCount > 0) {
                        Badge(
                            containerColor = badgeColor,
                            contentColor = Color.White
                        ) {
                            Text(
                                text = badgeCount.toString(),
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) ModernPurple else TextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) ModernPurple else TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
