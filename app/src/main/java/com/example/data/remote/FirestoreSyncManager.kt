package com.example.data.remote

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.data.local.DirectInquiryDao
import com.example.data.local.MarriageListingDao
import com.example.data.local.MatchmakerDao
import com.example.data.local.MessagingDao
import com.example.data.model.ChatMessageCodec
import com.example.data.model.ChatMessageEntity
import com.example.data.model.ConversationEntity
import com.example.data.model.DEFAULT_DYNAMIC_APP_NAME
import com.example.data.model.LauncherAliasOption
import com.example.data.model.LauncherIconAliasManager
import com.example.data.model.MarriageListingEntity
import com.example.data.model.MatchmakerEntity
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

enum class CloudStatus {
    INITIALIZING,
    CONNECTED_LIVE,
    SYNCING,
    OFFLINE_LOCAL,
    PERMISSION_DENIED
}

/**
 * Handles real-time bi-directional synchronization between local Room database
 * and Firebase Cloud Firestore over the internet.
 * Guarantees that admin deletions are permanent and reflected in the cloud immediately.
 */
object FirestoreSyncManager {

    private const val TAG = "FirestoreSyncManager"
    const val COLLECTION_MATCHMAKERS = "matchmakers"
    const val COLLECTION_LISTINGS = "marriage_listings"
    const val COLLECTION_TOMBSTONES = "tombstones"
    const val COLLECTION_APP_CONFIG = "app_config"
    const val DOC_GENERAL_SETTINGS = "general_settings"
    const val COLLECTION_USERS = "users"
    const val COLLECTION_CONVERSATIONS = "conversations"
    const val COLLECTION_MESSAGES = "messages"

    private const val KEY_DYNAMIC_APP_NAME = "dynamic_app_name"
    private const val KEY_ACTIVE_LAUNCHER_ALIAS = "active_launcher_alias"
    private const val KEY_REMOTE_CONFIG_JSON = "app_remote_config_json"
    private const val KEY_BACKUP_CONVERSATIONS_JSON = "backup_conversations_json"
    private const val KEY_BACKUP_MESSAGES_JSON = "backup_messages_json"
    private const val TARGET_PROJECT_ID = "aistudioarabmatchmakerzwjapp"

    private var appContext: Context? = null
    private var prefs: SharedPreferences? = null

    private var matchmakerListener: ListenerRegistration? = null
    private var listingListener: ListenerRegistration? = null
    private var configListener: ListenerRegistration? = null
    private var conversationsPrimaryListener: ListenerRegistration? = null
    private var conversationsSecondaryListener: ListenerRegistration? = null
    private var activeMessagesTopListener: ListenerRegistration? = null
    private var activeMessagesSubListener: ListenerRegistration? = null
    private var activeConversationTypingListener: ListenerRegistration? = null

    private val _cloudStatus = MutableStateFlow(CloudStatus.INITIALIZING)
    val cloudStatus: StateFlow<CloudStatus> = _cloudStatus.asStateFlow()

    private val _statusMessage = MutableStateFlow("جاري الاتصال بالسحابة...")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private val _appName = MutableStateFlow(DEFAULT_DYNAMIC_APP_NAME)
    val appName: StateFlow<String> = _appName.asStateFlow()

    private val _appRemoteConfig = MutableStateFlow(com.example.data.model.AppRemoteConfig())
    val appRemoteConfig: StateFlow<com.example.data.model.AppRemoteConfig> = _appRemoteConfig.asStateFlow()

    private val _activeLauncherAlias = MutableStateFlow(LauncherAliasOption.KHATABA_MISYAR)
    val activeLauncherAlias: StateFlow<LauncherAliasOption> = _activeLauncherAlias.asStateFlow()

    private val deletedMatchmakerIds = mutableSetOf<Long>()
    private val deletedListingIds = mutableSetOf<Long>()
    private val deletedUsernames = mutableSetOf<String>()

    @Volatile
    private var isInitialized: Boolean = false

    @Synchronized
    fun init(context: Context) {
        if (isInitialized && appContext != null) return
        appContext = context.applicationContext
        prefs = context.applicationContext.getSharedPreferences("firestore_sync_prefs", Context.MODE_PRIVATE)

        // Load persisted dynamic app config, name, and launcher alias
        val savedConfigJson = prefs?.getString(KEY_REMOTE_CONFIG_JSON, null)
        if (!savedConfigJson.isNullOrBlank()) {
            val loaded = com.example.data.model.AppRemoteConfig.fromJsonString(savedConfigJson)
            _appRemoteConfig.value = loaded
            _appName.value = loaded.appName
        }
        val savedName = prefs?.getString(KEY_DYNAMIC_APP_NAME, null)
        if (!savedName.isNullOrBlank()) {
            _appName.value = savedName
            _appRemoteConfig.value = _appRemoteConfig.value.copy(appName = savedName)
        }
        val savedAliasKey = prefs?.getString(KEY_ACTIVE_LAUNCHER_ALIAS, null)
        if (!savedAliasKey.isNullOrBlank()) {
            _activeLauncherAlias.value = LauncherAliasOption.fromKeyOrLabel(savedAliasKey)
        }

        // Load persisted deleted IDs so deleted records never resurrect
        prefs?.getStringSet("deleted_mm_ids", null)?.forEach { idStr ->
            idStr.toLongOrNull()?.let { deletedMatchmakerIds.add(it) }
        }
        prefs?.getStringSet("deleted_listing_ids", null)?.forEach { idStr ->
            idStr.toLongOrNull()?.let { deletedListingIds.add(it) }
        }
        prefs?.getStringSet("deleted_usernames", null)?.let {
            deletedUsernames.addAll(it)
        }

        try {
            val app = ensureFirebaseApp(context)

            // Configure Firestore settings
            try {
                val db = if (app != null) FirebaseFirestore.getInstance(app) else FirebaseFirestore.getInstance()
                val settings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build()
                db.firestoreSettings = settings
            } catch (e: Exception) {
                Log.d(TAG, "Settings already set or failed: ${e.message}")
            }

            _cloudStatus.value = CloudStatus.CONNECTED_LIVE
            _statusMessage.value = "متصل بسحابة فايربيس (مباشر)"
            isInitialized = true
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing Firebase", e)
            _cloudStatus.value = CloudStatus.OFFLINE_LOCAL
            _statusMessage.value = "العمل في الوضع المحلي (أوفلاين)"
            isInitialized = true
        }
    }

    private fun buildProjectOptions(): FirebaseOptions {
        return FirebaseOptions.Builder()
            .setApplicationId("1:784251961438:android:6b7575cfca57e2c50474cf")
            .setApiKey("AIzaSyDlBw3iJ_VbaAfFP8aTiq7-PoMrwuk5SNw")
            .setProjectId(TARGET_PROJECT_ID)
            .setStorageBucket("aistudioarabmatchmakerzwjapp.firebasestorage.app")
            .setGcmSenderId("784251961438")
            .build()
    }

    fun ensureFirebaseApp(context: Context? = appContext): FirebaseApp? {
        return try {
            val explicitOptions = buildProjectOptions()
            val ctx = context?.applicationContext ?: appContext
            if (ctx != null) {
                val existingApps = FirebaseApp.getApps(ctx)
                val matchingDefault = existingApps.firstOrNull {
                    it.name == FirebaseApp.DEFAULT_APP_NAME &&
                        it.options.projectId == TARGET_PROJECT_ID &&
                        !it.options.apiKey.isNullOrBlank()
                }
                if (matchingDefault != null) {
                    return matchingDefault
                }
                val matchingNamed = existingApps.firstOrNull {
                    it.options.projectId == TARGET_PROJECT_ID &&
                        !it.options.apiKey.isNullOrBlank()
                }
                if (matchingNamed != null) {
                    return matchingNamed
                }
                if (existingApps.isEmpty()) {
                    return FirebaseApp.initializeApp(ctx, explicitOptions)
                }
                return try {
                    FirebaseApp.getInstance(TARGET_PROJECT_ID)
                } catch (_: Exception) {
                    FirebaseApp.initializeApp(ctx, explicitOptions, TARGET_PROJECT_ID)
                }
            }
            FirebaseApp.getInstance()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to ensure FirebaseApp for $TARGET_PROJECT_ID: ${e.message}")
            try {
                FirebaseApp.getInstance()
            } catch (_: Exception) {
                null
            }
        }
    }

    fun getFirebaseAuth(context: Context? = appContext): FirebaseAuth {
        val app = ensureFirebaseApp(context)
        val auth = if (app != null) {
            FirebaseAuth.getInstance(app)
        } else {
            FirebaseAuth.getInstance()
        }
        try {
            auth.setLanguageCode("ar")
        } catch (_: Exception) {}
        return auth
    }

    private fun getFirestore(): FirebaseFirestore? {
        return try {
            val app = ensureFirebaseApp(appContext)
            if (app != null) {
                FirebaseFirestore.getInstance(app)
            } else {
                FirebaseFirestore.getInstance()
            }
        } catch (e: Exception) {
            Log.d(TAG, "Firestore not available: ${e.message}")
            null
        }
    }

    val isFirebaseAvailable: Boolean
        get() = getFirestore() != null

    private fun recordMatchmakerDeleted(id: Long, username: String) {
        deletedMatchmakerIds.add(id)
        if (username.isNotBlank()) deletedUsernames.add(username)
        prefs?.edit()?.apply {
            putStringSet("deleted_mm_ids", deletedMatchmakerIds.map { it.toString() }.toSet())
            putStringSet("deleted_usernames", deletedUsernames)
            apply()
        }
    }

    private fun recordListingDeleted(id: Long) {
        deletedListingIds.add(id)
        prefs?.edit()?.apply {
            putStringSet("deleted_listing_ids", deletedListingIds.map { it.toString() }.toSet())
            apply()
        }
    }

    /**
     * Starts real-time listeners on both matchmakers and listings.
     * Any change made across devices is immediately updated in Room.
     * Deletions take absolute precedence.
     */
    fun startRealtimeSync(
        scope: CoroutineScope,
        matchmakerDao: MatchmakerDao,
        listingDao: MarriageListingDao
    ) {
        val db = getFirestore() ?: return

        // 1. Real-time Matchmakers Listener
        matchmakerListener?.remove()
        matchmakerListener = db.collection(COLLECTION_MATCHMAKERS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Matchmakers listen error: ${error.message}", error)
                    if (error.message?.contains("PERMISSION_DENIED", ignoreCase = true) == true) {
                        _cloudStatus.value = CloudStatus.PERMISSION_DENIED
                        _statusMessage.value = "تحذير: قواعد أمان Firestore تمنع الوصول. يرجى تفعيل allow read, write في Firebase Console"
                    }
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    _cloudStatus.value = CloudStatus.CONNECTED_LIVE
                    _statusMessage.value = "متصل بالسحابة - مزامنة حية نشطة"

                    val changes = snapshot.documentChanges
                    if (changes.isEmpty()) return@addSnapshotListener

                    scope.launch(Dispatchers.IO) {
                        val toUpsert = mutableListOf<MatchmakerEntity>()
                        val toDeleteIds = mutableListOf<Long>()
                        val removedUsernames = mutableListOf<String>()

                        for (dc in changes) {
                            try {
                                val doc = dc.document
                                val docIdLong = doc.id.toLongOrNull()
                                val id = doc.getLong("id") ?: docIdLong ?: (doc.id.hashCode().toLong() and 0x7FFFFFFF)
                                val username = doc.getString("username") ?: doc.id

                                // If this matchmaker was deleted by admin, do not allow resurrection
                                if (deletedMatchmakerIds.contains(id) || deletedUsernames.contains(username)) {
                                    doc.reference.delete()
                                    toDeleteIds.add(id)
                                    continue
                                }

                                when (dc.type) {
                                    DocumentChange.Type.ADDED,
                                    DocumentChange.Type.MODIFIED -> {
                                        toUpsert.add(
                                            MatchmakerEntity(
                                                id = id,
                                                username = username,
                                                password = doc.getString("password") ?: "123456",
                                                fullName = doc.getString("fullName") ?: "",
                                                country = doc.getString("country") ?: "",
                                                city = doc.getString("city") ?: "",
                                                phone = doc.getString("phone") ?: "",
                                                whatsapp = doc.getString("whatsapp") ?: "",
                                                bio = doc.getString("bio") ?: "",
                                                isVerified = doc.getBoolean("isVerified") ?: true,
                                                consultationFee = doc.getString("consultationFee") ?: "سعي ميسر عند التوفيق",
                                                rating = doc.getDouble("rating") ?: 4.9,
                                                totalSuccessMatches = doc.getLong("totalSuccessMatches")?.toInt() ?: 10,
                                                avatarUrl = doc.getString("avatarUrl") ?: "",
                                                createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
                                            )
                                        )
                                    }
                                    DocumentChange.Type.REMOVED -> {
                                        toDeleteIds.add(id)
                                        if (username.isNotBlank()) removedUsernames.add(username)
                                    }
                                }
                            } catch (e: Exception) {
                                Log.e(TAG, "Error processing matchmaker change", e)
                            }
                        }

                        // Single batch upsert & batch delete in Room to avoid per-row invalidation storms
                        if (toUpsert.isNotEmpty()) {
                            matchmakerDao.insertAll(toUpsert)
                        }
                        if (removedUsernames.isNotEmpty()) {
                            for (uname in removedUsernames) {
                                matchmakerDao.getMatchmakerByUsername(uname)?.let { toDeleteIds.add(it.id) }
                            }
                        }
                        if (toDeleteIds.isNotEmpty()) {
                            toDeleteIds.distinct().chunked(500).forEach { chunk ->
                                matchmakerDao.deleteByIds(chunk)
                            }
                        }
                    }
                }
            }

        // 2. Real-time Listings Listener (Batched Room writes to prevent ANR / recomposition storms)
        listingListener?.remove()
        listingListener = db.collection(COLLECTION_LISTINGS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Listings listen error: ${error.message}", error)
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val changes = snapshot.documentChanges
                    if (changes.isEmpty()) return@addSnapshotListener

                    scope.launch(Dispatchers.IO) {
                        val toUpsert = mutableListOf<MarriageListingEntity>()
                        val toDeleteIds = mutableListOf<Long>()

                        for (dc in changes) {
                            try {
                                val doc = dc.document
                                val docIdLong = doc.id.toLongOrNull()
                                val id = doc.getLong("id") ?: docIdLong ?: (doc.id.hashCode().toLong() and 0x7FFFFFFF)

                                // If this listing was deleted by admin, do not allow resurrection
                                if (deletedListingIds.contains(id)) {
                                    doc.reference.delete()
                                    toDeleteIds.add(id)
                                    continue
                                }

                                when (dc.type) {
                                    DocumentChange.Type.ADDED,
                                    DocumentChange.Type.MODIFIED -> {
                                        toUpsert.add(
                                            MarriageListingEntity(
                                                id = id,
                                                matchmakerId = doc.getLong("matchmakerId") ?: 1L,
                                                title = doc.getString("title") ?: "",
                                                gender = doc.getString("gender") ?: "طلب عروس",
                                                age = doc.getLong("age")?.toInt() ?: 25,
                                                country = doc.getString("country") ?: "",
                                                city = doc.getString("city") ?: "",
                                                nationality = doc.getString("nationality") ?: "",
                                                tribeFamily = doc.getString("tribeFamily") ?: "غير محدد",
                                                maritalStatus = doc.getString("maritalStatus") ?: "أعزب",
                                                education = doc.getString("education") ?: "جامعي",
                                                job = doc.getString("job") ?: "",
                                                height = doc.getLong("height")?.toInt() ?: 170,
                                                weight = doc.getLong("weight")?.toInt() ?: 70,
                                                religiousStatus = doc.getString("religiousStatus") ?: "ملتزم ومحافظ",
                                                housingStatus = doc.getString("housingStatus") ?: "سكن مستقل جاهز",
                                                mahrConditions = doc.getString("mahrConditions") ?: "مهر ميسر",
                                                specificationsSought = doc.getString("specificationsSought") ?: "",
                                                notes = doc.getString("notes") ?: "",
                                                isActive = doc.getBoolean("isActive") ?: true,
                                                createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
                                            )
                                        )
                                    }
                                    DocumentChange.Type.REMOVED -> {
                                        toDeleteIds.add(id)
                                    }
                                }
                            } catch (e: Exception) {
                                Log.e(TAG, "Error processing listing change", e)
                            }
                        }

                        // Single batch upsert & batch delete in Room instead of 670 individual writes
                        if (toUpsert.isNotEmpty()) {
                            listingDao.insertAll(toUpsert)
                        }
                        if (toDeleteIds.isNotEmpty()) {
                            toDeleteIds.distinct().chunked(500).forEach { chunk ->
                                listingDao.deleteByIds(chunk)
                            }
                        }
                    }
                }
            }

        // 3. Real-time App Branding & Launcher Alias Config Listener
        configListener?.remove()
        configListener = db.collection(COLLECTION_APP_CONFIG)
            .document(DOC_GENERAL_SETTINGS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "App config listen error: ${error.message}")
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    applyConfigSnapshot(snapshot)
                }
            }
    }

    private fun applyConfigSnapshot(snapshot: com.google.firebase.firestore.DocumentSnapshot) {
        val current = _appRemoteConfig.value
        val cloudAppName = snapshot.getString("appName")?.trim()?.takeIf { it.isNotBlank() } ?: current.appName
        val pinnedRaw = (snapshot.get("pinnedListingIds") as? List<*>)
            ?.mapNotNull { (it as? Number)?.toLong() ?: it?.toString()?.toLongOrNull() }
            ?.toSet()
        val bannedRaw = (snapshot.get("bannedUserIds") as? List<*>)
            ?.mapNotNull { it?.toString()?.trim()?.takeIf { uid -> uid.isNotBlank() } }
            ?.toSet()
        val bannedNamesRaw = (snapshot.get("bannedUserNames") as? Map<*, *>)
            ?.entries
            ?.mapNotNull { (k, v) ->
                val ks = k?.toString()?.trim().orEmpty()
                val vs = v?.toString()?.trim().orEmpty()
                if (ks.isNotBlank() && vs.isNotBlank()) ks to vs else null
            }
            ?.toMap()

        val updated = current.copy(
            appName = cloudAppName,
            appTagline = snapshot.getString("appTagline") ?: current.appTagline,
            announcementEnabled = snapshot.getBoolean("announcementEnabled") ?: current.announcementEnabled,
            announcementText = snapshot.getString("announcementText") ?: current.announcementText,
            liveChatEnabled = snapshot.getBoolean("liveChatEnabled") ?: current.liveChatEnabled,
            liveChatLocked = snapshot.getBoolean("liveChatLocked") ?: current.liveChatLocked,
            allowPrivateMessaging = snapshot.getBoolean("allowPrivateMessaging") ?: current.allowPrivateMessaging,
            allowQuickLogin = snapshot.getBoolean("allowQuickLogin") ?: current.allowQuickLogin,
            maintenanceMode = snapshot.getBoolean("maintenanceMode") ?: current.maintenanceMode,
            maintenanceMessage = snapshot.getString("maintenanceMessage") ?: current.maintenanceMessage,
            customGuidelinesText = snapshot.getString("customGuidelinesText") ?: current.customGuidelinesText,
            supportWhatsapp = snapshot.getString("supportWhatsapp") ?: current.supportWhatsapp,
            featuredMatchmakerId = snapshot.getLong("featuredMatchmakerId") ?: current.featuredMatchmakerId,
            pinnedListingIds = pinnedRaw ?: current.pinnedListingIds,
            bannedUserIds = bannedRaw ?: current.bannedUserIds,
            bannedUserNames = bannedNamesRaw ?: current.bannedUserNames
        )

        _appRemoteConfig.value = updated
        _appName.value = updated.appName
        prefs?.edit()
            ?.putString(KEY_DYNAMIC_APP_NAME, updated.appName)
            ?.putString(KEY_REMOTE_CONFIG_JSON, updated.toJsonString())
            ?.apply()

        val cloudAliasKey = snapshot.getString("launcherAlias")?.trim()
        if (!cloudAliasKey.isNullOrBlank()) {
            val option = LauncherAliasOption.fromKeyOrLabel(cloudAliasKey)
            val previousOption = _activeLauncherAlias.value
            _activeLauncherAlias.value = option
            prefs?.edit()?.putString(KEY_ACTIVE_LAUNCHER_ALIAS, option.key)?.apply()
            if (previousOption != option) {
                appContext?.let { ctx ->
                    LauncherIconAliasManager.applyLauncherAlias(ctx, option)
                }
            }
        }
    }

    /**
     * Persists and broadcasts the complete AppRemoteConfig silently to Firestore & SharedPreferences.
     */
    suspend fun updateAppRemoteConfigInCloudAndLocal(
        config: com.example.data.model.AppRemoteConfig
    ) = withContext(Dispatchers.IO) {
        val cleanName = config.appName.trim().ifBlank { DEFAULT_DYNAMIC_APP_NAME }
        val normalized = config.copy(appName = cleanName)
        _appRemoteConfig.value = normalized
        _appName.value = cleanName
        prefs?.edit()
            ?.putString(KEY_DYNAMIC_APP_NAME, cleanName)
            ?.putString(KEY_REMOTE_CONFIG_JSON, normalized.toJsonString())
            ?.apply()

        val db = getFirestore() ?: return@withContext
        try {
            db.collection(COLLECTION_APP_CONFIG)
                .document(DOC_GENERAL_SETTINGS)
                .set(normalized.toFirestoreMap(), SetOptions.merge())
                .await()
            Log.d(TAG, "AppRemoteConfig synced silently to Firestore")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to sync AppRemoteConfig to Firestore: ${e.message}", e)
        }
    }

    /**
     * Updates the dynamic in-app name locally and broadcasts it immediately to Firebase Firestore
     * so all users see the new app name in real-time.
     */
    suspend fun updateAppNameInCloudAndLocal(newAppName: String) = withContext(Dispatchers.IO) {
        val cleaned = newAppName.trim().ifBlank { DEFAULT_DYNAMIC_APP_NAME }
        updateAppRemoteConfigInCloudAndLocal(_appRemoteConfig.value.copy(appName = cleaned))
    }

    /**
     * Switches the active launcher <activity-alias> via PackageManager and syncs the selection
     * to Firebase Firestore.
     */
    suspend fun updateLauncherAliasInCloudAndLocal(
        context: Context,
        option: LauncherAliasOption
    ): Boolean = withContext(Dispatchers.IO) {
        _activeLauncherAlias.value = option
        prefs?.edit()?.putString(KEY_ACTIVE_LAUNCHER_ALIAS, option.key)?.apply()
        val applied = LauncherIconAliasManager.applyLauncherAlias(context, option)

        val db = getFirestore()
        if (db != null) {
            try {
                val data = hashMapOf(
                    "launcherAlias" to option.key,
                    "launcherLabel" to option.labelArabic,
                    "updatedAt" to System.currentTimeMillis()
                )
                db.collection(COLLECTION_APP_CONFIG)
                    .document(DOC_GENERAL_SETTINGS)
                    .set(data, SetOptions.merge())
                    .await()
            } catch (e: Exception) {
                Log.e(TAG, "Failed to sync launcher alias to Firestore: ${e.message}", e)
            }
        }
        applied
    }

    /**
     * Initial sync: Pulls existing documents from cloud if not deleted.
     */
    suspend fun syncFromCloud(
        matchmakerDao: MatchmakerDao,
        listingDao: MarriageListingDao
    ) = withContext(Dispatchers.IO) {
        val db = getFirestore() ?: return@withContext
        try {
            _cloudStatus.value = CloudStatus.SYNCING
            _statusMessage.value = "جاري المزامنة مع سحابة فايربيس..."

            // 0. Sync Dynamic App Name & Launcher Alias Config
            try {
                val configDoc = db.collection(COLLECTION_APP_CONFIG)
                    .document(DOC_GENERAL_SETTINGS)
                    .get()
                    .await()
                if (configDoc.exists()) {
                    applyConfigSnapshot(configDoc)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Could not fetch app_config from Firestore: ${e.message}")
            }

            // 1. Sync matchmakers
            val mmSnapshot = db.collection(COLLECTION_MATCHMAKERS).get().await()
            val cloudMatchmakers = mutableListOf<MatchmakerEntity>()
            for (doc in mmSnapshot.documents) {
                try {
                    val docIdLong = doc.id.toLongOrNull()
                    val id = doc.getLong("id") ?: docIdLong ?: (doc.id.hashCode().toLong() and 0x7FFFFFFF)
                    val username = doc.getString("username") ?: doc.id

                    if (deletedMatchmakerIds.contains(id) || deletedUsernames.contains(username)) {
                        doc.reference.delete()
                        continue
                    }

                    val mm = MatchmakerEntity(
                        id = id,
                        username = username,
                        password = doc.getString("password") ?: "123456",
                        fullName = doc.getString("fullName") ?: "",
                        country = doc.getString("country") ?: "",
                        city = doc.getString("city") ?: "",
                        phone = doc.getString("phone") ?: "",
                        whatsapp = doc.getString("whatsapp") ?: "",
                        bio = doc.getString("bio") ?: "",
                        isVerified = doc.getBoolean("isVerified") ?: true,
                        consultationFee = doc.getString("consultationFee") ?: "سعي ميسر عند التوفيق",
                        rating = doc.getDouble("rating") ?: 4.9,
                        totalSuccessMatches = doc.getLong("totalSuccessMatches")?.toInt() ?: 10,
                        avatarUrl = doc.getString("avatarUrl") ?: "",
                        createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
                    )
                    cloudMatchmakers.add(mm)
                } catch (e: Exception) {
                    Log.w(TAG, "Error parsing matchmaker doc: ${doc.id}", e)
                }
            }
            if (cloudMatchmakers.isNotEmpty()) {
                matchmakerDao.insertAll(cloudMatchmakers)
            }

            // 2. Sync marriage listings
            val listSnapshot = db.collection(COLLECTION_LISTINGS).get().await()
            val cloudListings = mutableListOf<MarriageListingEntity>()
            for (doc in listSnapshot.documents) {
                try {
                    val docIdLong = doc.id.toLongOrNull()
                    val id = doc.getLong("id") ?: docIdLong ?: (doc.id.hashCode().toLong() and 0x7FFFFFFF)

                    if (deletedListingIds.contains(id)) {
                        doc.reference.delete()
                        continue
                    }

                    val listing = MarriageListingEntity(
                        id = id,
                        matchmakerId = doc.getLong("matchmakerId") ?: 1L,
                        title = doc.getString("title") ?: "",
                        gender = doc.getString("gender") ?: "طلب عروس",
                        age = doc.getLong("age")?.toInt() ?: 25,
                        country = doc.getString("country") ?: "",
                        city = doc.getString("city") ?: "",
                        nationality = doc.getString("nationality") ?: "",
                        tribeFamily = doc.getString("tribeFamily") ?: "غير محدد",
                        maritalStatus = doc.getString("maritalStatus") ?: "أعزب",
                        education = doc.getString("education") ?: "جامعي",
                        job = doc.getString("job") ?: "",
                        height = doc.getLong("height")?.toInt() ?: 170,
                        weight = doc.getLong("weight")?.toInt() ?: 70,
                        religiousStatus = doc.getString("religiousStatus") ?: "ملتزم ومحافظ",
                        housingStatus = doc.getString("housingStatus") ?: "سكن مستقل جاهز",
                        mahrConditions = doc.getString("mahrConditions") ?: "مهر ميسر",
                        specificationsSought = doc.getString("specificationsSought") ?: "",
                        notes = doc.getString("notes") ?: "",
                        isActive = doc.getBoolean("isActive") ?: true,
                        createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
                    )
                    cloudListings.add(listing)
                } catch (e: Exception) {
                    Log.w(TAG, "Error parsing listing doc: ${doc.id}", e)
                }
            }
            if (cloudListings.isNotEmpty()) {
                listingDao.insertAll(cloudListings)
            }

            _cloudStatus.value = CloudStatus.CONNECTED_LIVE
            _statusMessage.value = "تمت المزامنة بنجاح مع سحابة فايربيس"
        } catch (e: Exception) {
            Log.e(TAG, "Failed to sync data from Firestore", e)
            if (e.message?.contains("PERMISSION_DENIED", ignoreCase = true) == true) {
                _cloudStatus.value = CloudStatus.PERMISSION_DENIED
                _statusMessage.value = "تنبيه: قواعد أمان Firestore تمنع المزامنة. يرجى تفعيل allow read, write في Firebase Console"
            } else {
                _cloudStatus.value = CloudStatus.OFFLINE_LOCAL
                _statusMessage.value = "تعذر الاتصال بالسحابة: ${e.message}"
            }
        }
    }

    /**
     * Pushes a new or updated Matchmaker to Cloud Firestore.
     */
    suspend fun saveMatchmakerToCloud(
        matchmaker: MatchmakerEntity,
        previousUsername: String? = null
    ) = withContext(Dispatchers.IO) {
        val db = getFirestore() ?: return@withContext
        try {
            if (!previousUsername.isNullOrBlank() && previousUsername != matchmaker.username) {
                try {
                    db.collection(COLLECTION_MATCHMAKERS).document(previousUsername).delete().await()
                } catch (_: Exception) {}
            }
            val map = hashMapOf(
                "id" to matchmaker.id,
                "username" to matchmaker.username,
                "password" to matchmaker.password,
                "fullName" to matchmaker.fullName,
                "country" to matchmaker.country,
                "city" to matchmaker.city,
                "phone" to matchmaker.phone,
                "whatsapp" to matchmaker.whatsapp,
                "bio" to matchmaker.bio,
                "isVerified" to matchmaker.isVerified,
                "consultationFee" to matchmaker.consultationFee,
                "rating" to matchmaker.rating,
                "totalSuccessMatches" to matchmaker.totalSuccessMatches,
                "avatarUrl" to matchmaker.avatarUrl,
                "createdAt" to matchmaker.createdAt
            )
            // Save under username as doc id
            db.collection(COLLECTION_MATCHMAKERS)
                .document(matchmaker.username)
                .set(map, SetOptions.merge())
                .await()
            Log.d(TAG, "Matchmaker ${matchmaker.username} uploaded to Firestore")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to upload matchmaker to Firestore", e)
        }
    }

    /**
     * Deletes a Matchmaker from Cloud Firestore permanently.
     * Also deletes all listings belonging to this matchmaker.
     */
    suspend fun deleteMatchmakerFromCloud(matchmakerId: Long, username: String) = withContext(Dispatchers.IO) {
        recordMatchmakerDeleted(matchmakerId, username)
        val db = getFirestore() ?: return@withContext
        try {
            if (username.isNotBlank()) {
                db.collection(COLLECTION_MATCHMAKERS).document(username).delete().await()
            }
            db.collection(COLLECTION_MATCHMAKERS).document(matchmakerId.toString()).delete().await()

            // Delete by query where id == matchmakerId
            val query = db.collection(COLLECTION_MATCHMAKERS).whereEqualTo("id", matchmakerId).get().await()
            for (doc in query.documents) {
                doc.reference.delete().await()
            }

            // Also delete by query where username == username
            if (username.isNotBlank()) {
                val userQuery = db.collection(COLLECTION_MATCHMAKERS).whereEqualTo("username", username).get().await()
                for (doc in userQuery.documents) {
                    doc.reference.delete().await()
                }
            }

            // Also delete all listings belonging to this matchmaker from Firestore
            val listingQuery = db.collection(COLLECTION_LISTINGS).whereEqualTo("matchmakerId", matchmakerId).get().await()
            for (doc in listingQuery.documents) {
                doc.reference.delete().await()
            }

            Log.d(TAG, "Matchmaker $matchmakerId / $username deleted from Firestore")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete matchmaker from Firestore", e)
        }
    }

    /**
     * Pushes a new or updated Marriage Listing to Cloud Firestore.
     */
    suspend fun saveListingToCloud(listing: MarriageListingEntity) = withContext(Dispatchers.IO) {
        val db = getFirestore() ?: return@withContext
        try {
            val map = hashMapOf(
                "id" to listing.id,
                "matchmakerId" to listing.matchmakerId,
                "title" to listing.title,
                "gender" to listing.gender,
                "age" to listing.age,
                "country" to listing.country,
                "city" to listing.city,
                "nationality" to listing.nationality,
                "tribeFamily" to listing.tribeFamily,
                "maritalStatus" to listing.maritalStatus,
                "education" to listing.education,
                "job" to listing.job,
                "height" to listing.height,
                "weight" to listing.weight,
                "religiousStatus" to listing.religiousStatus,
                "housingStatus" to listing.housingStatus,
                "mahrConditions" to listing.mahrConditions,
                "specificationsSought" to listing.specificationsSought,
                "notes" to listing.notes,
                "isActive" to listing.isActive,
                "createdAt" to listing.createdAt
            )
            db.collection(COLLECTION_LISTINGS)
                .document(listing.id.toString())
                .set(map, SetOptions.merge())
                .await()
            Log.d(TAG, "Listing ${listing.id} uploaded to Firestore")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to upload listing to Firestore", e)
        }
    }

    /**
     * Deletes a Marriage Listing from Cloud Firestore permanently.
     */
    suspend fun deleteListingFromCloud(listingId: Long) = withContext(Dispatchers.IO) {
        recordListingDeleted(listingId)
        val db = getFirestore() ?: return@withContext
        try {
            db.collection(COLLECTION_LISTINGS).document(listingId.toString()).delete().await()
            val query = db.collection(COLLECTION_LISTINGS).whereEqualTo("id", listingId).get().await()
            for (doc in query.documents) {
                doc.reference.delete().await()
            }
            Log.d(TAG, "Listing $listingId deleted from Firestore")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete listing from Firestore", e)
        }
    }

    /**
     * Clears all registrations and listings from both Room and Firestore permanently.
     * This ensures the admin can reset the entire database to a clean slate.
     */
    suspend fun clearAllCloudData(
        matchmakerDao: MatchmakerDao,
        listingDao: MarriageListingDao,
        directInquiryDao: DirectInquiryDao
    ) = withContext(Dispatchers.IO) {
        // Clear Room
        matchmakerDao.deleteAllMatchmakers()
        listingDao.deleteAllListings()
        directInquiryDao.deleteAllInquiries()

        // Clear Firestore
        val db = getFirestore()
        if (db != null) {
            try {
                val mmSnapshot = db.collection(COLLECTION_MATCHMAKERS).get().await()
                for (doc in mmSnapshot.documents) {
                    doc.reference.delete().await()
                }

                val listSnapshot = db.collection(COLLECTION_LISTINGS).get().await()
                for (doc in listSnapshot.documents) {
                    doc.reference.delete().await()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error clearing cloud collections", e)
            }
        }
    }

    // =========================================================================
    // 4. Visitor Profile & Email Verification Persistence (`users` collection)
    // =========================================================================

    suspend fun saveVerifiedVisitorToCloud(
        uid: String,
        name: String,
        email: String
    ) = withContext(Dispatchers.IO) {
        if (uid.isBlank()) return@withContext
        val db = getFirestore() ?: return@withContext
        try {
            val now = System.currentTimeMillis()
            val docRef = db.collection(COLLECTION_USERS).document(uid)
            val existing = try {
                docRef.get().await()
            } catch (_: Exception) {
                null
            }
            val createdAt = existing?.getLong("createdAt") ?: now
            val savedName = name.trim().ifBlank {
                existing?.getString("name")?.takeIf { it.isNotBlank() } ?: email.substringBefore("@")
            }

            val data = hashMapOf(
                "uid" to uid,
                "name" to savedName,
                "email" to email.trim(),
                "role" to "visitor",
                "emailVerified" to true,
                "createdAt" to createdAt,
                "lastLoginAt" to now
            )
            docRef.set(data, SetOptions.merge()).await()
            Log.d(TAG, "Verified visitor $uid saved to Firestore users collection")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save verified visitor to Firestore: ${e.message}", e)
        }
    }

    suspend fun fetchVerifiedVisitorNameFromCloud(uid: String): String? = withContext(Dispatchers.IO) {
        if (uid.isBlank()) return@withContext null
        val db = getFirestore() ?: return@withContext null
        try {
            val doc = db.collection(COLLECTION_USERS).document(uid).get().await()
            if (doc.exists()) {
                doc.getString("name")?.takeIf { it.isNotBlank() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    // =========================================================================
    // 5. Real-Time Messaging (`conversations` and `messages` collections)
    // =========================================================================

    private fun parseConversationDoc(doc: DocumentSnapshot): ConversationEntity? {
        return try {
            val id = doc.getString("id")?.takeIf { it.isNotBlank() } ?: doc.id
            val visitorUid = doc.getString("visitorUid") ?: return null
            val matchmakerId = doc.getLong("matchmakerId") ?: 0L
            val matchmakerUsername = doc.getString("matchmakerUsername") ?: ""
            ConversationEntity(
                id = id,
                visitorUid = visitorUid,
                visitorName = doc.getString("visitorName") ?: "زائر موثق",
                visitorEmail = doc.getString("visitorEmail") ?: "",
                matchmakerId = matchmakerId,
                matchmakerUsername = matchmakerUsername,
                matchmakerName = doc.getString("matchmakerName") ?: "خطّابة معتمدة",
                listingId = doc.getLong("listingId"),
                listingTitle = doc.getString("listingTitle"),
                lastMessage = doc.getString("lastMessage") ?: "",
                lastMessageAt = doc.getLong("lastMessageAt") ?: System.currentTimeMillis(),
                unreadByVisitor = doc.getLong("unreadByVisitor")?.toInt() ?: 0,
                unreadByMatchmaker = doc.getLong("unreadByMatchmaker")?.toInt() ?: 0,
                createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse conversation doc ${doc.id}", e)
            null
        }
    }

    private fun parseChatMessageDoc(doc: DocumentSnapshot, fallbackConvId: String = ""): ChatMessageEntity? {
        return try {
            val id = doc.getString("id")?.takeIf { it.isNotBlank() } ?: doc.id
            val convId = doc.getString("conversationId")?.takeIf { it.isNotBlank() } ?: fallbackConvId
            if (convId.isBlank()) return null
            val rawText = doc.getString("text") ?: ""
            val rawImageUrl = doc.getString("imageUrl") ?: doc.getString("image_url") ?: ""
            val (decodedText, decodedImageUrl) = ChatMessageCodec.decode(rawText, rawImageUrl)
            val finalText = if (decodedImageUrl.isNotBlank() && decodedText == ChatMessageCodec.PHOTO_PREVIEW_LABEL) {
                ""
            } else {
                decodedText
            }
            ChatMessageEntity(
                id = id,
                conversationId = convId,
                senderId = doc.getString("senderId") ?: "",
                senderName = doc.getString("senderName") ?: "",
                senderRole = doc.getString("senderRole") ?: "visitor",
                receiverId = doc.getString("receiverId") ?: "",
                text = finalText,
                imageUrl = decodedImageUrl,
                status = doc.getString("status") ?: "sent",
                createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse message doc ${doc.id}", e)
            null
        }
    }

    @Synchronized
    private fun saveConversationsBackupToPrefs(conversations: List<ConversationEntity>) {
        val sp = prefs ?: return
        try {
            val existingRaw = sp.getString(KEY_BACKUP_CONVERSATIONS_JSON, "[]") ?: "[]"
            val existingArr = JSONArray(existingRaw)
            val map = linkedMapOf<String, JSONObject>()
            for (i in 0 until existingArr.length()) {
                val obj = existingArr.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                if (id.isNotBlank()) map[id] = obj
            }
            for (c in conversations) {
                val obj = JSONObject().apply {
                    put("id", c.id)
                    put("visitorUid", c.visitorUid)
                    put("visitorName", c.visitorName)
                    put("visitorEmail", c.visitorEmail)
                    put("matchmakerId", c.matchmakerId)
                    put("matchmakerUsername", c.matchmakerUsername)
                    put("matchmakerName", c.matchmakerName)
                    if (c.listingId != null) put("listingId", c.listingId)
                    if (c.listingTitle != null) put("listingTitle", c.listingTitle)
                    put("lastMessage", c.lastMessage)
                    put("lastMessageAt", c.lastMessageAt)
                    put("unreadByVisitor", c.unreadByVisitor)
                    put("unreadByMatchmaker", c.unreadByMatchmaker)
                    put("createdAt", c.createdAt)
                }
                map[c.id] = obj
            }
            val outArr = JSONArray()
            map.values.forEach { outArr.put(it) }
            sp.edit().putString(KEY_BACKUP_CONVERSATIONS_JSON, outArr.toString()).apply()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to save conversations backup to SharedPreferences", e)
        }
    }

    @Synchronized
    private fun saveMessagesBackupToPrefs(messages: List<ChatMessageEntity>) {
        val sp = prefs ?: return
        try {
            val existingRaw = sp.getString(KEY_BACKUP_MESSAGES_JSON, "[]") ?: "[]"
            val existingArr = JSONArray(existingRaw)
            val map = linkedMapOf<String, JSONObject>()
            for (i in 0 until existingArr.length()) {
                val obj = existingArr.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                if (id.isNotBlank()) map[id] = obj
            }
            for (m in messages) {
                val obj = JSONObject().apply {
                    put("id", m.id)
                    put("conversationId", m.conversationId)
                    put("senderId", m.senderId)
                    put("senderName", m.senderName)
                    put("senderRole", m.senderRole)
                    put("receiverId", m.receiverId)
                    put("text", m.text)
                    put("imageUrl", m.imageUrl)
                    put("status", m.status)
                    put("createdAt", m.createdAt)
                }
                map[m.id] = obj
            }
            val outArr = JSONArray()
            map.values.forEach { outArr.put(it) }
            sp.edit().putString(KEY_BACKUP_MESSAGES_JSON, outArr.toString()).apply()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to save messages backup to SharedPreferences", e)
        }
    }

    suspend fun restoreConversationsAndMessagesFromPrefs(messagingDao: MessagingDao) = withContext(Dispatchers.IO) {
        val sp = prefs ?: return@withContext
        try {
            val convRaw = sp.getString(KEY_BACKUP_CONVERSATIONS_JSON, "[]") ?: "[]"
            val convArr = JSONArray(convRaw)
            val convList = mutableListOf<ConversationEntity>()
            for (i in 0 until convArr.length()) {
                val obj = convArr.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                val visitorUid = obj.optString("visitorUid")
                if (id.isBlank() || visitorUid.isBlank()) continue
                val listingId = if (obj.has("listingId") && !obj.isNull("listingId")) obj.optLong("listingId") else null
                val listingTitle = if (obj.has("listingTitle") && !obj.isNull("listingTitle")) obj.optString("listingTitle") else null
                convList.add(
                    ConversationEntity(
                        id = id,
                        visitorUid = visitorUid,
                        visitorName = obj.optString("visitorName", "زائر موثق"),
                        visitorEmail = obj.optString("visitorEmail", ""),
                        matchmakerId = obj.optLong("matchmakerId", 0L),
                        matchmakerUsername = obj.optString("matchmakerUsername", ""),
                        matchmakerName = obj.optString("matchmakerName", "خطّابة معتمدة"),
                        listingId = listingId,
                        listingTitle = listingTitle,
                        lastMessage = obj.optString("lastMessage", ""),
                        lastMessageAt = obj.optLong("lastMessageAt", System.currentTimeMillis()),
                        unreadByVisitor = obj.optInt("unreadByVisitor", 0),
                        unreadByMatchmaker = obj.optInt("unreadByMatchmaker", 0),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
            if (convList.isNotEmpty()) {
                messagingDao.insertConversations(convList)
            }

            val msgRaw = sp.getString(KEY_BACKUP_MESSAGES_JSON, "[]") ?: "[]"
            val msgArr = JSONArray(msgRaw)
            val msgList = mutableListOf<ChatMessageEntity>()
            for (i in 0 until msgArr.length()) {
                val obj = msgArr.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                val convId = obj.optString("conversationId")
                if (id.isBlank() || convId.isBlank()) continue
                msgList.add(
                    ChatMessageEntity(
                        id = id,
                        conversationId = convId,
                        senderId = obj.optString("senderId", ""),
                        senderName = obj.optString("senderName", ""),
                        senderRole = obj.optString("senderRole", "visitor"),
                        receiverId = obj.optString("receiverId", ""),
                        text = obj.optString("text", ""),
                        imageUrl = obj.optString("imageUrl", ""),
                        status = obj.optString("status", "sent"),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
            if (msgList.isNotEmpty()) {
                messagingDao.insertMessages(msgList)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to restore conversations/messages from SharedPreferences", e)
        }
    }

    fun stopConversationsSync() {
        conversationsPrimaryListener?.remove()
        conversationsPrimaryListener = null
        conversationsSecondaryListener?.remove()
        conversationsSecondaryListener = null
    }

    fun startConversationsSyncForVisitor(
        scope: CoroutineScope,
        visitorUid: String,
        messagingDao: MessagingDao
    ) {
        stopConversationsSync()
        if (visitorUid.isBlank()) return
        val db = getFirestore() ?: return

        conversationsPrimaryListener = db.collection(COLLECTION_CONVERSATIONS)
            .whereEqualTo("visitorUid", visitorUid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Visitor conversations listener error: ${error.message}")
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    scope.launch(Dispatchers.IO) {
                        val parsed = snapshot.documents.mapNotNull { parseConversationDoc(it) }
                        if (parsed.isNotEmpty()) {
                            messagingDao.insertConversations(parsed)
                            saveConversationsBackupToPrefs(parsed)
                        }
                    }
                }
            }
    }

    fun startConversationsSyncForMatchmaker(
        scope: CoroutineScope,
        matchmakerId: Long,
        matchmakerUsername: String,
        messagingDao: MessagingDao
    ) {
        stopConversationsSync()
        val db = getFirestore() ?: return

        if (matchmakerUsername.isNotBlank()) {
            conversationsPrimaryListener = db.collection(COLLECTION_CONVERSATIONS)
                .whereEqualTo("matchmakerUsername", matchmakerUsername)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "Matchmaker username conversations listener error: ${error.message}")
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        scope.launch(Dispatchers.IO) {
                            val parsed = snapshot.documents.mapNotNull { parseConversationDoc(it) }
                            if (parsed.isNotEmpty()) {
                                messagingDao.insertConversations(parsed)
                                saveConversationsBackupToPrefs(parsed)
                            }
                        }
                    }
                }
        }

        if (matchmakerId > 0L) {
            conversationsSecondaryListener = db.collection(COLLECTION_CONVERSATIONS)
                .whereEqualTo("matchmakerId", matchmakerId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "Matchmaker ID conversations listener error: ${error.message}")
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        scope.launch(Dispatchers.IO) {
                            val parsed = snapshot.documents.mapNotNull { parseConversationDoc(it) }
                            if (parsed.isNotEmpty()) {
                                messagingDao.insertConversations(parsed)
                                saveConversationsBackupToPrefs(parsed)
                            }
                        }
                    }
                }
        }
    }

    fun startConversationsSyncForAdmin(
        scope: CoroutineScope,
        messagingDao: MessagingDao
    ) {
        stopConversationsSync()
        val db = getFirestore() ?: return

        conversationsPrimaryListener = db.collection(COLLECTION_CONVERSATIONS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Admin conversations listener error: ${error.message}")
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    scope.launch(Dispatchers.IO) {
                        val parsed = snapshot.documents.mapNotNull { parseConversationDoc(it) }
                        if (parsed.isNotEmpty()) {
                            messagingDao.insertConversations(parsed)
                            saveConversationsBackupToPrefs(parsed)
                        }
                    }
                }
            }
    }

    fun stopActiveChatMessagesSync() {
        activeMessagesTopListener?.remove()
        activeMessagesTopListener = null
        activeMessagesSubListener?.remove()
        activeMessagesSubListener = null
        activeConversationTypingListener?.remove()
        activeConversationTypingListener = null
    }

    fun startActiveConversationTypingSync(
        conversationId: String,
        myUid: String,
        onRemoteTypingChanged: (Boolean) -> Unit
    ) {
        activeConversationTypingListener?.remove()
        activeConversationTypingListener = null
        if (conversationId.isBlank() || myUid.isBlank()) {
            onRemoteTypingChanged(false)
            return
        }
        val db = getFirestore() ?: return
        activeConversationTypingListener = db.collection(COLLECTION_CONVERSATIONS)
            .document(conversationId)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null || !snapshot.exists()) return@addSnapshotListener
                val typingUid = snapshot.getString("typingUserId").orEmpty()
                val typingAt = snapshot.getLong("typingAt") ?: 0L
                val isOtherTyping = typingUid.isNotBlank() &&
                    typingUid != myUid &&
                    (System.currentTimeMillis() - typingAt) in 0L..7000L
                onRemoteTypingChanged(isOtherTyping)
            }
    }

    suspend fun updateTypingStatusInCloud(
        conversationId: String,
        userId: String,
        isTyping: Boolean
    ) = withContext(Dispatchers.IO) {
        if (conversationId.isBlank() || userId.isBlank()) return@withContext
        val db = getFirestore() ?: return@withContext
        try {
            val payload = hashMapOf<String, Any>(
                "typingUserId" to if (isTyping) userId else "",
                "typingAt" to if (isTyping) System.currentTimeMillis() else 0L
            )
            db.collection(COLLECTION_CONVERSATIONS)
                .document(conversationId)
                .set(payload, SetOptions.merge())
                .await()
        } catch (_: Exception) {}
    }

    fun startActiveChatMessagesSync(
        scope: CoroutineScope,
        conversationId: String,
        readerRole: String,
        messagingDao: MessagingDao
    ) {
        stopActiveChatMessagesSync()
        if (conversationId.isBlank()) return
        val db = getFirestore() ?: return

        // Listen to subcollection: conversations/{conversationId}/messages
        activeMessagesSubListener = db.collection(COLLECTION_CONVERSATIONS)
            .document(conversationId)
            .collection(COLLECTION_MESSAGES)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Subcollection messages listener error: ${error.message}")
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    scope.launch(Dispatchers.IO) {
                        val msgs = snapshot.documents.mapNotNull { parseChatMessageDoc(it, conversationId) }
                        if (msgs.isNotEmpty()) {
                            messagingDao.insertMessages(msgs)
                            saveMessagesBackupToPrefs(msgs)
                            val hasUnreadIncoming = msgs.any { it.senderRole != readerRole && it.status != "read" }
                            if (hasUnreadIncoming && (readerRole == "visitor" || readerRole == "matchmaker")) {
                                markConversationAsReadInCloudAndLocal(conversationId, readerRole, messagingDao)
                            }
                        }
                    }
                }
            }

        // Also listen to top-level `messages` collection filtered by conversationId for 100% web interoperability
        activeMessagesTopListener = db.collection(COLLECTION_MESSAGES)
            .whereEqualTo("conversationId", conversationId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Top-level messages listener error: ${error.message}")
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    scope.launch(Dispatchers.IO) {
                        val msgs = snapshot.documents.mapNotNull { parseChatMessageDoc(it, conversationId) }
                        if (msgs.isNotEmpty()) {
                            messagingDao.insertMessages(msgs)
                            saveMessagesBackupToPrefs(msgs)
                            val hasUnreadIncoming = msgs.any { it.senderRole != readerRole && it.status != "read" }
                            if (hasUnreadIncoming && (readerRole == "visitor" || readerRole == "matchmaker")) {
                                markConversationAsReadInCloudAndLocal(conversationId, readerRole, messagingDao)
                            }
                        }
                    }
                }
            }
    }

    suspend fun ensureConversationInCloudAndLocal(
        conversation: ConversationEntity,
        messagingDao: MessagingDao
    ): ConversationEntity = withContext(Dispatchers.IO) {
        val existingLocal = messagingDao.getConversationById(conversation.id)
        val merged = if (existingLocal != null) {
            existingLocal.copy(
                visitorName = conversation.visitorName.ifBlank { existingLocal.visitorName },
                visitorEmail = conversation.visitorEmail.ifBlank { existingLocal.visitorEmail },
                matchmakerName = conversation.matchmakerName.ifBlank { existingLocal.matchmakerName },
                matchmakerUsername = conversation.matchmakerUsername.ifBlank { existingLocal.matchmakerUsername },
                listingId = conversation.listingId ?: existingLocal.listingId,
                listingTitle = conversation.listingTitle ?: existingLocal.listingTitle
            )
        } else {
            conversation
        }
        messagingDao.insertConversation(merged)
        saveConversationsBackupToPrefs(listOf(merged))

        val db = getFirestore()
        if (db != null) {
            try {
                val docRef = db.collection(COLLECTION_CONVERSATIONS).document(merged.id)
                val cloudDoc = try {
                    docRef.get().await()
                } catch (_: Exception) {
                    null
                }
                if (cloudDoc != null && cloudDoc.exists()) {
                    val cloudConv = parseConversationDoc(cloudDoc)
                    if (cloudConv != null) {
                        val updated = cloudConv.copy(
                            listingId = conversation.listingId ?: cloudConv.listingId,
                            listingTitle = conversation.listingTitle ?: cloudConv.listingTitle
                        )
                        messagingDao.insertConversation(updated)
                        saveConversationsBackupToPrefs(listOf(updated))
                        if (conversation.listingId != null && cloudConv.listingId != conversation.listingId) {
                            docRef.set(
                                mapOf(
                                    "listingId" to conversation.listingId,
                                    "listingTitle" to (conversation.listingTitle ?: "")
                                ),
                                SetOptions.merge()
                            ).await()
                        }
                        return@withContext updated
                    }
                } else {
                    val map = hashMapOf<String, Any?>(
                        "id" to merged.id,
                        "visitorUid" to merged.visitorUid,
                        "visitorName" to merged.visitorName,
                        "visitorEmail" to merged.visitorEmail,
                        "matchmakerId" to merged.matchmakerId,
                        "matchmakerUsername" to merged.matchmakerUsername,
                        "matchmakerName" to merged.matchmakerName,
                        "listingId" to merged.listingId,
                        "listingTitle" to merged.listingTitle,
                        "lastMessage" to merged.lastMessage,
                        "lastMessageAt" to merged.lastMessageAt,
                        "unreadByVisitor" to merged.unreadByVisitor,
                        "unreadByMatchmaker" to merged.unreadByMatchmaker,
                        "createdAt" to merged.createdAt
                    )
                    docRef.set(map, SetOptions.merge()).await()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to sync conversation header to Firestore: ${e.message}")
            }
        }
        merged
    }

    suspend fun sendChatMessageToCloudAndLocal(
        conversation: ConversationEntity,
        message: ChatMessageEntity,
        messagingDao: MessagingDao
    ) = withContext(Dispatchers.IO) {
        val isVisitorSender = message.senderRole == "visitor"
        val previewLastMsg = ChatMessageCodec.conversationPreview(message.text, message.imageUrl)
        val updatedConv = conversation.copy(
            lastMessage = previewLastMsg,
            lastMessageAt = message.createdAt,
            unreadByMatchmaker = if (isVisitorSender) conversation.unreadByMatchmaker + 1 else conversation.unreadByMatchmaker,
            unreadByVisitor = if (!isVisitorSender) conversation.unreadByVisitor + 1 else conversation.unreadByVisitor
        )

        // 1. Save immediately in local Room and SharedPreferences backup so no message is ever lost
        messagingDao.insertConversation(updatedConv)
        messagingDao.insertMessage(message)
        saveConversationsBackupToPrefs(listOf(updatedConv))
        saveMessagesBackupToPrefs(listOf(message))

        // 2. Push to Firestore (`conversations/{convId}`, subcollection `messages`, and top-level `messages`)
        val db = getFirestore() ?: return@withContext
        try {
            val convMap = hashMapOf<String, Any?>(
                "id" to updatedConv.id,
                "visitorUid" to updatedConv.visitorUid,
                "visitorName" to updatedConv.visitorName,
                "visitorEmail" to updatedConv.visitorEmail,
                "matchmakerId" to updatedConv.matchmakerId,
                "matchmakerUsername" to updatedConv.matchmakerUsername,
                "matchmakerName" to updatedConv.matchmakerName,
                "listingId" to updatedConv.listingId,
                "listingTitle" to updatedConv.listingTitle,
                "lastMessage" to updatedConv.lastMessage,
                "lastMessageAt" to updatedConv.lastMessageAt,
                "createdAt" to updatedConv.createdAt
            )
            if (isVisitorSender) {
                convMap["unreadByMatchmaker"] = FieldValue.increment(1)
            } else {
                convMap["unreadByVisitor"] = FieldValue.increment(1)
            }

            val deliveredMsg = message.copy(status = "delivered")
            val msgMap = hashMapOf<String, Any>(
                "id" to deliveredMsg.id,
                "conversationId" to deliveredMsg.conversationId,
                "senderId" to deliveredMsg.senderId,
                "senderName" to deliveredMsg.senderName,
                "senderRole" to deliveredMsg.senderRole,
                "receiverId" to deliveredMsg.receiverId,
                "text" to deliveredMsg.text,
                "imageUrl" to deliveredMsg.imageUrl,
                "status" to deliveredMsg.status,
                "createdAt" to deliveredMsg.createdAt
            )

            db.collection(COLLECTION_CONVERSATIONS)
                .document(updatedConv.id)
                .set(convMap, SetOptions.merge())
                .await()

            db.collection(COLLECTION_CONVERSATIONS)
                .document(updatedConv.id)
                .collection(COLLECTION_MESSAGES)
                .document(deliveredMsg.id)
                .set(msgMap, SetOptions.merge())
                .await()

            db.collection(COLLECTION_MESSAGES)
                .document(deliveredMsg.id)
                .set(msgMap, SetOptions.merge())
                .await()

            messagingDao.insertMessage(deliveredMsg)
            saveMessagesBackupToPrefs(listOf(deliveredMsg))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to push chat message to Firestore: ${e.message}", e)
        }
    }

    suspend fun markConversationAsReadInCloudAndLocal(
        conversationId: String,
        readerRole: String, // "visitor" | "matchmaker"
        messagingDao: MessagingDao
    ) = withContext(Dispatchers.IO) {
        if (conversationId.isBlank()) return@withContext
        if (readerRole == "visitor") {
            messagingDao.clearUnreadForVisitor(conversationId)
        } else if (readerRole == "matchmaker") {
            messagingDao.clearUnreadForMatchmaker(conversationId)
        }
        messagingDao.markIncomingMessagesAsRead(conversationId, readerRole)

        val db = getFirestore() ?: return@withContext
        try {
            val unreadField = if (readerRole == "visitor") "unreadByVisitor" else "unreadByMatchmaker"
            db.collection(COLLECTION_CONVERSATIONS)
                .document(conversationId)
                .set(mapOf(unreadField to 0), SetOptions.merge())
                .await()

            val subDocs = db.collection(COLLECTION_CONVERSATIONS)
                .document(conversationId)
                .collection(COLLECTION_MESSAGES)
                .get()
                .await()
            for (doc in subDocs.documents) {
                val senderRole = doc.getString("senderRole") ?: ""
                val status = doc.getString("status") ?: ""
                if (senderRole != readerRole && status != "read") {
                    doc.reference.set(mapOf("status" to "read"), SetOptions.merge())
                }
            }

            val topDocs = db.collection(COLLECTION_MESSAGES)
                .whereEqualTo("conversationId", conversationId)
                .get()
                .await()
            for (doc in topDocs.documents) {
                val senderRole = doc.getString("senderRole") ?: ""
                val status = doc.getString("status") ?: ""
                if (senderRole != readerRole && status != "read") {
                    doc.reference.set(mapOf("status" to "read"), SetOptions.merge())
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to mark messages as read in Firestore: ${e.message}")
        }
    }
}
