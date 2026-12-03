package com.example.ui.screens.feed

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SentimentDissatisfied
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ArabCountriesData
import com.example.data.model.ListingWithMatchmaker
import com.example.ui.components.ListingCard
import com.example.ui.components.MarriageGuidanceDialog
import com.example.ui.components.ModernFilterPill
import com.example.ui.components.ModernStatusDotBadge
import com.example.ui.components.SmartCompatibilityAdvisorDialog
import com.example.ui.components.modernInputColors
import com.example.ui.components.shareListing
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DividerLight
import com.example.ui.theme.InputBackground
import com.example.ui.theme.ModernPurple
import com.example.ui.theme.ModernPurpleDark
import com.example.ui.theme.PastelDeleteText
import com.example.ui.theme.PastelPrimaryBg
import com.example.ui.theme.PastelPrimaryBorder
import com.example.ui.theme.PastelPrimaryText
import com.example.ui.theme.PastelSecondaryBg
import com.example.ui.theme.PastelSecondaryBorder
import com.example.ui.theme.PastelSecondaryText
import com.example.ui.theme.PastelVerifyBg
import com.example.ui.theme.PastelVerifyText
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AppViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

@Composable
fun FeedScreen(
    viewModel: AppViewModel,
    onListingSelected: (ListingWithMatchmaker) -> Unit,
    onMatchmakerSelected: (Long) -> Unit,
    onNavigateToDirectory: () -> Unit,
    onNavigateToMessages: () -> Unit = {},
    onOpenGuidelines: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listings by viewModel.filteredListings.collectAsStateWithLifecycle()
    val activeListingsCount by viewModel.activeListingsCount.collectAsStateWithLifecycle()
    val matchmakersCount by viewModel.matchmakersCount.collectAsStateWithLifecycle()
    val successMatchesCount by viewModel.statsSuccessMatches.collectAsStateWithLifecycle()
    val bookmarkedIds by viewModel.bookmarkedIds.collectAsStateWithLifecycle()
    val onlyFavorites by viewModel.feedOnlyFavorites.collectAsStateWithLifecycle()
    val appName by viewModel.appName.collectAsStateWithLifecycle()

    val selectedCountry by viewModel.feedCountry.collectAsStateWithLifecycle()
    val selectedCity by viewModel.feedCity.collectAsStateWithLifecycle()
    val selectedGender by viewModel.feedGender.collectAsStateWithLifecycle()
    val selectedMarital by viewModel.feedMaritalStatus.collectAsStateWithLifecycle()
    val searchQuery by viewModel.feedSearch.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    val remoteConfig by viewModel.appRemoteConfig.collectAsStateWithLifecycle()
    val isAdmin = session.role == com.example.data.model.UserRole.ADMIN

    var showAdvancedFilters by remember { mutableStateOf(false) }
    var showCompatibilityAdvisor by remember { mutableStateOf(false) }
    var showGuidanceDialog by remember { mutableStateOf(false) }
    var showAdminPublishListing by remember { mutableStateOf(false) }
    var adminEditingListing by remember { mutableStateOf<com.example.data.model.MarriageListingEntity?>(null) }
    var adminDeletingListing by remember { mutableStateOf<ListingWithMatchmaker?>(null) }

    // Pagination: render 30 listings initially and load +30 on scroll near bottom or "عرض المزيد" tap
    val listState = rememberLazyListState()
    var visibleCount by remember(
        selectedCountry,
        selectedCity,
        selectedGender,
        selectedMarital,
        searchQuery,
        onlyFavorites
    ) { mutableIntStateOf(30) }

    val visibleListings = remember(listings, visibleCount) {
        if (listings.size <= visibleCount) listings else listings.take(visibleCount)
    }
    val hasMoreListings = visibleListings.size < listings.size

    LaunchedEffect(listState, listings.size) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val lastVisibleIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val totalItems = layoutInfo.totalItemsCount
            totalItems > 0 && lastVisibleIndex >= totalItems - 5
        }
            .distinctUntilChanged()
            .filter { it }
            .collect {
                if (visibleCount < listings.size) {
                    visibleCount = (visibleCount + 30).coerceAtMost(listings.size)
                }
            }
    }

    val canInterceptFeedBack = showCompatibilityAdvisor ||
        showGuidanceDialog ||
        showAdvancedFilters ||
        onlyFavorites ||
        searchQuery.isNotBlank() ||
        selectedMarital != "الكل" ||
        selectedCity != "الكل" ||
        selectedCountry != "الكل" ||
        selectedGender != "الكل"

    BackHandler(enabled = canInterceptFeedBack) {
        when {
            showCompatibilityAdvisor -> showCompatibilityAdvisor = false
            showGuidanceDialog -> showGuidanceDialog = false
            showAdvancedFilters -> showAdvancedFilters = false
            onlyFavorites -> viewModel.setFeedOnlyFavorites(false)
            searchQuery.isNotBlank() -> viewModel.setFeedSearch("")
            selectedMarital != "الكل" -> viewModel.setFeedMaritalStatus("الكل")
            selectedCity != "الكل" -> viewModel.setFeedCity("الكل")
            selectedCountry != "الكل" -> viewModel.setFeedCountry("الكل")
            selectedGender != "الكل" -> viewModel.setFeedGender("الكل")
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        // Search & Filter Header with crisp bottom divider
        Surface(
            color = CardSurface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    // Search Input
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setFeedSearch(it) },
                        placeholder = { Text("ابحث بالوظيفة، المدينة، المؤهل، المواصفات...", fontSize = 13.sp, color = TextSecondary) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = ModernPurple)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { viewModel.setFeedSearch("") }) {
                                    Icon(imageVector = Icons.Default.Clear, contentDescription = "مسح", tint = TextSecondary)
                                }
                            } else {
                                IconButton(onClick = { showAdvancedFilters = !showAdvancedFilters }) {
                                    Icon(
                                        imageVector = Icons.Default.FilterList,
                                        contentDescription = "تصفية",
                                        tint = if (showAdvancedFilters) ModernPurple else TextSecondary
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = modernInputColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("feed_search_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Quick Gender selector pills & Favorites toggle (Rounded 50.dp Pills with borders)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val genders = listOf(
                            "الكل" to "الكل",
                            "عروسة" to "👰‍♀️ عروسة",
                            "عريس" to "🤵‍♂️ عريس"
                        )
                        genders.forEach { (gKey, gLabel) ->
                            val isSelected = !onlyFavorites && selectedGender == gKey
                            ModernFilterPill(
                                text = gLabel,
                                selected = isSelected,
                                onClick = {
                                    if (onlyFavorites) viewModel.setFeedOnlyFavorites(false)
                                    viewModel.setFeedGender(gKey)
                                }
                            )
                        }

                        // Favorites Chip
                        ModernFilterPill(
                            text = "المفضلة (${bookmarkedIds.size})",
                            selected = onlyFavorites,
                            onClick = { viewModel.toggleFeedOnlyFavorites() },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = null,
                                    tint = if (onlyFavorites) Color.White else PastelDeleteText,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Country scroll row (Rounded 50.dp Pills)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ModernFilterPill(
                            text = "جميع الدول 🌍",
                            selected = selectedCountry == "الكل",
                            onClick = { viewModel.setFeedCountry("الكل") }
                        )

                        ArabCountriesData.countries.forEach { item ->
                            val isSelected = selectedCountry == item.displayName || selectedCountry == item.countryName
                            ModernFilterPill(
                                text = "${item.flag} ${item.displayName}",
                                selected = isSelected,
                                onClick = {
                                    if (isSelected) {
                                        viewModel.setFeedCountry("الكل")
                                    } else {
                                        viewModel.setFeedCountry(item.displayName)
                                    }
                                }
                            )
                        }
                    }

                    // Advanced City & Marital Status filters expandable
                    if (showAdvancedFilters) {
                        Spacer(modifier = Modifier.height(10.dp))

                        // Cities of selected country
                        if (selectedCountry != "الكل") {
                            val availableCities = ArabCountriesData.getCitiesForCountry(selectedCountry)
                            Text("المدينة:", fontSize = 11.5.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                availableCities.forEach { city ->
                                    ModernFilterPill(
                                        text = city,
                                        selected = selectedCity == city,
                                        onClick = { viewModel.setFeedCity(city) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        // Marital status
                        Text("الحالة الاجتماعية:", fontSize = 11.5.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("الكل", "أعزب", "مطلق", "أرمل").forEach { status ->
                                ModernFilterPill(
                                    text = status,
                                    selected = selectedMarital == status,
                                    onClick = { viewModel.setFeedMaritalStatus(status) }
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = DividerLight, thickness = 1.dp)
            }
        }

        // Listings Feed List
        if (listings.isEmpty()) {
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
                        Icon(
                            imageVector = Icons.Default.SentimentDissatisfied,
                            contentDescription = null,
                            tint = ModernPurple,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (onlyFavorites) "لا توجد عروض محفوظة في المفضلة حالياً" else "لم نجد عروضاً مطابقة لخيارات البحث الحالية",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (onlyFavorites) "انقر على رمز القلب على أي عرض لإضافته للمفضلة والرجوع إليه لاحقاً." else "يمكنك تعديل خيارات الفلترة، أو الانتقال لدليل الخطابات للتواصل مع خطابة في منطقتك لتتولى البحث عن المواصفات المطلوبة خصيصاً لك.",
                            fontSize = 12.5.sp,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            lineHeight = 19.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = if (onlyFavorites) { { viewModel.setFeedOnlyFavorites(false) } } else onNavigateToDirectory,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ModernPurple,
                                contentColor = Color.White
                            ),
                            border = BorderStroke(1.5.dp, ModernPurpleDark),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp)
                        ) {
                            Text(
                                text = if (onlyFavorites) "عرض جميع العروض" else "الانتقال لدليل الخطابات",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("feed_listings_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Organic Announcement Highlight (looks completely native; zero admin attribution)
                if (remoteConfig.announcementEnabled && remoteConfig.announcementText.isNotBlank()) {
                    item(key = "home_announcement_banner", contentType = "announcement") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = PastelPrimaryBg.copy(alpha = 0.85f),
                            border = BorderStroke(1.2.dp, PastelPrimaryBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_announcement_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Campaign,
                                    contentDescription = null,
                                    tint = ModernPurple,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = remoteConfig.announcementText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PastelPrimaryText,
                                    lineHeight = 19.sp,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Discreet inline Admin shortcut to publish a listing directly from the Feed
                if (isAdmin) {
                    item(key = "admin_inline_publish_bar") {
                        Surface(
                            onClick = { showAdminPublishListing = true },
                            shape = RoundedCornerShape(14.dp),
                            color = ModernPurple,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("feed_admin_quick_publish_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PostAdd,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "نشر عرض زواج جديد مباشرة",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // Clean Minimalist Platform Hero Card with Crisp Border (shown when no search filter active)
                if (searchQuery.isBlank() && !onlyFavorites && selectedCountry == "الكل") {
                    item(key = "hero_banner", contentType = "hero_banner") {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = CardSurface),
                            border = BorderStroke(1.5.dp, PastelPrimaryBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hero_banner_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ModernStatusDotBadge(
                                        text = appName,
                                        bgColor = PastelVerifyBg,
                                        textColor = PastelVerifyText,
                                        dotColor = PastelVerifyText
                                    )
                                    Text(
                                        text = remoteConfig.appTagline.ifBlank { "توفيق شرعي وفق هدي السنة" },
                                        fontSize = 11.5.sp,
                                        color = TextSecondary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "منصة $appName الموثقة",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = "نربط الباحثين والباحثات عن العفاف بأفضل الخطّابات المعتمدات مع الحفاظ التام على السرية وحرمة البيوت.",
                                    fontSize = 12.5.sp,
                                    color = TextSecondary,
                                    lineHeight = 19.sp
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                // Stats Counter Row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HeroStatItem("${matchmakersCount}+", "خطّابة معتمدة", Modifier.weight(1f))
                                    HeroStatItem("${activeListingsCount}+", "عرض زواج نشط", Modifier.weight(1f))
                                    HeroStatItem("${successMatchesCount}+", "حالة توفيق ناجحة", Modifier.weight(1f))
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Button(
                                    onClick = { showCompatibilityAdvisor = true },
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
                                        .testTag("smart_advisor_btn")
                                ) {
                                    Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("مستشار التوافق والبحث الذكي 🎯", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { showGuidanceDialog = true },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = PastelPrimaryBg,
                                            contentColor = PastelPrimaryText
                                        ),
                                        border = BorderStroke(1.2.dp, PastelPrimaryBorder),
                                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                        modifier = Modifier
                                            .weight(1.2f)
                                            .height(42.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.MenuBook, contentDescription = null, tint = PastelPrimaryText, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("دليل المقبلين على الزواج", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = PastelPrimaryText)
                                    }

                                    Button(
                                        onClick = onOpenGuidelines,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = PastelSecondaryBg,
                                            contentColor = PastelSecondaryText
                                        ),
                                        border = BorderStroke(1.2.dp, PastelSecondaryBorder),
                                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.VerifiedUser, contentDescription = null, tint = PastelSecondaryText, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("ميثاق الشرف", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = PastelSecondaryText)
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "feed_header", contentType = "feed_header") {
                    // Feed Status headline
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (onlyFavorites) "العروض المحفوظة في المفضلة (${listings.size})" else "أحدث طلبات وعروض الزواج (${listings.size})",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        ModernStatusDotBadge(
                            text = if (onlyFavorites) "المحفوظات الشخصية" else "محدثة وموثقة",
                            bgColor = PastelVerifyBg,
                            textColor = PastelVerifyText,
                            dotColor = PastelVerifyText
                        )
                    }
                }

                items(
                    items = visibleListings,
                    key = { it.listing.id },
                    contentType = { "listing_card" }
                ) { item ->
                    val isFav = remember(bookmarkedIds, item.listing.id) {
                        bookmarkedIds.contains(item.listing.id)
                    }
                    val isPinned = remember(remoteConfig.pinnedListingIds, item.listing.id) {
                        item.listing.id in remoteConfig.pinnedListingIds
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ListingCard(
                            item = item,
                            isBookmarked = isFav,
                            onToggleBookmark = { viewModel.toggleBookmark(item.listing.id) },
                            onShare = { shareListing(context, item) },
                            onDetailsClick = { onListingSelected(item) },
                            onMatchmakerClick = { mmId -> onMatchmakerSelected(mmId) },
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
                        if (isAdmin) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                com.example.ui.screens.admin.MiniActionChip(
                                    label = "تعديل",
                                    icon = Icons.Rounded.Edit,
                                    bg = PastelPrimaryBg,
                                    border = PastelPrimaryBorder,
                                    contentColor = PastelPrimaryText,
                                    onClick = { adminEditingListing = item.listing }
                                )
                                com.example.ui.screens.admin.MiniActionChip(
                                    label = if (isPinned) "إلغاء التثبيت" else "تثبيت بالأعلى",
                                    icon = Icons.Rounded.PushPin,
                                    bg = if (isPinned) com.example.ui.theme.PastelEditBg else InputBackground,
                                    border = if (isPinned) com.example.ui.theme.PastelEditBorder else CardBorder,
                                    contentColor = if (isPinned) com.example.ui.theme.PastelEditText else TextSecondary,
                                    onClick = { viewModel.adminToggleListingPinned(item.listing.id) }
                                )
                                com.example.ui.screens.admin.MiniActionChip(
                                    label = "إخفاء",
                                    icon = Icons.Rounded.VisibilityOff,
                                    bg = InputBackground,
                                    border = CardBorder,
                                    contentColor = TextPrimary,
                                    onClick = { viewModel.adminToggleListingActive(item.listing) }
                                )
                                com.example.ui.screens.admin.MiniActionChip(
                                    label = "حذف",
                                    icon = Icons.Rounded.Delete,
                                    bg = com.example.ui.theme.PastelDeleteBg,
                                    border = com.example.ui.theme.PastelDeleteBorder,
                                    contentColor = PastelDeleteText,
                                    onClick = { adminDeletingListing = item }
                                )
                            }
                        }
                    }
                }

                if (hasMoreListings) {
                    item(key = "load_more_listings", contentType = "load_more") {
                        val remainingCount = listings.size - visibleListings.size
                        Button(
                            onClick = {
                                visibleCount = (visibleCount + 30).coerceAtMost(listings.size)
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PastelPrimaryBg,
                                contentColor = PastelPrimaryText
                            ),
                            border = BorderStroke(1.5.dp, ModernPurple),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("load_more_listings_btn")
                        ) {
                            Text(
                                text = "عرض المزيد ($remainingCount عرض متبقٍ)",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = PastelPrimaryText
                            )
                        }
                    }
                }

                item(key = "bottom_spacer", contentType = "spacer") {
                    Spacer(modifier = Modifier.height(60.dp))
                }
            }
        }

        // Smart Compatibility Advisor Modal
        if (showCompatibilityAdvisor) {
            SmartCompatibilityAdvisorDialog(
                viewModel = viewModel,
                onDismiss = { showCompatibilityAdvisor = false },
                onViewListingDetail = { listing ->
                    showCompatibilityAdvisor = false
                    onListingSelected(listing)
                },
                onViewMatchmakerProfile = { id ->
                    showCompatibilityAdvisor = false
                    onMatchmakerSelected(id)
                }
            )
        }

        // Marriage Guidance & Sharia Etiquette Dialog
        if (showGuidanceDialog) {
            MarriageGuidanceDialog(
                onDismiss = { showGuidanceDialog = false }
            )
        }

        if (showAdminPublishListing || adminEditingListing != null) {
            val allMatchmakers by viewModel.allMatchmakers.collectAsStateWithLifecycle()
            if (showAdminPublishListing) {
                com.example.ui.screens.admin.AdminListingEditorDialog(
                    initialListing = null,
                    matchmakers = allMatchmakers,
                    onDismiss = { showAdminPublishListing = false },
                    onSave = { newListing ->
                        viewModel.adminPublishListing(newListing) {
                            showAdminPublishListing = false
                        }
                    }
                )
            }

            adminEditingListing?.let { editing ->
                com.example.ui.screens.admin.AdminListingEditorDialog(
                    initialListing = editing,
                    matchmakers = allMatchmakers,
                    onDismiss = { adminEditingListing = null },
                    onSave = { updated ->
                        viewModel.adminUpdateListing(updated) {
                            adminEditingListing = null
                        }
                    }
                )
            }
        }

        adminDeletingListing?.let { item ->
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { adminDeletingListing = null },
                containerColor = CardSurface,
                shape = RoundedCornerShape(20.dp),
                title = { Text("حذف عرض الزواج", fontWeight = FontWeight.Bold, color = TextPrimary) },
                text = { Text("هل تريد حذف العرض «${item.listing.title}» نهائياً؟", color = TextSecondary) },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.adminDeleteListing(item.listing.id)
                            adminDeletingListing = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PastelDeleteText)
                    ) {
                        Text("حذف نهائي", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    androidx.compose.material3.TextButton(onClick = { adminDeletingListing = null }) {
                        Text("إلغاء", color = TextSecondary)
                    }
                }
            )
        }
    }
}

@Composable
private fun HeroStatItem(number: String, label: String, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .background(InputBackground, RoundedCornerShape(14.dp))
            .border(1.dp, CardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp, vertical = 10.dp)
    ) {
        Text(
            text = number,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = ModernPurple
        )
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            color = TextSecondary
        )
    }
}
