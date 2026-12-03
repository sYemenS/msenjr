package com.example.data.repository

import android.content.Context
import com.example.data.local.DirectInquiryDao
import com.example.data.local.MarriageListingDao
import com.example.data.local.MatchmakerDao
import com.example.data.local.MatchmakerReviewDao
import com.example.data.local.SeedData
import com.example.data.model.DUPLICATE_LISTING_ERROR_MESSAGE
import com.example.data.model.DirectInquiryEntity
import com.example.data.model.ListingWithMatchmaker
import com.example.data.model.MarriageListingEntity
import com.example.data.model.MatchmakerEntity
import com.example.data.model.MatchmakerReviewEntity
import com.example.data.model.hasDuplicateIn
import com.example.data.remote.FirestoreSyncManager
import com.example.data.remote.SupabaseSyncManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.security.SecureRandom

class MatchmakerRepository(
    private val matchmakerDao: MatchmakerDao,
    private val marriageListingDao: MarriageListingDao,
    private val directInquiryDao: DirectInquiryDao,
    private val matchmakerReviewDao: MatchmakerReviewDao,
    private val context: Context? = null
) {
    companion object {
        const val ADMIN_EMAIL = "alyhr333@gmail.com"
        const val ADMIN_PASSWORD = "F$7i3L9d6"
        private const val PREFS_NAME = "arab_matchmaker_prefs"
        private const val KEY_SEEDED_ONCE = "has_initialized_seed_data_v2"
    }

    // Reactive streams (deduplicated to avoid redundant UI recompositions)
    val allActiveListings: Flow<List<ListingWithMatchmaker>> =
        marriageListingDao.getAllActiveListingsWithMatchmaker().distinctUntilChanged()

    val allListingsAdmin: Flow<List<ListingWithMatchmaker>> =
        marriageListingDao.getAllListingsAdminWithMatchmaker().distinctUntilChanged()

    val allMatchmakers: Flow<List<MatchmakerEntity>> =
        matchmakerDao.getAllMatchmakers().distinctUntilChanged()

    val allInquiriesAdmin: Flow<List<DirectInquiryEntity>> =
        directInquiryDao.getAllInquiriesAdmin().distinctUntilChanged()

    val activeListingsCount: Flow<Int> =
        marriageListingDao.getActiveListingsCount().distinctUntilChanged()

    val matchmakersCount: Flow<Int> =
        matchmakerDao.getMatchmakersCount().distinctUntilChanged()

    suspend fun upsertListingsBatch(listings: List<MarriageListingEntity>) = withContext(Dispatchers.IO) {
        if (listings.isNotEmpty()) {
            marriageListingDao.insertAll(listings)
        }
    }

    suspend fun upsertMatchmakersBatch(matchmakers: List<MatchmakerEntity>) = withContext(Dispatchers.IO) {
        if (matchmakers.isNotEmpty()) {
            matchmakerDao.insertAll(matchmakers)
        }
    }

    fun getInquiriesForMatchmaker(matchmakerId: Long): Flow<List<DirectInquiryEntity>> {
        return directInquiryDao.getInquiriesForMatchmaker(matchmakerId).distinctUntilChanged()
    }

    fun getInquiriesByIds(ids: List<Long>): Flow<List<DirectInquiryEntity>> {
        return directInquiryDao.getInquiriesByIds(ids).distinctUntilChanged()
    }

    fun getListingsForMatchmaker(matchmakerId: Long): Flow<List<ListingWithMatchmaker>> {
        return marriageListingDao.getListingsByMatchmaker(matchmakerId).distinctUntilChanged()
    }

    fun observeMatchmakerById(id: Long): Flow<MatchmakerEntity?> {
        return matchmakerDao.observeMatchmakerById(id).distinctUntilChanged()
    }

    suspend fun getMatchmakerById(id: Long): MatchmakerEntity? = withContext(Dispatchers.IO) {
        matchmakerDao.getMatchmakerById(id)
    }

    suspend fun getMatchmakerByUsername(username: String): MatchmakerEntity? = withContext(Dispatchers.IO) {
        matchmakerDao.getMatchmakerByUsername(username.trim())
    }

    fun getListingById(id: Long): Flow<ListingWithMatchmaker?> {
        return marriageListingDao.getListingByIdWithMatchmaker(id).distinctUntilChanged()
    }

    /**
     * Safety seeder & Cloud Sync.
     * Seeds initial sample data ONLY ONCE on the very first install of the app.
     * If the admin or user has deleted records, it will NEVER re-seed or restore them!
     */
    suspend fun checkAndSeedIfEmpty() = withContext(Dispatchers.IO) {
        val prefs = context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val hasSeededBefore = prefs?.getBoolean(KEY_SEEDED_ONCE, false) ?: false

        if (!hasSeededBefore) {
            val currentList = matchmakerDao.getAllMatchmakers().first()
            if (currentList.isEmpty()) {
                matchmakerDao.insertAll(SeedData.initialMatchmakers)
                marriageListingDao.insertAll(SeedData.initialListings)
                directInquiryDao.insertAll(SeedData.initialInquiries)
                matchmakerReviewDao.insertAll(SeedData.initialReviews)
            }
            prefs?.edit()?.putBoolean(KEY_SEEDED_ONCE, true)?.apply()
        }

        // Ensure newly added seed listings (like Fujairah UAE) are populated if not present
        val hasSeededV3 = prefs?.getBoolean("has_initialized_seed_data_v3", false) ?: false
        if (!hasSeededV3) {
            marriageListingDao.insertAll(SeedData.initialListings)
            prefs?.edit()?.putBoolean("has_initialized_seed_data_v3", true)?.apply()
        }

        // Sync live updates from Firestore Cloud if available
        try {
            FirestoreSyncManager.syncFromCloud(matchmakerDao, marriageListingDao)
        } catch (_: Exception) {}
    }

    /**
     * Complete wipe of all previous sample / registration data.
     * Deletes from local Room and Firebase Firestore.
     */
    suspend fun clearAllDataPermanently() = withContext(Dispatchers.IO) {
        val prefs = context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs?.edit()?.putBoolean(KEY_SEEDED_ONCE, true)?.apply()

        FirestoreSyncManager.clearAllCloudData(
            matchmakerDao,
            marriageListingDao,
            directInquiryDao
        )
    }

    // Authentication
    fun verifyAdminCredentials(email: String, pass: String): Boolean {
        return email.trim().equals(ADMIN_EMAIL, ignoreCase = true) && pass == ADMIN_PASSWORD
    }

    suspend fun loginMatchmaker(username: String, pass: String): MatchmakerEntity? = withContext(Dispatchers.IO) {
        val matchmaker = matchmakerDao.getMatchmakerByUsername(username.trim())
        if (matchmaker != null && matchmaker.password == pass) {
            matchmaker
        } else {
            null
        }
    }

    // Admin-Only Matchmaker Provisioning
    suspend fun createMatchmakerByAdmin(
        username: String,
        password: String,
        fullName: String,
        country: String,
        city: String,
        phone: String,
        whatsapp: String,
        bio: String,
        fee: String,
        rating: Double = 4.9,
        totalSuccessMatches: Int = 12,
        avatarUrl: String = ""
    ): Result<Long> = withContext(Dispatchers.IO) {
        try {
            val existing = matchmakerDao.getMatchmakerByUsername(username.trim())
            if (existing != null) {
                return@withContext Result.failure(Exception("اسم المستخدم مستخدم مسبقاً، يرجى اختيار اسم مستخدم آخر"))
            }

            val entity = MatchmakerEntity(
                username = username.trim(),
                password = password.trim(),
                fullName = fullName.trim(),
                country = country.trim(),
                city = city.trim(),
                phone = phone.trim(),
                whatsapp = whatsapp.trim(),
                bio = bio.trim(),
                isVerified = true,
                consultationFee = fee.ifBlank { "سعي ميسر عند التوفيق" },
                rating = rating.coerceIn(1.0, 5.0),
                totalSuccessMatches = totalSuccessMatches.coerceAtLeast(0),
                avatarUrl = avatarUrl.trim()
            )
            val newId = matchmakerDao.insertMatchmaker(entity)
            val insertedEntity = entity.copy(id = newId)
            try {
                FirestoreSyncManager.saveMatchmakerToCloud(insertedEntity)
            } catch (_: Exception) {}
            try {
                SupabaseSyncManager.upsertMatchmaker(insertedEntity)
            } catch (_: Exception) {}
            Result.success(newId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateMatchmakerByAdmin(
        updated: MatchmakerEntity,
        previousUsername: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val cleanUsername = updated.username.trim()
            if (cleanUsername != previousUsername.trim()) {
                val existing = matchmakerDao.getMatchmakerByUsername(cleanUsername)
                if (existing != null && existing.id != updated.id) {
                    return@withContext Result.failure(Exception("اسم المستخدم الجديد مستخدم بالفعل لحساب آخر"))
                }
            }
            val cleanedEntity = updated.copy(
                username = cleanUsername,
                password = updated.password.trim(),
                fullName = updated.fullName.trim(),
                country = updated.country.trim(),
                city = updated.city.trim(),
                phone = updated.phone.trim(),
                whatsapp = updated.whatsapp.trim(),
                bio = updated.bio.trim(),
                consultationFee = updated.consultationFee.trim().ifBlank { "سعي ميسر عند التوفيق" },
                rating = updated.rating.coerceIn(1.0, 5.0),
                totalSuccessMatches = updated.totalSuccessMatches.coerceAtLeast(0),
                avatarUrl = updated.avatarUrl.trim()
            )
            matchmakerDao.updateMatchmaker(cleanedEntity)
            try {
                FirestoreSyncManager.saveMatchmakerToCloud(cleanedEntity, previousUsername)
            } catch (_: Exception) {}
            try {
                SupabaseSyncManager.upsertMatchmaker(cleanedEntity)
            } catch (_: Exception) {}
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Helper generator for admin
    fun generateSecureCredentials(prefix: String = "om"): Pair<String, String> {
        val random = SecureRandom()
        val numSuffix = 100 + random.nextInt(900)
        val username = "${prefix.trim().lowercase().replace(" ", "_")}_$numSuffix"

        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789!@#$"
        val passBuilder = StringBuilder()
        for (i in 0 until 9) {
            passBuilder.append(chars[random.nextInt(chars.length)])
        }
        return Pair(username, passBuilder.toString())
    }

    // Matchmaker & Admin deletions
    suspend fun deleteMatchmaker(matchmakerId: Long) = withContext(Dispatchers.IO) {
        val mm = matchmakerDao.getMatchmakerById(matchmakerId)
        matchmakerDao.deleteById(matchmakerId)
        marriageListingDao.deleteByMatchmakerId(matchmakerId)
        try {
            FirestoreSyncManager.deleteMatchmakerFromCloud(matchmakerId, mm?.username ?: "")
        } catch (_: Exception) {}
        try {
            SupabaseSyncManager.deleteMatchmaker(matchmakerId)
        } catch (_: Exception) {}
    }

    suspend fun updateMatchmakerProfile(matchmaker: MatchmakerEntity) = withContext(Dispatchers.IO) {
        matchmakerDao.updateMatchmaker(matchmaker)
        try {
            FirestoreSyncManager.saveMatchmakerToCloud(matchmaker)
        } catch (_: Exception) {}
        try {
            SupabaseSyncManager.upsertMatchmaker(matchmaker)
        } catch (_: Exception) {}
    }

    // Listings
    suspend fun createMarriageListing(listing: MarriageListingEntity): Result<Long> = withContext(Dispatchers.IO) {
        val activeListings = marriageListingDao.getActiveListingsByMatchmakerSync(listing.matchmakerId)
        if (listing.hasDuplicateIn(activeListings)) {
            return@withContext Result.failure(IllegalArgumentException(DUPLICATE_LISTING_ERROR_MESSAGE))
        }
        val cleanedListing = listing.copy(
            title = listing.title.trim().replace(Regex("\\s+"), " "),
            city = listing.city.trim().replace(Regex("\\s+"), " "),
            country = listing.country.trim().replace(Regex("\\s+"), " "),
            nationality = listing.nationality.trim().replace(Regex("\\s+"), " "),
            maritalStatus = listing.maritalStatus.trim().replace(Regex("\\s+"), " "),
            education = listing.education.trim().replace(Regex("\\s+"), " "),
            job = listing.job.trim().replace(Regex("\\s+"), " "),
            specificationsSought = listing.specificationsSought.trim().replace(Regex("\\s+"), " "),
            notes = listing.notes.trim().replace(Regex("\\s+"), " ")
        )
        val newId = marriageListingDao.insertListing(cleanedListing)
        val savedListing = cleanedListing.copy(id = newId)
        try {
            FirestoreSyncManager.saveListingToCloud(savedListing)
        } catch (_: Exception) {}
        try {
            SupabaseSyncManager.upsertPost(savedListing)
        } catch (_: Exception) {}
        Result.success(newId)
    }

    suspend fun updateMarriageListing(listing: MarriageListingEntity): Result<Unit> = withContext(Dispatchers.IO) {
        val activeListings = marriageListingDao.getActiveListingsByMatchmakerSync(listing.matchmakerId)
        if (listing.hasDuplicateIn(activeListings)) {
            return@withContext Result.failure(IllegalArgumentException(DUPLICATE_LISTING_ERROR_MESSAGE))
        }
        val cleanedListing = listing.copy(
            title = listing.title.trim().replace(Regex("\\s+"), " "),
            city = listing.city.trim().replace(Regex("\\s+"), " "),
            country = listing.country.trim().replace(Regex("\\s+"), " "),
            nationality = listing.nationality.trim().replace(Regex("\\s+"), " "),
            maritalStatus = listing.maritalStatus.trim().replace(Regex("\\s+"), " "),
            education = listing.education.trim().replace(Regex("\\s+"), " "),
            job = listing.job.trim().replace(Regex("\\s+"), " "),
            specificationsSought = listing.specificationsSought.trim().replace(Regex("\\s+"), " "),
            notes = listing.notes.trim().replace(Regex("\\s+"), " ")
        )
        marriageListingDao.updateListing(cleanedListing)
        try {
            FirestoreSyncManager.saveListingToCloud(cleanedListing)
        } catch (_: Exception) {}
        try {
            SupabaseSyncManager.upsertPost(cleanedListing)
        } catch (_: Exception) {}
        Result.success(Unit)
    }

    suspend fun deleteMarriageListing(listingId: Long) = withContext(Dispatchers.IO) {
        marriageListingDao.deleteById(listingId)
        try {
            FirestoreSyncManager.deleteListingFromCloud(listingId)
        } catch (_: Exception) {}
        try {
            SupabaseSyncManager.deletePost(listingId)
        } catch (_: Exception) {}
    }

    suspend fun adminCreateMarriageListing(listing: MarriageListingEntity): Result<Long> = withContext(Dispatchers.IO) {
        val cleanedListing = listing.copy(
            title = listing.title.trim().replace(Regex("\\s+"), " "),
            city = listing.city.trim().replace(Regex("\\s+"), " "),
            country = listing.country.trim().replace(Regex("\\s+"), " "),
            nationality = listing.nationality.trim().replace(Regex("\\s+"), " "),
            maritalStatus = listing.maritalStatus.trim().replace(Regex("\\s+"), " "),
            education = listing.education.trim().replace(Regex("\\s+"), " "),
            job = listing.job.trim().replace(Regex("\\s+"), " "),
            specificationsSought = listing.specificationsSought.trim().replace(Regex("\\s+"), " "),
            notes = listing.notes.trim().replace(Regex("\\s+"), " ")
        )
        val newId = marriageListingDao.insertListing(cleanedListing)
        val savedListing = cleanedListing.copy(id = newId)
        try {
            FirestoreSyncManager.saveListingToCloud(savedListing)
        } catch (_: Exception) {}
        try {
            SupabaseSyncManager.upsertPost(savedListing)
        } catch (_: Exception) {}
        Result.success(newId)
    }

    suspend fun adminUpdateMarriageListing(listing: MarriageListingEntity): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanedListing = listing.copy(
            title = listing.title.trim().replace(Regex("\\s+"), " "),
            city = listing.city.trim().replace(Regex("\\s+"), " "),
            country = listing.country.trim().replace(Regex("\\s+"), " "),
            nationality = listing.nationality.trim().replace(Regex("\\s+"), " "),
            maritalStatus = listing.maritalStatus.trim().replace(Regex("\\s+"), " "),
            education = listing.education.trim().replace(Regex("\\s+"), " "),
            job = listing.job.trim().replace(Regex("\\s+"), " "),
            specificationsSought = listing.specificationsSought.trim().replace(Regex("\\s+"), " "),
            notes = listing.notes.trim().replace(Regex("\\s+"), " ")
        )
        marriageListingDao.updateListing(cleanedListing)
        try {
            FirestoreSyncManager.saveListingToCloud(cleanedListing)
        } catch (_: Exception) {}
        try {
            SupabaseSyncManager.upsertPost(cleanedListing)
        } catch (_: Exception) {}
        Result.success(Unit)
    }

    suspend fun toggleListingStatus(listingId: Long, isActive: Boolean) = withContext(Dispatchers.IO) {
        marriageListingDao.toggleActive(listingId, isActive)
        val updated = marriageListingDao.getListingByIdWithMatchmaker(listingId).first()?.listing
        if (updated != null) {
            try {
                FirestoreSyncManager.saveListingToCloud(updated)
            } catch (_: Exception) {}
            try {
                SupabaseSyncManager.upsertPost(updated)
            } catch (_: Exception) {}
        }
    }

    suspend fun adminSetMatchmakerVerified(matchmaker: MatchmakerEntity, verified: Boolean) = withContext(Dispatchers.IO) {
        val updated = matchmaker.copy(isVerified = verified)
        matchmakerDao.updateMatchmaker(updated)
        try {
            FirestoreSyncManager.saveMatchmakerToCloud(updated)
        } catch (_: Exception) {}
        try {
            SupabaseSyncManager.upsertMatchmaker(updated)
        } catch (_: Exception) {}
    }

    // Inquiries
    suspend fun submitInquiry(inquiry: DirectInquiryEntity): Long = withContext(Dispatchers.IO) {
        directInquiryDao.insertInquiry(inquiry)
    }

    suspend fun updateInquiryStatus(inquiryId: Long, status: String) = withContext(Dispatchers.IO) {
        directInquiryDao.updateStatus(inquiryId, status)
    }

    suspend fun deleteInquiry(inquiryId: Long) = withContext(Dispatchers.IO) {
        directInquiryDao.deleteById(inquiryId)
    }

    // Reviews & Testimonials
    fun getReviewsForMatchmaker(matchmakerId: Long): Flow<List<MatchmakerReviewEntity>> {
        return matchmakerReviewDao.getReviewsForMatchmaker(matchmakerId).distinctUntilChanged()
    }

    suspend fun addReview(review: MatchmakerReviewEntity): Long = withContext(Dispatchers.IO) {
        matchmakerReviewDao.insertReview(review)
    }

    suspend fun deleteReview(reviewId: Long) = withContext(Dispatchers.IO) {
        matchmakerReviewDao.deleteReviewById(reviewId)
    }
}
