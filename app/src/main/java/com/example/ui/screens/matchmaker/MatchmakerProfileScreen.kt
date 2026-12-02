package com.example.ui.screens.matchmaker

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ArabCountriesData
import com.example.data.model.ListingWithMatchmaker
import com.example.data.model.MatchmakerReviewEntity
import com.example.ui.components.ListingCard
import com.example.ui.components.ModernFilterPill
import com.example.ui.components.ModernSelectableCityChip
import com.example.ui.components.ModernStatusDotBadge
import com.example.ui.components.OrbLoadingIndicator
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.dialPhone
import com.example.ui.components.modernInputColors
import com.example.ui.components.openWhatsApp
import com.example.ui.screens.messages.ChatImagePreviewData
import com.example.ui.screens.messages.ChatImageViewerDialog
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.InputBackground
import com.example.ui.theme.ModernPurple
import com.example.ui.theme.ModernPurpleDark
import com.example.ui.theme.PastelEditBg
import com.example.ui.theme.PastelEditBorder
import com.example.ui.theme.PastelEditText
import com.example.ui.theme.PastelPrimaryBg
import com.example.ui.theme.PastelPrimaryBorder
import com.example.ui.theme.PastelPrimaryText
import com.example.ui.theme.PastelSecondaryBg
import com.example.ui.theme.PastelSecondaryBorder
import com.example.ui.theme.PastelSecondaryText
import com.example.ui.theme.PastelVerifyBg
import com.example.ui.theme.PastelVerifyBorder
import com.example.ui.theme.PastelVerifyText
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AppViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MatchmakerProfileScreen(
    matchmakerId: Long,
    viewModel: AppViewModel,
    onBack: () -> Unit,
    onListingSelected: (ListingWithMatchmaker) -> Unit,
    onNavigateToMessages: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val matchmakerFlow = remember(matchmakerId) { viewModel.repository.observeMatchmakerById(matchmakerId) }
    val matchmaker by matchmakerFlow.collectAsStateWithLifecycle(initialValue = null)

    val listingsFlow = remember(matchmakerId) { viewModel.repository.getListingsForMatchmaker(matchmakerId) }
    val listings by listingsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val reviewsFlow = remember(matchmakerId) { viewModel.getReviewsForMatchmaker(matchmakerId) }
    val reviews by reviewsFlow.collectAsStateWithLifecycle(initialValue = emptyList<MatchmakerReviewEntity>())
    val feeUiState by viewModel.playBillingManager.feeUiState.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Listings, 1: Send Custom Request, 2: Reviews
    var showAddReviewDialog by remember { mutableStateOf(false) }
    var showReportMatchmakerDialog by remember { mutableStateOf(false) }
    var avatarZoomPreview by remember { mutableStateOf<ChatImagePreviewData?>(null) }

    BackHandler {
        when {
            avatarZoomPreview != null -> avatarZoomPreview = null
            showReportMatchmakerDialog -> showReportMatchmakerDialog = false
            showAddReviewDialog -> showAddReviewDialog = false
            selectedTab != 0 -> selectedTab = 0
            else -> onBack()
        }
    }

    // Custom Request Form State
    var senderName by remember { mutableStateOf("") }
    var senderPhone by remember { mutableStateOf("") }
    var senderGender by remember { mutableStateOf("رجل") }
    var senderAge by remember { mutableStateOf("28") }
    var senderCountry by remember { mutableStateOf(matchmaker?.country ?: "المملكة العربية السعودية") }
    var senderCity by remember { mutableStateOf(matchmaker?.city ?: "الرياض") }
    var senderMaritalStatus by remember { mutableStateOf("أعزب") }
    var specifications by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var formSubmitted by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        // Clean White Top Bar for Sub-screen Back Navigation
        TopAppBar(
            title = {
                Text(
                    text = matchmaker?.fullName ?: "ملف الخطّابة",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = TextPrimary
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "رجوع",
                        tint = ModernPurple
                    )
                }
            },
            actions = {
                matchmaker?.let { mm ->
                    IconButton(
                        onClick = {
                            val shareText = buildString {
                                appendLine("ملف الخطّابة المعتمدة: ${mm.fullName}")
                                appendLine("المدينة: ${mm.city} - ${mm.country}")
                                appendLine("التقييم: ${mm.rating} ★ • ${mm.totalSuccessMatches} حالة توفيق ناجحة")
                                if (mm.bio.isNotBlank()) appendLine(mm.bio)
                                append("عبر تطبيق ${viewModel.appName.value}")
                            }
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "مشاركة ملف الخطّابة"))
                        },
                        modifier = Modifier.testTag("profile_share_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "مشاركة ملف الخطّابة",
                            tint = ModernPurple
                        )
                    }
                    IconButton(
                        onClick = { showReportMatchmakerDialog = true },
                        modifier = Modifier.testTag("profile_report_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Flag,
                            contentDescription = "الإبلاغ عن ملف الخطّابة",
                            tint = TextSecondary
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = CardSurface,
                titleContentColor = TextPrimary,
                navigationIconContentColor = ModernPurple
            )
        )

        if (matchmaker == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                OrbLoadingIndicator(label = "جاري تحميل بيانات الخطّابة...")
            }
        } else {
            val mm = matchmaker!!

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                // Executive Royal Gradient Hero Profile Card
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = CardSurface),
                    border = BorderStroke(1.2.dp, CardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Top Royal Gradient Cover Band
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            ModernPurpleDark,
                                            ModernPurple,
                                            Color(0xFF9333EA)
                                        )
                                    )
                                )
                                .padding(horizontal = 18.dp, vertical = 18.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // Tappable Avatar with crisp ring + zoom cue when avatar URL exists
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .then(
                                            if (mm.avatarUrl.isNotBlank()) {
                                                Modifier.clickable {
                                                    avatarZoomPreview = ChatImagePreviewData(
                                                        imageUrl = mm.avatarUrl,
                                                        senderName = mm.fullName,
                                                        caption = "${mm.city} - ${mm.country}",
                                                        timestampText = ""
                                                    )
                                                }
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .testTag("matchmaker_profile_avatar")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(80.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                            .padding(3.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        com.example.ui.components.MatchmakerAvatar(
                                            fullName = mm.fullName,
                                            avatarUrl = mm.avatarUrl,
                                            size = 74.dp,
                                            fontSize = 24.sp
                                        )
                                    }
                                    if (mm.avatarUrl.isNotBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(CardSurface)
                                                .border(1.dp, PastelPrimaryBorder, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ZoomIn,
                                                contentDescription = "تكبير الصورة",
                                                tint = ModernPurple,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = mm.fullName,
                                            fontSize = 19.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White
                                        )
                                        if (mm.isVerified) {
                                            Icon(
                                                imageVector = Icons.Default.Verified,
                                                contentDescription = "معتمدة",
                                                tint = Color(0xFFFDE047),
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.9f),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "${mm.city} - ${mm.country}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color.White.copy(alpha = 0.92f)
                                        )
                                    }

                                    if (mm.isVerified) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = Color.White.copy(alpha = 0.18f),
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                                        ) {
                                            Text(
                                                text = "خطّابة موثّقة ومعتمدة",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Column(modifier = Modifier.padding(18.dp)) {
                            // 3-Column Metrics Strip
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ProfileMetricPill(
                                    value = "${mm.rating} ★",
                                    label = "التقييم",
                                    bgColor = PastelEditBg,
                                    borderColor = PastelEditBorder,
                                    valueColor = PastelEditText,
                                    modifier = Modifier.weight(1f)
                                )
                                ProfileMetricPill(
                                    value = "${mm.totalSuccessMatches}",
                                    label = "توفيق ناجح",
                                    bgColor = PastelVerifyBg,
                                    borderColor = PastelVerifyBorder,
                                    valueColor = PastelVerifyText,
                                    modifier = Modifier.weight(1f)
                                )
                                ProfileMetricPill(
                                    value = "${listings.size}",
                                    label = "عروض نشطة",
                                    bgColor = PastelPrimaryBg,
                                    borderColor = PastelPrimaryBorder,
                                    valueColor = PastelPrimaryText,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Bio
                            Text(
                                text = mm.bio,
                                fontSize = 13.5.sp,
                                color = TextPrimary,
                                lineHeight = 21.sp
                            )

                        Spacer(modifier = Modifier.height(10.dp))

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = InputBackground,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "شرط وسعي الخطابة: ${mm.consultationFee}",
                                fontSize = 12.5.sp,
                                color = ModernPurpleDark,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Direct Communication Clear Bordered Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (mm.whatsapp.isNotBlank()) {
                                Button(
                                    onClick = {
                                        openWhatsApp(
                                            context = context,
                                            phone = mm.whatsapp,
                                            text = "السلام عليكم ورحمة الله، أتواصل معكم عبر منصة ${viewModel.appName.value}."
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF059669),
                                        contentColor = Color.White
                                    ),
                                    border = BorderStroke(1.5.dp, Color(0xFF047857)),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Chat, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("محادثة واتساب", fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }

                            if (mm.phone.isNotBlank()) {
                                Button(
                                    onClick = { dialPhone(context, mm.phone) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PastelSecondaryBg,
                                        contentColor = PastelSecondaryText
                                    ),
                                    border = BorderStroke(1.2.dp, PastelSecondaryBorder),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                    modifier = Modifier
                                        .weight(0.85f)
                                        .height(44.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Call, contentDescription = null, tint = PastelSecondaryText, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("اتصال هاتفي", color = PastelSecondaryText, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // In-App Direct Messaging Button
                        Button(
                            onClick = {
                                viewModel.startOrOpenConversationWithMatchmaker(
                                    matchmaker = mm,
                                    listing = null,
                                    onOpenChatScreen = onNavigateToMessages
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ModernPurple,
                                contentColor = Color.White
                            ),
                            border = BorderStroke(1.5.dp, ModernPurpleDark),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("in_app_chat_profile_btn")
                        ) {
                            Text(
                                text = "💬 مراسلة الخطابة داخل التطبيق",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Pay Matchmaker Fee Button (Google Play Billing - khataba_fee)
                        val isPayingForThisMatchmaker = feeUiState.isLoading && feeUiState.loadingMatchmakerId == mm.id
                        Button(
                            onClick = {
                                viewModel.playBillingManager.launchKhatabaFeePurchaseFlow(context, mm)
                            },
                            enabled = !isPayingForThisMatchmaker,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PastelVerifyBg,
                                contentColor = PastelVerifyText,
                                disabledContainerColor = PastelVerifyBg.copy(alpha = 0.6f),
                                disabledContentColor = PastelVerifyText.copy(alpha = 0.6f)
                            ),
                            border = BorderStroke(1.5.dp, PastelVerifyBorder),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("pay_matchmaker_fee_profile_btn")
                        ) {
                            if (isPayingForThisMatchmaker) {
                                CircularProgressIndicator(
                                    color = PastelVerifyText,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "جاري فتح نظام الدفع...",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PastelVerifyText
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Payment,
                                    contentDescription = "دفع أتعاب الخطابة",
                                    tint = PastelVerifyText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "دفع أتعاب الخطابة",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PastelVerifyText
                                )
                            }
                        }
                        }
                    }
                }

                // Tabs: Listings vs Custom Match Request Form vs Reviews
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
                                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                color = ModernPurple,
                                height = 3.dp
                            )
                        }
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = {
                                Text(
                                    "عروض الزواج المتاحة (${listings.size})",
                                    fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.5.sp
                                )
                            }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = {
                                Text(
                                    "إرسال مواصفات خاصة",
                                    fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.5.sp
                                )
                            }
                        )
                        Tab(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            text = {
                                Text(
                                    "تجارب وتوصيات (${reviews.size})",
                                    fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.5.sp
                                )
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (selectedTab == 0) {
                    // Matchmaker's Active Listings
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (listings.isEmpty()) {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = CardSurface),
                                border = BorderStroke(1.5.dp, CardBorder),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "لا توجد عروض منشورة حالياً لهذه الخطابة",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        color = TextPrimary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "يمكنك إرسال مواصفاتك مباشرة من تبويب 'إرسال مواصفات خاصة' لتقوم الخطابة بالبحث لك.",
                                        fontSize = 12.5.sp,
                                        color = TextSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            listings.forEach { item ->
                                ListingCard(
                                    item = item,
                                    onDetailsClick = { onListingSelected(item) },
                                    onMatchmakerClick = {},
                                    onInAppChatClick = {
                                        viewModel.startOrOpenConversationWithMatchmaker(
                                            matchmaker = mm,
                                            listing = item.listing,
                                            onOpenChatScreen = onNavigateToMessages
                                        )
                                    }
                                )
                            }
                        }
                    }
                } else if (selectedTab == 1) {
                    // Custom Matrimonial Request Form to this Matchmaker
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
                        border = BorderStroke(1.5.dp, CardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth()
                            .testTag("custom_request_card")
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = "إرسال طلب مواصفات خاصة للخطّابة",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "أدخل بياناتك والمواصفات التي تبحث عنها لتتولى الخطابة مهمة التوفيق والبحث في شبكتها الخاصة بسرية تامة.",
                                fontSize = 12.5.sp,
                                color = TextSecondary,
                                lineHeight = 18.sp
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // Gender selector pills
                            Text("أنا أبحث عن:", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("رجل" to "أبحث عن عروس", "امرأة" to "أبحث عن عريس").forEach { (valKey, label) ->
                                    ModernFilterPill(
                                        text = label,
                                        selected = senderGender == valKey,
                                        onClick = { senderGender = valKey },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedTextField(
                                value = senderName,
                                onValueChange = { senderName = it },
                                label = { Text("الاسم أو الكنية") },
                                placeholder = { Text("مثال: عبدالله أو أم فهد (ولي أمر)") },
                                leadingIcon = { Icon(imageVector = Icons.Default.Person, contentDescription = null, tint = ModernPurple) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = modernInputColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("req_name_input")
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = senderPhone,
                                onValueChange = { senderPhone = it },
                                label = { Text("رقم الواتساب أو الهاتف للتواصل") },
                                placeholder = { Text("مثال: +966500000000") },
                                leadingIcon = { Icon(imageVector = Icons.Default.Phone, contentDescription = null, tint = ModernPurple) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = modernInputColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("req_phone_input")
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = senderAge,
                                    onValueChange = { senderAge = it },
                                    label = { Text("العمر") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = modernInputColors(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("req_age_input")
                                )

                                OutlinedTextField(
                                    value = senderMaritalStatus,
                                    onValueChange = { senderMaritalStatus = it },
                                    label = { Text("الحالة الاجتماعية") },
                                    placeholder = { Text("أعزب/مطلق/أرمل") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = modernInputColors(),
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .testTag("req_marital_input")
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = senderCountry,
                                    onValueChange = { senderCountry = it },
                                    label = { Text("الدولة") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = modernInputColors(),
                                    modifier = Modifier.weight(1f)
                                )

                                OutlinedTextField(
                                    value = senderCity,
                                    onValueChange = { senderCity = it },
                                    label = { Text("المدينة") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = modernInputColors(),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Modern Selectable City Chips for quick region picking
                            val citiesForSender = ArabCountriesData.getCitiesForCountry(senderCountry).filter { it != "الكل" }
                            if (citiesForSender.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "اختر المدينة أو المنطقة:",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    citiesForSender.take(8).forEach { cityItem ->
                                        ModernSelectableCityChip(
                                            text = cityItem,
                                            selected = senderCity == cityItem,
                                            onClick = { senderCity = cityItem }
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = specifications,
                                onValueChange = { specifications = it },
                                label = { Text("المواصفات والشروط المطلوبة في شريك الحياة *") },
                                placeholder = { Text("اذكر العمر المناسب، التعليم، الوظيفة، الالتزام الديني، والقبيلة/العائلة وأي شروط خاصة...") },
                                minLines = 3,
                                maxLines = 5,
                                shape = RoundedCornerShape(14.dp),
                                colors = modernInputColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("req_specs_input")
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                label = { Text("ملاحظات إضافية أو ظروف خاصة (اختياري)") },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(14.dp),
                                colors = modernInputColors(),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Button(
                                onClick = {
                                    if (senderName.isBlank() || senderPhone.isBlank() || specifications.isBlank()) {
                                        return@Button
                                    }
                                    viewModel.sendDirectInquiry(
                                        matchmakerId = mm.id,
                                        listingId = null,
                                        senderName = senderName,
                                        senderPhone = senderPhone,
                                        senderGender = senderGender,
                                        senderAge = senderAge.toIntOrNull() ?: 28,
                                        senderCountry = senderCountry,
                                        senderCity = senderCity,
                                        senderMaritalStatus = senderMaritalStatus,
                                        specifications = specifications,
                                        notes = notes,
                                        onSuccess = {
                                            formSubmitted = true
                                            senderName = ""
                                            senderPhone = ""
                                            specifications = ""
                                            notes = ""
                                        }
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ModernPurple,
                                    contentColor = Color.White
                                ),
                                border = BorderStroke(1.5.dp, ModernPurpleDark),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("req_submit_btn")
                            ) {
                                Icon(imageVector = Icons.Default.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إرسال المواصفات للخطّابة الآن", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }

                            if (formSubmitted) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = PastelVerifyBg,
                                    border = BorderStroke(1.dp, PastelVerifyBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "✓ تم إرسال طلبك ومواصفاتك إلى الخطابة بنجاح! سيتم التواصل معك عبر رقم الواتساب المسجل.",
                                        fontSize = 12.5.sp,
                                        color = PastelVerifyText,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                } else if (selectedTab == 2) {
                    // Reviews & Testimonials Tab
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Summary Rating Card
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = CardSurface),
                            border = BorderStroke(1.5.dp, CardBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "${mm.rating}",
                                            fontSize = 26.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = PastelEditText,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Text(
                                        text = "تقييم عام موثق من ${reviews.size} تجربة",
                                        fontSize = 11.5.sp,
                                        color = TextSecondary
                                    )
                                }

                                Button(
                                    onClick = { showAddReviewDialog = true },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PastelPrimaryBg,
                                        contentColor = PastelPrimaryText
                                    ),
                                    border = BorderStroke(1.5.dp, ModernPurple),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                                ) {
                                    Text("أضف تجربتك ⭐", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = PastelPrimaryText)
                                }
                            }
                        }

                        if (reviews.isEmpty()) {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = CardSurface),
                                border = BorderStroke(1.5.dp, CardBorder),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("⭐", fontSize = 32.sp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "كن أول من يشارك تجربته مع الخطابة ${mm.fullName}",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            reviews.forEach { rev ->
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = CardSurface),
                                    border = BorderStroke(1.2.dp, CardBorder),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = rev.reviewerName,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = TextPrimary
                                                )
                                                Text(
                                                    text = rev.reviewerRole,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = ModernPurple
                                                )
                                            }

                                            Row {
                                                repeat(rev.rating) {
                                                    Icon(
                                                        imageVector = Icons.Default.Star,
                                                        contentDescription = null,
                                                        tint = PastelEditText,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))

                                        Text(
                                            text = rev.comment,
                                            fontSize = 13.sp,
                                            color = TextPrimary,
                                            lineHeight = 19.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(60.dp))
            }

            // Add Review Modal Dialog
            if (showAddReviewDialog) {
                AddReviewDialog(
                    matchmakerName = mm.fullName,
                    onDismiss = { showAddReviewDialog = false },
                    onSubmit = { name, role, stars, comment ->
                        viewModel.submitReview(
                            matchmakerId = mm.id,
                            name = name,
                            role = role,
                            rating = stars,
                            comment = comment,
                            onSuccess = {
                                showAddReviewDialog = false
                            }
                        )
                    }
                )
            }

            // Full-Screen Avatar Zoom Viewer
            avatarZoomPreview?.let { preview ->
                ChatImageViewerDialog(
                    data = preview,
                    onDismiss = { avatarZoomPreview = null }
                )
            }

            // Report Matchmaker Profile Dialog
            if (showReportMatchmakerDialog) {
                ReportContentDialog(
                    targetName = mm.fullName,
                    onDismiss = { showReportMatchmakerDialog = false },
                    onSubmitReason = { reason ->
                        showReportMatchmakerDialog = false
                        viewModel.reportMatchmakerProfile(
                            matchmakerId = mm.id,
                            matchmakerName = mm.fullName,
                            reason = reason
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun ProfileMetricPill(
    value: String,
    label: String,
    bgColor: Color,
    borderColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
                maxLines = 1
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun AddReviewDialog(
    matchmakerName: String,
    onDismiss: () -> Unit,
    onSubmit: (name: String, role: String, rating: Int, comment: String) -> Unit
) {
    var reviewerName by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf("عريس تم توفيقه") }
    var ratingStars by remember { mutableIntStateOf(5) }
    var commentText by remember { mutableStateOf("") }

    val roles = listOf("عريس تم توفيقه", "عروس تم توفيقها", "ولي أمر", "استشارة أسرية")

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CardSurface,
            border = BorderStroke(1.5.dp, CardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = "تقييم وتجربة مع $matchmakerName",
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "ملاحظاتك الصادقة تسهم في توجيه الباحثين نحو الخطابة المناسبة",
                    fontSize = 11.5.sp,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Star Picker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    (1..5).forEach { star ->
                        IconButton(onClick = { ratingStars = star }) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "$star نجوم",
                                tint = if (star <= ratingStars) PastelEditText else Color(0xFFD1D5DB),
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = reviewerName,
                    onValueChange = { reviewerName = it },
                    label = { Text("الاسم أو اللقب (مثال: أبو فهد)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = modernInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text("صفتك:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    roles.forEach { r ->
                        ModernFilterPill(
                            text = r,
                            selected = selectedRole == r,
                            onClick = { selectedRole = r }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    label = { Text("تفاصيل التجربة أو رأيك بالأمانة...") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    colors = modernInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PastelSecondaryBg,
                            contentColor = PastelSecondaryText
                        ),
                        border = BorderStroke(1.2.dp, PastelSecondaryBorder),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("إلغاء", fontWeight = FontWeight.Bold, color = PastelSecondaryText)
                    }

                    Button(
                        onClick = {
                            if (reviewerName.isNotBlank() && commentText.isNotBlank()) {
                                onSubmit(reviewerName, selectedRole, ratingStars, commentText)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ModernPurple,
                            contentColor = Color.White
                        ),
                        border = BorderStroke(1.5.dp, ModernPurpleDark),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                        modifier = Modifier.weight(1.3f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("نشر التقييم", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}
