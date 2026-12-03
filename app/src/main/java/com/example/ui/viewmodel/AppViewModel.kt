package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.billing.PlayBillingManager
import com.example.data.local.AppDatabase
import com.example.data.model.ActiveChatIdentity
import com.example.data.model.ChatMessageCodec
import com.example.data.model.ChatMessageEntity
import com.example.data.model.ConversationEntity
import com.example.data.model.DirectInquiryEntity
import com.example.data.model.LauncherAliasOption
import com.example.data.model.ListingWithMatchmaker
import com.example.data.model.MarriageListingEntity
import com.example.data.model.MatchmakerEntity
import com.example.data.model.PrivateChatTarget
import com.example.data.model.PublicChatMessage
import com.example.data.model.QuickChatUser
import com.example.data.model.UserRole
import com.example.data.model.UserSession
import com.example.data.model.containsDisallowedLiveChatLink
import com.example.data.model.formatShortCountryName
import com.example.data.model.matchesArabicCountryFilter
import com.example.data.model.normalizeArabicText
import com.example.data.remote.CloudStatus
import com.example.data.remote.FirestoreSyncManager
import com.example.data.remote.SupabaseSyncManager
import com.example.data.repository.MatchmakerRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class AppViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val KEY_SESSION_ACTIVE = "session_is_active"
        private const val KEY_SESSION_ROLE = "session_role"
        private const val KEY_SESSION_MM_ID = "session_matchmaker_id"
        private const val KEY_SESSION_MM_USERNAME = "session_matchmaker_username"
        private const val KEY_SESSION_MM_PASSWORD = "session_matchmaker_password"
        private const val KEY_SESSION_MM_FULL_NAME = "session_matchmaker_full_name"
        private const val KEY_SESSION_MM_COUNTRY = "session_matchmaker_country"
        private const val KEY_SESSION_MM_CITY = "session_matchmaker_city"
        private const val KEY_SESSION_MM_PHONE = "session_matchmaker_phone"
        private const val KEY_SESSION_MM_WHATSAPP = "session_matchmaker_whatsapp"
        private const val KEY_SESSION_MM_BIO = "session_matchmaker_bio"
        private const val KEY_SESSION_MM_FEE = "session_matchmaker_fee"
        private const val KEY_SESSION_MM_VERIFIED = "session_matchmaker_verified"
        private const val KEY_SESSION_MM_RATING = "session_matchmaker_rating"
        private const val KEY_SESSION_MM_MATCHES = "session_matchmaker_matches"
        private const val KEY_SESSION_MM_AVATAR = "session_matchmaker_avatar"
        private const val KEY_SESSION_VISITOR_NAME = "session_visitor_name"
        private const val KEY_SESSION_VISITOR_UID = "session_visitor_uid"
        private const val KEY_SESSION_VISITOR_EMAIL = "session_visitor_email"
        private const val KEY_SESSION_VISITOR_VERIFIED = "session_visitor_email_verified"
        private const val KEY_QUICK_USER_ID = "quick_user_id"
        private const val KEY_QUICK_USER_NAME = "quick_user_name"
        private const val KEY_QUICK_CHAT_UID_LEGACY = "quick_chat_user_uid"
        private const val KEY_QUICK_CHAT_NAME_LEGACY = "quick_chat_user_name"
        private const val KEY_BLOCKED_USER_IDS = "supabase_blocked_user_ids"
        private const val KEY_ARCHIVED_CONVERSATION_IDS = "archived_private_conversation_ids"
    }

    private val prefs = application.getSharedPreferences("arab_matchmaker_prefs", Context.MODE_PRIVATE)
    private val matchmakerDataJobs = mutableListOf<Job>()

    private val database = AppDatabase.getDatabase(application, viewModelScope)
    val repository = MatchmakerRepository(
        database.matchmakerDao(),
        database.marriageListingDao(),
        database.directInquiryDao(),
        database.matchmakerReviewDao(),
        application
    )

    val playBillingManager = PlayBillingManager(application)

    // Current Session (immediately hydrated from persistent local storage)
    private val _session = MutableStateFlow(loadPersistedSession())
    val session: StateFlow<UserSession> = _session.asStateFlow()

    // Logged in Matchmaker (if role == MATCHMAKER, immediately hydrated from persistent snapshot)
    private val _currentMatchmaker = MutableStateFlow<MatchmakerEntity?>(loadPersistedMatchmakerSnapshot())
    val currentMatchmaker: StateFlow<MatchmakerEntity?> = _currentMatchmaker.asStateFlow()

    // Feedback notifications
    private val _messageEvents = MutableSharedFlow<String>()
    val messageEvents: SharedFlow<String> = _messageEvents.asSharedFlow()

    // Raw Streams from DB (coalesced with distinctUntilChanged + debounce to prevent excessive recompositions during sync)
    val allActiveListings: StateFlow<List<ListingWithMatchmaker>> = repository.allActiveListings
        .distinctUntilChanged()
        .debounce(250L)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMatchmakers: StateFlow<List<MatchmakerEntity>> = repository.allMatchmakers
        .distinctUntilChanged()
        .debounce(250L)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminAllListings: StateFlow<List<ListingWithMatchmaker>> = repository.allListingsAdmin
        .distinctUntilChanged()
        .debounce(250L)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminAllInquiries: StateFlow<List<DirectInquiryEntity>> = repository.allInquiriesAdmin
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Bookmarked listings management
    private val _bookmarkedIds = MutableStateFlow<Set<Long>>(loadBookmarkedIds())
    val bookmarkedIds: StateFlow<Set<Long>> = _bookmarkedIds.asStateFlow()

    private val _myInquiryIds = MutableStateFlow<Set<Long>>(loadMyInquiryIds())
    val myInquiryIds: StateFlow<Set<Long>> = _myInquiryIds.asStateFlow()

    val mySubmittedInquiries: StateFlow<List<DirectInquiryEntity>> = _myInquiryIds
        .flatMapLatest { ids ->
            if (ids.isEmpty()) flowOf(emptyList())
            else repository.getInquiriesByIds(ids.toList())
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarkedListings: StateFlow<List<ListingWithMatchmaker>> = combine(
        allActiveListings,
        _bookmarkedIds
    ) { listings, ids ->
        listings.filter { it.listing.id in ids }
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Statistics for badges & hero banners (lightweight deduplicated counts prevent unnecessary FeedScreen recompositions)
    val activeListingsCount: StateFlow<Int> = repository.activeListingsCount
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val matchmakersCount: StateFlow<Int> = repository.matchmakersCount
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val statsSuccessMatches: StateFlow<Int> = allMatchmakers.map { list ->
        list.sumOf { it.totalSuccessMatches }
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 650)

    // Feed Filters
    private val _feedCountry = MutableStateFlow("الكل")
    val feedCountry: StateFlow<String> = _feedCountry.asStateFlow()

    private val _feedCity = MutableStateFlow("الكل")
    val feedCity: StateFlow<String> = _feedCity.asStateFlow()

    private val _feedGender = MutableStateFlow("الكل") // "الكل", "طلب عروس", "طلب عريس"
    val feedGender: StateFlow<String> = _feedGender.asStateFlow()

    private val _feedMaritalStatus = MutableStateFlow("الكل")
    val feedMaritalStatus: StateFlow<String> = _feedMaritalStatus.asStateFlow()

    private val _feedSearch = MutableStateFlow("")
    val feedSearch: StateFlow<String> = _feedSearch.asStateFlow()

    private val _feedOnlyFavorites = MutableStateFlow(false)
    val feedOnlyFavorites: StateFlow<Boolean> = _feedOnlyFavorites.asStateFlow()

    private data class FeedFilterState(
        val country: String,
        val city: String,
        val gender: String,
        val maritalStatus: String,
        val search: String,
        val onlyFavorites: Boolean,
        val favorites: Set<Long>
    )

    private val _feedFilters = combine(
        _feedCountry,
        _feedCity,
        _feedGender,
        _feedMaritalStatus,
        _feedSearch
    ) { country, city, gender, marital, search ->
        Tuple5(country, city, gender, marital, search)
    }.distinctUntilChanged()

    // Filtered Listings for Feed (silently elevates pinned listings to top)
    val filteredListings: StateFlow<List<ListingWithMatchmaker>> = combine(
        allActiveListings,
        _feedFilters,
        _feedOnlyFavorites,
        _bookmarkedIds,
        FirestoreSyncManager.appRemoteConfig
    ) { listings, filtersTuple, onlyFavs, favIds, remoteConfig ->
        val (country, city, gender, marital, search) = filtersTuple
        val pinnedIds = remoteConfig.pinnedListingIds
        listings.filter { item ->
            val l = item.listing
            val matchesFav = !onlyFavs || l.id in favIds
            val matchesCountry = matchesArabicCountryFilter(
                selectedFilter = country,
                countryField = l.country,
                cityField = l.city,
                nationalityField = l.nationality,
                titleField = l.title,
                notesField = l.specificationsSought
            )
            val matchesCity = city == "الكل" || city.isBlank() ||
                normalizeArabicText(l.city).contains(normalizeArabicText(city))
            val matchesGender = when {
                gender == "الكل" -> true
                gender.contains("عروس") || gender.contains("أنثى") -> l.isBrideListing
                gender.contains("عريس") || gender.contains("ذكر") -> !l.isBrideListing
                else -> l.gender == gender
            }
            val matchesMarital = marital == "الكل" || marital.isBlank() ||
                normalizeArabicText(l.maritalStatus).contains(normalizeArabicText(marital))
            val normSearch = normalizeArabicText(search)
            val matchesSearch = normSearch.isBlank() ||
                normalizeArabicText(l.title).contains(normSearch) ||
                normalizeArabicText(l.specificationsSought).contains(normSearch) ||
                normalizeArabicText(l.job).contains(normSearch) ||
                normalizeArabicText(l.nationality).contains(normSearch) ||
                normalizeArabicText(l.city).contains(normSearch) ||
                normalizeArabicText(l.country).contains(normSearch) ||
                (item.matchmaker?.fullName?.let { normalizeArabicText(it).contains(normSearch) } == true)

            matchesFav && matchesCountry && matchesCity && matchesGender && matchesMarital && matchesSearch
        }.let { filtered ->
            if (pinnedIds.isEmpty()) filtered
            else filtered.sortedWith(
                compareByDescending<ListingWithMatchmaker> { it.listing.id in pinnedIds }
                    .thenByDescending { it.listing.createdAt }
            )
        }
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private data class Tuple5<A, B, C, D, E>(
        val a: A, val b: B, val c: C, val d: D, val e: E
    )

    // Directory Filters
    private val _dirCountry = MutableStateFlow("الكل")
    val dirCountry: StateFlow<String> = _dirCountry.asStateFlow()

    private val _dirCity = MutableStateFlow("الكل")
    val dirCity: StateFlow<String> = _dirCity.asStateFlow()

    private val _dirSearch = MutableStateFlow("")
    val dirSearch: StateFlow<String> = _dirSearch.asStateFlow()

    val filteredMatchmakers: StateFlow<List<MatchmakerEntity>> = combine(
        allMatchmakers,
        _dirCountry,
        _dirCity,
        _dirSearch,
        FirestoreSyncManager.appRemoteConfig
    ) { matchmakers, country, city, search, remoteConfig ->
        val featuredId = remoteConfig.featuredMatchmakerId
        matchmakers.filter { m ->
            val matchesCountry = matchesArabicCountryFilter(
                selectedFilter = country,
                countryField = m.country,
                cityField = m.city,
                notesField = m.bio
            )
            val matchesCity = city == "الكل" || city.isBlank() ||
                normalizeArabicText(m.city).contains(normalizeArabicText(city))
            val normSearch = normalizeArabicText(search)
            val matchesSearch = normSearch.isBlank() ||
                normalizeArabicText(m.fullName).contains(normSearch) ||
                normalizeArabicText(m.city).contains(normSearch) ||
                normalizeArabicText(m.country).contains(normSearch) ||
                normalizeArabicText(m.bio).contains(normSearch)

            matchesCountry && matchesCity && matchesSearch
        }.let { filtered ->
            if (featuredId <= 0L) filtered
            else filtered.sortedByDescending { it.id == featuredId }
        }
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Matchmaker Inquiries
    private val _matchmakerInquiries = MutableStateFlow<List<DirectInquiryEntity>>(emptyList())
    val matchmakerInquiries: StateFlow<List<DirectInquiryEntity>> = _matchmakerInquiries.asStateFlow()

    // Matchmaker Listings
    private val _matchmakerListings = MutableStateFlow<List<ListingWithMatchmaker>>(emptyList())
    val matchmakerListings: StateFlow<List<ListingWithMatchmaker>> = _matchmakerListings.asStateFlow()

    val cloudStatus: StateFlow<CloudStatus> = FirestoreSyncManager.cloudStatus
    val cloudStatusMessage: StateFlow<String> = FirestoreSyncManager.statusMessage
    val appName: StateFlow<String> = FirestoreSyncManager.appName
    val appRemoteConfig: StateFlow<com.example.data.model.AppRemoteConfig> = FirestoreSyncManager.appRemoteConfig
    val activeLauncherAlias: StateFlow<LauncherAliasOption> = FirestoreSyncManager.activeLauncherAlias

    // Real-Time In-App Messaging State
    private val messagingDao = database.messagingDao()

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _isOtherParticipantTyping = MutableStateFlow(false)
    val isOtherParticipantTyping: StateFlow<Boolean> = _isOtherParticipantTyping.asStateFlow()

    private val _isUploadingChatImage = MutableStateFlow(false)
    val isUploadingChatImage: StateFlow<Boolean> = _isUploadingChatImage.asStateFlow()

    private var lastTypingHeartbeatAt: Long = 0L
    private var typingAutoClearJob: Job? = null
    private var remoteTypingExpiryJob: Job? = null

    private val _showEmailVerificationRequiredDialog = MutableStateFlow(false)
    val showEmailVerificationRequiredDialog: StateFlow<Boolean> = _showEmailVerificationRequiredDialog.asStateFlow()

    private val _isAuthLoading = MutableStateFlow(false)
    val isAuthLoading: StateFlow<Boolean> = _isAuthLoading.asStateFlow()

    // =========================================================================
    // Public Live Chat & Quick Access State (Supabase)
    // =========================================================================

    private val _quickChatUser = MutableStateFlow<QuickChatUser?>(loadPersistedQuickChatUser())
    val quickChatUser: StateFlow<QuickChatUser?> = _quickChatUser.asStateFlow()

    val activeChatIdentity: StateFlow<ActiveChatIdentity?> = combine(
        _session,
        _currentMatchmaker,
        _quickChatUser
    ) { sess, mm, quick ->
        resolveChatIdentity(sess, mm, quick)
    }
        .distinctUntilChanged()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            resolveChatIdentity(_session.value, _currentMatchmaker.value, _quickChatUser.value)
        )

    val userConversations: StateFlow<List<ConversationEntity>> = combine(
        _session,
        _currentMatchmaker,
        _quickChatUser
    ) { sess, mm, quick ->
        Triple(sess, mm, quick)
    }.flatMapLatest { (sess, mm, quick) ->
        when (sess.role) {
            UserRole.VISITOR -> {
                val activeUid = when {
                    sess.visitorUid.isNotBlank() -> sess.visitorUid
                    quick != null && quick.uid.isNotBlank() -> quick.uid
                    else -> ""
                }
                if (activeUid.isNotBlank()) {
                    messagingDao.getConversationsForParticipant(activeUid)
                } else {
                    flowOf(emptyList())
                }
            }
            UserRole.MATCHMAKER -> {
                val mmId = mm?.id ?: sess.matchmakerId ?: -1L
                val mmUsername = mm?.username ?: (prefs.getString(KEY_SESSION_MM_USERNAME, "") ?: "")
                val participantUid = "matchmaker_$mmId"
                if (mmId > 0L || mmUsername.isNotBlank()) {
                    messagingDao.getConversationsForMatchmaker(mmId, mmUsername, participantUid)
                } else {
                    flowOf(emptyList())
                }
            }
            UserRole.ADMIN -> {
                messagingDao.getAllConversations()
            }
        }
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _archivedConversationIds = MutableStateFlow<Set<String>>(
        prefs.getStringSet(KEY_ARCHIVED_CONVERSATION_IDS, emptySet())?.toSet() ?: emptySet()
    )
    val archivedConversationIds: StateFlow<Set<String>> = _archivedConversationIds.asStateFlow()

    fun archiveConversation(conversationId: String) {
        if (conversationId.isBlank()) return
        val updated = _archivedConversationIds.value + conversationId
        _archivedConversationIds.value = updated
        prefs.edit().putStringSet(KEY_ARCHIVED_CONVERSATION_IDS, updated).apply()
        if (_activeConversationId.value == conversationId) {
            closeActiveConversation()
        }
        emitMessage("تم أرشفة المحادثة ويمكنك استعادتها في أي وقت من تبويب «المؤرشفة»")
    }

    fun unarchiveConversation(conversationId: String) {
        if (conversationId.isBlank()) return
        val updated = _archivedConversationIds.value - conversationId
        _archivedConversationIds.value = updated
        prefs.edit().putStringSet(KEY_ARCHIVED_CONVERSATION_IDS, updated).apply()
        emitMessage("تم استعادة المحادثة إلى قائمة المحادثات النشطة")
    }

    val totalUnreadMessagesCount: StateFlow<Int> = combine(
        userConversations,
        _session,
        _currentMatchmaker,
        _quickChatUser
    ) { convs, sess, mm, quick ->
        val identity = resolveChatIdentity(sess, mm, quick)
        if (identity == null || sess.role == UserRole.ADMIN) {
            0
        } else {
            convs.sumOf { conv ->
                unreadCountForUser(conv, sess, mm, identity.uid)
            }
        }
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val activeConversation: StateFlow<ConversationEntity?> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(null)
            else messagingDao.observeConversationById(convId)
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeConversationMessages: StateFlow<List<ChatMessageEntity>> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else messagingDao.getMessagesForConversation(convId)
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _showQuickLoginModal = MutableStateFlow(false)
    val showQuickLoginModal: StateFlow<Boolean> = _showQuickLoginModal.asStateFlow()

    private val _isQuickLoginLoading = MutableStateFlow(false)
    val isQuickLoginLoading: StateFlow<Boolean> = _isQuickLoginLoading.asStateFlow()

    private val _rawLiveChatMessages = MutableStateFlow<List<PublicChatMessage>>(emptyList())

    private val _blockedUserIds = MutableStateFlow<Set<String>>(loadBlockedUserIds())
    val blockedUserIds: StateFlow<Set<String>> = _blockedUserIds.asStateFlow()

    val liveChatMessages: StateFlow<List<PublicChatMessage>> = combine(
        _rawLiveChatMessages,
        _blockedUserIds
    ) { messages, blocked ->
        if (blocked.isEmpty()) messages
        else messages.filterNot { it.senderId in blocked }
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isLoadingLiveChat = MutableStateFlow(false)
    val isLoadingLiveChat: StateFlow<Boolean> = _isLoadingLiveChat.asStateFlow()

    private val _isSendingLiveChat = MutableStateFlow(false)
    val isSendingLiveChat: StateFlow<Boolean> = _isSendingLiveChat.asStateFlow()

    private val _liveChatError = MutableStateFlow<String?>(null)
    val liveChatError: StateFlow<String?> = _liveChatError.asStateFlow()

    init {
        val initialSession = _session.value
        if (initialSession.role == UserRole.MATCHMAKER && initialSession.matchmakerId != null && initialSession.matchmakerId > 0L) {
            loadMatchmakerData(initialSession.matchmakerId)
        }

        // Run Firebase initialization and realtime listener setup on Dispatchers.IO to avoid blocking the main thread
        viewModelScope.launch(Dispatchers.IO) {
            FirestoreSyncManager.init(application)
            FirestoreSyncManager.startRealtimeSync(
                viewModelScope,
                database.matchmakerDao(),
                database.marriageListingDao()
            )
            if (initialSession.role == UserRole.ADMIN) {
                FirestoreSyncManager.startConversationsSyncForAdmin(viewModelScope, messagingDao)
            } else if (initialSession.visitorUid.isNotBlank()) {
                FirestoreSyncManager.startConversationsSyncForVisitor(
                    viewModelScope,
                    initialSession.visitorUid,
                    messagingDao
                )
            }
        }

        // Background Supabase private conversations sync loop so unread badge stays live everywhere
        viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                val id = getCurrentChatIdentity()
                if (id != null) {
                    refreshPrivateConversationsFromSupabase()
                }
                delay(6000L)
            }
        }

        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.checkAndSeedIfEmpty()
            }
            // Re-verify and refresh persisted session from DB/Cloud after initial seed/sync
            val currentSess = _session.value
            if (currentSess.role == UserRole.MATCHMAKER) {
                val savedId = currentSess.matchmakerId ?: prefs.getLong(KEY_SESSION_MM_ID, -1L)
                val savedUsername = prefs.getString(KEY_SESSION_MM_USERNAME, "") ?: ""
                val dbMatchmaker = withContext(Dispatchers.IO) {
                    when {
                        savedId > 0L -> repository.getMatchmakerById(savedId)
                            ?: if (savedUsername.isNotBlank()) repository.getMatchmakerByUsername(savedUsername) else null
                        savedUsername.isNotBlank() -> repository.getMatchmakerByUsername(savedUsername)
                        else -> null
                    }
                }
                if (dbMatchmaker != null) {
                    _session.value = UserSession(
                        role = UserRole.MATCHMAKER,
                        matchmakerId = dbMatchmaker.id,
                        matchmakerName = dbMatchmaker.fullName
                    )
                    _currentMatchmaker.value = dbMatchmaker
                    saveMatchmakerSessionToPrefs(dbMatchmaker)
                    loadMatchmakerData(dbMatchmaker.id)
                } else if (_currentMatchmaker.value != null) {
                    val snapshot = _currentMatchmaker.value!!
                    loadMatchmakerData(snapshot.id)
                }
            } else if (currentSess.role == UserRole.VISITOR) {
                withContext(Dispatchers.IO) {
                    syncFirebaseAuthVisitorOnStartup()
                }
            }
        }
    }

    private suspend fun syncFirebaseAuthVisitorOnStartup() {
        try {
            val authUser = FirebaseAuth.getInstance().currentUser
            if (authUser != null) {
                val uid = authUser.uid
                val email = authUser.email ?: prefs.getString(KEY_SESSION_VISITOR_EMAIL, "") ?: ""
                val cloudName = FirestoreSyncManager.fetchVerifiedVisitorNameFromCloud(uid)
                val savedName = prefs.getString("visitor_name_for_$uid", null)
                    ?: prefs.getString(KEY_SESSION_VISITOR_NAME, null)
                val finalName = cloudName
                    ?: authUser.displayName?.takeIf { it.isNotBlank() }
                    ?: savedName?.takeIf { it.isNotBlank() && it != "زائر كريم" }
                    ?: email.substringBefore("@").ifBlank { "عضو" }

                val activeSession = UserSession(
                    role = UserRole.VISITOR,
                    visitorName = finalName,
                    visitorUid = uid,
                    visitorEmail = email,
                    isEmailVerified = true
                )
                _session.value = activeSession
                saveVerifiedVisitorSessionToPrefs(uid, finalName, email)
                FirestoreSyncManager.saveVerifiedVisitorToCloud(uid, finalName, email)
                FirestoreSyncManager.startConversationsSyncForVisitor(viewModelScope, uid, messagingDao)
                SupabaseSyncManager.upsertUser(
                    uid = uid,
                    displayName = finalName,
                    role = "member",
                    email = email,
                    isQuickGuest = false
                )
            }
        } catch (_: Exception) {
            // Keep existing persisted session if FirebaseAuth is offline
        }
    }

    private fun loadPersistedSession(): UserSession {
        val isActive = prefs.getBoolean(KEY_SESSION_ACTIVE, false)
        if (!isActive) return UserSession(role = UserRole.VISITOR)

        val roleName = prefs.getString(KEY_SESSION_ROLE, UserRole.VISITOR.name) ?: UserRole.VISITOR.name
        val role = try {
            UserRole.valueOf(roleName)
        } catch (_: Exception) {
            UserRole.VISITOR
        }

        return when (role) {
            UserRole.ADMIN -> UserSession(role = UserRole.ADMIN)
            UserRole.MATCHMAKER -> {
                val mmId = prefs.getLong(KEY_SESSION_MM_ID, -1L)
                val mmName = prefs.getString(KEY_SESSION_MM_FULL_NAME, null)
                if (mmId > 0L && !mmName.isNullOrBlank()) {
                    UserSession(
                        role = UserRole.MATCHMAKER,
                        matchmakerId = mmId,
                        matchmakerName = mmName
                    )
                } else {
                    UserSession(role = UserRole.VISITOR)
                }
            }
            UserRole.VISITOR -> {
                val visitorName = prefs.getString(KEY_SESSION_VISITOR_NAME, "زائر كريم") ?: "زائر كريم"
                val visitorUid = prefs.getString(KEY_SESSION_VISITOR_UID, "") ?: ""
                val visitorEmail = prefs.getString(KEY_SESSION_VISITOR_EMAIL, "") ?: ""
                val isVerified = prefs.getBoolean(KEY_SESSION_VISITOR_VERIFIED, false)
                UserSession(
                    role = UserRole.VISITOR,
                    visitorName = visitorName,
                    visitorUid = visitorUid,
                    visitorEmail = visitorEmail,
                    isEmailVerified = isVerified && visitorUid.isNotBlank()
                )
            }
        }
    }

    private fun saveVerifiedVisitorSessionToPrefs(uid: String, name: String, email: String) {
        prefs.edit()
            .putBoolean(KEY_SESSION_ACTIVE, true)
            .putString(KEY_SESSION_ROLE, UserRole.VISITOR.name)
            .putString(KEY_SESSION_VISITOR_NAME, name)
            .putString(KEY_SESSION_VISITOR_UID, uid)
            .putString(KEY_SESSION_VISITOR_EMAIL, email)
            .putBoolean(KEY_SESSION_VISITOR_VERIFIED, true)
            .putString("visitor_name_for_$uid", name)
            .apply()
    }

    private fun loadPersistedMatchmakerSnapshot(): MatchmakerEntity? {
        val isActive = prefs.getBoolean(KEY_SESSION_ACTIVE, false)
        val roleName = prefs.getString(KEY_SESSION_ROLE, "") ?: ""
        if (!isActive || roleName != UserRole.MATCHMAKER.name) return null

        val mmId = prefs.getLong(KEY_SESSION_MM_ID, -1L)
        val fullName = prefs.getString(KEY_SESSION_MM_FULL_NAME, "") ?: ""
        if (mmId <= 0L || fullName.isBlank()) return null

        return MatchmakerEntity(
            id = mmId,
            username = prefs.getString(KEY_SESSION_MM_USERNAME, "") ?: "",
            password = prefs.getString(KEY_SESSION_MM_PASSWORD, "") ?: "",
            fullName = fullName,
            country = prefs.getString(KEY_SESSION_MM_COUNTRY, "المملكة العربية السعودية") ?: "المملكة العربية السعودية",
            city = prefs.getString(KEY_SESSION_MM_CITY, "الرياض") ?: "الرياض",
            phone = prefs.getString(KEY_SESSION_MM_PHONE, "") ?: "",
            whatsapp = prefs.getString(KEY_SESSION_MM_WHATSAPP, "") ?: "",
            bio = prefs.getString(KEY_SESSION_MM_BIO, "") ?: "",
            isVerified = prefs.getBoolean(KEY_SESSION_MM_VERIFIED, true),
            consultationFee = prefs.getString(KEY_SESSION_MM_FEE, "سعي ميسر عند التوفيق") ?: "سعي ميسر عند التوفيق",
            rating = prefs.getFloat(KEY_SESSION_MM_RATING, 4.9f).toDouble(),
            totalSuccessMatches = prefs.getInt(KEY_SESSION_MM_MATCHES, 10),
            avatarUrl = prefs.getString(KEY_SESSION_MM_AVATAR, "") ?: ""
        )
    }

    private fun saveMatchmakerSessionToPrefs(mm: MatchmakerEntity) {
        prefs.edit()
            .putBoolean(KEY_SESSION_ACTIVE, true)
            .putString(KEY_SESSION_ROLE, UserRole.MATCHMAKER.name)
            .putLong(KEY_SESSION_MM_ID, mm.id)
            .putString(KEY_SESSION_MM_USERNAME, mm.username)
            .putString(KEY_SESSION_MM_PASSWORD, mm.password)
            .putString(KEY_SESSION_MM_FULL_NAME, mm.fullName)
            .putString(KEY_SESSION_MM_COUNTRY, mm.country)
            .putString(KEY_SESSION_MM_CITY, mm.city)
            .putString(KEY_SESSION_MM_PHONE, mm.phone)
            .putString(KEY_SESSION_MM_WHATSAPP, mm.whatsapp)
            .putString(KEY_SESSION_MM_BIO, mm.bio)
            .putString(KEY_SESSION_MM_FEE, mm.consultationFee)
            .putBoolean(KEY_SESSION_MM_VERIFIED, mm.isVerified)
            .putFloat(KEY_SESSION_MM_RATING, mm.rating.toFloat())
            .putInt(KEY_SESSION_MM_MATCHES, mm.totalSuccessMatches)
            .putString(KEY_SESSION_MM_AVATAR, mm.avatarUrl)
            .apply()
    }

    private fun clearPersistedSession() {
        prefs.edit()
            .remove(KEY_SESSION_ACTIVE)
            .remove(KEY_SESSION_ROLE)
            .remove(KEY_SESSION_MM_ID)
            .remove(KEY_SESSION_MM_USERNAME)
            .remove(KEY_SESSION_MM_PASSWORD)
            .remove(KEY_SESSION_MM_FULL_NAME)
            .remove(KEY_SESSION_MM_COUNTRY)
            .remove(KEY_SESSION_MM_CITY)
            .remove(KEY_SESSION_MM_PHONE)
            .remove(KEY_SESSION_MM_WHATSAPP)
            .remove(KEY_SESSION_MM_BIO)
            .remove(KEY_SESSION_MM_FEE)
            .remove(KEY_SESSION_MM_VERIFIED)
            .remove(KEY_SESSION_MM_RATING)
            .remove(KEY_SESSION_MM_MATCHES)
            .remove(KEY_SESSION_MM_AVATAR)
            .remove(KEY_SESSION_VISITOR_NAME)
            .remove(KEY_SESSION_VISITOR_UID)
            .remove(KEY_SESSION_VISITOR_EMAIL)
            .remove(KEY_SESSION_VISITOR_VERIFIED)
            .apply()
    }

    // Filter Setters
    fun setFeedCountry(country: String) {
        _feedCountry.value = country
        _feedCity.value = "الكل"
    }

    fun setFeedCity(city: String) {
        _feedCity.value = city
    }

    fun setFeedGender(gender: String) {
        _feedGender.value = gender
    }

    fun setFeedMaritalStatus(status: String) {
        _feedMaritalStatus.value = status
    }

    fun setFeedSearch(query: String) {
        _feedSearch.value = query
    }

    fun setDirCountry(country: String) {
        _dirCountry.value = country
        _dirCity.value = "الكل"
    }

    fun setDirCity(city: String) {
        _dirCity.value = city
    }

    fun setDirSearch(query: String) {
        _dirSearch.value = query
    }

    // Authentication Functions
    fun loginAsAdmin(email: String, pass: String): Boolean {
        return if (repository.verifyAdminCredentials(email, pass)) {
            matchmakerDataJobs.forEach { it.cancel() }
            matchmakerDataJobs.clear()
            closeActiveConversation()
            _currentMatchmaker.value = null
            _session.value = UserSession(role = UserRole.ADMIN)
            prefs.edit()
                .putBoolean(KEY_SESSION_ACTIVE, true)
                .putString(KEY_SESSION_ROLE, UserRole.ADMIN.name)
                .apply()
            FirestoreSyncManager.startConversationsSyncForAdmin(viewModelScope, messagingDao)
            emitMessage("تم تسجيل الدخول بنجاح في لوحة الإدارة")
            true
        } else {
            emitMessage("بيانات الدخول غير صحيحة، يرجى التأكد من البريد وكلمة المرور")
            false
        }
    }

    fun loginAsMatchmaker(username: String, pass: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val mm = repository.loginMatchmaker(username, pass)
            if (mm != null) {
                closeActiveConversation()
                _session.value = UserSession(
                    role = UserRole.MATCHMAKER,
                    matchmakerId = mm.id,
                    matchmakerName = mm.fullName
                )
                _currentMatchmaker.value = mm
                saveMatchmakerSessionToPrefs(mm)
                loadMatchmakerData(mm.id)
                emitMessage("مرحباً بكِ يا ${mm.fullName} في لوحة تحكم الخطابة")
                onResult(true)
            } else {
                emitMessage("اسم المستخدم أو كلمة المرور غير صحيحة. حسابات الخطابات تُنشأ حصرياً عبر الإدارة.")
                onResult(false)
            }
        }
    }

    fun loginAsVisitor(name: String) {
        val finalName = name.ifBlank { "زائر كريم" }
        matchmakerDataJobs.forEach { it.cancel() }
        matchmakerDataJobs.clear()
        closeActiveConversation()
        val current = _session.value
        if (current.isVerifiedVisitor) {
            val updated = current.copy(visitorName = finalName)
            _session.value = updated
            saveVerifiedVisitorSessionToPrefs(updated.visitorUid, finalName, updated.visitorEmail)
            viewModelScope.launch {
                FirestoreSyncManager.saveVerifiedVisitorToCloud(updated.visitorUid, finalName, updated.visitorEmail)
            }
        } else {
            _session.value = UserSession(role = UserRole.VISITOR, visitorName = finalName)
            _currentMatchmaker.value = null
            prefs.edit()
                .putBoolean(KEY_SESSION_ACTIVE, true)
                .putString(KEY_SESSION_ROLE, UserRole.VISITOR.name)
                .putString(KEY_SESSION_VISITOR_NAME, finalName)
                .apply()
        }
        emitMessage("مرحباً بك $finalName في منصة ${appName.value}")
    }

    /**
     * Instant Visitor Registration: creates the account and immediately activates the session
     * without requiring or sending any email verification link.
     * Persists the user in Supabase `users`, local SharedPreferences, and Firebase Auth/Firestore.
     */
    fun registerVisitorWithEmail(
        name: String,
        email: String,
        password: String,
        onVerificationSent: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val cleanName = name.trim()
        val cleanEmail = email.trim()
        if (cleanName.length < 2) {
            val msg = "يرجى إدخال الاسم أو الكنية (حرفان على الأقل)"
            emitMessage(msg)
            onError(msg)
            return
        }
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            val msg = "يرجى إدخال بريد إلكتروني صحيح"
            emitMessage(msg)
            onError(msg)
            return
        }
        if (password.length < 6) {
            val msg = "يجب أن تتكون كلمة المرور من 6 أحرف أو أرقام على الأقل"
            emitMessage(msg)
            onError(msg)
            return
        }

        _isAuthLoading.value = true
        viewModelScope.launch {
            try {
                val auth = FirebaseAuth.getInstance()
                auth.setLanguageCode("ar")
                val result = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
                val user = result.user
                val uid = user?.uid ?: UUID.randomUUID().toString()

                prefs.edit()
                    .putString("visitor_name_for_$uid", cleanName)
                    .putString("visitor_name_for_email_${cleanEmail.lowercase()}", cleanName)
                    .apply()

                if (user != null) {
                    try {
                        val profileUpdates = UserProfileChangeRequest.Builder()
                            .setDisplayName(cleanName)
                            .build()
                        user.updateProfile(profileUpdates).await()
                    } catch (_: Exception) {}
                }

                // Immediately activate and persist account without email verification
                completeVerifiedVisitorLogin(
                    uid = uid,
                    email = cleanEmail,
                    displayName = cleanName,
                    fallbackName = cleanName
                )
                onVerificationSent("تم إنشاء حسابك وتسجيل دخولك بنجاح")
            } catch (e: Exception) {
                val arabicErr = translateFirebaseAuthError(e)
                emitMessage(arabicErr)
                onError(arabicErr)
            } finally {
                _isAuthLoading.value = false
            }
        }
    }

    /**
     * Instant Visitor Sign-In without email verification blocking.
     */
    fun loginVisitorWithEmail(
        email: String,
        password: String,
        fallbackName: String = "",
        onVerifiedSuccess: () -> Unit,
        onUnverifiedBlocked: (String) -> Unit = {},
        onError: (String) -> Unit
    ) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || password.isBlank()) {
            val msg = "يرجى إدخال البريد الإلكتروني وكلمة المرور"
            emitMessage(msg)
            onError(msg)
            return
        }

        _isAuthLoading.value = true
        viewModelScope.launch {
            try {
                val auth = FirebaseAuth.getInstance()
                auth.setLanguageCode("ar")
                val result = auth.signInWithEmailAndPassword(cleanEmail, password).await()
                val user = result.user
                if (user == null) {
                    val msg = "تعذر تسجيل الدخول، يرجى التأكد من البيانات"
                    emitMessage(msg)
                    onError(msg)
                    return@launch
                }

                // Immediately activate account without checking email verification
                completeVerifiedVisitorLogin(
                    uid = user.uid,
                    email = user.email ?: cleanEmail,
                    displayName = user.displayName,
                    fallbackName = fallbackName
                )
                onVerifiedSuccess()
            } catch (e: Exception) {
                val arabicErr = translateFirebaseAuthError(e)
                emitMessage(arabicErr)
                onError(arabicErr)
            } finally {
                _isAuthLoading.value = false
            }
        }
    }

    private suspend fun completeVerifiedVisitorLogin(
        uid: String,
        email: String,
        displayName: String?,
        fallbackName: String
    ) {
        matchmakerDataJobs.forEach { it.cancel() }
        matchmakerDataJobs.clear()
        _currentMatchmaker.value = null

        val cloudName = FirestoreSyncManager.fetchVerifiedVisitorNameFromCloud(uid)
        val cachedNameByUid = prefs.getString("visitor_name_for_$uid", null)
        val cachedNameByEmail = prefs.getString("visitor_name_for_email_${email.lowercase()}", null)
        val resolvedName = listOfNotNull(
            fallbackName.trim().takeIf { it.isNotBlank() },
            displayName?.trim()?.takeIf { it.isNotBlank() },
            cloudName?.trim()?.takeIf { it.isNotBlank() },
            cachedNameByUid?.trim()?.takeIf { it.isNotBlank() },
            cachedNameByEmail?.trim()?.takeIf { it.isNotBlank() }
        ).firstOrNull() ?: email.substringBefore("@").ifBlank { "عضو" }

        val activeSession = UserSession(
            role = UserRole.VISITOR,
            visitorName = resolvedName,
            visitorUid = uid,
            visitorEmail = email,
            isEmailVerified = true
        )
        _session.value = activeSession
        saveVerifiedVisitorSessionToPrefs(uid, resolvedName, email)
        FirestoreSyncManager.saveVerifiedVisitorToCloud(uid, resolvedName, email)
        FirestoreSyncManager.startConversationsSyncForVisitor(viewModelScope, uid, messagingDao)
        SupabaseSyncManager.upsertUser(
            uid = uid,
            displayName = resolvedName,
            role = "member",
            email = email,
            isQuickGuest = false
        )
        refreshPrivateConversationsFromSupabase()
        emitMessage("مرحباً بك $resolvedName! تم تفعيل حسابك والدخول بنجاح")
    }

    private fun translateFirebaseAuthError(e: Exception): String {
        val raw = e.message ?: ""
        return when {
            raw.contains("EMAIL_EXISTS", ignoreCase = true) ||
                raw.contains("already in use", ignoreCase = true) ->
                "هذا البريد الإلكتروني مسجل مسبقاً. يرجى اختيار 'تسجيل الدخول' بدلاً من إنشاء حساب جديد."
            raw.contains("INVALID_EMAIL", ignoreCase = true) ||
                raw.contains("badly formatted", ignoreCase = true) ->
                "صيغة البريد الإلكتروني غير صحيحة."
            raw.contains("WEAK_PASSWORD", ignoreCase = true) ->
                "كلمة المرور ضعيفة، يرجى إدخال 6 أحرف أو أرقام على الأقل."
            raw.contains("INVALID_LOGIN_CREDENTIALS", ignoreCase = true) ||
                raw.contains("wrong-password", ignoreCase = true) ||
                raw.contains("user-not-found", ignoreCase = true) ||
                raw.contains("invalid-credential", ignoreCase = true) ||
                raw.contains("supplied auth credential is incorrect", ignoreCase = true) ->
                "البريد الإلكتروني أو كلمة المرور غير صحيحة."
            raw.contains("TOO_MANY_REQUESTS", ignoreCase = true) ||
                raw.contains("unusual activity", ignoreCase = true) ->
                "تم إرسال طلبات متكررة في وقت قصير. يرجى الانتظار قليلاً ثم المحاولة مرة أخرى."
            raw.contains("NETWORK", ignoreCase = true) ->
                "تعذر الاتصال بالشبكة، يرجى التحقق من اتصالك بالإنترنت."
            else -> "حدث خطأ أثناء المصادقة: ${e.localizedMessage ?: "يرجى المحاولة مرة أخرى"}"
        }
    }

    fun logout() {
        matchmakerDataJobs.forEach { it.cancel() }
        matchmakerDataJobs.clear()
        closeActiveConversation()
        FirestoreSyncManager.stopConversationsSync()
        try {
            FirebaseAuth.getInstance().signOut()
        } catch (_: Exception) {}
        clearPersistedSession()
        _session.value = UserSession(role = UserRole.VISITOR)
        _currentMatchmaker.value = null
        _matchmakerListings.value = emptyList()
        _matchmakerInquiries.value = emptyList()
        emitMessage("تم تسجيل الخروج بنجاح")
    }

    // =========================================================================
    // In-App Real-Time Messaging Operations
    // =========================================================================

    fun requireEmailVerificationDialog() {
        _showEmailVerificationRequiredDialog.value = true
    }

    fun dismissEmailVerificationRequiredDialog() {
        _showEmailVerificationRequiredDialog.value = false
    }

    fun unreadCountForUser(
        conv: ConversationEntity,
        sess: UserSession,
        mm: MatchmakerEntity?,
        myUid: String
    ): Int {
        return when {
            sess.role == UserRole.ADMIN -> 0
            conv.visitorUid == myUid -> conv.unreadByVisitor
            conv.matchmakerUsername == myUid -> conv.unreadByMatchmaker
            sess.role == UserRole.MATCHMAKER && (
                conv.matchmakerId == (mm?.id ?: sess.matchmakerId) ||
                    conv.matchmakerUsername == mm?.username
                ) -> conv.unreadByMatchmaker
            else -> conv.unreadByVisitor
        }
    }

    private fun currentUserIdentifiers(): Set<String> {
        val sess = _session.value
        val mm = _currentMatchmaker.value
        val identity = getCurrentChatIdentity()
        val ids = mutableSetOf<String>()
        identity?.uid?.takeIf { it.isNotBlank() }?.let { ids.add(it) }
        sess.visitorUid.takeIf { it.isNotBlank() }?.let { ids.add(it) }
        _quickChatUser.value?.uid?.takeIf { it.isNotBlank() }?.let { ids.add(it) }
        if (sess.role == UserRole.MATCHMAKER) {
            val mmId = mm?.id ?: sess.matchmakerId ?: -1L
            if (mmId > 0L) {
                ids.add(mmId.toString())
                ids.add("matchmaker_$mmId")
            }
            mm?.username?.takeIf { it.isNotBlank() }?.let { ids.add(it) }
        }
        return ids
    }

    /**
     * Starts or opens a private conversation with a matchmaker for any registered or quick-access user.
     */
    fun startOrOpenConversationWithMatchmaker(
        matchmaker: MatchmakerEntity,
        listing: MarriageListingEntity? = null,
        onOpenChatScreen: () -> Unit
    ) {
        val currentSess = _session.value
        val identity = getCurrentChatIdentity()
        when {
            currentSess.role == UserRole.MATCHMAKER || currentSess.role == UserRole.ADMIN -> {
                onOpenChatScreen()
            }
            identity != null -> {
                val convId = if (currentSess.visitorUid.isNotBlank()) {
                    "conv_${currentSess.visitorUid}_${matchmaker.id}"
                } else {
                    SupabaseSyncManager.buildUnifiedConversationId(identity.uid, "matchmaker_${matchmaker.id}")
                }
                val newConv = ConversationEntity(
                    id = convId,
                    visitorUid = identity.uid,
                    visitorName = identity.displayName,
                    visitorEmail = currentSess.visitorEmail,
                    matchmakerId = matchmaker.id,
                    matchmakerUsername = matchmaker.username.ifBlank { "matchmaker_${matchmaker.id}" },
                    matchmakerName = matchmaker.fullName,
                    listingId = listing?.id,
                    listingTitle = listing?.title,
                    lastMessage = "",
                    lastMessageAt = System.currentTimeMillis()
                )
                viewModelScope.launch {
                    val ensured = FirestoreSyncManager.ensureConversationInCloudAndLocal(newConv, messagingDao)
                    SupabaseSyncManager.upsertConversation(ensured)
                    openConversation(ensured.id)
                }
                onOpenChatScreen()
            }
            else -> {
                _showEmailVerificationRequiredDialog.value = true
            }
        }
    }

    /**
     * Starts or opens a real private conversation in Supabase `conversations` & `messages`
     * with any user from Live Chat using unified ID `${minOf(myId, otherId)}_${maxOf(myId, otherId)}`.
     */
    fun startOrOpenPrivateChatWithUser(
        target: PrivateChatTarget,
        onOpenChatScreen: () -> Unit
    ) {
        val myIdentity = getCurrentChatIdentity()
        if (myIdentity == null) {
            _showQuickLoginModal.value = true
            return
        }
        val otherId = target.userId.trim()
        if (otherId.isBlank() || otherId == myIdentity.uid) {
            emitMessage("لا يمكنك بدء محادثة خاصة مع نفسك")
            return
        }

        val convId = SupabaseSyncManager.buildUnifiedConversationId(myIdentity.uid, otherId)
        val iAmFirst = myIdentity.uid < otherId
        val p1Id = if (iAmFirst) myIdentity.uid else otherId
        val p1Name = if (iAmFirst) myIdentity.displayName else target.displayName
        val p2Id = if (iAmFirst) otherId else myIdentity.uid
        val p2Name = if (iAmFirst) target.displayName else myIdentity.displayName

        viewModelScope.launch {
            val existing = messagingDao.getConversationById(convId)
            val conversation = existing?.copy(
                visitorName = p1Name.ifBlank { existing.visitorName },
                matchmakerName = p2Name.ifBlank { existing.matchmakerName }
            ) ?: ConversationEntity(
                id = convId,
                visitorUid = p1Id,
                visitorName = p1Name.ifBlank { "عضو" },
                visitorEmail = if (target.role == "matchmaker") "خطابة معتمدة" else "دردشة خاصة",
                matchmakerId = 0L,
                matchmakerUsername = p2Id,
                matchmakerName = p2Name.ifBlank { "عضو" },
                lastMessage = "",
                lastMessageAt = System.currentTimeMillis()
            )
            messagingDao.insertConversation(conversation)
            SupabaseSyncManager.upsertConversation(conversation)
            openConversation(conversation.id)
        }
        onOpenChatScreen()
    }

    fun refreshPrivateConversationsFromSupabase() {
        viewModelScope.launch {
            val ids = currentUserIdentifiers()
            if (ids.isEmpty()) return@launch
            val result = SupabaseSyncManager.fetchConversationsForUser(ids)
            result.onSuccess { remoteList ->
                if (remoteList.isNotEmpty()) {
                    // Merge with local state preserving cleared unreads for the currently open chat
                    val activeId = _activeConversationId.value
                    val myUid = getCurrentChatIdentity()?.uid.orEmpty()
                    val merged = remoteList.map { remote ->
                        if (remote.id == activeId && myUid.isNotBlank()) {
                            if (remote.visitorUid == myUid) remote.copy(unreadByVisitor = 0)
                            else remote.copy(unreadByMatchmaker = 0)
                        } else {
                            remote
                        }
                    }
                    messagingDao.insertConversations(merged)
                }
            }
        }
    }

    fun refreshActivePrivateMessagesFromSupabase() {
        val convId = _activeConversationId.value ?: return
        val myUid = getCurrentChatIdentity()?.uid.orEmpty()
        viewModelScope.launch(Dispatchers.IO) {
            val result = SupabaseSyncManager.fetchPrivateMessages(convId)
            result.onSuccess { remoteMsgs ->
                if (remoteMsgs.isNotEmpty()) {
                    messagingDao.insertMessages(remoteMsgs)
                    if (myUid.isNotBlank()) {
                        val hasUnreadIncoming = remoteMsgs.any { it.senderId != myUid && it.status != "read" }
                        if (hasUnreadIncoming) {
                            val conv = messagingDao.getConversationById(convId)
                            val isP1 = conv?.visitorUid == myUid
                            messagingDao.markIncomingMessagesAsReadByUid(convId, myUid)
                            if (isP1) messagingDao.clearUnreadForVisitor(convId)
                            else messagingDao.clearUnreadForMatchmaker(convId)
                            SupabaseSyncManager.markConversationReadInSupabase(convId, myUid, isP1)
                        }
                    }
                }
            }
            if (myUid.isNotBlank()) {
                val remoteTyping = SupabaseSyncManager.fetchOtherParticipantTyping(convId, myUid)
                if (remoteTyping) {
                    updateRemoteTypingIndicator(true)
                }
            }
        }
    }

    private fun updateRemoteTypingIndicator(isTyping: Boolean) {
        remoteTypingExpiryJob?.cancel()
        _isOtherParticipantTyping.value = isTyping
        if (isTyping) {
            remoteTypingExpiryJob = viewModelScope.launch {
                delay(7000L)
                _isOtherParticipantTyping.value = false
            }
        }
    }

    fun onChatTypingChanged(currentText: String) {
        val convId = _activeConversationId.value ?: return
        val myUid = getCurrentChatIdentity()?.uid?.takeIf { it.isNotBlank() } ?: return
        val isNowTyping = currentText.isNotBlank()
        typingAutoClearJob?.cancel()

        if (!isNowTyping) {
            if (lastTypingHeartbeatAt > 0L) {
                lastTypingHeartbeatAt = 0L
                viewModelScope.launch(Dispatchers.IO) {
                    FirestoreSyncManager.updateTypingStatusInCloud(convId, myUid, false)
                    SupabaseSyncManager.updateTypingStatus(convId, myUid, false)
                }
            }
            return
        }

        val now = System.currentTimeMillis()
        if (now - lastTypingHeartbeatAt >= 2500L) {
            lastTypingHeartbeatAt = now
            viewModelScope.launch(Dispatchers.IO) {
                FirestoreSyncManager.updateTypingStatusInCloud(convId, myUid, true)
                SupabaseSyncManager.updateTypingStatus(convId, myUid, true)
            }
        }

        typingAutoClearJob = viewModelScope.launch {
            delay(4500L)
            lastTypingHeartbeatAt = 0L
            withContext(Dispatchers.IO) {
                FirestoreSyncManager.updateTypingStatusInCloud(convId, myUid, false)
                SupabaseSyncManager.updateTypingStatus(convId, myUid, false)
            }
        }
    }

    private fun clearOwnTypingStatus(conversationId: String?) {
        typingAutoClearJob?.cancel()
        typingAutoClearJob = null
        val myUid = getCurrentChatIdentity()?.uid?.takeIf { it.isNotBlank() }
        if (!conversationId.isNullOrBlank() && myUid != null && lastTypingHeartbeatAt > 0L) {
            lastTypingHeartbeatAt = 0L
            viewModelScope.launch(Dispatchers.IO) {
                FirestoreSyncManager.updateTypingStatusInCloud(conversationId, myUid, false)
                SupabaseSyncManager.updateTypingStatus(conversationId, myUid, false)
            }
        } else {
            lastTypingHeartbeatAt = 0L
        }
    }

    fun openConversation(conversationId: String) {
        if (conversationId.isBlank()) return
        val previousId = _activeConversationId.value
        if (previousId != null && previousId != conversationId) {
            clearOwnTypingStatus(previousId)
        }
        _activeConversationId.value = conversationId
        updateRemoteTypingIndicator(false)

        val myUid = getCurrentChatIdentity()?.uid.orEmpty()
        val readerRole = when (_session.value.role) {
            UserRole.MATCHMAKER -> "matchmaker"
            UserRole.VISITOR -> "visitor"
            UserRole.ADMIN -> "admin"
        }
        FirestoreSyncManager.startActiveChatMessagesSync(
            scope = viewModelScope,
            conversationId = conversationId,
            readerRole = readerRole,
            messagingDao = messagingDao
        )
        FirestoreSyncManager.startActiveConversationTypingSync(
            conversationId = conversationId,
            myUid = myUid,
            onRemoteTypingChanged = { isTyping -> updateRemoteTypingIndicator(isTyping) }
        )
        viewModelScope.launch(Dispatchers.IO) {
            val conv = messagingDao.getConversationById(conversationId)
            val isParticipantOne = conv?.visitorUid == myUid
            if (myUid.isNotBlank()) {
                if (isParticipantOne) {
                    messagingDao.clearUnreadForVisitor(conversationId)
                } else {
                    messagingDao.clearUnreadForMatchmaker(conversationId)
                }
                messagingDao.markIncomingMessagesAsReadByUid(conversationId, myUid)
                SupabaseSyncManager.markConversationReadInSupabase(conversationId, myUid, isParticipantOne)
            }
            if (readerRole == "visitor" || readerRole == "matchmaker") {
                FirestoreSyncManager.markConversationAsReadInCloudAndLocal(
                    conversationId = conversationId,
                    readerRole = readerRole,
                    messagingDao = messagingDao
                )
            }
            refreshActivePrivateMessagesFromSupabase()
        }
    }

    fun closeActiveConversation() {
        val prevId = _activeConversationId.value
        clearOwnTypingStatus(prevId)
        updateRemoteTypingIndicator(false)
        _activeConversationId.value = null
        FirestoreSyncManager.stopActiveChatMessagesSync()
    }

    fun sendChatMessage(text: String) {
        val cleanText = text.trim()
        if (cleanText.isBlank()) return
        val convId = _activeConversationId.value ?: return
        val identity = getCurrentChatIdentity()
        if (identity == null) {
            _showQuickLoginModal.value = true
            return
        }
        if (_session.value.role != UserRole.ADMIN) {
            val cfg = appRemoteConfig.value
            if (!cfg.allowPrivateMessaging) {
                emitMessage("المراسلة الخاصة متوقفة مؤقتاً")
                return
            }
            if (identity.uid in cfg.bannedUserIds) {
                emitMessage("تعذر إرسال الرسالة في الوقت الحالي")
                return
            }
        }
        clearOwnTypingStatus(convId)

        viewModelScope.launch(Dispatchers.IO) {
            dispatchPrivateMessage(
                convId = convId,
                identity = identity,
                text = cleanText,
                imageUrl = ""
            )
        }
    }

    fun sendChatImageMessage(uri: Uri, caption: String = "") {
        val convId = _activeConversationId.value ?: return
        val identity = getCurrentChatIdentity()
        if (identity == null) {
            _showQuickLoginModal.value = true
            return
        }
        if (_session.value.role != UserRole.ADMIN) {
            val cfg = appRemoteConfig.value
            if (!cfg.allowPrivateMessaging) {
                emitMessage("المراسلة الخاصة متوقفة مؤقتاً")
                return
            }
            if (identity.uid in cfg.bannedUserIds) {
                emitMessage("تعذر إرسال الرسالة في الوقت الحالي")
                return
            }
        }
        if (_isUploadingChatImage.value) return
        _isUploadingChatImage.value = true
        clearOwnTypingStatus(convId)

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val bytes = SupabaseSyncManager.compressImageUriToJpegBytes(getApplication(), uri)
                if (bytes == null) {
                    emitMessage("تعذر قراءة الصورة المختارة، يرجى اختيار صورة أخرى")
                    return@launch
                }
                val uploadResult = SupabaseSyncManager.uploadImageToSupabaseStorage(bytes, "chats")
                uploadResult.onSuccess { publicUrl ->
                    dispatchPrivateMessage(
                        convId = convId,
                        identity = identity,
                        text = caption.trim(),
                        imageUrl = publicUrl
                    )
                }.onFailure { err ->
                    emitMessage(err.message ?: "تعذر رفع الصورة، يرجى التحقق من اتصال الإنترنت")
                }
            } finally {
                _isUploadingChatImage.value = false
            }
        }
    }

    private suspend fun dispatchPrivateMessage(
        convId: String,
        identity: ActiveChatIdentity,
        text: String,
        imageUrl: String
    ) {
        val conv = messagingDao.getConversationById(convId) ?: return
        val isParticipantOne = conv.visitorUid == identity.uid
        val receiverId = if (isParticipantOne) {
            conv.matchmakerUsername.ifBlank { "matchmaker_${conv.matchmakerId}" }
        } else {
            conv.visitorUid
        }
        val senderRoleForStorage = when (_session.value.role) {
            UserRole.MATCHMAKER -> "matchmaker"
            UserRole.ADMIN -> "admin"
            UserRole.VISITOR -> if (isParticipantOne) "visitor" else "member"
        }

        val now = System.currentTimeMillis()
        val localMsgId = "msg_${now}_${UUID.randomUUID().toString().take(6)}"
        val message = ChatMessageEntity(
            id = localMsgId,
            conversationId = conv.id,
            senderId = identity.uid,
            senderName = identity.displayName,
            senderRole = senderRoleForStorage,
            receiverId = receiverId,
            text = text,
            imageUrl = imageUrl,
            status = "sent",
            createdAt = now
        )

        val previewLastMsg = ChatMessageCodec.conversationPreview(text, imageUrl)
        val updatedConv = conv.copy(
            lastMessage = previewLastMsg,
            lastMessageAt = now,
            unreadByVisitor = if (isParticipantOne) 0 else conv.unreadByVisitor + 1,
            unreadByMatchmaker = if (isParticipantOne) conv.unreadByMatchmaker + 1 else 0
        )

        // Save locally immediately
        messagingDao.insertConversation(updatedConv)
        messagingDao.insertMessage(message)

        // Persist in Supabase `conversations` and `messages`
        SupabaseSyncManager.upsertConversation(updatedConv, lastSenderId = identity.uid)
        val supaResult = SupabaseSyncManager.insertPrivateMessage(message)
        var syncedMessage = message
        supaResult.onSuccess { confirmed ->
            val delivered = confirmed.copy(
                status = if (confirmed.status == "read") "read" else "delivered"
            )
            if (delivered.id != localMsgId) {
                messagingDao.deleteMessageById(localMsgId)
            }
            messagingDao.insertMessage(delivered)
            syncedMessage = delivered
        }.onFailure { err ->
            emitMessage(err.message ?: "تعذر حفظ الرسالة الخاصة في الخادم")
        }

        // Mirror to Firestore for matchmaker chats
        if (conv.matchmakerId > 0L) {
            FirestoreSyncManager.sendChatMessageToCloudAndLocal(
                conversation = conv,
                message = syncedMessage,
                messagingDao = messagingDao
            )
        }
    }

    // =========================================================================
    // Public Live Chat & Quick Access Operations (Supabase)
    // =========================================================================

    private fun resolveChatIdentity(
        sess: UserSession,
        mm: MatchmakerEntity?,
        quick: QuickChatUser?
    ): ActiveChatIdentity? {
        return when {
            sess.role == UserRole.ADMIN -> ActiveChatIdentity(
                uid = "admin_official",
                displayName = "إدارة المنصة",
                role = "admin",
                avatarUrl = "",
                isQuickGuest = false
            )
            sess.role == UserRole.MATCHMAKER -> {
                val idPart = mm?.id ?: sess.matchmakerId ?: 0L
                val name = mm?.fullName ?: sess.matchmakerName ?: "خطابة معتمدة"
                ActiveChatIdentity(
                    uid = "matchmaker_$idPart",
                    displayName = name,
                    role = "matchmaker",
                    avatarUrl = mm?.avatarUrl.orEmpty(),
                    country = mm?.country.orEmpty(),
                    isQuickGuest = false
                )
            }
            sess.visitorUid.isNotBlank() -> ActiveChatIdentity(
                uid = sess.visitorUid,
                displayName = sess.visitorName.ifBlank { sess.visitorEmail.substringBefore("@").ifBlank { "عضو" } },
                role = "member",
                avatarUrl = "",
                isQuickGuest = false
            )
            quick != null && quick.uid.isNotBlank() && quick.displayName.isNotBlank() -> ActiveChatIdentity(
                uid = quick.uid,
                displayName = quick.displayName,
                role = "member",
                avatarUrl = "",
                isQuickGuest = true
            )
            else -> null
        }
    }

    private fun loadPersistedQuickChatUser(): QuickChatUser? {
        val uid = (prefs.getString(KEY_QUICK_USER_ID, null)
            ?: prefs.getString(KEY_QUICK_CHAT_UID_LEGACY, null))
            ?.trim()
            .orEmpty()
        val name = (prefs.getString(KEY_QUICK_USER_NAME, null)
            ?: prefs.getString(KEY_QUICK_CHAT_NAME_LEGACY, null))
            ?.trim()
            .orEmpty()
        return if (uid.isNotBlank() && name.length >= 2) {
            QuickChatUser(uid = uid, displayName = name)
        } else {
            null
        }
    }

    private fun loadBlockedUserIds(): Set<String> {
        return prefs.getStringSet(KEY_BLOCKED_USER_IDS, emptySet())?.toSet() ?: emptySet()
    }

    fun getCurrentChatIdentity(): ActiveChatIdentity? {
        return resolveChatIdentity(_session.value, _currentMatchmaker.value, _quickChatUser.value)
    }

    fun onLiveChatTabEntered() {
        // Re-hydrate from SharedPreferences in case saved earlier
        if (_quickChatUser.value == null) {
            _quickChatUser.value = loadPersistedQuickChatUser()
        }
        val identity = getCurrentChatIdentity()
        if (identity == null) {
            _showQuickLoginModal.value = true
        } else {
            _showQuickLoginModal.value = false
            viewModelScope.launch {
                val remoteBlocked = SupabaseSyncManager.fetchBlockedUserIds(identity.uid).getOrNull()
                if (!remoteBlocked.isNullOrEmpty()) {
                    val merged = _blockedUserIds.value + remoteBlocked
                    _blockedUserIds.value = merged
                    prefs.edit().putStringSet(KEY_BLOCKED_USER_IDS, merged).apply()
                }
            }
        }
        refreshLiveChatMessages(silent = _rawLiveChatMessages.value.isNotEmpty())
    }

    fun openQuickLoginModal() {
        _showQuickLoginModal.value = true
    }

    fun dismissQuickLoginModal() {
        _showQuickLoginModal.value = false
    }

    fun completeQuickLogin(
        nickname: String,
        onError: (String) -> Unit = {},
        onSuccess: () -> Unit = {}
    ) {
        val cleanName = nickname.trim().replace(Regex("\\s+"), " ")
        if (cleanName.length < 2) {
            onError("يرجى كتابة اسم مستعار لا يقل عن حرفين")
            return
        }
        if (cleanName.length > 40) {
            onError("الاسم طويل جداً، يرجى اختصاره إلى 40 حرفاً كحد أقصى")
            return
        }
        if (_isQuickLoginLoading.value) return
        _isQuickLoginLoading.value = true

        viewModelScope.launch {
            try {
                val existingUid = prefs.getString(KEY_QUICK_USER_ID, null)
                    ?: prefs.getString(KEY_QUICK_CHAT_UID_LEGACY, null)
                val uid = existingUid?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
                val quickUser = QuickChatUser(uid = uid, displayName = cleanName)

                // Permanently persist quick_user_id & quick_user_name immediately
                prefs.edit()
                    .putString(KEY_QUICK_USER_ID, uid)
                    .putString(KEY_QUICK_USER_NAME, cleanName)
                    .putString(KEY_QUICK_CHAT_UID_LEGACY, uid)
                    .putString(KEY_QUICK_CHAT_NAME_LEGACY, cleanName)
                    .commit()
                _quickChatUser.value = quickUser
                _showQuickLoginModal.value = false

                // Register in Supabase `users` table
                SupabaseSyncManager.upsertUser(
                    uid = uid,
                    displayName = cleanName,
                    role = "member",
                    isQuickGuest = true
                )
                refreshPrivateConversationsFromSupabase()

                emitMessage("أهلاً بك $cleanName! يمكنك الآن المشاركة في الدردشة والمراسلة الخاصة")
                onSuccess()
            } catch (_: Exception) {
                emitMessage("تم حفظ اسمك بنجاح ويمكنك الدردشة الآن")
                onSuccess()
            } finally {
                _isQuickLoginLoading.value = false
            }
        }
    }

    fun refreshLiveChatMessages(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent && _rawLiveChatMessages.value.isEmpty()) {
                _isLoadingLiveChat.value = true
            }
            val result = SupabaseSyncManager.fetchPublicChatMessages(limit = 50)
            result.onSuccess { remoteList ->
                _liveChatError.value = null
                val pending = _rawLiveChatMessages.value.filter { it.isPending }
                val remoteIds = remoteList.map { it.id }.toSet()
                val remainingPending = pending.filterNot { it.id in remoteIds }
                // Never wipe currently displayed messages if server returns empty transiently while we had messages?
                // Always show remote truth when server returns rows, plus any in-flight optimistic messages.
                if (remoteList.isNotEmpty() || _rawLiveChatMessages.value.isEmpty()) {
                    _rawLiveChatMessages.value = (remoteList + remainingPending)
                        .distinctBy { it.id }
                        .sortedBy { it.createdAtMillis }
                }
            }.onFailure { err ->
                // NEVER erase displayed messages on refresh failure!
                if (!silent) {
                    val errText = err.message ?: "تعذر تحميل رسائل الدردشة المباشرة"
                    _liveChatError.value = errText
                    emitMessage(errText)
                } else if (_rawLiveChatMessages.value.isEmpty()) {
                    _liveChatError.value = err.message ?: "لا يوجد اتصال بالإنترنت"
                }
            }
            _isLoadingLiveChat.value = false
        }
    }

    fun sendLiveChatMessage(
        text: String,
        replyTo: PublicChatMessage? = null,
        onSent: () -> Unit = {}
    ) {
        val cleanText = text.trim()
        if (cleanText.isBlank()) return

        // Strictly prohibit links in Live Chat (letters, numbers, emojis only)
        if (containsDisallowedLiveChatLink(cleanText)) {
            emitMessage("ممنوع إرسال الروابط في الدردشة المباشرة؛ يُسمح بالحروف والأرقام والإيموجي فقط")
            return
        }

        val identity = getCurrentChatIdentity()
        if (identity == null) {
            if (!appRemoteConfig.value.allowQuickLogin && _session.value.role != UserRole.ADMIN) {
                emitMessage("يرجى تسجيل الدخول بحسابك للمشاركة في الدردشة")
            } else {
                _showQuickLoginModal.value = true
            }
            return
        }

        if (_session.value.role != UserRole.ADMIN) {
            val cfg = appRemoteConfig.value
            if (!cfg.liveChatEnabled) {
                emitMessage("الدردشة المباشرة متوقفة مؤقتاً")
                return
            }
            if (cfg.liveChatLocked) {
                emitMessage("الدردشة في وضع القراءة فقط حالياً")
                return
            }
            if (identity.uid in cfg.bannedUserIds) {
                emitMessage("تعذر إرسال الرسالة في الوقت الحالي")
                return
            }
        }

        if (_isSendingLiveChat.value) return
        _isSendingLiveChat.value = true

        viewModelScope.launch {
            val tempMessageId = "local_${UUID.randomUUID()}"
            try {
                val optimisticMessage = PublicChatMessage(
                    id = tempMessageId,
                    senderId = identity.uid,
                    senderName = identity.displayName,
                    senderRole = identity.role,
                    senderAvatar = identity.avatarUrl,
                    senderGender = identity.gender,
                    senderCountry = identity.country,
                    content = cleanText.take(1000),
                    replyToId = replyTo?.id,
                    replyToSender = replyTo?.senderName,
                    replyToText = replyTo?.content?.take(120),
                    createdAtMillis = System.currentTimeMillis(),
                    isPending = true
                )

                // Immediately show optimistic message
                _rawLiveChatMessages.value = (_rawLiveChatMessages.value + optimisticMessage)
                    .distinctBy { it.id }
                    .sortedBy { it.createdAtMillis }
                onSent()

                val sendResult = withContext(Dispatchers.IO) {
                    SupabaseSyncManager.sendPublicChatMessage(optimisticMessage)
                }
                sendResult.onSuccess { confirmed ->
                    _liveChatError.value = null
                    _rawLiveChatMessages.value = _rawLiveChatMessages.value
                        .filterNot { it.id == tempMessageId }
                        .plus(confirmed.copy(isPending = false))
                        .distinctBy { it.id }
                        .sortedBy { it.createdAtMillis }
                }.onFailure { err ->
                    // Remove failed optimistic message and surface real HTTP error in Snackbar
                    _rawLiveChatMessages.value = _rawLiveChatMessages.value.filterNot { it.id == tempMessageId }
                    emitMessage(err.message ?: "تعذر إرسال الرسالة، يرجى التحقق من اتصال الإنترنت")
                }
            } catch (e: Exception) {
                _rawLiveChatMessages.value = _rawLiveChatMessages.value.filterNot { it.id == tempMessageId }
                emitMessage("تعذر إرسال الرسالة: ${e.localizedMessage ?: "تحقق من الإنترنت"}")
            } finally {
                _isSendingLiveChat.value = false
            }
        }
    }

    fun reportLiveChatMessage(message: PublicChatMessage, reason: String) {
        val identity = getCurrentChatIdentity()
        val reporterId = identity?.uid ?: "anonymous_visitor"
        val reporterName = identity?.displayName ?: "زائر"

        viewModelScope.launch(Dispatchers.IO) {
            val result = SupabaseSyncManager.submitBlockOrReport(
                reporterId = reporterId,
                reporterName = reporterName,
                targetUserId = message.senderId,
                targetUserName = message.senderName,
                messageId = message.id,
                actionType = "report",
                reason = reason
            )
            result.onSuccess {
                emitMessage("تم إرسال البلاغ للإدارة بنجاح، شكراً لمساهمتك في الحفاظ على أمان الدردشة")
            }.onFailure {
                emitMessage("تعذر إرسال البلاغ حالياً، يرجى المحاولة لاحقاً")
            }
        }
    }

    fun reportPrivateConversation(
        conversationId: String,
        targetUserId: String,
        targetUserName: String,
        reason: String
    ) {
        val identity = getCurrentChatIdentity()
        val reporterId = identity?.uid ?: "anonymous_visitor"
        val reporterName = identity?.displayName ?: "زائر"

        viewModelScope.launch(Dispatchers.IO) {
            val result = SupabaseSyncManager.submitBlockOrReport(
                reporterId = reporterId,
                reporterName = reporterName,
                targetUserId = targetUserId.ifBlank { conversationId },
                targetUserName = targetUserName.ifBlank { "طرف المحادثة" },
                messageId = conversationId,
                actionType = "report",
                reason = "بلاغ محادثة خاصة: $reason"
            )
            result.onSuccess {
                emitMessage("تم استلام بلاغك بسرية تامة وسيتم مراجعته فوراً")
            }.onFailure {
                emitMessage("تعذر إرسال البلاغ حالياً، يرجى المحاولة لاحقاً")
            }
        }
    }

    fun reportMatchmakerProfile(
        matchmakerId: Long,
        matchmakerName: String,
        reason: String
    ) {
        val identity = getCurrentChatIdentity()
        val reporterId = identity?.uid ?: "anonymous_visitor"
        val reporterName = identity?.displayName ?: "زائر"

        viewModelScope.launch(Dispatchers.IO) {
            val result = SupabaseSyncManager.submitBlockOrReport(
                reporterId = reporterId,
                reporterName = reporterName,
                targetUserId = "matchmaker_$matchmakerId",
                targetUserName = matchmakerName,
                messageId = "profile_$matchmakerId",
                actionType = "report",
                reason = "بلاغ ملف خطابة: $reason"
            )
            result.onSuccess {
                emitMessage("تم إرسال البلاغ بنجاح وسيتم مراجعته بسرية تامة")
            }.onFailure {
                emitMessage("تعذر إرسال البلاغ حالياً، يرجى المحاولة لاحقاً")
            }
        }
    }

    fun blockLiveChatUser(
        targetUserId: String,
        targetUserName: String,
        messageId: String? = null
    ) {
        if (targetUserId.isBlank()) return
        val identity = getCurrentChatIdentity()
        if (identity != null && identity.uid == targetUserId) {
            emitMessage("لا يمكنك حظر نفسك")
            return
        }

        // Immediately hide messages locally
        val updatedBlocked = _blockedUserIds.value + targetUserId
        _blockedUserIds.value = updatedBlocked
        prefs.edit().putStringSet(KEY_BLOCKED_USER_IDS, updatedBlocked).apply()
        emitMessage("تم حظر ($targetUserName) وإخفاء جميع رسائله فوراً")

        val reporterId = identity?.uid ?: "anonymous_visitor"
        val reporterName = identity?.displayName ?: "زائر"
        viewModelScope.launch(Dispatchers.IO) {
            SupabaseSyncManager.submitBlockOrReport(
                reporterId = reporterId,
                reporterName = reporterName,
                targetUserId = targetUserId,
                targetUserName = targetUserName,
                messageId = messageId,
                actionType = "block",
                reason = "حظر مستخدم من الدردشة المباشرة"
            )
        }
    }

    fun uploadImageToSupabase(
        uri: Uri,
        folder: String = "general",
        onResult: (Result<String>) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val bytes = SupabaseSyncManager.compressImageUriToJpegBytes(getApplication(), uri)
            if (bytes == null) {
                val err = IllegalArgumentException("تعذر معالجة الصورة المختارة")
                emitMessage(err.message ?: "تعذر معالجة الصورة")
                withContext(Dispatchers.Main) {
                    onResult(Result.failure(err))
                }
                return@launch
            }
            val result = SupabaseSyncManager.uploadImageToSupabaseStorage(bytes, folder)
            result.onFailure { emitMessage(it.message ?: "تعذر رفع الصورة") }
            withContext(Dispatchers.Main) {
                onResult(result)
            }
        }
    }

    private fun loadMatchmakerData(matchmakerId: Long) {
        matchmakerDataJobs.forEach { it.cancel() }
        matchmakerDataJobs.clear()

        val savedUsername = _currentMatchmaker.value?.username
            ?: (prefs.getString(KEY_SESSION_MM_USERNAME, "") ?: "")
        FirestoreSyncManager.startConversationsSyncForMatchmaker(
            scope = viewModelScope,
            matchmakerId = matchmakerId,
            matchmakerUsername = savedUsername,
            messagingDao = messagingDao
        )

        matchmakerDataJobs += viewModelScope.launch {
            repository.getInquiriesForMatchmaker(matchmakerId).collect {
                _matchmakerInquiries.value = it
            }
        }
        matchmakerDataJobs += viewModelScope.launch {
            repository.getListingsForMatchmaker(matchmakerId).collect {
                _matchmakerListings.value = it
            }
        }
        matchmakerDataJobs += viewModelScope.launch {
            repository.observeMatchmakerById(matchmakerId).collect { mm ->
                if (mm != null) {
                    val prevUsername = _currentMatchmaker.value?.username
                    _currentMatchmaker.value = mm
                    if (_session.value.role == UserRole.MATCHMAKER) {
                        saveMatchmakerSessionToPrefs(mm)
                        if (prevUsername != mm.username) {
                            FirestoreSyncManager.startConversationsSyncForMatchmaker(
                                scope = viewModelScope,
                                matchmakerId = mm.id,
                                matchmakerUsername = mm.username,
                                messagingDao = messagingDao
                            )
                        }
                    }
                }
            }
        }
    }

    // Admin Operations
    fun adminCreateMatchmaker(
        username: String,
        pass: String,
        fullName: String,
        country: String,
        city: String,
        phone: String,
        whatsapp: String,
        bio: String,
        fee: String,
        rating: Double = 4.9,
        totalSuccessMatches: Int = 12,
        avatarUrl: String = "",
        onSuccess: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.createMatchmakerByAdmin(
                username = username,
                password = pass,
                fullName = fullName,
                country = country,
                city = city,
                phone = phone,
                whatsapp = whatsapp,
                bio = bio,
                fee = fee,
                rating = rating,
                totalSuccessMatches = totalSuccessMatches,
                avatarUrl = avatarUrl
            )
            result.onSuccess { id ->
                emitMessage("تم اعتماد وإنشاء حساب الخطابة $fullName بنجاح")
                onSuccess(id)
            }.onFailure { e ->
                emitMessage(e.message ?: "حدث خطأ أثناء إنشاء الحساب")
            }
        }
    }

    fun adminUpdateMatchmaker(
        updated: MatchmakerEntity,
        previousUsername: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.updateMatchmakerByAdmin(updated, previousUsername)
            result.onSuccess {
                if (_currentMatchmaker.value?.id == updated.id) {
                    _currentMatchmaker.value = updated
                    saveMatchmakerSessionToPrefs(updated)
                }
                emitMessage("تم حفظ وتحديث جميع بيانات الخطابة (${updated.fullName}) بنجاح")
                onSuccess()
            }.onFailure { e ->
                emitMessage(e.message ?: "تعذر تحديث بيانات الخطابة")
            }
        }
    }

    fun adminDeleteMatchmaker(id: Long) {
        viewModelScope.launch {
            repository.deleteMatchmaker(id)
            emitMessage("تم حذف حساب الخطابة وجميع عروضها المرتبطة بنجاح")
        }
    }

    fun adminDeleteListing(id: Long) {
        viewModelScope.launch {
            repository.deleteMarriageListing(id)
            emitMessage("تم حذف العرض المخالف بنجاح")
        }
    }

    fun adminClearAllDataPermanently() {
        viewModelScope.launch {
            repository.clearAllDataPermanently()
            emitMessage("تم حذف وتصفير كافة البيانات التجريبية والسابقة من الجهاز والسحابة نهائياً")
        }
    }

    fun adminUpdateAppName(newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) {
            emitMessage("يرجى كتابة اسم التطبيق الجديد أولاً")
            return
        }
        viewModelScope.launch {
            FirestoreSyncManager.updateAppNameInCloudAndLocal(clean)
            emitMessage("تم تحديث اسم التطبيق فوراً لدى جميع المستخدمين إلى: $clean")
        }
    }

    fun adminUpdateLauncherAlias(option: LauncherAliasOption) {
        if (_session.value.role != UserRole.ADMIN) return
        viewModelScope.launch {
            val applied = FirestoreSyncManager.updateLauncherAliasInCloudAndLocal(getApplication(), option)
            if (applied) {
                emitMessage("تم تغيير اسم الأيقونة في شاشة الهاتف إلى (${option.labelArabic}) بنجاح")
            } else {
                emitMessage("تم حفظ خيار اسم الأيقونة (${option.labelArabic}) بنجاح")
            }
        }
    }

    /**
     * Silent live configuration update: persists to Firestore and reflects immediately
     * for all users without displaying admin attribution.
     */
    fun adminUpdateRemoteConfig(
        feedbackMessage: String = "تم حفظ وتطبيق التعديلات بنجاح",
        transform: (com.example.data.model.AppRemoteConfig) -> com.example.data.model.AppRemoteConfig
    ) {
        if (_session.value.role != UserRole.ADMIN) return
        viewModelScope.launch {
            val updated = transform(appRemoteConfig.value)
            FirestoreSyncManager.updateAppRemoteConfigInCloudAndLocal(updated)
            if (feedbackMessage.isNotBlank()) {
                emitMessage(feedbackMessage)
            }
        }
    }

    fun adminPublishListing(
        listing: MarriageListingEntity,
        onSuccess: () -> Unit = {}
    ) {
        if (_session.value.role != UserRole.ADMIN) return
        viewModelScope.launch {
            val result = repository.adminCreateMarriageListing(listing)
            result.onSuccess {
                emitMessage("تم نشر عرض الزواج بنجاح")
                onSuccess()
            }.onFailure { err ->
                emitMessage(err.message ?: "تعذر نشر العرض")
            }
        }
    }

    fun adminUpdateListing(
        listing: MarriageListingEntity,
        onSuccess: () -> Unit = {}
    ) {
        if (_session.value.role != UserRole.ADMIN) return
        viewModelScope.launch {
            val result = repository.adminUpdateMarriageListing(listing)
            result.onSuccess {
                emitMessage("تم حفظ تعديلات العرض وتحديثه لدى الجميع")
                onSuccess()
            }.onFailure { err ->
                emitMessage(err.message ?: "تعذر تحديث العرض")
            }
        }
    }

    fun adminToggleListingActive(listing: MarriageListingEntity) {
        if (_session.value.role != UserRole.ADMIN) return
        viewModelScope.launch {
            val nextState = !listing.isActive
            repository.toggleListingStatus(listing.id, nextState)
            emitMessage(if (nextState) "تم إظهار العرض للجميع" else "تم إخفاء العرض من قائمة العروض")
        }
    }

    fun adminToggleListingPinned(listingId: Long) {
        if (_session.value.role != UserRole.ADMIN) return
        val currentlyPinned = listingId in appRemoteConfig.value.pinnedListingIds
        adminUpdateRemoteConfig(
            feedbackMessage = if (currentlyPinned) "تم إلغاء تثبيت العرض" else "تم تثبيت العرض في صدارة الصفحة الرئيسية"
        ) { cfg ->
            val nextSet = if (currentlyPinned) cfg.pinnedListingIds - listingId else cfg.pinnedListingIds + listingId
            cfg.copy(pinnedListingIds = nextSet)
        }
    }

    fun adminToggleMatchmakerVerified(matchmaker: MatchmakerEntity) {
        if (_session.value.role != UserRole.ADMIN) return
        viewModelScope.launch {
            val nextVerified = !matchmaker.isVerified
            repository.adminSetMatchmakerVerified(matchmaker, nextVerified)
            emitMessage(
                if (nextVerified) "تم توثيق حساب ${matchmaker.fullName}"
                else "تم إلغاء شارة التوثيق عن ${matchmaker.fullName}"
            )
        }
    }

    fun adminToggleFeaturedMatchmaker(matchmaker: MatchmakerEntity) {
        if (_session.value.role != UserRole.ADMIN) return
        val isCurrentlyFeatured = appRemoteConfig.value.featuredMatchmakerId == matchmaker.id
        adminUpdateRemoteConfig(
            feedbackMessage = if (isCurrentlyFeatured) {
                "تم إلغاء تمييز ${matchmaker.fullName}"
            } else {
                "تم تمييز ${matchmaker.fullName} في صدارة الدليل"
            }
        ) { cfg ->
            cfg.copy(featuredMatchmakerId = if (isCurrentlyFeatured) 0L else matchmaker.id)
        }
    }

    fun adminUpdateInquiryStatus(inquiryId: Long, status: String) {
        if (_session.value.role != UserRole.ADMIN) return
        viewModelScope.launch {
            repository.updateInquiryStatus(inquiryId, status)
            emitMessage("تم تحديث حالة الطلب إلى: $status")
        }
    }

    fun adminDeleteInquiry(inquiryId: Long) {
        if (_session.value.role != UserRole.ADMIN) return
        viewModelScope.launch {
            repository.deleteInquiry(inquiryId)
            emitMessage("تم حذف الطلب بنجاح")
        }
    }

    fun adminDeletePublicChatMessage(messageId: String) {
        if (_session.value.role != UserRole.ADMIN) return
        viewModelScope.launch {
            _rawLiveChatMessages.value = _rawLiveChatMessages.value.filterNot { it.id == messageId }
            val result = SupabaseSyncManager.deletePublicChatMessage(messageId)
            result.onSuccess {
                emitMessage("تم حذف الرسالة من الدردشة للجميع")
            }.onFailure { err ->
                emitMessage(err.message ?: "تعذر حذف الرسالة من الخادم")
                refreshLiveChatMessages(silent = true)
            }
        }
    }

    fun adminClearAllPublicChatMessages() {
        if (_session.value.role != UserRole.ADMIN) return
        viewModelScope.launch {
            _rawLiveChatMessages.value = emptyList()
            val result = SupabaseSyncManager.clearAllPublicChatMessages()
            result.onSuccess {
                emitMessage("تم تنظيف سجل الدردشة المباشرة بالكامل")
            }.onFailure { err ->
                emitMessage(err.message ?: "تعذر تنظيف الدردشة")
                refreshLiveChatMessages(silent = true)
            }
        }
    }

    fun adminBanUserGlobally(userId: String, displayName: String) {
        if (_session.value.role != UserRole.ADMIN) return
        val cleanUid = userId.trim()
        if (cleanUid.isBlank() || cleanUid == "admin_official") return
        val cleanName = displayName.trim().ifBlank { cleanUid }
        adminUpdateRemoteConfig(
            feedbackMessage = "تم حظر العضو ($cleanName) من إرسال الرسائل على مستوى التطبيق"
        ) { cfg ->
            cfg.copy(
                bannedUserIds = cfg.bannedUserIds + cleanUid,
                bannedUserNames = cfg.bannedUserNames + (cleanUid to cleanName)
            )
        }
    }

    fun adminUnbanUserGlobally(userId: String) {
        if (_session.value.role != UserRole.ADMIN) return
        val cleanUid = userId.trim()
        adminUpdateRemoteConfig(
            feedbackMessage = "تم رفع الحظر عن العضو بنجاح"
        ) { cfg ->
            cfg.copy(
                bannedUserIds = cfg.bannedUserIds - cleanUid,
                bannedUserNames = cfg.bannedUserNames - cleanUid
            )
        }
    }

    fun syncCloudData() {
        viewModelScope.launch {
            emitMessage("جاري المزامنة مع سحابة فايربيس (Firestore)...")
            try {
                FirestoreSyncManager.syncFromCloud(database.matchmakerDao(), database.marriageListingDao())
                emitMessage("تمت المزامنة السحابية بنجاح وتحديث كافة البيانات")
            } catch (e: Exception) {
                emitMessage("تعذر المزامنة: ${e.message}")
            }
        }
    }

    // Matchmaker Operations
    fun updateMatchmakerProfile(
        phone: String,
        whatsapp: String,
        bio: String,
        fee: String,
        city: String,
        country: String
    ) {
        val current = _currentMatchmaker.value ?: return
        viewModelScope.launch {
            val updated = current.copy(
                phone = phone,
                whatsapp = whatsapp,
                bio = bio,
                consultationFee = fee,
                city = city,
                country = country
            )
            repository.updateMatchmakerProfile(updated)
            _currentMatchmaker.value = updated
            saveMatchmakerSessionToPrefs(updated)
            emitMessage("تم تحديث بيانات الملف الشخصي بنجاح")
        }
    }

    private val _isSubmittingListing = MutableStateFlow(false)
    val isSubmittingListing: StateFlow<Boolean> = _isSubmittingListing.asStateFlow()

    fun createListing(
        listing: MarriageListingEntity,
        onError: (String) -> Unit = {},
        onSuccess: () -> Unit
    ) {
        if (_isSubmittingListing.value) return
        _isSubmittingListing.value = true
        viewModelScope.launch {
            try {
                val result = repository.createMarriageListing(listing)
                result.onSuccess {
                    emitMessage("تم نشر عرض الزواج بنجاح")
                    onSuccess()
                }.onFailure { err ->
                    val msg = err.message ?: "عذراً، لا يمكن نشر هذا الطلب لأنه مطابق لطلب آخر قمتِ بنشره مسبقاً. يرجى كتابة مواصفات طلب جديد ومختلف."
                    emitMessage(msg)
                    onError(msg)
                }
            } finally {
                _isSubmittingListing.value = false
            }
        }
    }

    fun updateListing(
        listing: MarriageListingEntity,
        onError: (String) -> Unit = {},
        onSuccess: () -> Unit
    ) {
        if (_isSubmittingListing.value) return
        _isSubmittingListing.value = true
        viewModelScope.launch {
            try {
                val result = repository.updateMarriageListing(listing)
                result.onSuccess {
                    emitMessage("تم تحديث عرض الزواج بنجاح")
                    onSuccess()
                }.onFailure { err ->
                    val msg = err.message ?: "عذراً، لا يمكن نشر هذا الطلب لأنه مطابق لطلب آخر قمتِ بنشره مسبقاً. يرجى كتابة مواصفات طلب جديد ومختلف."
                    emitMessage(msg)
                    onError(msg)
                }
            } finally {
                _isSubmittingListing.value = false
            }
        }
    }

    fun deleteListing(id: Long) {
        viewModelScope.launch {
            repository.deleteMarriageListing(id)
            emitMessage("تم حذف العرض بنجاح")
        }
    }

    fun toggleListingActive(id: Long, isActive: Boolean) {
        viewModelScope.launch {
            repository.toggleListingStatus(id, isActive)
            emitMessage(if (isActive) "تم تفعيل العرض" else "تم إيقاف ظهور العرض مؤقتاً")
        }
    }

    fun updateInquiryStatus(id: Long, status: String) {
        viewModelScope.launch {
            repository.updateInquiryStatus(id, status)
            emitMessage("تم تحديث حالة الطلب إلى: $status")
        }
    }

    // Visitor Operations
    fun toggleFeedOnlyFavorites() {
        _feedOnlyFavorites.value = !_feedOnlyFavorites.value
    }

    fun setFeedOnlyFavorites(only: Boolean) {
        _feedOnlyFavorites.value = only
    }

    private fun loadBookmarkedIds(): Set<Long> {
        val stringSet = prefs.getStringSet("bookmarked_listing_ids", emptySet()) ?: emptySet()
        return stringSet.mapNotNull { it.toLongOrNull() }.toSet()
    }

    private fun loadMyInquiryIds(): Set<Long> {
        val stringSet = prefs.getStringSet("my_inquiry_ids", emptySet()) ?: emptySet()
        return stringSet.mapNotNull { it.toLongOrNull() }.toSet()
    }

    fun toggleBookmark(listingId: Long) {
        val current = _bookmarkedIds.value.toMutableSet()
        val isAdded: Boolean
        if (current.contains(listingId)) {
            current.remove(listingId)
            isAdded = false
        } else {
            current.add(listingId)
            isAdded = true
        }
        _bookmarkedIds.value = current
        prefs.edit().putStringSet("bookmarked_listing_ids", current.map { it.toString() }.toSet()).apply()
        emitMessage(if (isAdded) "تم حفظ العرض في المفضلة بنجاح ❤️" else "تمت إزالة العرض من المفضلة")
    }

    fun isBookmarked(listingId: Long): Boolean {
        return _bookmarkedIds.value.contains(listingId)
    }

    fun sendDirectInquiry(
        matchmakerId: Long,
        listingId: Long?,
        senderName: String,
        senderPhone: String,
        senderGender: String,
        senderAge: Int,
        senderCountry: String,
        senderCity: String,
        senderMaritalStatus: String,
        specifications: String,
        notes: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val inquiry = DirectInquiryEntity(
                matchmakerId = matchmakerId,
                listingId = listingId,
                senderName = senderName.trim(),
                senderPhone = senderPhone.trim(),
                senderGender = senderGender,
                senderAge = senderAge,
                senderCountry = senderCountry,
                senderCity = senderCity,
                senderMaritalStatus = senderMaritalStatus,
                specificationsRequested = specifications.trim(),
                notes = notes.trim(),
                status = "جديد"
            )
            val newId = repository.submitInquiry(inquiry)
            val currentInquiries = _myInquiryIds.value.toMutableSet()
            currentInquiries.add(newId)
            _myInquiryIds.value = currentInquiries
            prefs.edit().putStringSet("my_inquiry_ids", currentInquiries.map { it.toString() }.toSet()).apply()

            emitMessage("تم إرسال طلبك ومواصفاتك إلى الخطابة بنجاح، ستتواصل معك في أقرب وقت.")
            onSuccess()
        }
    }

    // Reviews & Testimonials
    fun getReviewsForMatchmaker(matchmakerId: Long): Flow<List<com.example.data.model.MatchmakerReviewEntity>> {
        return repository.getReviewsForMatchmaker(matchmakerId)
    }

    fun submitReview(
        matchmakerId: Long,
        name: String,
        role: String,
        rating: Int,
        comment: String,
        onSuccess: () -> Unit
    ) {
        if (name.isBlank() || comment.isBlank()) {
            emitMessage("يرجى ملء الاسم والتجربة بشكل كامل")
            return
        }
        viewModelScope.launch {
            val review = com.example.data.model.MatchmakerReviewEntity(
                matchmakerId = matchmakerId,
                reviewerName = name.trim(),
                reviewerRole = role.ifBlank { "تجربة توفيق معتمدة" },
                rating = rating.coerceIn(1, 5),
                comment = comment.trim()
            )
            repository.addReview(review)
            emitMessage("شكراً لك! تم نشر تقييمك وتجربتك بنجاح ومشاركتها مع الأعضاء.")
            onSuccess()
        }
    }

    // Smart Compatibility Algorithm (مستشار التوافق والبحث الذكي)
    fun calculateCompatibilityList(
        seekingGender: String, // "عروس" or "عريس"
        myAge: Int,
        myCountry: String,
        myCity: String,
        targetMinAge: Int,
        targetMaxAge: Int,
        targetCountry: String,
        targetCity: String,
        targetMaritalStatus: String,
        targetTribe: String
    ): List<CompatibilityResult> {
        val listings = allActiveListings.value
        val wantBride = seekingGender.contains("عروس") || seekingGender.contains("أنثى")

        return listings.mapNotNull { item ->
            val l = item.listing
            // Gender must match the requested partner category
            if (l.isBrideListing != wantBride) return@mapNotNull null

            var score = 30 // Base compatibility baseline
            val reasons = mutableListOf<String>()

            // 1. Age matching (Up to +25)
            if (l.age in targetMinAge..targetMaxAge) {
                score += 25
                reasons.add("العمر مناسب تماماً (${l.age} سنة)")
            } else if (kotlin.math.abs(l.age - targetMinAge) <= 2 || kotlin.math.abs(l.age - targetMaxAge) <= 2) {
                score += 15
                reasons.add("العمر قريب جداً من المطلوب (${l.age} سنة)")
            }

            // 2. Geographic matching (Up to +20)
            if (targetCountry == "الكل" || matchesArabicCountryFilter(targetCountry, l.country, l.city, l.nationality, l.title)) {
                val matchesCityNorm = targetCity == "الكل" ||
                    normalizeArabicText(l.city).contains(normalizeArabicText(targetCity)) ||
                    normalizeArabicText(l.city).contains(normalizeArabicText(myCity))
                if (matchesCityNorm) {
                    score += 20
                    reasons.add("توافق المدينة الجغرافي (${l.city})")
                } else {
                    score += 12
                    reasons.add("توافق في البلد نفسه (${formatShortCountryName(l.country)})")
                }
            }

            // 3. Marital status preference (Up to +15)
            if (targetMaritalStatus == "الكل" || l.maritalStatus.contains(targetMaritalStatus) || targetMaritalStatus.contains(l.maritalStatus)) {
                score += 15
                reasons.add("الحالة الاجتماعية المطلوبة (${l.maritalStatus})")
            }

            // 4. Tribe / lineage preference (Up to +10)
            if (targetTribe == "الكل" || targetTribe == "لا مانع") {
                score += 10
            } else if (l.tribeFamily.contains(targetTribe, ignoreCase = true)) {
                score += 10
                reasons.add("النسب المطلوب (${l.tribeFamily})")
            }

            // Cap score at 99%
            val finalScore = score.coerceIn(40, 99)
            CompatibilityResult(
                listingWithMatchmaker = item,
                scorePercentage = finalScore,
                matchReasons = reasons
            )
        }.sortedByDescending { it.scorePercentage }
    }

    private fun emitMessage(msg: String) {
        viewModelScope.launch {
            _messageEvents.emit(msg)
        }
    }

    override fun onCleared() {
        super.onCleared()
        playBillingManager.endConnection()
    }
}

data class CompatibilityResult(
    val listingWithMatchmaker: ListingWithMatchmaker,
    val scorePercentage: Int,
    val matchReasons: List<String>
)

