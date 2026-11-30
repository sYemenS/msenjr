package com.example.ui.screens.user

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DirectInquiryEntity
import com.example.data.model.ListingWithMatchmaker
import com.example.data.model.MatchmakerEntity
import com.example.ui.components.GuidelinesDialog
import com.example.ui.components.ListingCard
import com.example.ui.components.ModernStatusDotBadge
import com.example.ui.components.openWhatsApp
import com.example.ui.components.shareListing
import com.example.ui.screens.feed.ListingDetailDialog
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ModernPurple
import com.example.ui.theme.ModernPurpleDark
import com.example.ui.theme.PastelDeleteBg
import com.example.ui.theme.PastelDeleteBorder
import com.example.ui.theme.PastelDeleteText
import com.example.ui.theme.PastelEditBg
import com.example.ui.theme.PastelEditBorder
import com.example.ui.theme.PastelEditText
import com.example.ui.theme.PastelPrimaryBg
import com.example.ui.theme.PastelPrimaryBorder
import com.example.ui.theme.PastelPrimaryText
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AppViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FavoritesAndRequestsScreen(
    viewModel: AppViewModel,
    onNavigateToFeed: () -> Unit,
    onNavigateToDirectory: () -> Unit,
    onViewMatchmakerProfile: (Long) -> Unit,
    onNavigateToMessages: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedListingForDetail by remember { mutableStateOf<ListingWithMatchmaker?>(null) }
    var showGuidelinesDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedListingForDetail != null || showGuidelinesDialog || selectedTab != 0) {
        when {
            selectedListingForDetail != null -> selectedListingForDetail = null
            showGuidelinesDialog -> showGuidelinesDialog = false
            selectedTab != 0 -> selectedTab = 0
        }
    }

    val bookmarkedListings by viewModel.bookmarkedListings.collectAsState()
    val submittedInquiries by viewModel.mySubmittedInquiries.collectAsState()
    val allMatchmakers by viewModel.allMatchmakers.collectAsState()
    val bookmarkedIds by viewModel.bookmarkedIds.collectAsState()

    val matchmakerMap = remember(allMatchmakers) {
        allMatchmakers.associateBy { it.id }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
            .testTag("favorites_and_requests_screen")
    ) {
        // Tab Header
        Surface(
            color = CardSurface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = CardSurface,
                contentColor = ModernPurple,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = ModernPurple,
                        height = 3.dp
                    )
                },
                divider = {}
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (selectedTab == 0) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = null,
                                tint = if (selectedTab == 0) PastelDeleteText else TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "المفضلة (${bookmarkedListings.size})",
                                fontSize = 13.sp,
                                fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTab == 0) ModernPurple else TextMuted
                            )
                        }
                    },
                    modifier = Modifier.testTag("tab_favorites")
                )

                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mail,
                                contentDescription = null,
                                tint = if (selectedTab == 1) ModernPurple else TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "طلباتي المرسلة (${submittedInquiries.size})",
                                fontSize = 13.sp,
                                fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTab == 1) ModernPurple else TextMuted
                            )
                        }
                    },
                    modifier = Modifier.testTag("tab_requests")
                )
            }
        }

        // Tab Content
        when (selectedTab) {
            0 -> {
                // Bookmarked Listings
                if (bookmarkedListings.isEmpty()) {
                    EmptyBookmarksState(onExploreClick = onNavigateToFeed)
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = PastelPrimaryBg,
                                border = BorderStroke(1.2.dp, PastelPrimaryBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Favorite,
                                        contentDescription = null,
                                        tint = ModernPurple,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "لديك ${bookmarkedListings.size} عرض محفوظ للمراجعة والتواصل.",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PastelPrimaryText
                                    )
                                }
                            }
                        }

                        items(bookmarkedListings, key = { it.listing.id }) { item ->
                            val isFav = bookmarkedIds.contains(item.listing.id)
                            ListingCard(
                                item = item,
                                isBookmarked = isFav,
                                onToggleBookmark = { viewModel.toggleBookmark(item.listing.id) },
                                onShare = { shareListing(context, item) },
                                onDetailsClick = { selectedListingForDetail = item },
                                onMatchmakerClick = { matchmakerId ->
                                    onViewMatchmakerProfile(matchmakerId)
                                },
                                onInAppChatClick = {
                                    item.matchmaker?.let { mm ->
                                        viewModel.startOrOpenConversationWithMatchmaker(
                                            matchmaker = mm,
                                            listing = item.listing,
                                            onOpenChatScreen = { onNavigateToMessages() }
                                        )
                                    }
                                }
                            )
                        }

                        item {
                            Spacer(modifier = Modifier.height(60.dp))
                        }
                    }
                }
            }
            1 -> {
                // Submitted Requests to Matchmakers
                if (submittedInquiries.isEmpty()) {
                    EmptyRequestsState(onFindMatchmakerClick = onNavigateToDirectory)
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = PastelEditBg,
                                border = BorderStroke(1.2.dp, PastelEditBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "تظهر هنا جميع طلباتك التي أرسلتها إلى الخطّابات، مع إمكانية متابعتها عبر الواتساب مباشرة.",
                                    fontSize = 12.5.sp,
                                    color = PastelEditText,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 18.sp,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }

                        items(submittedInquiries, key = { it.id }) { inquiry ->
                            val matchmaker = matchmakerMap[inquiry.matchmakerId]
                            VisitorInquiryCard(
                                inquiry = inquiry,
                                matchmaker = matchmaker,
                                onViewMatchmaker = {
                                    if (matchmaker != null) onViewMatchmakerProfile(matchmaker.id)
                                },
                                onWhatsAppFollowup = {
                                    if (matchmaker != null && matchmaker.whatsapp.isNotBlank()) {
                                        openWhatsApp(
                                            context = context,
                                            phone = matchmaker.whatsapp,
                                            text = "السلام عليكم ورحمة الله، أنا ${inquiry.senderName}، بخصوص طلبي المرسل إليكم عبر منصة ${viewModel.appName.value}."
                                        )
                                    }
                                }
                            )
                        }

                        item {
                            Spacer(modifier = Modifier.height(60.dp))
                        }
                    }
                }
            }
        }
    }

    // Detail Dialog
    selectedListingForDetail?.let { item ->
        val isFav = bookmarkedIds.contains(item.listing.id)
        ListingDetailDialog(
            item = item,
            isBookmarked = isFav,
            onToggleBookmark = { viewModel.toggleBookmark(item.listing.id) },
            onShare = { shareListing(context, item) },
            onDismiss = { selectedListingForDetail = null },
            onViewMatchmakerProfile = { id ->
                selectedListingForDetail = null
                onViewMatchmakerProfile(id)
            },
            onInAppChatClick = {
                selectedListingForDetail = null
                item.matchmaker?.let { mm ->
                    viewModel.startOrOpenConversationWithMatchmaker(
                        matchmaker = mm,
                        listing = item.listing,
                        onOpenChatScreen = { onNavigateToMessages() }
                    )
                }
            }
        )
    }

    if (showGuidelinesDialog) {
        GuidelinesDialog(onDismiss = { showGuidelinesDialog = false })
    }
}

@Composable
private fun VisitorInquiryCard(
    inquiry: DirectInquiryEntity,
    matchmaker: MatchmakerEntity?,
    onViewMatchmaker: () -> Unit,
    onWhatsAppFollowup: () -> Unit
) {
    val dateString = remember(inquiry.createdAt) {
        val sdf = SimpleDateFormat("yyyy/MM/dd - hh:mm a", Locale("ar"))
        sdf.format(Date(inquiry.createdAt))
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.5.dp, CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header: Matchmaker recipient & status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.clickable { onViewMatchmaker() }
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(PastelPrimaryBg)
                            .border(1.2.dp, PastelPrimaryBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = matchmaker?.fullName?.take(1) ?: "خ",
                            color = ModernPurple,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                    Column {
                        Text(
                            text = "إلى: ${matchmaker?.fullName ?: "خطّابة معتمدة"}",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = matchmaker?.city ?: inquiry.senderCity,
                            fontSize = 11.5.sp,
                            color = TextMuted
                        )
                    }
                }

                ModernStatusDotBadge(text = inquiry.status)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Details submitted
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AppBackground,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "مقدم الطلب: ${inquiry.senderName} (${inquiry.senderGender})",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "العمر: ${inquiry.senderAge} سنة",
                            fontSize = 11.5.sp,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "الموقع: ${inquiry.senderCity} - ${inquiry.senderCountry} | الحالة: ${inquiry.senderMaritalStatus}",
                        fontSize = 11.5.sp,
                        color = TextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Specs
            Text(
                text = "المواصفات المطلوبة:",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = inquiry.specificationsRequested,
                fontSize = 12.5.sp,
                color = TextSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 18.sp
            )

            if (inquiry.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "ملاحظات: ${inquiry.notes}",
                    fontSize = 11.5.sp,
                    color = TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Date
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "تاريخ الإرسال: $dateString",
                    fontSize = 11.sp,
                    color = TextMuted
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Clear Bordered Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (matchmaker != null && matchmaker.whatsapp.isNotBlank()) {
                    Button(
                        onClick = onWhatsAppFollowup,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF059669),
                            contentColor = Color.White
                        ),
                        border = BorderStroke(1.5.dp, Color(0xFF047857)),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Chat, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("متابعة بالواتساب", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                Button(
                    onClick = onViewMatchmaker,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PastelPrimaryBg,
                        contentColor = PastelPrimaryText
                    ),
                    border = BorderStroke(1.5.dp, ModernPurple),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                ) {
                    Text("ملف الخطّابة", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PastelPrimaryText)
                }
            }
        }
    }
}

@Composable
private fun EmptyBookmarksState(onExploreClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(PastelDeleteBg, CircleShape)
                .border(1.5.dp, PastelDeleteBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.FavoriteBorder,
                contentDescription = null,
                tint = PastelDeleteText,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "قائمة المفضلة فارغة",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "يمكنك النقر على رمز القلب في أي عرض زواج لحفظه هنا والرجوع إليه في أي وقت ومشاركته مع الأهل.",
            fontSize = 13.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            lineHeight = 19.sp
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onExploreClick,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ModernPurple,
                contentColor = Color.White
            ),
            border = BorderStroke(1.5.dp, ModernPurpleDark),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp)
        ) {
            Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("تصفح عروض الزواج الآن", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

@Composable
private fun EmptyRequestsState(onFindMatchmakerClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(PastelPrimaryBg, CircleShape)
                .border(1.5.dp, PastelPrimaryBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Mail,
                contentDescription = null,
                tint = ModernPurple,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "لم ترسل أي طلبات خاصة بعد",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "إذا لم تجد عرضاً يناسبك في الحائط العام، يمكنك اختيار خطابة معتمدة في منطقتك وإرسال مواصفاتك وشروطك لها لتبحث لك عن الشريك المناسب.",
            fontSize = 13.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            lineHeight = 19.sp
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onFindMatchmakerClick,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ModernPurple,
                contentColor = Color.White
            ),
            border = BorderStroke(1.5.dp, ModernPurpleDark),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp)
        ) {
            Icon(imageVector = Icons.Default.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("البحث عن خطّابة معتمدة", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}
