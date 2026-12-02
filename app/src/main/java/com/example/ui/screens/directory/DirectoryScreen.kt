package com.example.ui.screens.directory

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ArabCountriesData
import com.example.ui.components.MatchmakerCard
import com.example.ui.components.ModernFilterPill
import com.example.ui.components.ModernSelectableCityChip
import com.example.ui.components.modernInputColors
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ModernPurple
import com.example.ui.theme.PastelPrimaryBg
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AppViewModel

@Composable
fun DirectoryScreen(
    viewModel: AppViewModel,
    onMatchmakerSelected: (Long) -> Unit,
    onNavigateToMessages: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val matchmakers by viewModel.filteredMatchmakers.collectAsStateWithLifecycle()
    val selectedCountry by viewModel.dirCountry.collectAsStateWithLifecycle()
    val selectedCity by viewModel.dirCity.collectAsStateWithLifecycle()
    val searchQuery by viewModel.dirSearch.collectAsStateWithLifecycle()
    val feeUiState by viewModel.playBillingManager.feeUiState.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    val remoteConfig by viewModel.appRemoteConfig.collectAsStateWithLifecycle()
    val isAdmin = session.role == com.example.data.model.UserRole.ADMIN
    var adminEditMatchmaker by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<com.example.data.model.MatchmakerEntity?>(null)
    }
    var adminDeleteMatchmaker by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<com.example.data.model.MatchmakerEntity?>(null)
    }

    BackHandler(enabled = searchQuery.isNotBlank() || selectedCity != "الكل" || selectedCountry != "الكل") {
        when {
            searchQuery.isNotBlank() -> viewModel.setDirSearch("")
            selectedCity != "الكل" -> viewModel.setDirCity("الكل")
            selectedCountry != "الكل" -> viewModel.setDirCountry("الكل")
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        // Sticky Header with Search & Cascading Country -> City Filters
        Surface(
            color = CardSurface,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(PastelPrimaryBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = null,
                            tint = ModernPurple,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "دليل الخطّابات المعتمدات",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "ابحث عن خطابة معتمدة في منطقتك الجغرافية وتواصل معها مباشرة",
                            fontSize = 11.5.sp,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Search Box (14.dp Rounded with #F9FAFB bg and #E5E7EB border)
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setDirSearch(it) },
                    placeholder = { Text("ابحث باسم الخطابة، المدينة، أو نبذة...", fontSize = 13.sp, color = TextSecondary) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = ModernPurple)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { viewModel.setDirSearch("") }) {
                                Icon(imageVector = Icons.Default.Clear, contentDescription = "مسح", tint = TextSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = modernInputColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("directory_search_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Cascading Country Filter: الدول العربية (Rounded 50.dp Pills)
                Text(
                    text = "الدولة:",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ModernFilterPill(
                        text = "جميع الدول",
                        selected = selectedCountry == "الكل",
                        onClick = { viewModel.setDirCountry("الكل") }
                    )

                    ArabCountriesData.countries.forEach { item ->
                        val isSelected = selectedCountry == item.displayName || selectedCountry == item.countryName
                        ModernFilterPill(
                            text = "${item.flag} ${item.displayName}",
                            selected = isSelected,
                            onClick = {
                                if (isSelected) {
                                    viewModel.setDirCountry("الكل")
                                } else {
                                    viewModel.setDirCountry(item.displayName)
                                }
                            }
                        )
                    }
                }

                // Cascading City Filter: المدن / المناطق في الدولة المختارة (Modern Selectable Chips)
                if (selectedCountry != "الكل") {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "المنطقة / المدينة:",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val cities = ArabCountriesData.getCitiesForCountry(selectedCountry)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        cities.forEach { city ->
                            ModernSelectableCityChip(
                                text = city,
                                selected = selectedCity == city,
                                onClick = { viewModel.setDirCity(city) }
                            )
                        }
                    }
                }
            }
        }

        // Matchmakers List (Single-column wide cards)
        if (matchmakers.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                ElevatedCard(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = CardSurface),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.PersonSearch,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "لا توجد خطابة مسجلة حالياً في هذا الاختيار",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "جرّب اختيار 'جميع الدول' أو البحث بالاسم، كما تقوم الإدارة باستمرار باعتماد خطابات جدد في سائر المناطق.",
                            fontSize = 12.5.sp,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            lineHeight = 19.sp
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("directory_matchmakers_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text(
                        text = "الخطّابات المعتمدات المتاحات (${matchmakers.size})",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }

                items(matchmakers, key = { it.id }) { mm ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MatchmakerCard(
                            matchmaker = mm,
                            onProfileClick = { onMatchmakerSelected(mm.id) },
                            onPayFeeClick = {
                                viewModel.playBillingManager.launchKhatabaFeePurchaseFlow(context, mm)
                            },
                            isPayingFee = feeUiState.isLoading && feeUiState.loadingMatchmakerId == mm.id,
                            onInAppChatClick = {
                                viewModel.startOrOpenConversationWithMatchmaker(
                                    matchmaker = mm,
                                    listing = null,
                                    onOpenChatScreen = onNavigateToMessages
                                )
                            }
                        )
                        if (isAdmin) {
                            val isFeatured = remoteConfig.featuredMatchmakerId == mm.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                com.example.ui.screens.admin.MiniActionChip(
                                    label = "تعديل",
                                    icon = androidx.compose.material.icons.Icons.Rounded.Edit,
                                    bg = PastelPrimaryBg,
                                    border = com.example.ui.theme.PastelPrimaryBorder,
                                    contentColor = com.example.ui.theme.PastelPrimaryText,
                                    onClick = { adminEditMatchmaker = mm }
                                )
                                com.example.ui.screens.admin.MiniActionChip(
                                    label = if (mm.isVerified) "إلغاء التوثيق" else "توثيق",
                                    icon = androidx.compose.material.icons.Icons.Rounded.Verified,
                                    bg = if (mm.isVerified) com.example.ui.theme.PastelVerifyBg else com.example.ui.theme.InputBackground,
                                    border = if (mm.isVerified) com.example.ui.theme.PastelVerifyBorder else com.example.ui.theme.CardBorder,
                                    contentColor = if (mm.isVerified) com.example.ui.theme.PastelVerifyText else TextSecondary,
                                    onClick = { viewModel.adminToggleMatchmakerVerified(mm) }
                                )
                                com.example.ui.screens.admin.MiniActionChip(
                                    label = if (isFeatured) "إلغاء التمييز" else "تمييز بالأعلى",
                                    icon = androidx.compose.material.icons.Icons.Rounded.Star,
                                    bg = if (isFeatured) com.example.ui.theme.PastelEditBg else com.example.ui.theme.InputBackground,
                                    border = if (isFeatured) com.example.ui.theme.PastelEditBorder else com.example.ui.theme.CardBorder,
                                    contentColor = if (isFeatured) com.example.ui.theme.PastelEditText else TextSecondary,
                                    onClick = { viewModel.adminToggleFeaturedMatchmaker(mm) }
                                )
                                com.example.ui.screens.admin.MiniActionChip(
                                    label = "حذف",
                                    icon = androidx.compose.material.icons.Icons.Rounded.Delete,
                                    bg = com.example.ui.theme.PastelDeleteBg,
                                    border = com.example.ui.theme.PastelDeleteBorder,
                                    contentColor = com.example.ui.theme.PastelDeleteText,
                                    onClick = { adminDeleteMatchmaker = mm }
                                )
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(60.dp))
                }
            }
        }
    }

    adminEditMatchmaker?.let { mm ->
        com.example.ui.screens.admin.AdminEditMatchmakerDialog(
            matchmaker = mm,
            viewModel = viewModel,
            onDismiss = { adminEditMatchmaker = null }
        )
    }

    adminDeleteMatchmaker?.let { mm ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { adminDeleteMatchmaker = null },
            containerColor = CardSurface,
            shape = RoundedCornerShape(20.dp),
            title = { Text("حذف الخطّابة", fontWeight = FontWeight.Bold, color = TextPrimary) },
            text = { Text("هل تريد حذف حساب (${mm.fullName}) وجميع عروضها نهائياً؟", color = TextSecondary) },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = {
                        viewModel.adminDeleteMatchmaker(mm.id)
                        adminDeleteMatchmaker = null
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = com.example.ui.theme.PastelDeleteText
                    )
                ) {
                    Text("حذف نهائي", color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { adminDeleteMatchmaker = null }) {
                    Text("إلغاء", color = TextSecondary)
                }
            }
        )
    }
}
