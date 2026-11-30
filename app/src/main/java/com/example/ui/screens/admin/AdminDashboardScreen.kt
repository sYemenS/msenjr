package com.example.ui.screens.admin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ArabCountriesData
import com.example.data.model.LauncherAliasOption
import com.example.data.model.MatchmakerEntity
import com.example.data.remote.CloudStatus
import com.example.data.remote.FirestoreSyncManager
import com.example.ui.components.MatchmakerAvatar
import com.example.ui.components.ModernSelectableCityChip
import com.example.ui.components. ModernStatusDotBadge
import com.example.ui.components.encodeImageUriToBase64
import com.example.ui.components.modernInputColors
import com.example.ui.screens.matchmaker.MetricCard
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
fun AdminDashboardScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val matchmakers by viewModel.allMatchmakers.collectAsStateWithLifecycle()
    val allListings by viewModel.adminAllListings.collectAsStateWithLifecycle()
    val allInquiries by viewModel.adminAllInquiries.collectAsStateWithLifecycle()
    val cloudStatus by viewModel.cloudStatus.collectAsStateWithLifecycle()
    val cloudMessage by viewModel.cloudStatusMessage.collectAsStateWithLifecycle()
    val currentAppName by viewModel.appName.collectAsStateWithLifecycle()
    val activeLauncherAlias by viewModel.activeLauncherAlias.collectAsStateWithLifecycle()

    var appNameInput by remember { mutableStateOf(currentAppName) }
    var selectedAliasOption by remember { mutableStateOf(activeLauncherAlias) }

    LaunchedEffect(currentAppName) {
        appNameInput = currentAppName
    }
    LaunchedEffect(activeLauncherAlias) {
        selectedAliasOption = activeLauncherAlias
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Matchmakers, 1: Listings
    var showCreateDialog by remember { mutableStateOf(false) }
    var matchmakerToEdit by remember { mutableStateOf<MatchmakerEntity?>(null) }

    // Deletion confirmation states
    var matchmakerToDelete by remember { mutableStateOf<MatchmakerEntity?>(null) }
    var listingToDelete by remember { mutableStateOf<com.example.data.model.ListingWithMatchmaker?>(null) }
    var showWipeConfirmDialog by remember { mutableStateOf(false) }

    // Last generated credentials modal
    var createdCredentialsModal by remember { mutableStateOf<Pair<String, String>?>(null) } // username, password
    var createdMatchmakerName by remember { mutableStateOf("") }

    val canInterceptAdminBack = showCreateDialog ||
        matchmakerToEdit != null ||
        createdCredentialsModal != null ||
        matchmakerToDelete != null ||
        listingToDelete != null ||
        showWipeConfirmDialog ||
        selectedTab != 0

    BackHandler(enabled = canInterceptAdminBack) {
        when {
            createdCredentialsModal != null -> createdCredentialsModal = null
            matchmakerToEdit != null -> matchmakerToEdit = null
            showCreateDialog -> showCreateDialog = false
            matchmakerToDelete != null -> matchmakerToDelete = null
            listingToDelete != null -> listingToDelete = null
            showWipeConfirmDialog -> showWipeConfirmDialog = false
            selectedTab != 0 -> selectedTab = 0
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
            .verticalScroll(rememberScrollState())
    ) {
        // Clean White Executive Header Card with Crisp Border
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            border = BorderStroke(1.5.dp, CardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("admin_dashboard_header")
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(PastelPrimaryBg)
                            .border(1.5.dp, PastelPrimaryBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = null,
                            tint = PastelPrimaryText,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "لوحة تحكم الإدارة",
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "alyhr333@gmail.com • الصلاحية الكاملة",
                            fontSize = 11.5.sp,
                            color = TextSecondary
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { viewModel.syncCloudData() },
                            shape = RoundedCornerShape(12.dp),
                            color = PastelSecondaryBg,
                            border = BorderStroke(1.2.dp, PastelSecondaryBorder),
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("admin_sync_cloud_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Sync,
                                    contentDescription = "مزامنة سحابية",
                                    tint = PastelSecondaryText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Bordered Verify/Activate Button
                        Button(
                            onClick = { showCreateDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PastelVerifyBg,
                                contentColor = PastelVerifyText
                            ),
                            border = BorderStroke(1.2.dp, PastelVerifyBorder),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(38.dp)
                                .testTag("admin_create_mm_btn")
                        ) {
                            Icon(imageVector = Icons.Default.PersonAdd, contentDescription = null, tint = PastelVerifyText, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("اعتماد خطابة", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = PastelVerifyText)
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
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(38.dp)
                                .testTag("admin_logout_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "تسجيل الخروج",
                                tint = PastelDeleteText,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("خروج", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = PastelDeleteText)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Stats Metrics
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "الخطابات المعتمدات",
                        value = "${matchmakers.size}",
                        color = PastelVerifyBg,
                        textColor = PastelVerifyText,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "العروض النشطة",
                        value = "${allListings.size}",
                        color = PastelPrimaryBg,
                        textColor = PastelPrimaryText,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "الطلبات الواردة",
                        value = "${allInquiries.size}",
                        color = PastelEditBg,
                        textColor = PastelEditText,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PastelEditBg,
                    border = BorderStroke(1.dp, PastelEditBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Security, contentDescription = null, tint = PastelEditText, modifier = Modifier.size(16.dp))
                        Text(
                            text = "نظام الأمان مُفعّل: الإدارة هي الجهة الحصرية المخولة بإنشاء وتوليد حسابات الخطابات وكلمات المرور.",
                            fontSize = 11.5.sp,
                            color = PastelEditText,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 17.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Firebase Cloud Connection Live Banner
                val isLive = cloudStatus == CloudStatus.CONNECTED_LIVE
                val isError = cloudStatus == CloudStatus.PERMISSION_DENIED
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        isError -> PastelDeleteBg
                        isLive -> PastelVerifyBg
                        else -> InputBackground
                    },
                    border = BorderStroke(
                        1.2.dp,
                        when {
                            isError -> PastelDeleteBorder
                            isLive -> PastelVerifyBorder
                            else -> CardBorder
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Sync,
                                    contentDescription = null,
                                    tint = when {
                                        isError -> PastelDeleteText
                                        isLive -> PastelVerifyText
                                        else -> ModernPurple
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = if (isLive) "متصل بسحابة Firebase (مباشر)" else "حالة الاتصال السحابي",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = when {
                                            isError -> PastelDeleteText
                                            isLive -> PastelVerifyText
                                            else -> TextPrimary
                                        }
                                    )
                                    Text(
                                        text = "المشروع: aistudioarabmatchmakerzwjapp",
                                        fontSize = 11.sp,
                                        color = TextSecondary
                                    )
                                }
                            }

                            Button(
                                onClick = { viewModel.syncCloudData() },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PastelPrimaryBg,
                                    contentColor = PastelPrimaryText
                                ),
                                border = BorderStroke(1.2.dp, PastelPrimaryBorder),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Sync, contentDescription = null, tint = PastelPrimaryText, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("مزامنة فورية", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PastelPrimaryText)
                            }
                        }

                        if (cloudMessage.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = cloudMessage,
                                fontSize = 11.5.sp,
                                color = if (isError) PastelDeleteText else PastelVerifyText,
                                lineHeight = 16.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Clear / Wipe Button
                        Button(
                            onClick = { showWipeConfirmDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PastelDeleteBg,
                                contentColor = PastelDeleteText
                            ),
                            border = BorderStroke(1.2.dp, PastelDeleteBorder),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = PastelDeleteText, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تصفير وحذف كافة السجلات التجريبية نهائياً", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = PastelDeleteText)
                        }
                    }
                }
            }
        }

        // Dynamic App Branding & Launcher Icon Alias Control Card (Firebase + PackageManager)
        AdminBrandingAndIconCard(
            currentAppName = currentAppName,
            appNameInput = appNameInput,
            onAppNameInputChange = { appNameInput = it },
            onSaveAppName = { viewModel.adminUpdateAppName(appNameInput) },
            activeLauncherAlias = activeLauncherAlias,
            selectedAliasOption = selectedAliasOption,
            onSelectAndApplyAlias = { option ->
                selectedAliasOption = option
                viewModel.adminUpdateLauncherAlias(option)
            },
            onApplySelectedAlias = {
                viewModel.adminUpdateLauncherAlias(selectedAliasOption)
            }
        )

        // Tabs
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
                    text = { Text("الخطّابات (${matchmakers.size})", fontWeight = FontWeight.Bold, fontSize = 12.5.sp) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("مراقبة العروض (${allListings.size})", fontWeight = FontWeight.Bold, fontSize = 12.5.sp) }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (selectedTab == 0) {
            // Manage Matchmakers List
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "قائمة الخطابات المعتمدات وبيانات دخولهن",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                matchmakers.forEach { mm ->
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
                        border = BorderStroke(1.5.dp, CardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_mm_card_${mm.id}")
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    MatchmakerAvatar(
                                        fullName = mm.fullName,
                                        avatarUrl = mm.avatarUrl,
                                        size = 48.dp,
                                        fontSize = 16.sp
                                    )
                                    Column {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = mm.fullName,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TextPrimary
                                            )
                                            if (mm.isVerified) {
                                                Icon(
                                                    imageVector = Icons.Default.Verified,
                                                    contentDescription = "موثقة",
                                                    tint = ModernPurple,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(50.dp),
                                                color = PastelEditBg,
                                                border = BorderStroke(1.dp, PastelEditBorder)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Star,
                                                        contentDescription = null,
                                                        tint = PastelEditText,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = " ${mm.rating}",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = PastelEditText
                                                    )
                                                }
                                            }
                                            ModernStatusDotBadge(
                                                text = "${mm.totalSuccessMatches} توفيق ناجح",
                                                bgColor = PastelVerifyBg,
                                                textColor = PastelVerifyText,
                                                dotColor = PastelVerifyText
                                            )
                                        }
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Edit Matchmaker Button
                                    Button(
                                        onClick = { matchmakerToEdit = mm },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = PastelEditBg,
                                            contentColor = PastelEditText
                                        ),
                                        border = BorderStroke(1.2.dp, PastelEditBorder),
                                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .height(38.dp)
                                            .testTag("admin_edit_mm_btn_${mm.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "تعديل بيانات الخطابة",
                                            tint = PastelEditText,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "تعديل",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PastelEditText
                                        )
                                    }

                                    // Bordered Delete Button
                                    Surface(
                                        onClick = { matchmakerToDelete = mm },
                                        shape = RoundedCornerShape(12.dp),
                                        color = PastelDeleteBg,
                                        border = BorderStroke(1.2.dp, PastelDeleteBorder),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "حذف الخطابة",
                                                tint = PastelDeleteText,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = "${mm.city} - ${mm.country} • هاتف: ${mm.phone} • واتساب: ${mm.whatsapp}",
                                fontSize = 12.5.sp,
                                color = TextSecondary
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // Credentials details box
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = InputBackground,
                                border = BorderStroke(1.dp, CardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "اسم المستخدم: ${mm.username}",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "كلمة المرور: ${mm.password}",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ModernPurple
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            copyCredentialsToClipboard(
                                                context = context,
                                                name = mm.fullName,
                                                username = mm.username,
                                                pass = mm.password
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = PastelPrimaryBg,
                                            contentColor = PastelPrimaryText
                                        ),
                                        border = BorderStroke(1.2.dp, ModernPurple),
                                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.height(38.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, tint = PastelPrimaryText, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("نسخ للإرسال", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = PastelPrimaryText)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Manage and Moderate Marriage Listings
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "جميع عروض الزواج المنشورة في المنصة (للإشراف والمراقبة)",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                allListings.forEach { item ->
                    val l = item.listing
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
                        border = BorderStroke(1.5.dp, CardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_listing_card_${l.id}")
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = l.title,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )

                                Surface(
                                    onClick = { listingToDelete = item },
                                    shape = RoundedCornerShape(12.dp),
                                    color = PastelDeleteBg,
                                    border = BorderStroke(1.2.dp, PastelDeleteBorder),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(imageVector = Icons.Default.Delete, contentDescription = "حذف العرض المخالف", tint = PastelDeleteText, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "الخطابة الناشرة: ${item.matchmaker?.fullName ?: "غير معروف"} (${l.city} - ${l.country})",
                                fontSize = 12.5.sp,
                                color = ModernPurple,
                                fontWeight = FontWeight.SemiBold
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "المواصفات: ${l.specificationsSought}",
                                fontSize = 12.5.sp,
                                color = PastelSecondaryText
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(80.dp))
    }

    // Admin Dialog to create Matchmaker account
    if (showCreateDialog) {
        CreateMatchmakerDialog(
            viewModel = viewModel,
            onDismiss = { showCreateDialog = false },
            onSuccess = { username, password, name ->
                showCreateDialog = false
                createdCredentialsModal = Pair(username, password)
                createdMatchmakerName = name
            }
        )
    }

    // Admin Dialog to edit all Matchmaker details (name, rating, phone, photo, etc.)
    if (matchmakerToEdit != null) {
        EditMatchmakerDialog(
            matchmaker = matchmakerToEdit!!,
            viewModel = viewModel,
            onDismiss = { matchmakerToEdit = null }
        )
    }

    // Modal showing credentials to copy/send
    if (createdCredentialsModal != null) {
        val (uname, pword) = createdCredentialsModal!!
        AlertDialog(
            onDismissRequest = { createdCredentialsModal = null },
            containerColor = CardSurface,
            shape = RoundedCornerShape(20.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Verified, contentDescription = null, tint = PastelVerifyText)
                    Text("تم اعتماد الخطابة بنجاح!", fontWeight = FontWeight.Bold, color = TextPrimary)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "تم إنشاء وتوليد بيانات الدخول للخطابة ($createdMatchmakerName). يرجى نسخ البيانات وإرسالها لها لتتمكن من الدخول للمنصة:",
                        fontSize = 13.sp,
                        color = PastelSecondaryText
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = InputBackground,
                        border = BorderStroke(1.2.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(text = "اسم المستخدم: $uname", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(text = "كلمة المرور: $pword", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ModernPurple)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        copyCredentialsToClipboard(context, createdMatchmakerName, uname, pword)
                        createdCredentialsModal = null
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ModernPurple,
                        contentColor = Color.White
                    ),
                    border = BorderStroke(1.5.dp, ModernPurpleDark),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp)
                ) {
                    Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("نسخ بيانات الدخول", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = {
                Button(
                    onClick = { createdCredentialsModal = null },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PastelSecondaryBg,
                        contentColor = PastelSecondaryText
                    ),
                    border = BorderStroke(1.2.dp, PastelSecondaryBorder),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    Text("إغلاق", fontWeight = FontWeight.Bold, color = PastelSecondaryText)
                }
            }
        )
    }

    // Confirm Matchmaker Deletion Dialog
    if (matchmakerToDelete != null) {
        val mm = matchmakerToDelete!!
        AlertDialog(
            onDismissRequest = { matchmakerToDelete = null },
            containerColor = CardSurface,
            shape = RoundedCornerShape(20.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = PastelDeleteText)
                    Text("تأكيد حذف الخطابة", fontWeight = FontWeight.Bold, color = PastelDeleteText)
                }
            },
            text = {
                Text(
                    text = "هل أنت متأكد من حذف الخطابة (${mm.fullName})؟\n\nسيتم حذف حسابها وجميع عروض الزواج التابعة لها فوراً وبشكل دائم من الجهاز وسحابة فايربيس (Firestore)، ولن تظهر مرة أخرى عند إعادة تشغيل التطبيق.",
                    fontSize = 13.sp,
                    color = PastelSecondaryText,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = mm.id
                        matchmakerToDelete = null
                        viewModel.adminDeleteMatchmaker(id)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PastelDeleteBg,
                        contentColor = PastelDeleteText
                    ),
                    border = BorderStroke(1.2.dp, PastelDeleteBorder),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    Text("نعم، حذف نهائي", fontWeight = FontWeight.Bold, color = PastelDeleteText)
                }
            },
            dismissButton = {
                Button(
                    onClick = { matchmakerToDelete = null },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PastelSecondaryBg,
                        contentColor = PastelSecondaryText
                    ),
                    border = BorderStroke(1.2.dp, PastelSecondaryBorder),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    Text("إلغاء", fontWeight = FontWeight.Bold, color = PastelSecondaryText)
                }
            }
        )
    }

    // Confirm Listing Deletion Dialog
    if (listingToDelete != null) {
        val item = listingToDelete!!
        AlertDialog(
            onDismissRequest = { listingToDelete = null },
            containerColor = CardSurface,
            shape = RoundedCornerShape(20.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = PastelDeleteText)
                    Text("تأكيد حذف العرض", fontWeight = FontWeight.Bold, color = PastelDeleteText)
                }
            },
            text = {
                Text(
                    text = "هل أنت متأكد من حذف عرض (${item.listing.title})؟\n\nسيتم حذفه فوراً وبشكل نهائي من الجهاز وسحابة فايربيس، ولن يتم استرجاعه إطلاقاً.",
                    fontSize = 13.sp,
                    color = PastelSecondaryText,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = item.listing.id
                        listingToDelete = null
                        viewModel.adminDeleteListing(id)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PastelDeleteBg,
                        contentColor = PastelDeleteText
                    ),
                    border = BorderStroke(1.2.dp, PastelDeleteBorder),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    Text("نعم، حذف نهائي", fontWeight = FontWeight.Bold, color = PastelDeleteText)
                }
            },
            dismissButton = {
                Button(
                    onClick = { listingToDelete = null },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PastelSecondaryBg,
                        contentColor = PastelSecondaryText
                    ),
                    border = BorderStroke(1.2.dp, PastelSecondaryBorder),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    Text("إلغاء", fontWeight = FontWeight.Bold, color = PastelSecondaryText)
                }
            }
        )
    }

    // Confirm Full Wipe / Reset Dialog
    if (showWipeConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showWipeConfirmDialog = false },
            containerColor = CardSurface,
            shape = RoundedCornerShape(20.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = PastelDeleteText)
                    Text("تصفير وحذف كافة السجلات التجريبية", fontWeight = FontWeight.Bold, color = PastelDeleteText)
                }
            },
            text = {
                Text(
                    text = "تحذير: سيتم حذف كافة الخطابات والعروض والطلبات السابقة والتجريبية نهائياً من قاعدة البيانات المحلية وسحابة Firebase Firestore.\n\nبعد هذا التصفير، سيكون التطبيق نظيفاً تماماً وجاهزاً لإضافة الخطابات والعروض الحقيقية ولن تعود أي بيانات تجريبية سابقة ثانية.\n\nهل ترغب بالمتابعة بالتصفير التام؟",
                    fontSize = 13.sp,
                    color = PastelSecondaryText,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWipeConfirmDialog = false
                        viewModel.adminClearAllDataPermanently()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PastelDeleteBg,
                        contentColor = PastelDeleteText
                    ),
                    border = BorderStroke(1.2.dp, PastelDeleteBorder),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    Text("نعم، تصفير وحذف الكل", fontWeight = FontWeight.Bold, color = PastelDeleteText)
                }
            },
            dismissButton = {
                Button(
                    onClick = { showWipeConfirmDialog = false },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PastelSecondaryBg,
                        contentColor = PastelSecondaryText
                    ),
                    border = BorderStroke(1.2.dp, PastelSecondaryBorder),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    Text("تراجع", fontWeight = FontWeight.Bold, color = PastelSecondaryText)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateMatchmakerDialog(
    viewModel: AppViewModel,
    onDismiss: () -> Unit,
    onSuccess: (username: String, pass: String, name: String) -> Unit
) {
    val context = LocalContext.current
    var fullName by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("المملكة العربية السعودية") }
    var city by remember { mutableStateOf("الرياض") }
    var phone by remember { mutableStateOf("") }
    var whatsapp by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("خبرة في التوفيق بالحلال والستر للأسر الكريمة بسرية تامة ومصداقية.") }
    var fee by remember { mutableStateOf("سعي ميسر عند إتمام عقد القران فقط") }
    var ratingText by remember { mutableStateOf("4.9") }
    var matchesText by remember { mutableStateOf("12") }
    var avatarUrl by remember { mutableStateOf("") }

    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    val scope = rememberCoroutineScope()
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val base64 = encodeImageUriToBase64(context, uri)
                if (!base64.isNullOrBlank()) {
                    withContext(Dispatchers.Main) {
                        avatarUrl = base64
                    }
                }
            }
        }
    }

    // Generate random credentials on open
    remember {
        val (u, p) = viewModel.repository.generateSecureCredentials("om_khalid")
        username = u
        password = p
        true
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = "اعتماد وإنشاء حساب خطابة جديدة",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Profile Picture Selector
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = InputBackground,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MatchmakerAvatar(
                            fullName = fullName.ifBlank { "خ" },
                            avatarUrl = avatarUrl,
                            size = 64.dp,
                            fontSize = 20.sp
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "الصورة الشخصية للخطابة",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PastelPrimaryBg,
                                        contentColor = PastelPrimaryText
                                    ),
                                    border = BorderStroke(1.dp, ModernPurple),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.AddAPhoto, contentDescription = null, tint = PastelPrimaryText, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("اختيار صورة", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PastelPrimaryText)
                                }
                                if (avatarUrl.isNotBlank()) {
                                    Button(
                                        onClick = { avatarUrl = "" },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = PastelDeleteBg,
                                            contentColor = PastelDeleteText
                                        ),
                                        border = BorderStroke(1.dp, PastelDeleteBorder),
                                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Text("إزالة", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PastelDeleteText)
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = fullName,
                    onValueChange = {
                        fullName = it
                        if (username.isBlank() || username.startsWith("om_")) {
                            val clean = it.replace("أم ", "om_").replace("ام ", "om_").replace(" ", "_")
                            username = viewModel.repository.generateSecureCredentials(clean).first
                        }
                    },
                    label = { Text("اسم الخطابة أو كنيتها *") },
                    placeholder = { Text("مثال: أم سلطان العتيبي") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = modernInputColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_new_mm_name")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = ratingText,
                        onValueChange = { ratingText = it },
                        label = { Text("التقييم (من 5) ★") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = matchesText,
                        onValueChange = { matchesText = it },
                        label = { Text("حالات التوفيق") },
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
                        value = country,
                        onValueChange = { country = it },
                        label = { Text("الدولة") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("المدينة / المناطق") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Modern Selectable Chips for choosing cities/regions
                val cities = ArabCountriesData.getCitiesForCountry(country).filter { it != "الكل" }
                if (cities.isNotEmpty()) {
                    Text(
                        text = "اختيار المناطق والمدن:",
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
                        cities.take(8).forEach { cityItem ->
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
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف") },
                    placeholder = { Text("+966500000000") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = modernInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = whatsapp,
                    onValueChange = { whatsapp = it },
                    label = { Text("رقم الواتساب للتواصل *") },
                    placeholder = { Text("+966500000000") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = modernInputColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_new_mm_wa")
                )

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
                    label = { Text("نبذة عن الخبرة والنشاط") },
                    minLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    colors = modernInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Credentials generation block
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = InputBackground,
                    border = BorderStroke(1.2.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "بيانات الدخول المولّدة:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            TextButton(
                                onClick = {
                                    val (u, p) = viewModel.repository.generateSecureCredentials(
                                        if (fullName.isNotBlank()) fullName.replace(" ", "_") else "om"
                                    )
                                    username = u
                                    password = p
                                }
                            ) {
                                Text("إعادة التوليد ↻", fontSize = 11.5.sp, color = ModernPurple, fontWeight = FontWeight.Bold)
                            }
                        }

                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text("اسم المستخدم (Username) *") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = modernInputColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_new_mm_uname")
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("كلمة المرور (Password) *") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = modernInputColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_new_mm_pass")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (fullName.isBlank() || username.isBlank() || password.isBlank()) return@Button
                    val parsedRating = ratingText.toDoubleOrNull()?.coerceIn(1.0, 5.0) ?: 4.9
                    val parsedMatches = matchesText.toIntOrNull()?.coerceAtLeast(0) ?: 12
                    viewModel.adminCreateMatchmaker(
                        username = username,
                        pass = password,
                        fullName = fullName,
                        country = country,
                        city = city,
                        phone = phone.ifBlank { whatsapp },
                        whatsapp = whatsapp.ifBlank { phone },
                        bio = bio,
                        fee = fee,
                        rating = parsedRating,
                        totalSuccessMatches = parsedMatches,
                        avatarUrl = avatarUrl,
                        onSuccess = {
                            onSuccess(username, password, fullName)
                        }
                    )
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PastelVerifyBg,
                    contentColor = PastelVerifyText
                ),
                border = BorderStroke(1.5.dp, PastelVerifyBorder),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                modifier = Modifier.testTag("admin_confirm_create_mm")
            ) {
                Text("اعتماد وإنشاء الحساب", fontWeight = FontWeight.Bold, color = PastelVerifyText)
            }
        },
        dismissButton = {
            Button(
                onClick = { onDismiss() },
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
fun EditMatchmakerDialog(
    matchmaker: MatchmakerEntity,
    viewModel: AppViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var fullName by remember(matchmaker.id) { mutableStateOf(matchmaker.fullName) }
    var country by remember(matchmaker.id) { mutableStateOf(matchmaker.country) }
    var city by remember(matchmaker.id) { mutableStateOf(matchmaker.city) }
    var phone by remember(matchmaker.id) { mutableStateOf(matchmaker.phone) }
    var whatsapp by remember(matchmaker.id) { mutableStateOf(matchmaker.whatsapp) }
    var bio by remember(matchmaker.id) { mutableStateOf(matchmaker.bio) }
    var fee by remember(matchmaker.id) { mutableStateOf(matchmaker.consultationFee) }
    var ratingText by remember(matchmaker.id) { mutableStateOf(matchmaker.rating.toString()) }
    var matchesText by remember(matchmaker.id) { mutableStateOf(matchmaker.totalSuccessMatches.toString()) }
    var isVerified by remember(matchmaker.id) { mutableStateOf(matchmaker.isVerified) }
    var avatarUrl by remember(matchmaker.id) { mutableStateOf(matchmaker.avatarUrl) }
    var username by remember(matchmaker.id) { mutableStateOf(matchmaker.username) }
    var password by remember(matchmaker.id) { mutableStateOf(matchmaker.password) }

    val scope = rememberCoroutineScope()
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val base64 = encodeImageUriToBase64(context, uri)
                if (!base64.isNullOrBlank()) {
                    withContext(Dispatchers.Main) {
                        avatarUrl = base64
                    }
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(imageVector = Icons.Default.Edit, contentDescription = null, tint = ModernPurple)
                Text(
                    text = "تعديل كافة بيانات الخطابة",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = TextPrimary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Profile Picture Section
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = InputBackground,
                    border = BorderStroke(1.2.dp, PastelPrimaryBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MatchmakerAvatar(
                                fullName = fullName.ifBlank { matchmaker.fullName },
                                avatarUrl = avatarUrl,
                                size = 70.dp,
                                fontSize = 22.sp
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "الصورة الشخصية للخطابة",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = PastelPrimaryBg,
                                            contentColor = PastelPrimaryText
                                        ),
                                        border = BorderStroke(1.2.dp, ModernPurple),
                                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .height(36.dp)
                                            .testTag("admin_edit_mm_pick_photo_btn")
                                    ) {
                                        Icon(imageVector = Icons.Default.AddAPhoto, contentDescription = null, tint = PastelPrimaryText, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("اختيار صورة من الجهاز", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PastelPrimaryText)
                                    }

                                    if (avatarUrl.isNotBlank()) {
                                        Button(
                                            onClick = { avatarUrl = "" },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = PastelDeleteBg,
                                                contentColor = PastelDeleteText
                                            ),
                                            border = BorderStroke(1.dp, PastelDeleteBorder),
                                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.height(36.dp)
                                        ) {
                                            Text("حذف", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PastelDeleteText)
                                        }
                                    }
                                }
                            }
                        }

                        if (!avatarUrl.startsWith("data:image")) {
                            OutlinedTextField(
                                value = avatarUrl,
                                onValueChange = { avatarUrl = it },
                                label = { Text("أو رابط صورة مباشر (اختياري)") },
                                placeholder = { Text("https://...") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = modernInputColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // 2. Full Name
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("اسم الخطابة أو كنيتها *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = modernInputColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_edit_mm_name_input")
                )

                // 3. Rating & Success Matches
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = ratingText,
                        onValueChange = { ratingText = it },
                        label = { Text("التقييم (من 5.0) ★") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = modernInputColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_edit_mm_rating_input")
                    )

                    OutlinedTextField(
                        value = matchesText,
                        onValueChange = { matchesText = it },
                        label = { Text("عدد حالات التوفيق") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = modernInputColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_edit_mm_matches_input")
                    )
                }

                // Quick Rating Preset Chips
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf("5.0", "4.9", "4.8", "4.7", "4.5", "4.0").forEach { rVal ->
                        ModernSelectableCityChip(
                            text = "$rVal ★",
                            selected = ratingText.trim() == rVal,
                            onClick = { ratingText = rVal }
                        )
                    }
                }

                // 4. Verification Status Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ModernSelectableCityChip(
                        text = "خطابة موثقة ومعتمدة ✓",
                        selected = isVerified,
                        onClick = { isVerified = true },
                        modifier = Modifier.weight(1f)
                    )
                    ModernSelectableCityChip(
                        text = "إيقاف شارة التوثيق",
                        selected = !isVerified,
                        onClick = { isVerified = false },
                        modifier = Modifier.weight(1f)
                    )
                }

                // 5. Phone & WhatsApp
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = modernInputColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_edit_mm_phone_input")
                )

                OutlinedTextField(
                    value = whatsapp,
                    onValueChange = { whatsapp = it },
                    label = { Text("رقم الواتساب للتواصل") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = modernInputColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_edit_mm_whatsapp_input")
                )

                // 6. Country & City
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = country,
                        onValueChange = { country = it },
                        label = { Text("الدولة") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("المدينة / المناطق") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                val cities = ArabCountriesData.getCitiesForCountry(country).filter { it != "الكل" }
                if (cities.isNotEmpty()) {
                    val selectedSet = city.split("،", ",", "-").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        cities.take(8).forEach { cityItem ->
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

                // 7. Fee & Bio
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
                    label = { Text("النبذة التعريفية والخبرة") },
                    minLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    colors = modernInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                // 8. Login Credentials (Username & Password)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = InputBackground,
                    border = BorderStroke(1.2.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "بيانات تسجيل دخول الخطابة:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text("اسم المستخدم (Username)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = modernInputColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("كلمة المرور (Password)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = modernInputColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (fullName.isBlank() || username.isBlank() || password.isBlank()) return@Button
                    val parsedRating = ratingText.replace("٫", ".").toDoubleOrNull()?.coerceIn(1.0, 5.0) ?: matchmaker.rating
                    val parsedMatches = matchesText.toIntOrNull()?.coerceAtLeast(0) ?: matchmaker.totalSuccessMatches
                    val updatedEntity = matchmaker.copy(
                        username = username.trim(),
                        password = password.trim(),
                        fullName = fullName.trim(),
                        country = country.trim(),
                        city = city.trim(),
                        phone = phone.trim().ifBlank { whatsapp.trim() },
                        whatsapp = whatsapp.trim().ifBlank { phone.trim() },
                        bio = bio.trim(),
                        isVerified = isVerified,
                        consultationFee = fee.trim(),
                        rating = parsedRating,
                        totalSuccessMatches = parsedMatches,
                        avatarUrl = avatarUrl.trim()
                    )
                    viewModel.adminUpdateMatchmaker(
                        updated = updatedEntity,
                        previousUsername = matchmaker.username,
                        onSuccess = { onDismiss() }
                    )
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ModernPurple,
                    contentColor = Color.White
                ),
                border = BorderStroke(1.5.dp, ModernPurpleDark),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                modifier = Modifier.testTag("admin_confirm_edit_mm_btn")
            ) {
                Text("حفظ التعديلات", fontWeight = FontWeight.Bold, color = Color.White)
            }
        },
        dismissButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PastelSecondaryBg,
                    contentColor = PastelSecondaryText
                ),
                border = BorderStroke(1.2.dp, PastelSecondaryBorder),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
            ) {
                Text("إلغاء", fontWeight = FontWeight.Bold, color = PastelSecondaryText)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminBrandingAndIconCard(
    currentAppName: String,
    appNameInput: String,
    onAppNameInputChange: (String) -> Unit,
    onSaveAppName: () -> Unit,
    activeLauncherAlias: LauncherAliasOption,
    selectedAliasOption: LauncherAliasOption,
    onSelectAndApplyAlias: (LauncherAliasOption) -> Unit,
    onApplySelectedAlias: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.5.dp, PastelPrimaryBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 14.dp)
            .testTag("admin_branding_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Section 1: In-App Dynamic Name (Firebase Firestore)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = ModernPurple,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "١. التحكم باسم التطبيق داخل الواجهات (مباشر عبر Firebase)",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "الاسم الحالي النشط لدى جميع المستخدمين: $currentAppName",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ModernPurple
                    )
                }
            }

            OutlinedTextField(
                value = appNameInput,
                onValueChange = onAppNameInputChange,
                label = { Text("اكتب اسم التطبيق الجديد ليظهر فوراً لكل المستخدمين") },
                placeholder = { Text("مثال: خطابه مسيار") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = modernInputColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_app_name_input")
            )

            // Quick preset chips to fill the text input easily
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                LauncherAliasOption.entries.forEach { preset ->
                    ModernSelectableCityChip(
                        text = preset.labelArabic,
                        selected = appNameInput.trim() == preset.labelArabic,
                        onClick = { onAppNameInputChange(preset.labelArabic) }
                    )
                }
            }

            Button(
                onClick = onSaveAppName,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ModernPurple,
                    contentColor = Color.White
                ),
                border = BorderStroke(1.5.dp, ModernPurpleDark),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("admin_save_app_name_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "حفظ وتحديث اسم التطبيق فوراً لدى كل المستخدمين",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            // Section 2: Launcher Icon Label (activity-alias + PackageManager)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = InputBackground,
                border = BorderStroke(1.2.dp, CardBorder),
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
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(PastelVerifyBg)
                                .border(1.2.dp, PastelVerifyBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhoneAndroid,
                                contentDescription = null,
                                tint = PastelVerifyText,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "٢. اسم أيقونة التطبيق في شاشة الهاتف (activity-alias)",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "الاسم المفعل حالياً تحت الأيقونة: ${activeLauncherAlias.labelArabic}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = PastelVerifyText
                            )
                        }
                    }

                    Text(
                        text = "اختر الاسم المطلوب لتفعيله عبر نظام أندرويد (PackageManager) ليظهر تحت أيقونة التطبيق في شاشة الهاتف:",
                        fontSize = 11.5.sp,
                        color = TextSecondary,
                        lineHeight = 17.sp
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LauncherAliasOption.entries.forEach { option ->
                            val isSelected = selectedAliasOption == option
                            val isCurrentlyActive = activeLauncherAlias == option
                            Surface(
                                onClick = { onSelectAndApplyAlias(option) },
                                shape = RoundedCornerShape(12.dp),
                                color = when {
                                    isSelected -> PastelPrimaryBg
                                    isCurrentlyActive -> PastelVerifyBg
                                    else -> CardSurface
                                },
                                border = BorderStroke(
                                    width = if (isSelected || isCurrentlyActive) 1.5.dp else 1.dp,
                                    color = when {
                                        isSelected -> ModernPurple
                                        isCurrentlyActive -> PastelVerifyBorder
                                        else -> CardBorder
                                    }
                                ),
                                modifier = Modifier.testTag("admin_alias_option_${option.key}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    if (isCurrentlyActive) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = if (isSelected) ModernPurple else PastelVerifyText,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Text(
                                        text = option.labelArabic,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (isSelected || isCurrentlyActive) FontWeight.Bold else FontWeight.Medium,
                                        color = when {
                                            isSelected -> PastelPrimaryText
                                            isCurrentlyActive -> PastelVerifyText
                                            else -> TextPrimary
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onApplySelectedAlias,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PastelVerifyBg,
                            contentColor = PastelVerifyText
                        ),
                        border = BorderStroke(1.5.dp, PastelVerifyBorder),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .testTag("admin_apply_alias_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhoneAndroid,
                            contentDescription = null,
                            tint = PastelVerifyText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "تفعيل اسم الأيقونة المختار (${selectedAliasOption.labelArabic})",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = PastelVerifyText
                        )
                    }
                }
            }
        }
    }
}

fun copyCredentialsToClipboard(context: Context, name: String, username: String, pass: String) {
    val currentPlatformName = FirestoreSyncManager.appName.value
    val text = """
        السلام عليكم ورحمة الله وبركاته،
        تم اعتماد وتفعيل حسابكِ كخطّابة معتمدة في منصة $currentPlatformName:
        
        • الاسم: $name
        • اسم المستخدم: $username
        • كلمة المرور: $pass
        
        يمكنكِ تسجيل الدخول عبر تبويب 'دخول الخطابة' لإدارة عروضكِ واستقبال طلبات الزوار.
    """.trimIndent()

    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("بيانات دخول الخطابة", text)
    clipboard.setPrimaryClip(clip)
    Toast.makeText(context, "تم نسخ بيانات الدخول إلى الحافظة بنجاح", Toast.LENGTH_LONG).show()
}
