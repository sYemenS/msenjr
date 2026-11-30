package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.billing.PlayBillingManager
import com.example.data.local.AppDatabase
import com.example.data.model.ChatMessageEntity
import com.example.data.model.ConversationEntity
import com.example.data.model.DirectInquiryEntity
import com.example.data.model.LauncherAliasOption
import com.example.data.model.ListingWithMatchmaker
import com.example.data.model.MarriageListingEntity
import com.example.data.model.MatchmakerEntity
import com.example.data.model.UserRole
import com.example.data.model.UserSession
import com.example.data.model.formatShortCountryName
import com.example.data.model.matchesArabicCountryFilter
import com.example.data.model.normalizeArabicText
import com.example.data.remote.CloudStatus
import com.example.data.remote.FirestoreSyncManager
import com.example.data.repository.MatchmakerRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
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

    // Raw Streams from DB
    val allActiveListings: StateFlow<List<ListingWithMatchmaker>> = repository.allActiveListings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMatchmakers: StateFlow<List<MatchmakerEntity>> = repository.allMatchmakers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminAllListings: StateFlow<List<ListingWithMatchmaker>> = repository.allListingsAdmin
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminAllInquiries: StateFlow<List<DirectInquiryEntity>> = repository.allInquiriesAdmin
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
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarkedListings: StateFlow<List<ListingWithMatchmaker>> = combine(
        allActiveListings,
        _bookmarkedIds
    ) { listings, ids ->
        listings.filter { it.listing.id in ids }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Statistics for badges & hero banners
    val statsSuccessMatches: StateFlow<Int> = allMatchmakers.map { list ->
        list.sumOf { it.totalSuccessMatches }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 650)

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
    }

    // Filtered Listings for Feed
    val filteredListings: StateFlow<List<ListingWithMatchmaker>> = combine(
        allActiveListings,
        _feedFilters,
        _feedOnlyFavorites,
        _bookmarkedIds
    ) { listings, filtersTuple, onlyFavs, favIds ->
        val (country, city, gender, marital, search) = filtersTuple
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
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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
        _dirSearch
    ) { matchmakers, country, city, search ->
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
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Matchmaker Inquiries
    private val _matchmakerInquiries = MutableStateFlow<List<DirectInquiryEntity>>(emptyList())
    val matchmakerInquiries: StateFlow<List<DirectInquiryEntity>> = _matchmakerInquiries.asStateFlow()

    // Matchmaker Listings
    private val _matchmakerListings = MutableStateFlow<List<ListingWithMatchmaker>>(emptyList())
    val matchmakerListings: StateFlow<List<ListingWithMatchmaker>> = _matchmakerListings.asStateFlow()

    val cloudStatus: StateFlow<CloudStatus> = FirestoreSyncManager.cloudStatus
    val cloudStatusMessage: StateFlow<String> = FirestoreSyncManager.statusMessage
    val appName: StateFlow<String> = FirestoreSyncManager.appName
    val activeLauncherAlias: StateFlow<LauncherAliasOption> = FirestoreSyncManager.activeLauncherAlias

    // Real-Time In-App Messaging State
    private val messagingDao = database.messagingDao()

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _showEmailVerificationRequiredDialog = MutableStateFlow(false)
    val showEmailVerificationRequiredDialog: StateFlow<Boolean> = _showEmailVerificationRequiredDialog.asStateFlow()

    private val _isAuthLoading = MutableStateFlow(false)
    val isAuthLoading: StateFlow<Boolean> = _isAuthLoading.asStateFlow()

    val userConversations: StateFlow<List<ConversationEntity>> = combine(
        _session,
        _currentMatchmaker
    ) { sess, mm ->
        sess to mm
    }.flatMapLatest { (sess, mm) ->
        when (sess.role) {
            UserRole.VISITOR -> {
                if (sess.isVerifiedVisitor) {
                    messagingDao.getConversationsForVisitor(sess.visitorUid)
                } else {
                    flowOf(emptyList())
                }
            }
            UserRole.MATCHMAKER -> {
                val mmId = mm?.id ?: sess.matchmakerId ?: -1L
                val mmUsername = mm?.username ?: (prefs.getString(KEY_SESSION_MM_USERNAME, "") ?: "")
                if (mmId > 0L || mmUsername.isNotBlank()) {
                    messagingDao.getConversationsForMatchmaker(mmId, mmUsername)
                } else {
                    flowOf(emptyList())
                }
            }
            UserRole.ADMIN -> {
                messagingDao.getAllConversations()
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalUnreadMessagesCount: StateFlow<Int> = combine(
        userConversations,
        _session
    ) { convs, sess ->
        when (sess.role) {
            UserRole.VISITOR -> if (sess.isVerifiedVisitor) convs.sumOf { it.unreadByVisitor } else 0
            UserRole.MATCHMAKER -> convs.sumOf { it.unreadByMatchmaker }
            UserRole.ADMIN -> 0
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val activeConversation: StateFlow<ConversationEntity?> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(null)
            else messagingDao.observeConversationById(convId)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeConversationMessages: StateFlow<List<ChatMessageEntity>> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else messagingDao.getMessagesForConversation(convId)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        FirestoreSyncManager.init(application)
        FirestoreSyncManager.startRealtimeSync(
            viewModelScope,
            database.matchmakerDao(),
            database.marriageListingDao()
        )
        // Immediately subscribe to saved matchmaker's live streams if a matchmaker session is persisted
        val initialSession = _session.value
        if (initialSession.role == UserRole.MATCHMAKER && initialSession.matchmakerId != null && initialSession.matchmakerId > 0L) {
            loadMatchmakerData(initialSession.matchmakerId)
        } else if (initialSession.role == UserRole.ADMIN) {
            FirestoreSyncManager.startConversationsSyncForAdmin(viewModelScope, messagingDao)
        } else if (initialSession.isVerifiedVisitor) {
            FirestoreSyncManager.startConversationsSyncForVisitor(
                viewModelScope,
                initialSession.visitorUid,
                messagingDao
            )
        }
        viewModelScope.launch {
            repository.checkAndSeedIfEmpty()
            // Re-verify and refresh persisted session from DB/Cloud after initial seed/sync
            val currentSess = _session.value
            if (currentSess.role == UserRole.MATCHMAKER) {
                val savedId = currentSess.matchmakerId ?: prefs.getLong(KEY_SESSION_MM_ID, -1L)
                val savedUsername = prefs.getString(KEY_SESSION_MM_USERNAME, "") ?: ""
                val dbMatchmaker = when {
                    savedId > 0L -> repository.getMatchmakerById(savedId)
                        ?: if (savedUsername.isNotBlank()) repository.getMatchmakerByUsername(savedUsername) else null
                    savedUsername.isNotBlank() -> repository.getMatchmakerByUsername(savedUsername)
                    else -> null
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
                    // Ensure cached matchmaker exists in local Room so listings/profile work seamlessly offline
                    val snapshot = _currentMatchmaker.value!!
                    loadMatchmakerData(snapshot.id)
                }
            } else if (currentSess.role == UserRole.VISITOR) {
                syncFirebaseAuthVisitorOnStartup()
            }
        }
    }

    private suspend fun syncFirebaseAuthVisitorOnStartup() {
        try {
            val authUser = FirebaseAuth.getInstance().currentUser
            if (authUser != null) {
                try {
                    authUser.reload().await()
                } catch (_: Exception) {
                    // Ignore offline reload error and rely on cached user state
                }
                val refreshed = FirebaseAuth.getInstance().currentUser
                if (refreshed != null && refreshed.isEmailVerified) {
                    val uid = refreshed.uid
                    val email = refreshed.email ?: prefs.getString(KEY_SESSION_VISITOR_EMAIL, "") ?: ""
                    val cloudName = FirestoreSyncManager.fetchVerifiedVisitorNameFromCloud(uid)
                    val savedName = prefs.getString("visitor_name_for_$uid", null)
                        ?: prefs.getString(KEY_SESSION_VISITOR_NAME, null)
                    val finalName = cloudName
                        ?: refreshed.displayName?.takeIf { it.isNotBlank() }
                        ?: savedName?.takeIf { it.isNotBlank() && it != "زائر كريم" }
                        ?: email.substringBefore("@").ifBlank { "زائر موثق" }

                    val verifiedSession = UserSession(
                        role = UserRole.VISITOR,
                        visitorName = finalName,
                        visitorUid = uid,
                        visitorEmail = email,
                        isEmailVerified = true
                    )
                    _session.value = verifiedSession
                    saveVerifiedVisitorSessionToPrefs(uid, finalName, email)
                    FirestoreSyncManager.saveVerifiedVisitorToCloud(uid, finalName, email)
                    FirestoreSyncManager.startConversationsSyncForVisitor(viewModelScope, uid, messagingDao)
                }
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
     * Visitor Registration via FirebaseAuth with Mandatory Email Verification (`sendEmailVerification()`).
     * Does NOT activate the user session until the user verifies their email link.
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
        if (cleanName.isBlank()) {
            val msg = "يرجى إدخال الاسم أو الكنية"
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
                if (user != null) {
                    prefs.edit()
                        .putString("visitor_name_for_${user.uid}", cleanName)
                        .putString("visitor_name_for_email_${cleanEmail.lowercase()}", cleanName)
                        .apply()
                    try {
                        val profileUpdates = UserProfileChangeRequest.Builder()
                            .setDisplayName(cleanName)
                            .build()
                        user.updateProfile(profileUpdates).await()
                    } catch (_: Exception) {}

                    user.sendEmailVerification().await()
                    // Keep user signed out of active app session until verified
                    auth.signOut()

                    val verificationMessage = "تم إرسال رابط التفعيل إلى بريدك الإلكتروني. يرجى فتح بريدك (وتفقد الرسائل غير المرغوب فيها Spam/Junk) والضغط على رابط التأكيد ثم العودة لتسجيل الدخول."
                    emitMessage("تم إرسال رابط التفعيل إلى بريدك الإلكتروني بنجاح")
                    onVerificationSent(verificationMessage)
                } else {
                    val msg = "تعذر إنشاء الحساب، يرجى المحاولة مرة أخرى"
                    emitMessage(msg)
                    onError(msg)
                }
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
     * Visitor Sign-In via FirebaseAuth with Mandatory `user.isEmailVerified` enforcement.
     * If `isEmailVerified == false`, blocks login and triggers `onUnverifiedBlocked`.
     */
    fun loginVisitorWithEmail(
        email: String,
        password: String,
        fallbackName: String = "",
        onVerifiedSuccess: () -> Unit,
        onUnverifiedBlocked: (String) -> Unit,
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

                try {
                    user.reload().await()
                } catch (_: Exception) {}

                val refreshedUser = auth.currentUser ?: user
                if (!refreshedUser.isEmailVerified) {
                    // Strictly block login when email is not verified
                    val unverifiedMsg = "بريدك الإلكتروني ($cleanEmail) غير مؤكد بعد. يرجى فتح بريدك الإلكتروني (أو مجلد Spam/Junk) والضغط على رابط التفعيل أولاً."
                    emitMessage("يرجى تأكيد بريدك الإلكتروني أولاً لتفعيل الدخول")
                    onUnverifiedBlocked(unverifiedMsg)
                    return@launch
                }

                // Email is verified! Activate session and persist in Firestore `users` collection
                completeVerifiedVisitorLogin(
                    uid = refreshedUser.uid,
                    email = refreshedUser.email ?: cleanEmail,
                    displayName = refreshedUser.displayName,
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

    /**
     * Resends the verification email (`user.sendEmailVerification()`) for an unverified account.
     */
    fun resendVerificationEmail(
        email: String,
        password: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val cleanEmail = email.trim()
        _isAuthLoading.value = true
        viewModelScope.launch {
            try {
                val auth = FirebaseAuth.getInstance()
                auth.setLanguageCode("ar")
                val currentUser = auth.currentUser
                val targetUser = if (currentUser != null && currentUser.email.equals(cleanEmail, ignoreCase = true)) {
                    currentUser
                } else if (cleanEmail.isNotBlank() && password.isNotBlank()) {
                    auth.signInWithEmailAndPassword(cleanEmail, password).await().user
                } else {
                    currentUser
                }

                if (targetUser != null) {
                    targetUser.sendEmailVerification().await()
                    val msg = "تمت إعادة إرسال رابط التأكيد إلى ($cleanEmail) بنجاح. يرجى تفقد صندوق الوارد والرسائل غير المرغوب فيها (Spam/Junk)."
                    emitMessage("تمت إعادة إرسال رابط التأكيد إلى بريدك الإلكتروني")
                    onResult(true, msg)
                } else {
                    val msg = "يرجى إدخال البريد الإلكتروني وكلمة المرور لإعادة إرسال رابط التفعيل."
                    emitMessage(msg)
                    onResult(false, msg)
                }
            } catch (e: Exception) {
                val msg = translateFirebaseAuthError(e)
                emitMessage(msg)
                onResult(false, msg)
            } finally {
                _isAuthLoading.value = false
            }
        }
    }

    /**
     * Reloads the FirebaseUser (`user.reload()`) and immediately completes login if `user.isEmailVerified == true`.
     */
    fun verifyPendingEmailNow(
        email: String,
        password: String,
        fallbackName: String = "",
        onVerifiedSuccess: () -> Unit,
        onStillUnverified: (String) -> Unit
    ) {
        val cleanEmail = email.trim()
        _isAuthLoading.value = true
        viewModelScope.launch {
            try {
                val auth = FirebaseAuth.getInstance()
                val currentUser = auth.currentUser
                val userToCheck = if (currentUser != null && (cleanEmail.isBlank() || currentUser.email.equals(cleanEmail, ignoreCase = true))) {
                    currentUser
                } else if (cleanEmail.isNotBlank() && password.isNotBlank()) {
                    auth.signInWithEmailAndPassword(cleanEmail, password).await().user
                } else {
                    currentUser
                }

                if (userToCheck == null) {
                    val msg = "يرجى إدخال البريد الإلكتروني وكلمة المرور للتحقق من حالة التفعيل."
                    emitMessage(msg)
                    onStillUnverified(msg)
                    return@launch
                }

                userToCheck.reload().await()
                val refreshed = auth.currentUser ?: userToCheck
                if (refreshed.isEmailVerified) {
                    completeVerifiedVisitorLogin(
                        uid = refreshed.uid,
                        email = refreshed.email ?: cleanEmail,
                        displayName = refreshed.displayName,
                        fallbackName = fallbackName
                    )
                    onVerifiedSuccess()
                } else {
                    val msg = "لم يتم تأكيد البريد الإلكتروني بعد. يرجى الضغط على الرابط الموجود في الرسالة المرسلة إلى بريدك (تحقق من Spam/Junk) ثم المحاولة مرة أخرى."
                    emitMessage("لم يتم تأكيد البريد بعد، يرجى الضغط على رابط التفعيل في بريدك")
                    onStillUnverified(msg)
                }
            } catch (e: Exception) {
                val msg = translateFirebaseAuthError(e)
                emitMessage(msg)
                onStillUnverified(msg)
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
        ).firstOrNull() ?: email.substringBefore("@").ifBlank { "عضو موثق" }

        val verifiedSession = UserSession(
            role = UserRole.VISITOR,
            visitorName = resolvedName,
            visitorUid = uid,
            visitorEmail = email,
            isEmailVerified = true
        )
        _session.value = verifiedSession
        saveVerifiedVisitorSessionToPrefs(uid, resolvedName, email)
        FirestoreSyncManager.saveVerifiedVisitorToCloud(uid, resolvedName, email)
        FirestoreSyncManager.startConversationsSyncForVisitor(viewModelScope, uid, messagingDao)
        emitMessage("مرحباً بك $resolvedName! تم تأكيد بريدك الإلكتروني وتفعيل ميزة مراسلة الخطابات")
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

    /**
     * Checks if the user is allowed to message matchmakers in-app.
     * - If logged in as a verified visitor: creates/opens `conv_${visitorUid}_${matchmaker.id}` and navigates to chat.
     * - If logged in as a matchmaker: opens the messages tab.
     * - If unauthenticated or unverified visitor: shows the Email Verification Required dialog.
     */
    fun startOrOpenConversationWithMatchmaker(
        matchmaker: MatchmakerEntity,
        listing: MarriageListingEntity? = null,
        onOpenChatScreen: () -> Unit
    ) {
        val currentSess = _session.value
        when {
            currentSess.isVerifiedVisitor -> {
                val convId = "conv_${currentSess.visitorUid}_${matchmaker.id}"
                val newConv = ConversationEntity(
                    id = convId,
                    visitorUid = currentSess.visitorUid,
                    visitorName = currentSess.visitorName.ifBlank { currentSess.visitorEmail.substringBefore("@") },
                    visitorEmail = currentSess.visitorEmail,
                    matchmakerId = matchmaker.id,
                    matchmakerUsername = matchmaker.username,
                    matchmakerName = matchmaker.fullName,
                    listingId = listing?.id,
                    listingTitle = listing?.title,
                    lastMessage = "",
                    lastMessageAt = System.currentTimeMillis()
                )
                viewModelScope.launch {
                    val ensured = FirestoreSyncManager.ensureConversationInCloudAndLocal(newConv, messagingDao)
                    openConversation(ensured.id)
                }
                onOpenChatScreen()
            }
            currentSess.role == UserRole.MATCHMAKER || currentSess.role == UserRole.ADMIN -> {
                onOpenChatScreen()
            }
            else -> {
                _showEmailVerificationRequiredDialog.value = true
            }
        }
    }

    fun openConversation(conversationId: String) {
        if (conversationId.isBlank()) return
        _activeConversationId.value = conversationId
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
        if (readerRole == "visitor" || readerRole == "matchmaker") {
            viewModelScope.launch {
                FirestoreSyncManager.markConversationAsReadInCloudAndLocal(
                    conversationId = conversationId,
                    readerRole = readerRole,
                    messagingDao = messagingDao
                )
            }
        }
    }

    fun closeActiveConversation() {
        _activeConversationId.value = null
        FirestoreSyncManager.stopActiveChatMessagesSync()
    }

    fun sendChatMessage(text: String) {
        val cleanText = text.trim()
        if (cleanText.isBlank()) return
        val convId = _activeConversationId.value ?: return
        val currentSess = _session.value
        val mm = _currentMatchmaker.value

        viewModelScope.launch {
            val conv = messagingDao.getConversationById(convId) ?: return@launch
            val (senderId, senderName, senderRole) = when (currentSess.role) {
                UserRole.MATCHMAKER -> {
                    val idStr = mm?.username?.takeIf { it.isNotBlank() }
                        ?: (currentSess.matchmakerId?.toString() ?: conv.matchmakerId.toString())
                    val nameStr = mm?.fullName ?: currentSess.matchmakerName ?: conv.matchmakerName
                    Triple(idStr, nameStr, "matchmaker")
                }
                UserRole.VISITOR -> {
                    if (!currentSess.isVerifiedVisitor) {
                        _showEmailVerificationRequiredDialog.value = true
                        return@launch
                    }
                    Triple(
                        currentSess.visitorUid,
                        currentSess.visitorName.ifBlank { conv.visitorName },
                        "visitor"
                    )
                }
                UserRole.ADMIN -> {
                    Triple("admin", "إدارة المنصة", "matchmaker")
                }
            }

            val message = ChatMessageEntity(
                id = "msg_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}",
                conversationId = conv.id,
                senderId = senderId,
                senderName = senderName,
                senderRole = senderRole,
                text = cleanText,
                status = "sent",
                createdAt = System.currentTimeMillis()
            )
            FirestoreSyncManager.sendChatMessageToCloudAndLocal(
                conversation = conv,
                message = message,
                messagingDao = messagingDao
            )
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
        viewModelScope.launch {
            val applied = FirestoreSyncManager.updateLauncherAliasInCloudAndLocal(getApplication(), option)
            if (applied) {
                emitMessage("تم تغيير اسم الأيقونة في شاشة الهاتف إلى (${option.labelArabic}) بنجاح")
            } else {
                emitMessage("تم حفظ خيار اسم الأيقونة (${option.labelArabic}) بنجاح")
            }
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

