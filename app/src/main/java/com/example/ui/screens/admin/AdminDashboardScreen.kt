package com.example.ui.screens.admin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.ListAlt
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ListingWithMatchmaker
import com.example.data.model.MarriageListingEntity
import com.example.data.model.MatchmakerEntity
import com.example.data.model.normalizeArabicText
import com.example.data.remote.CloudStatus
import com.example.ui.components.MatchmakerAvatar
import com.example.ui.components.modernInputColors
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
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
import com.example.ui.theme.PastelVerifyBg
import com.example.ui.theme.PastelVerifyBorder
import com.example.ui.theme.PastelVerifyText
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AppViewModel

private enum class AdminSection(val label: String, val icon: ImageVector) {
    OVERVIEW("نظرة عامة", Icons.Rounded.Dashboard),
    MATCHMAKERS("الخطّابات", Icons.Rounded.People),
    LISTINGS("العروض", Icons.Rounded.ListAlt),
    MODERATION("الدردشة والطلبات", Icons.Rounded.Forum),
    SETTINGS("إعدادات التطبيق", Icons.Rounded.Settings)
}

@Composable
fun AdminDashboardScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val matchmakers by viewModel.allMatchmakers.collectAsStateWithLifecycle()
    val allListings by viewModel.adminAllListings.collectAsStateWithLifecycle()
    val allInquiries by viewModel.adminAllInquiries.collectAsStateWithLifecycle()
    val liveChatMessages by viewModel.liveChatMessages.collectAsStateWithLifecycle()
    val remoteConfig by viewModel.appRemoteConfig.collectAsStateWithLifecycle()
    val activeLauncherAlias by viewModel.activeLauncherAlias.collectAsStateWithLifecycle()
    val cloudStatus by viewModel.cloudStatus.collectAsStateWithLifecycle()

    var selectedSectionIndex by rememberSaveable { mutableIntStateOf(0) }
    val selectedSection = AdminSection.entries[selectedSectionIndex.coerceIn(0, AdminSection.entries.lastIndex)]

    // Search & Filters for Matchmakers / Listings tabs
    var mmSearch by rememberSaveable { mutableStateOf("") }
    var listingSearch by rememberSaveable { mutableStateOf("") }
    var listingFilter by rememberSaveable { mutableStateOf("الكل") } // الكل، نشط، مخفي، مثبّت

    // Dialog states
    var showCreateMatchmakerDialog by remember { mutableStateOf(false) }
    var matchmakerToEdit by remember { mutableStateOf<MatchmakerEntity?>(null) }
    var matchmakerToDelete by remember { mutableStateOf<MatchmakerEntity?>(null) }
    var createdCredentialsModal by remember { mutableStateOf<Triple<String, String, String>?>(null) } // name, user, pass

    var showCreateListingDialog by remember { mutableStateOf(false) }
    var listingToEdit by remember { mutableStateOf<MarriageListingEntity?>(null) }
    var listingToDelete by remember { mutableStateOf<ListingWithMatchmaker?>(null) }
    var showWipeConfirmDialog by remember { mutableStateOf(false) }

    val canInterceptBack = showCreateMatchmakerDialog ||
        matchmakerToEdit != null ||
        matchmakerToDelete != null ||
        createdCredentialsModal != null ||
        showCreateListingDialog ||
        listingToEdit != null ||
        listingToDelete != null ||
        showWipeConfirmDialog ||
        selectedSectionIndex != 0

    BackHandler(enabled = canInterceptBack) {
        when {
            createdCredentialsModal != null -> createdCredentialsModal = null
            matchmakerToEdit != null -> matchmakerToEdit = null
            showCreateMatchmakerDialog -> showCreateMatchmakerDialog = false
            matchmakerToDelete != null -> matchmakerToDelete = null
            listingToEdit != null -> listingToEdit = null
            showCreateListingDialog -> showCreateListingDialog = false
            listingToDelete != null -> listingToDelete = null
            showWipeConfirmDialog -> showWipeConfirmDialog = false
            selectedSectionIndex != 0 -> selectedSectionIndex = 0
        }
    }

    val activeListingsCount = remember(allListings) { allListings.count { it.listing.isActive } }
    val hiddenListingsCount = remember(allListings) { allListings.count { !it.listing.isActive } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
            .verticalScroll(rememberScrollState())
            .testTag("admin_dashboard_root")
    ) {
        // Executive Royal Header Card
        Surface(
            shape = RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp),
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_dashboard_header")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(ModernPurpleDark, ModernPurple)
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .border(1.2.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = "لوحة تحكم الإدارة",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "مركز قيادة الإدارة",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = "تحكم كامل ومباشر • صامت وفوري للجميع",
                                    fontSize = 11.5.sp,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                onClick = { viewModel.syncCloudData() },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .size(42.dp)
                                    .testTag("admin_sync_cloud_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Sync,
                                        contentDescription = "مزامنة سحابية",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Surface(
                                onClick = { viewModel.logout() },
                                shape = CircleShape,
                                color = Color(0xFFEF4444).copy(alpha = 0.88f),
                                modifier = Modifier
                                    .size(42.dp)
                                    .testTag("admin_logout_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                                        contentDescription = "تسجيل الخروج",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Live cloud sync badge + quick status pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (cloudStatus == CloudStatus.CONNECTED_LIVE) Color(0xFF34D399)
                                            else Color(0xFFFBBF24)
                                        )
                                )
                                Text(
                                    text = if (cloudStatus == CloudStatus.CONNECTED_LIVE) "السحابة متصلة ومباشرة" else "مزامنة محلية وسحابية",
                                    fontSize = 11.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (remoteConfig.maintenanceMode) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFEF4444)
                            ) {
                                Text(
                                    text = "وضع الصيانة مفعّل",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Clean Section Navigation Bar (5 clear pills)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AdminSection.entries.forEachIndexed { idx, section ->
                val isSelected = selectedSectionIndex == idx
                val badgeCount = when (section) {
                    AdminSection.MATCHMAKERS -> matchmakers.size
                    AdminSection.LISTINGS -> allListings.size
                    AdminSection.MODERATION -> allInquiries.count { it.status == "جديد" }
                    else -> 0
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) ModernPurple else CardSurface,
                    border = BorderStroke(
                        width = 1.2.dp,
                        color = if (isSelected) ModernPurpleDark else CardBorder
                    ),
                    shadowElevation = if (isSelected) 2.dp else 0.5.dp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedSectionIndex = idx }
                        .testTag("admin_section_${section.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = section.icon,
                            contentDescription = null,
                            tint = if (isSelected) Color.White else ModernPurple,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = if (badgeCount > 0) "${section.label} ($badgeCount)" else section.label,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else TextPrimary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Active Section Content
        when (selectedSection) {
            AdminSection.OVERVIEW -> {
                AdminOverviewTab(
                    matchmakersCount = matchmakers.size,
                    activeListingsCount = activeListingsCount,
                    hiddenListingsCount = hiddenListingsCount,
                    inquiriesCount = allInquiries.size,
                    liveChatCount = liveChatMessages.size,
                    remoteConfig = remoteConfig,
                    onAddMatchmaker = { showCreateMatchmakerDialog = true },
                    onAddListing = { showCreateListingDialog = true },
                    onToggleLiveChatLock = {
                        viewModel.adminUpdateRemoteConfig(
                            if (remoteConfig.liveChatLocked) "تم فتح الدردشة للكتابة" else "تم قفل الدردشة للقراءة فقط"
                        ) { it.copy(liveChatLocked = !it.liveChatLocked) }
                    },
                    onToggleMaintenance = {
                        viewModel.adminUpdateRemoteConfig(
                            if (remoteConfig.maintenanceMode) "تم إنهاء وضع الصيانة" else "تم تفعيل وضع الصيانة للزوار"
                        ) { it.copy(maintenanceMode = !it.maintenanceMode) }
                    },
                    onOpenSettingsTab = { selectedSectionIndex = AdminSection.SETTINGS.ordinal },
                    onOpenModerationTab = { selectedSectionIndex = AdminSection.MODERATION.ordinal },
                    onSyncNow = { viewModel.syncCloudData() }
                )
            }

            AdminSection.MATCHMAKERS -> {
                AdminMatchmakersSection(
                    matchmakers = matchmakers,
                    featuredMatchmakerId = remoteConfig.featuredMatchmakerId,
                    searchQuery = mmSearch,
                    onSearchChange = { mmSearch = it },
                    onAddClick = { showCreateMatchmakerDialog = true },
                    onEditClick = { matchmakerToEdit = it },
                    onToggleVerifyClick = { viewModel.adminToggleMatchmakerVerified(it) },
                    onToggleFeatureClick = { viewModel.adminToggleFeaturedMatchmaker(it) },
                    onCopyCredsClick = { mm ->
                        val text = "بيانات الدخول للخطّابة (${mm.fullName}):\nاسم المستخدم: ${mm.username}\nكلمة المرور: ${mm.password}"
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("mm_creds", text))
                        Toast.makeText(context, "تم نسخ بيانات دخول ${mm.fullName}", Toast.LENGTH_SHORT).show()
                    },
                    onDeleteClick = { matchmakerToDelete = it }
                )
            }

            AdminSection.LISTINGS -> {
                AdminListingsSection(
                    listings = allListings,
                    pinnedIds = remoteConfig.pinnedListingIds,
                    searchQuery = listingSearch,
                    selectedFilter = listingFilter,
                    onSearchChange = { listingSearch = it },
                    onFilterChange = { listingFilter = it },
                    onAddListingClick = { showCreateListingDialog = true },
                    onEditListingClick = { listingToEdit = it },
                    onTogglePinClick = { viewModel.adminToggleListingPinned(it) },
                    onToggleActiveClick = { viewModel.adminToggleListingActive(it) },
                    onDeleteListingClick = { listingToDelete = it }
                )
            }

            AdminSection.MODERATION -> {
                AdminModerationTab(
                    viewModel = viewModel,
                    liveMessages = liveChatMessages,
                    inquiries = allInquiries,
                    remoteConfig = remoteConfig
                )
            }

            AdminSection.SETTINGS -> {
                AdminSettingsTab(
                    viewModel = viewModel,
                    remoteConfig = remoteConfig,
                    activeLauncherAlias = activeLauncherAlias,
                    onRequestWipeAllData = { showWipeConfirmDialog = true }
                )
            }
        }

        Spacer(modifier = Modifier.height(100.dp))
    }

    // Dialogs
    if (showCreateMatchmakerDialog) {
        AdminCreateMatchmakerDialog(
            viewModel = viewModel,
            onDismiss = { showCreateMatchmakerDialog = false },
            onCreated = { name, user, pass ->
                showCreateMatchmakerDialog = false
                createdCredentialsModal = Triple(name, user, pass)
            }
        )
    }

    matchmakerToEdit?.let { mm ->
        AdminEditMatchmakerDialog(
            matchmaker = mm,
            viewModel = viewModel,
            onDismiss = { matchmakerToEdit = null }
        )
    }

    createdCredentialsModal?.let { (name, user, pass) ->
        AdminCredentialsSuccessDialog(
            matchmakerName = name,
            username = user,
            password = pass,
            onDismiss = { createdCredentialsModal = null }
        )
    }

    if (showCreateListingDialog) {
        AdminListingEditorDialog(
            initialListing = null,
            matchmakers = matchmakers,
            onDismiss = { showCreateListingDialog = false },
            onSave = { newListing ->
                viewModel.adminPublishListing(newListing) {
                    showCreateListingDialog = false
                }
            }
        )
    }

    listingToEdit?.let { editing ->
        AdminListingEditorDialog(
            initialListing = editing,
            matchmakers = matchmakers,
            onDismiss = { listingToEdit = null },
            onSave = { updated ->
                viewModel.adminUpdateListing(updated) {
                    listingToEdit = null
                }
            }
        )
    }

    matchmakerToDelete?.let { mm ->
        AlertDialog(
            onDismissRequest = { matchmakerToDelete = null },
            containerColor = CardSurface,
            shape = RoundedCornerShape(20.dp),
            title = { Text("حذف حساب الخطّابة", fontWeight = FontWeight.Bold, color = TextPrimary) },
            text = { Text("هل تريد حذف حساب (${mm.fullName}) وجميع عروضها نهائياً؟", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.adminDeleteMatchmaker(mm.id)
                        matchmakerToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PastelDeleteText)
                ) {
                    Text("حذف نهائي", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { matchmakerToDelete = null }) {
                    Text("إلغاء", color = TextSecondary)
                }
            }
        )
    }

    listingToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { listingToDelete = null },
            containerColor = CardSurface,
            shape = RoundedCornerShape(20.dp),
            title = { Text("حذف عرض الزواج", fontWeight = FontWeight.Bold, color = TextPrimary) },
            text = { Text("هل تريد حذف العرض «${item.listing.title}» نهائياً من التطبيق والسحابة؟", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.adminDeleteListing(item.listing.id)
                        listingToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PastelDeleteText)
                ) {
                    Text("حذف العرض", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { listingToDelete = null }) {
                    Text("إلغاء", color = TextSecondary)
                }
            }
        )
    }

    if (showWipeConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showWipeConfirmDialog = false },
            containerColor = CardSurface,
            shape = RoundedCornerShape(20.dp),
            title = { Text("تأكيد تصفير كافة البيانات", fontWeight = FontWeight.Bold, color = PastelDeleteText) },
            text = {
                Text(
                    "سيتم حذف جميع الخطابات والعروض والطلبات من الجهاز والسحابة نهائياً ولا يمكن التراجع عن ذلك.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWipeConfirmDialog = false
                        viewModel.adminClearAllDataPermanently()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PastelDeleteText)
                ) {
                    Text("نعم، تصفير الكل", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeConfirmDialog = false }) {
                    Text("إلغاء", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun AdminMatchmakersSection(
    matchmakers: List<MatchmakerEntity>,
    featuredMatchmakerId: Long,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onAddClick: () -> Unit,
    onEditClick: (MatchmakerEntity) -> Unit,
    onToggleVerifyClick: (MatchmakerEntity) -> Unit,
    onToggleFeatureClick: (MatchmakerEntity) -> Unit,
    onCopyCredsClick: (MatchmakerEntity) -> Unit,
    onDeleteClick: (MatchmakerEntity) -> Unit
) {
    val filtered = remember(matchmakers, searchQuery) {
        val q = normalizeArabicText(searchQuery)
        if (q.isBlank()) matchmakers
        else matchmakers.filter {
            normalizeArabicText(it.fullName).contains(q) ||
                normalizeArabicText(it.city).contains(q) ||
                normalizeArabicText(it.country).contains(q) ||
                it.username.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = onAddClick,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ModernPurple),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("admin_add_matchmaker_btn")
        ) {
            Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("إضافة خطّابة معتمدة جديدة", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("ابحث بالاسم أو المدينة أو اسم المستخدم...", fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ModernPurple) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = modernInputColors(),
            modifier = Modifier.fillMaxWidth()
        )

        if (filtered.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "لا توجد خطابات مطابقة للبحث",
                    fontSize = 13.5.sp,
                    color = TextSecondary,
                    modifier = Modifier.padding(20.dp)
                )
            }
        } else {
            filtered.forEach { mm ->
                val isFeatured = mm.id == featuredMatchmakerId
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CardSurface),
                    border = BorderStroke(1.2.dp, if (isFeatured) ModernPurple else CardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MatchmakerAvatar(
                                fullName = mm.fullName,
                                avatarUrl = mm.avatarUrl,
                                size = 48.dp,
                                fontSize = 16.sp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = mm.fullName,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (mm.isVerified) {
                                        Icon(
                                            imageVector = Icons.Rounded.Verified,
                                            contentDescription = "موثّقة",
                                            tint = ModernPurple,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    if (isFeatured) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = PastelEditBg,
                                            border = BorderStroke(1.dp, PastelEditBorder)
                                        ) {
                                            Text(
                                                text = "مميزة",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = PastelEditText,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${mm.country} - ${mm.city} • تقييم ${mm.rating} • ${mm.totalSuccessMatches} توفيق",
                                    fontSize = 11.5.sp,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "الدخول: ${mm.username}  |  الرمز: ${mm.password}",
                                    fontSize = 11.sp,
                                    color = TextMuted,
                                    maxLines = 1
                                )
                            }
                        }

                        // Compact organized action pills row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MiniActionChip(
                                label = "تعديل",
                                icon = Icons.Rounded.Edit,
                                bg = PastelPrimaryBg,
                                border = PastelPrimaryBorder,
                                contentColor = PastelPrimaryText,
                                onClick = { onEditClick(mm) }
                            )
                            MiniActionChip(
                                label = if (mm.isVerified) "إلغاء التوثيق" else "توثيق",
                                icon = Icons.Rounded.Verified,
                                bg = if (mm.isVerified) PastelVerifyBg else InputBackground,
                                border = if (mm.isVerified) PastelVerifyBorder else CardBorder,
                                contentColor = if (mm.isVerified) PastelVerifyText else TextSecondary,
                                onClick = { onToggleVerifyClick(mm) }
                            )
                            MiniActionChip(
                                label = if (isFeatured) "إلغاء التمييز" else "تمييز بالأعلى",
                                icon = Icons.Rounded.Star,
                                bg = if (isFeatured) PastelEditBg else InputBackground,
                                border = if (isFeatured) PastelEditBorder else CardBorder,
                                contentColor = if (isFeatured) PastelEditText else TextSecondary,
                                onClick = { onToggleFeatureClick(mm) }
                            )
                            MiniActionChip(
                                label = "نسخ الدخول",
                                icon = Icons.Rounded.ContentCopy,
                                bg = InputBackground,
                                border = CardBorder,
                                contentColor = TextPrimary,
                                onClick = { onCopyCredsClick(mm) }
                            )
                            MiniActionChip(
                                label = "حذف",
                                icon = Icons.Rounded.Delete,
                                bg = PastelDeleteBg,
                                border = PastelDeleteBorder,
                                contentColor = PastelDeleteText,
                                onClick = { onDeleteClick(mm) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminListingsSection(
    listings: List<ListingWithMatchmaker>,
    pinnedIds: Set<Long>,
    searchQuery: String,
    selectedFilter: String,
    onSearchChange: (String) -> Unit,
    onFilterChange: (String) -> Unit,
    onAddListingClick: () -> Unit,
    onEditListingClick: (MarriageListingEntity) -> Unit,
    onTogglePinClick: (Long) -> Unit,
    onToggleActiveClick: (MarriageListingEntity) -> Unit,
    onDeleteListingClick: (ListingWithMatchmaker) -> Unit
) {
    val filtered = remember(listings, searchQuery, selectedFilter, pinnedIds) {
        val q = normalizeArabicText(searchQuery)
        listings.filter { item ->
            val l = item.listing
            val matchesFilter = when (selectedFilter) {
                "نشط" -> l.isActive
                "مخفي" -> !l.isActive
                "مثبّت" -> l.id in pinnedIds
                else -> true
            }
            val matchesSearch = q.isBlank() ||
                normalizeArabicText(l.title).contains(q) ||
                normalizeArabicText(l.city).contains(q) ||
                normalizeArabicText(l.specificationsSought).contains(q) ||
                normalizeArabicText(item.matchmaker?.fullName.orEmpty()).contains(q)
            matchesFilter && matchesSearch
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = onAddListingClick,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ModernPurple),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("admin_add_listing_btn")
        ) {
            Icon(Icons.Rounded.PostAdd, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("نشر عرض زواج جديد", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("ابحث في العروض بالاسم أو المدينة أو المواصفات...", fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ModernPurple) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = modernInputColors(),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("الكل", "نشط", "مخفي", "مثبّت").forEach { f ->
                val sel = selectedFilter == f
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (sel) ModernPurple else CardSurface,
                    border = BorderStroke(1.dp, if (sel) ModernPurpleDark else CardBorder),
                    modifier = Modifier.clickable { onFilterChange(f) }
                ) {
                    Text(
                        text = f,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (sel) Color.White else TextSecondary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "لا توجد عروض مطابقة لهذا التصنيف",
                    fontSize = 13.5.sp,
                    color = TextSecondary,
                    modifier = Modifier.padding(20.dp)
                )
            }
        } else {
            filtered.take(60).forEach { item ->
                val l = item.listing
                val isPinned = l.id in pinnedIds
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CardSurface),
                    border = BorderStroke(
                        width = 1.2.dp,
                        color = when {
                            !l.isActive -> PastelDeleteBorder
                            isPinned -> ModernPurple
                            else -> CardBorder
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = l.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (isPinned) {
                                    Surface(shape = RoundedCornerShape(50), color = PastelPrimaryBg) {
                                        Text(
                                            text = "مثبّت",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PastelPrimaryText,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (l.isActive) PastelVerifyBg else PastelDeleteBg
                                ) {
                                    Text(
                                        text = if (l.isActive) "نشط" else "مخفي",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (l.isActive) PastelVerifyText else PastelDeleteText,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = "${l.badgeDisplayText} • ${l.age} سنة • ${l.country} - ${l.city} • الخطّابة: ${item.matchmaker?.fullName ?: "غير محددة"}",
                            fontSize = 11.5.sp,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MiniActionChip(
                                label = "تعديل",
                                icon = Icons.Rounded.Edit,
                                bg = PastelPrimaryBg,
                                border = PastelPrimaryBorder,
                                contentColor = PastelPrimaryText,
                                onClick = { onEditListingClick(l) }
                            )
                            MiniActionChip(
                                label = if (isPinned) "إلغاء التثبيت" else "تثبيت بالأعلى",
                                icon = Icons.Rounded.PushPin,
                                bg = if (isPinned) PastelEditBg else InputBackground,
                                border = if (isPinned) PastelEditBorder else CardBorder,
                                contentColor = if (isPinned) PastelEditText else TextSecondary,
                                onClick = { onTogglePinClick(l.id) }
                            )
                            MiniActionChip(
                                label = if (l.isActive) "إخفاء" else "إظهار",
                                icon = if (l.isActive) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                bg = InputBackground,
                                border = CardBorder,
                                contentColor = TextPrimary,
                                onClick = { onToggleActiveClick(l) }
                            )
                            MiniActionChip(
                                label = "حذف",
                                icon = Icons.Rounded.Delete,
                                bg = PastelDeleteBg,
                                border = PastelDeleteBorder,
                                contentColor = PastelDeleteText,
                                onClick = { onDeleteListingClick(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MiniActionChip(
    label: String,
    icon: ImageVector,
    bg: Color,
    border: Color,
    contentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
        }
    }
}
