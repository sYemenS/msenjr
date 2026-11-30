package com.example.ui.screens.matchmaker

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ArabCountriesData
import com.example.data.model.DirectInquiryEntity
import com.example.data.model.MarriageListingEntity
import com.example.ui.components.ModernFilterPill
import com.example.ui.components.ModernSelectableCityChip
import com.example.ui.components.ModernStatusDotBadge
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.modernInputColors
import com.example.ui.components.openWhatsApp
import com.example.ui.theme.AppBackground
import com.example.ui.theme.BrideCardBorder
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.GroomCardBorder
import com.example.ui.theme.InputBackground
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
import com.example.ui.theme.PastelSecondaryBg
import com.example.ui.theme.PastelSecondaryBorder
import com.example.ui.theme.PastelSecondaryText
import com.example.ui.theme.PastelVerifyBg
import com.example.ui.theme.PastelVerifyBorder
import com.example.ui.theme.PastelVerifyText
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AppViewModel

@Composable
fun MatchmakerDashboardScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentMatchmaker by viewModel.currentMatchmaker.collectAsStateWithLifecycle()
    val myListings by viewModel.matchmakerListings.collectAsStateWithLifecycle()
    val myInquiries by viewModel.matchmakerInquiries.collectAsStateWithLifecycle()
    val isSubmittingListing by viewModel.isSubmittingListing.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Listings, 1: Inquiries
    var showCreateListingDialog by remember { mutableStateOf(false) }
    var editingListing by remember { mutableStateOf<MarriageListingEntity?>(null) }
    var showEditProfileDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = showCreateListingDialog || editingListing != null || showEditProfileDialog || selectedTab != 0) {
        when {
            showCreateListingDialog || editingListing != null -> {
                if (!isSubmittingListing) {
                    showCreateListingDialog = false
                    editingListing = null
                }
            }
            showEditProfileDialog -> showEditProfileDialog = false
            selectedTab != 0 -> selectedTab = 0
        }
    }

    if (currentMatchmaker == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(AppBackground)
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
                    Text(
                        text = "يجب تسجيل الدخول كخطابة للوصول إلى لوحة التحكم",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "حسابات الخطابات يتم اعتمادها حصرياً من قبل إدارة المنصة.",
                        fontSize = 12.5.sp,
                        color = TextSecondary
                    )
                }
            }
        }
        return
    }

    val mm = currentMatchmaker!!

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AppBackground)
                .verticalScroll(rememberScrollState())
        ) {
            // Profile & Stats Card (Clean 20dp White Card with Crisp Border)
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                border = BorderStroke(1.5.dp, CardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("mm_dashboard_header")
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            com.example.ui.components.MatchmakerAvatar(
                                fullName = mm.fullName,
                                avatarUrl = mm.avatarUrl,
                                size = 56.dp,
                                fontSize = 18.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            VerifiedBadge()
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "لوحة تحكم الخطابة: ${mm.fullName}",
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = ModernPurple,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${mm.city} - ${mm.country}",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }
                            Text(
                                text = "اسم المستخدم: @${mm.username}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ModernPurple
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Bordered Edit Profile Button
                            Surface(
                                onClick = { showEditProfileDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                color = PastelEditBg,
                                border = BorderStroke(1.2.dp, PastelEditBorder),
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("edit_profile_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "تعديل الملف الشخصي",
                                        tint = PastelEditText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            // Bordered Logout Button
                            Button(
                                onClick = { viewModel.logout() },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PastelDeleteBg,
                                    contentColor = PastelDeleteText
                                ),
                                border = BorderStroke(1.2.dp, PastelDeleteBorder),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("matchmaker_logout_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                    contentDescription = "تسجيل الخروج",
                                    tint = PastelDeleteText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("خروج", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PastelDeleteText)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Dashboard Summary Badges
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricCard(
                            title = "العروض المنشورة",
                            value = "${myListings.size}",
                            color = PastelPrimaryBg,
                            textColor = PastelPrimaryText,
                            modifier = Modifier.weight(1f)
                        )
                        MetricCard(
                            title = "الطلبات الواردة",
                            value = "${myInquiries.size}",
                            color = PastelEditBg,
                            textColor = PastelEditText,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Tab Navigation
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
                                "عروضي (${myListings.size})",
                                fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        icon = {
                            Icon(imageVector = Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Text(
                                "الطلبات الواردة (${myInquiries.size})",
                                fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        icon = {
                            Icon(imageVector = Icons.Default.Inbox, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Tab Content
            if (selectedTab == 0) {
                // My Listings
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "إدارة عروض الزواج المنشورة",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Button(
                            onClick = { showCreateListingDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ModernPurple,
                                contentColor = Color.White
                            ),
                            border = BorderStroke(1.5.dp, ModernPurpleDark),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                            modifier = Modifier.testTag("publish_new_listing_btn")
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("نشر عرض جديد", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }

                    if (myListings.isEmpty()) {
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
                                Text("لم تقومي بنشر أي عروض زواج بعد", fontWeight = FontWeight.Bold, color = TextPrimary)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "اضغطي على 'نشر عرض جديد' لنشر أول طلب أو عرض زواج في المنصة.",
                                    fontSize = 12.5.sp,
                                    color = TextSecondary
                                )
                            }
                        }
                    } else {
                        myListings.forEach { item ->
                            val l = item.listing
                            val isBride = l.isBrideListing
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = CardSurface),
                                border = BorderStroke(1.5.dp, if (isBride) BrideCardBorder else GroomCardBorder),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(50.dp),
                                            color = if (isBride) Color(0xFFFCE7F3) else PastelPrimaryBg,
                                            border = BorderStroke(
                                                1.dp,
                                                if (isBride) Color(0xFFF472B6) else PastelPrimaryBorder
                                            )
                                        ) {
                                            Text(
                                                text = if (isBride) "👰‍♀️ عروسة (أنثى)" else "🤵‍♂️ عريس (ذكر)",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isBride) Color(0xFFBE185D) else PastelPrimaryText,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }

                                        // Soft Status Pill with Green/Red Dot
                                        ModernStatusDotBadge(
                                            text = if (l.isActive) "نشط ويظهر للجميع" else "معطّل مؤقتاً",
                                            bgColor = if (l.isActive) PastelVerifyBg else PastelDeleteBg,
                                            textColor = if (l.isActive) PastelVerifyText else PastelDeleteText,
                                            dotColor = if (l.isActive) PastelVerifyText else PastelDeleteText
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = l.title,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Text(
                                        text = "${l.city} • ${l.age} سنة • ${l.maritalStatus} • ${l.job}",
                                        fontSize = 12.5.sp,
                                        color = TextSecondary
                                    )

                                    Spacer(modifier = Modifier.height(14.dp))

                                    // Bordered Pastel Action Buttons Row (Toggle / Edit / Delete)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Activate / Pause Button
                                        Button(
                                            onClick = { viewModel.toggleListingActive(l.id, !l.isActive) },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (l.isActive) PastelSecondaryBg else PastelVerifyBg,
                                                contentColor = if (l.isActive) PastelSecondaryText else PastelVerifyText
                                            ),
                                            border = BorderStroke(
                                                1.2.dp,
                                                if (l.isActive) PastelSecondaryBorder else PastelVerifyBorder
                                            ),
                                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(40.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (l.isActive) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (l.isActive) "إيقاف" else "تفعيل",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        // Edit Button
                                        Button(
                                            onClick = { editingListing = l },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = PastelEditBg,
                                                contentColor = PastelEditText
                                            ),
                                            border = BorderStroke(1.2.dp, PastelEditBorder),
                                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(40.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = null,
                                                tint = PastelEditText,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "تعديل",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = PastelEditText
                                            )
                                        }

                                        // Delete Button
                                        Button(
                                            onClick = { viewModel.deleteListing(l.id) },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = PastelDeleteBg,
                                                contentColor = PastelDeleteText
                                            ),
                                            border = BorderStroke(1.2.dp, PastelDeleteBorder),
                                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(40.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = null,
                                                tint = PastelDeleteText,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "حذف",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = PastelDeleteText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Incoming Inquiries
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "الطلبات والمواصفات المرسلة من الزوار",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    if (myInquiries.isEmpty()) {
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
                                Text("لا توجد طلبات جديدة واردة حالياً", fontWeight = FontWeight.Bold, color = TextPrimary)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    "عندما يقوم أي باحث عن زواج بإرسال مواصفاته إليكِ من ملفك الشخصي ستظهر هنا مباشرة.",
                                    fontSize = 12.5.sp,
                                    color = TextSecondary,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    } else {
                        myInquiries.forEach { inq ->
                            InquiryItemCard(
                                inquiry = inq,
                                onStatusChange = { newStatus -> viewModel.updateInquiryStatus(inq.id, newStatus) },
                                onWhatsAppReply = {
                                    openWhatsApp(
                                        context = context,
                                        phone = inq.senderPhone,
                                        text = "السلام عليكم ورحمة الله أخي/أختي ${inq.senderName}، معكم الخطابة ${mm.fullName}. اطلعت على طلبكم في المنصة ويسعدني خدمتكم."
                                    )
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(90.dp))
        }

        // Prominent Circular Floating Action Button (#6C2BD9 with white +)
        FloatingActionButton(
            onClick = { showCreateListingDialog = true },
            shape = CircleShape,
            containerColor = ModernPurple,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 70.dp, end = 20.dp)
                .border(2.dp, Color.White, CircleShape)
                .testTag("fab_add_listing")
        ) {
            Icon(imageVector = Icons.Default.Add, contentDescription = "إضافة عرض زواج")
        }
    }

    // Listing Add/Edit Dialog
    if (showCreateListingDialog || editingListing != null) {
        ListingFormDialog(
            initialListing = editingListing,
            matchmaker = mm,
            isSubmittingExternal = isSubmittingListing,
            onDismiss = {
                if (!isSubmittingListing) {
                    showCreateListingDialog = false
                    editingListing = null
                }
            },
            onSave = { listingToSave, onResultError ->
                if (editingListing != null) {
                    viewModel.updateListing(
                        listing = listingToSave,
                        onError = { errMsg -> onResultError(errMsg) },
                        onSuccess = { editingListing = null }
                    )
                } else {
                    viewModel.createListing(
                        listing = listingToSave,
                        onError = { errMsg -> onResultError(errMsg) },
                        onSuccess = { showCreateListingDialog = false }
                    )
                }
            }
        )
    }

    // Profile Edit Dialog
    if (showEditProfileDialog) {
        ProfileEditDialog(
            matchmaker = mm,
            onDismiss = { showEditProfileDialog = false },
            onSave = { phone, whatsapp, bio, fee, city, country ->
                viewModel.updateMatchmakerProfile(phone, whatsapp, bio, fee, city, country)
                showEditProfileDialog = false
            }
        )
    }
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    color: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = color,
        border = BorderStroke(1.2.dp, textColor.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = textColor)
            Text(text = title, fontSize = 11.5.sp, color = textColor, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun InquiryItemCard(
    inquiry: DirectInquiryEntity,
    onStatusChange: (String) -> Unit,
    onWhatsAppReply: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.5.dp, CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("inquiry_card_${inquiry.id}")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(PastelPrimaryBg)
                            .border(1.dp, PastelPrimaryBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = PastelPrimaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = inquiry.senderName,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }

                val (badgeBg, badgeText) = when (inquiry.status) {
                    "جديد" -> PastelEditBg to PastelEditText
                    "تم التواصل" -> PastelVerifyBg to PastelVerifyText
                    "قيد المتابعة" -> PastelPrimaryBg to PastelPrimaryText
                    else -> PastelSecondaryBg to PastelSecondaryText
                }
                ModernStatusDotBadge(
                    text = inquiry.status,
                    bgColor = badgeBg,
                    textColor = badgeText,
                    dotColor = badgeText
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "${inquiry.senderCity} - ${inquiry.senderCountry} • العمر: ${inquiry.senderAge} سنة • ${inquiry.senderMaritalStatus}",
                fontSize = 12.5.sp,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = InputBackground,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "المواصفات المطلوبة:",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = ModernPurple
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = inquiry.specificationsRequested,
                        fontSize = 12.5.sp,
                        color = TextPrimary,
                        lineHeight = 18.sp
                    )

                    if (inquiry.notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "ملاحظات: ${inquiry.notes}",
                            fontSize = 11.5.sp,
                            color = TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Actions: Update Status Pills & WhatsApp Reply
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("جديد", "قيد المتابعة", "تم التواصل").forEach { st ->
                        ModernSelectableCityChip(
                            text = st,
                            selected = inquiry.status == st,
                            onClick = { onStatusChange(st) }
                        )
                    }
                }

                Button(
                    onClick = onWhatsAppReply,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF059669),
                        contentColor = Color.White
                    ),
                    border = BorderStroke(1.2.dp, Color(0xFF047857)),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(38.dp)
                ) {
                    Icon(imageVector = Icons.Default.Chat, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("رد واتساب", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ListingFormDialog(
    initialListing: MarriageListingEntity?,
    matchmaker: com.example.data.model.MatchmakerEntity,
    isSubmittingExternal: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (MarriageListingEntity, onError: (String) -> Unit) -> Unit
) {
    val initialIsBride = initialListing?.isBrideListing ?: true
    var selectedSex by remember { mutableStateOf(if (initialIsBride) "أنثى" else "ذكر") }
    val gender = if (selectedSex == "أنثى") "عروسة" else "عريس"

    var age by remember { mutableStateOf(initialListing?.age?.toString() ?: if (initialIsBride) "25" else "29") }
    var country by remember { mutableStateOf(initialListing?.country ?: matchmaker.country) }
    var city by remember { mutableStateOf(initialListing?.city ?: matchmaker.city) }
    var title by remember {
        mutableStateOf(
            initialListing?.title ?: if (initialIsBride) "عروسة - فتاة 25 سنة في ${matchmaker.city}" else "عريس - شاب 29 سنة في ${matchmaker.city}"
        )
    }
    var nationality by remember { mutableStateOf(initialListing?.nationality ?: if (initialIsBride) "سعودية" else "سعودي") }
    var tribeFamily by remember { mutableStateOf(initialListing?.tribeFamily ?: if (initialIsBride) "قبيلية" else "قبيلي") }
    var maritalStatus by remember { mutableStateOf(initialListing?.maritalStatus ?: if (initialIsBride) "عزباء" else "أعزب") }
    var education by remember { mutableStateOf(initialListing?.education ?: "بكالوريوس") }
    var job by remember { mutableStateOf(initialListing?.job ?: "") }
    var height by remember { mutableStateOf(initialListing?.height?.toString() ?: if (initialIsBride) "162" else "175") }
    var weight by remember { mutableStateOf(initialListing?.weight?.toString() ?: if (initialIsBride) "58" else "72") }
    var religiousStatus by remember { mutableStateOf(initialListing?.religiousStatus ?: if (initialIsBride) "محافظة ومصلية" else "محافظ ومصلي") }
    var housingStatus by remember { mutableStateOf(initialListing?.housingStatus ?: "سكن مستقل جاهز") }
    var mahrConditions by remember { mutableStateOf(initialListing?.mahrConditions ?: "مهر ميسر حسب العرف") }
    var specificationsSought by remember { mutableStateOf(initialListing?.specificationsSought ?: "") }
    var notes by remember { mutableStateOf(initialListing?.notes ?: "") }

    var localSubmitting by remember { mutableStateOf(false) }
    val isBusy = isSubmittingExternal || localSubmitting
    var duplicateErrorMessage by remember { mutableStateOf<String?>(null) }
    val scrollState = rememberScrollState()

    LaunchedEffect(duplicateErrorMessage) {
        if (duplicateErrorMessage != null) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        containerColor = CardSurface,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = if (initialListing == null) "نشر طلب أو عرض زواج جديد" else "تعديل عرض الزواج",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Gender selector -> Automatically determines Bride (عروسة) or Groom (عريس)
                Text(
                    text = "تحديد الجنس (يحدد نوع الطلب تلقائياً):",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "أنثى" to "أنثى 👰‍♀️ (عروسة)",
                        "ذكر" to "ذكر 🤵‍♂️ (عريس)"
                    ).forEach { (sexKey, labelText) ->
                        val isSelected = selectedSex == sexKey
                        ModernFilterPill(
                            text = labelText,
                            selected = isSelected,
                            onClick = {
                                selectedSex = sexKey
                                if (sexKey == "أنثى") {
                                    if (maritalStatus == "أعزب") maritalStatus = "عزباء"
                                    else if (maritalStatus == "مطلق") maritalStatus = "مطلقة"
                                    else if (maritalStatus == "أرمل") maritalStatus = "أرملة"
                                    if (nationality == "سعودي") nationality = "سعودية"
                                    if (tribeFamily == "قبيلي") tribeFamily = "قبيلية"
                                    if (religiousStatus == "محافظ ومصلي") religiousStatus = "محافظة ومصلية"
                                    if (height == "175") height = "162"
                                    if (weight == "72") weight = "58"
                                    if (title.isBlank() || title.startsWith("طلب") || title.startsWith("عريس") || title.startsWith("عروسة")) {
                                        title = "عروسة - فتاة $age سنة في $city"
                                    }
                                } else {
                                    if (maritalStatus == "عزباء") maritalStatus = "أعزب"
                                    else if (maritalStatus == "مطلقة") maritalStatus = "مطلق"
                                    else if (maritalStatus == "أرملة") maritalStatus = "أرمل"
                                    if (nationality == "سعودية") nationality = "سعودي"
                                    if (tribeFamily == "قبيلية") tribeFamily = "قبيلي"
                                    if (religiousStatus == "محافظة ومصلية") religiousStatus = "محافظ ومصلي"
                                    if (height == "162") height = "175"
                                    if (weight == "58") weight = "72"
                                    if (title.isBlank() || title.startsWith("طلب") || title.startsWith("عريس") || title.startsWith("عروسة")) {
                                        title = "عريس - شاب $age سنة في $city"
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("gender_chip_$sexKey")
                        )
                    }
                }

                // Automatic Request Type Indicator Banner
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PastelPrimaryBg,
                    border = BorderStroke(1.dp, PastelPrimaryBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auto_request_type_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = PastelPrimaryText,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (selectedSex == "أنثى") {
                                "نوع الطلب تلقائياً: عروسة (نشر بيانات عروسة)"
                            } else {
                                "نوع الطلب تلقائياً: عريس (نشر بيانات عريس)"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PastelPrimaryText
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        duplicateErrorMessage = null
                    },
                    label = { Text("عنوان العرض المختصر *") },
                    placeholder = {
                        Text(
                            if (selectedSex == "أنثى") "مثال: عروسة - معلمة 25 سنة بالرياض"
                            else "مثال: عريس - مهندس 29 سنة بالرياض"
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = modernInputColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("listing_title_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = age,
                        onValueChange = { newAge ->
                            age = newAge
                            duplicateErrorMessage = null
                            if (title.startsWith("عروسة - فتاة ") || title.startsWith("عريس - شاب ")) {
                                title = if (selectedSex == "أنثى") "عروسة - فتاة $newAge سنة في $city"
                                else "عريس - شاب $newAge سنة في $city"
                            }
                        },
                        label = { Text("العمر *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = modernInputColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("listing_age_input")
                    )

                    OutlinedTextField(
                        value = maritalStatus,
                        onValueChange = {
                            maritalStatus = it
                            duplicateErrorMessage = null
                        },
                        label = { Text("الحالة *") },
                        placeholder = { Text(if (selectedSex == "أنثى") "عزباء/مطلقة/أرملة" else "أعزب/مطلق/أرمل") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = modernInputColors(),
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("listing_marital_input")
                    )
                }

                // Quick Marital Status Selector Chips based on selected gender
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val statusOptions = if (selectedSex == "أنثى") {
                        listOf("عزباء", "مطلقة", "أرملة")
                    } else {
                        listOf("أعزب", "مطلق", "أرمل")
                    }
                    statusOptions.forEach { st ->
                        ModernSelectableCityChip(
                            text = st,
                            selected = maritalStatus == st,
                            onClick = {
                                maritalStatus = st
                                duplicateErrorMessage = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = country,
                        onValueChange = {
                            country = it
                            duplicateErrorMessage = null
                        },
                        label = { Text("الدولة") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = city,
                        onValueChange = { newCity ->
                            city = newCity
                            duplicateErrorMessage = null
                            if (title.startsWith("عروسة - فتاة ") || title.startsWith("عريس - شاب ")) {
                                title = if (selectedSex == "أنثى") "عروسة - فتاة $age سنة في $newCity"
                                else "عريس - شاب $age سنة في $newCity"
                            }
                        },
                        label = { Text("المدينة") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Modern Selectable City/Region Chips
                val availableCities = ArabCountriesData.getCitiesForCountry(country).filter { it != "الكل" }
                if (availableCities.isNotEmpty()) {
                    Text(
                        text = "اختيار سريع للمدينة أو المنطقة:",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        availableCities.take(8).forEach { cityOption ->
                            val isCitySelected = city.split("،", ",", "-").map { it.trim() }.contains(cityOption) || city == cityOption
                            ModernSelectableCityChip(
                                text = cityOption,
                                selected = isCitySelected,
                                onClick = {
                                    city = cityOption
                                    duplicateErrorMessage = null
                                    if (title.startsWith("عروسة - فتاة ") || title.startsWith("عريس - شاب ")) {
                                        title = if (selectedSex == "أنثى") "عروسة - فتاة $age سنة في $cityOption"
                                        else "عريس - شاب $age سنة في $cityOption"
                                    }
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = nationality,
                        onValueChange = {
                            nationality = it
                            duplicateErrorMessage = null
                        },
                        label = { Text("الجنسية") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = tribeFamily,
                        onValueChange = {
                            tribeFamily = it
                            duplicateErrorMessage = null
                        },
                        label = { Text("النسب/القبيلة") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = job,
                        onValueChange = {
                            job = it
                            duplicateErrorMessage = null
                        },
                        label = { Text("الوظيفة أو مجال العمل") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(1.2f)
                    )

                    OutlinedTextField(
                        value = education,
                        onValueChange = { education = it },
                        label = { Text("المؤهل") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = height,
                        onValueChange = { height = it },
                        label = { Text("الطول (سم)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = weight,
                        onValueChange = { weight = it },
                        label = { Text("الوزن (كغ)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = religiousStatus,
                    onValueChange = { religiousStatus = it },
                    label = { Text("الالتزام الديني") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = modernInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = housingStatus,
                    onValueChange = { housingStatus = it },
                    label = { Text("حالة السكن") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = modernInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = mahrConditions,
                    onValueChange = { mahrConditions = it },
                    label = { Text("المهر والشروط المالية") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = modernInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = specificationsSought,
                    onValueChange = {
                        specificationsSought = it
                        duplicateErrorMessage = null
                    },
                    label = {
                        Text(
                            if (selectedSex == "أنثى") "المواصفات المطلوبة في العريس *"
                            else "المواصفات المطلوبة في العروسة *"
                        )
                    },
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = modernInputColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("listing_specs_input")
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = {
                        notes = it
                        duplicateErrorMessage = null
                    },
                    label = { Text("ملاحظات إضافية") },
                    minLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    colors = modernInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                // Prominent Red Alert Banner when Duplicate or Validation Error Occurs
                duplicateErrorMessage?.let { errorMsg ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PastelDeleteBg,
                        border = BorderStroke(1.2.dp, PastelDeleteBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .testTag("duplicate_listing_error_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "تنبيه تكرار الطلب",
                                tint = PastelDeleteText,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = errorMsg,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = PastelDeleteText,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isBusy) return@Button
                    duplicateErrorMessage = null

                    if (specificationsSought.isBlank()) {
                        duplicateErrorMessage = "يرجى كتابة المواصفات المطلوبة في الشريك قبل النشر."
                        return@Button
                    }

                    val jobPart = if (job.isNotBlank() && job != "غير محدد") "$job " else ""
                    val finalTitle = title.trim().ifBlank {
                        if (selectedSex == "أنثى") "عروسة - ${jobPart.ifBlank { "فتاة " }}$age سنة في $city"
                        else "عريس - ${jobPart.ifBlank { "شاب " }}$age سنة في $city"
                    }

                    // Immediately disable button to prevent double submission
                    localSubmitting = true

                    val result = (initialListing ?: MarriageListingEntity(
                        matchmakerId = matchmaker.id,
                        title = finalTitle,
                        gender = gender,
                        age = age.toIntOrNull() ?: 25,
                        country = country,
                        city = city,
                        nationality = nationality,
                        tribeFamily = tribeFamily,
                        maritalStatus = maritalStatus,
                        education = education,
                        job = job.ifBlank { "غير محدد" },
                        height = height.toIntOrNull() ?: 170,
                        weight = weight.toIntOrNull() ?: 70,
                        religiousStatus = religiousStatus,
                        housingStatus = housingStatus,
                        mahrConditions = mahrConditions,
                        specificationsSought = specificationsSought,
                        notes = notes,
                        isActive = true
                    )).copy(
                        title = finalTitle,
                        gender = gender,
                        age = age.toIntOrNull() ?: 25,
                        country = country,
                        city = city,
                        nationality = nationality,
                        tribeFamily = tribeFamily,
                        maritalStatus = maritalStatus,
                        education = education,
                        job = job.ifBlank { "غير محدد" },
                        height = height.toIntOrNull() ?: 170,
                        weight = weight.toIntOrNull() ?: 70,
                        religiousStatus = religiousStatus,
                        housingStatus = housingStatus,
                        mahrConditions = mahrConditions,
                        specificationsSought = specificationsSought,
                        notes = notes
                    )
                    onSave(result) { errMsg ->
                        localSubmitting = false
                        duplicateErrorMessage = errMsg
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ModernPurple,
                    disabledContainerColor = PastelPrimaryBg,
                    contentColor = Color.White,
                    disabledContentColor = PastelPrimaryText
                ),
                border = BorderStroke(1.5.dp, ModernPurpleDark),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                modifier = Modifier.testTag("save_listing_btn")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        color = PastelPrimaryText,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("جاري الفحص والحفظ...", fontWeight = FontWeight.Bold, color = PastelPrimaryText)
                } else {
                    Text(
                        text = if (selectedSex == "أنثى") "حفظ ونشر بيانات العروسة" else "حفظ ونشر بيانات العريس",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        },
        dismissButton = {
            Button(
                onClick = { if (!isBusy) onDismiss() },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PastelDeleteBg,
                    contentColor = PastelDeleteText
                ),
                border = BorderStroke(1.2.dp, PastelDeleteBorder),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
            ) {
                Text("إلغاء", fontWeight = FontWeight.Bold, color = PastelDeleteText)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileEditDialog(
    matchmaker: com.example.data.model.MatchmakerEntity,
    onDismiss: () -> Unit,
    onSave: (phone: String, whatsapp: String, bio: String, fee: String, city: String, country: String) -> Unit
) {
    var phone by remember { mutableStateOf(matchmaker.phone) }
    var whatsapp by remember { mutableStateOf(matchmaker.whatsapp) }
    var bio by remember { mutableStateOf(matchmaker.bio) }
    var fee by remember { mutableStateOf(matchmaker.consultationFee) }
    var city by remember { mutableStateOf(matchmaker.city) }
    var country by remember { mutableStateOf(matchmaker.country) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text("تعديل بيانات ملف الخطابة", fontWeight = FontWeight.Bold, color = TextPrimary)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف للاتصال") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = modernInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = whatsapp,
                    onValueChange = { whatsapp = it },
                    label = { Text("رقم الواتساب للتواصل المباشر") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = modernInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = country,
                    onValueChange = { country = it },
                    label = { Text("الدولة") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = modernInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("المدينة / المناطق") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = modernInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                // Multi-select Modern Selectable Chips for cities/regions
                val cities = ArabCountriesData.getCitiesForCountry(country).filter { it != "الكل" }
                if (cities.isNotEmpty()) {
                    Text(
                        text = "اختيار المناطق والمدن (يمكنك تحديد مدينة أو أكثر):",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary
                    )
                    val selectedSet = city.split("،", ",", "-").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        cities.take(10).forEach { cityItem ->
                            val isSelected = cityItem in selectedSet
                            ModernSelectableCityChip(
                                text = cityItem,
                                selected = isSelected,
                                onClick = {
                                    val updated = if (isSelected && selectedSet.size > 1) {
                                        selectedSet - cityItem
                                    } else {
                                        selectedSet + cityItem
                                    }
                                    city = updated.joinToString("، ")
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = fee,
                    onValueChange = { fee = it },
                    label = { Text("شرط وسعي الخطابة") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = modernInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("النبذة والخبرات والتخصص") },
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = modernInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(phone, whatsapp, bio, fee, city, country) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ModernPurple,
                    contentColor = Color.White
                ),
                border = BorderStroke(1.5.dp, ModernPurpleDark),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp)
            ) {
                Text("حفظ التعديلات", fontWeight = FontWeight.Bold, color = Color.White)
            }
        },
        dismissButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PastelDeleteBg,
                    contentColor = PastelDeleteText
                ),
                border = BorderStroke(1.2.dp, PastelDeleteBorder),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
            ) {
                Text("إلغاء", fontWeight = FontWeight.Bold, color = PastelDeleteText)
            }
        }
    )
}
