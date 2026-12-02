package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.BuildConfig
import com.example.data.model.ChatMessageCodec
import com.example.data.model.ChatMessageEntity
import com.example.data.model.ConversationEntity
import com.example.data.model.MarriageListingEntity
import com.example.data.model.MatchmakerEntity
import com.example.data.model.PublicChatMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Centralized Supabase REST + Storage manager built on OkHttp, org.json, and Kotlin Coroutines.
 * Always includes:
 *  - apikey: <SUPABASE_PUBLISHABLE_KEY>
 *  - Authorization: Bearer <SUPABASE_PUBLISHABLE_KEY>
 *  - Content-Type: application/json
 *  - Prefer: return=representation
 */
object SupabaseSyncManager {

    private const val TAG = "SupabaseSyncManager"

    private const val TABLE_PUBLIC_CHAT = "public_chat_messages"
    private const val TABLE_USERS = "users"
    private const val TABLE_MATCHMAKERS = "matchmakers"
    private const val TABLE_POSTS = "posts"
    private const val TABLE_CONVERSATIONS = "conversations"
    private const val TABLE_MESSAGES = "messages"
    private const val TABLE_BLOCKS_REPORTS = "blocks_reports"

    private val ALLOWED_STORAGE_FOLDERS = setOf("chats", "avatars", "posts", "matchmakers", "general")
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    private val JPEG_MEDIA_TYPE = "image/jpeg".toMediaType()

    private val baseUrl: String
        get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    private val publishableKey: String
        get() = BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim()

    private val storageBucket: String
        get() = BuildConfig.SUPABASE_STORAGE_BUCKET.trim().ifBlank { "media" }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    private fun isConfigured(): Boolean {
        return baseUrl.startsWith("https://") && publishableKey.isNotBlank()
    }

    private fun restBaseHttpUrl(table: String) =
        "$baseUrl/rest/v1/$table".toHttpUrlOrNull()

    private fun Request.Builder.withSupabaseHeaders(prefer: String = "return=representation"): Request.Builder {
        header("apikey", publishableKey)
        header("Authorization", "Bearer $publishableKey")
        header("Content-Type", "application/json")
        header("Accept", "application/json")
        if (prefer.isNotBlank()) {
            header("Prefer", prefer)
        }
        return this
    }

    private fun formatIsoNow(millis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date(millis))
    }

    // =========================================================================
    // 1. Image Compression & Supabase Storage Upload (`media` bucket)
    // =========================================================================

    suspend fun compressImageUriToJpegBytes(context: Context, uri: Uri): ByteArray? =
        withContext(Dispatchers.IO) {
            try {
                val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@withContext null
                compressBytesToJpeg(rawBytes)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to read/compress image uri: ${e.message}")
                null
            }
        }

    fun compressBytesToJpeg(rawBytes: ByteArray): ByteArray? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            val origW = bounds.outWidth
            val origH = bounds.outHeight
            if (origW <= 0 || origH <= 0) return null

            var sampleSize = 1
            while ((origW / sampleSize) > 2160 || (origH / sampleSize) > 2160) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                ?: return null

            val maxDim = 1080
            val width = decoded.width
            val height = decoded.height
            val finalBitmap = if (width > maxDim || height > maxDim) {
                val scale = maxDim.toFloat() / maxOf(width, height).toFloat()
                val newW = (width * scale).toInt().coerceAtLeast(1)
                val newH = (height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, newW, newH, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val output = ByteArrayOutputStream()
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, 75, output)
            finalBitmap.recycle()
            output.toByteArray()
        } catch (e: Exception) {
            Log.w(TAG, "JPEG compression failed: ${e.message}")
            null
        }
    }

    suspend fun uploadImageToSupabaseStorage(
        bytes: ByteArray,
        folder: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("إعدادات Supabase غير مكتملة"))
        }

        val safeFolder = folder.trim().lowercase(Locale.US).let {
            if (it in ALLOWED_STORAGE_FOLDERS) it else "general"
        }

        val compressedBytes = compressBytesToJpeg(bytes) ?: bytes
        if (compressedBytes.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("تعذر معالجة الصورة المختارة"))
        }

        val fileName = "${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.jpg"
        val objectPath = "$safeFolder/$fileName"
        val uploadUrl = "$baseUrl/storage/v1/object/$storageBucket/$objectPath"
        val publicUrl = "$baseUrl/storage/v1/object/public/$storageBucket/$objectPath"

        try {
            val request = Request.Builder()
                .url(uploadUrl)
                .header("apikey", publishableKey)
                .header("Authorization", "Bearer $publishableKey")
                .header("Content-Type", "image/jpeg")
                .header("x-upsert", "true")
                .post(compressedBytes.toRequestBody(JPEG_MEDIA_TYPE))
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    Result.success(publicUrl)
                } else {
                    val errBody = response.body?.string().orEmpty()
                    Log.w(TAG, "Storage upload failed (${response.code}): $errBody")
                    Result.failure(IOException(extractReadableError(response.code, errBody)))
                }
            }
        } catch (e: IOException) {
            Result.failure(IOException("تعذر الاتصال بالإنترنت لرفع الصورة"))
        } catch (e: Exception) {
            Result.failure(Exception("حدث خطأ أثناء رفع الصورة: ${e.localizedMessage ?: ""}"))
        }
    }

    // =========================================================================
    // 2. Public Live Chat (`public_chat_messages`)
    // =========================================================================

    /**
     * Fetches the latest 50 public chat messages (`select=*&order=created_at.desc&limit=50`)
     * and reverses them chronologically (oldest -> newest).
     */
    suspend fun fetchPublicChatMessages(limit: Int = 50): Result<List<PublicChatMessage>> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) {
                return@withContext Result.failure(IllegalStateException("إعدادات Supabase غير مفعلة"))
            }
            val url = restBaseHttpUrl(TABLE_PUBLIC_CHAT)?.newBuilder()
                ?.addQueryParameter("select", "*")
                ?.addQueryParameter("order", "created_at.desc")
                ?.addQueryParameter("limit", limit.coerceIn(1, 100).toString())
                ?.build()
                ?: return@withContext Result.failure(IllegalStateException("رابط Supabase غير صالح"))

            try {
                val request = Request.Builder()
                    .url(url)
                    .withSupabaseHeaders()
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        Log.w(TAG, "fetchPublicChatMessages failed (${response.code}): $body")
                        return@withContext Result.failure(
                            IOException(extractReadableError(response.code, body))
                        )
                    }
                    val array = JSONArray(body.ifBlank { "[]" })
                    val parsed = mutableListOf<PublicChatMessage>()
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        parsed.add(parsePublicChatMessage(obj))
                    }
                    // Reverse so oldest is at top and newest is at bottom
                    val chronological = parsed.reversed()
                    Result.success(chronological)
                }
            } catch (e: IOException) {
                Result.failure(IOException("لا يوجد اتصال بالإنترنت، يرجى التحقق من الشبكة"))
            } catch (e: Exception) {
                Log.w(TAG, "fetchPublicChatMessages exception: ${e.message}")
                Result.failure(e)
            }
        }

    /**
     * Inserts a message into `public_chat_messages` sending ONLY the schema columns:
     * sender_id, sender_name, sender_avatar, sender_role, sender_gender, sender_country,
     * text, reply_to_id, reply_to_sender, reply_to_text.
     */
    suspend fun sendPublicChatMessage(message: PublicChatMessage): Result<PublicChatMessage> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) {
                return@withContext Result.failure(IllegalStateException("إعدادات Supabase غير مفعلة"))
            }
            val payload = JSONObject().apply {
                put("sender_id", message.senderId)
                put("sender_name", message.senderName)
                put("sender_avatar", message.senderAvatar)
                put("sender_role", message.senderRole)
                put("sender_gender", message.senderGender)
                put("sender_country", message.senderCountry)
                put("text", message.content)
                if (!message.replyToId.isNullOrBlank()) put("reply_to_id", message.replyToId)
                if (!message.replyToSender.isNullOrBlank()) put("reply_to_sender", message.replyToSender)
                if (!message.replyToText.isNullOrBlank()) put("reply_to_text", message.replyToText)
            }

            val result = postWithSchemaAdaptation(
                table = TABLE_PUBLIC_CHAT,
                payload = payload,
                prefer = "return=representation"
            )

            result.map { responseBody ->
                try {
                    val trimmed = responseBody.trim()
                    val parsed = if (trimmed.startsWith("[")) {
                        val arr = JSONArray(trimmed)
                        if (arr.length() > 0) parsePublicChatMessage(arr.getJSONObject(0))
                        else message.copy(isPending = false)
                    } else if (trimmed.startsWith("{")) {
                        parsePublicChatMessage(JSONObject(trimmed))
                    } else {
                        message.copy(isPending = false)
                    }
                    if (parsed.content.isBlank() && message.content.isNotBlank()) {
                        parsed.copy(content = message.content, isPending = false)
                    } else {
                        parsed
                    }
                } catch (_: Exception) {
                    message.copy(isPending = false)
                }
            }
        }

    /**
     * Silently deletes a specific public chat message from Supabase so it disappears for all users.
     */
    suspend fun deletePublicChatMessage(messageId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured() || messageId.isBlank()) {
                return@withContext Result.success(Unit)
            }
            val url = restBaseHttpUrl(TABLE_PUBLIC_CHAT)?.newBuilder()
                ?.addQueryParameter("id", "eq.$messageId")
                ?.build()
                ?: return@withContext Result.failure(IllegalStateException("رابط Supabase غير صالح"))
            try {
                val request = Request.Builder()
                    .url(url)
                    .withSupabaseHeaders()
                    .delete()
                    .build()
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        Result.success(Unit)
                    } else {
                        val body = response.body?.string().orEmpty()
                        Log.w(TAG, "deletePublicChatMessage failed (${response.code}): $body")
                        Result.failure(IOException(extractReadableError(response.code, body)))
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "deletePublicChatMessage exception: ${e.message}")
                Result.failure(e)
            }
        }

    /**
     * Silently clears all public chat messages from Supabase.
     */
    suspend fun clearAllPublicChatMessages(): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) return@withContext Result.success(Unit)
            val url = restBaseHttpUrl(TABLE_PUBLIC_CHAT)?.newBuilder()
                ?.addQueryParameter("id", "not.is.null")
                ?.build()
                ?: return@withContext Result.failure(IllegalStateException("رابط Supabase غير صالح"))
            try {
                val request = Request.Builder()
                    .url(url)
                    .withSupabaseHeaders()
                    .delete()
                    .build()
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        Result.success(Unit)
                    } else {
                        val body = response.body?.string().orEmpty()
                        Result.failure(IOException(extractReadableError(response.code, body)))
                    }
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    // =========================================================================
    // 3. Users Table (`users`) — Quick Access & Registered Accounts
    // =========================================================================

    suspend fun upsertUser(
        uid: String,
        displayName: String,
        role: String = "member",
        email: String = "",
        avatarUrl: String = "",
        gender: String = "",
        country: String = "",
        isQuickGuest: Boolean = false
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured() || uid.isBlank()) return@withContext Result.success(Unit)
        val payload = JSONObject().apply {
            put("id", uid)
            put("display_name", displayName.trim())
            put("name", displayName.trim())
            put("role", role)
            if (email.isNotBlank()) put("email", email.trim())
            if (avatarUrl.isNotBlank()) put("avatar_url", avatarUrl.trim())
            if (gender.isNotBlank()) put("gender", gender.trim())
            if (country.isNotBlank()) put("country", country.trim())
            put("is_quick_guest", isQuickGuest)
            put("is_active", true)
            put("is_email_verified", true)
        }
        postWithSchemaAdaptation(
            table = TABLE_USERS,
            payload = payload,
            queryParams = mapOf("on_conflict" to "id"),
            prefer = "resolution=merge-duplicates,return=representation"
        ).map { }
    }

    // =========================================================================
    // 4. Blocks & Reports (`blocks_reports`)
    // =========================================================================

    suspend fun submitBlockOrReport(
        reporterId: String,
        reporterName: String,
        targetUserId: String,
        targetUserName: String,
        messageId: String?,
        actionType: String, // "report" or "block"
        reason: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("إعدادات Supabase غير مفعلة"))
        }
        val payload = JSONObject().apply {
            put("reporter_id", reporterId)
            put("reporter_name", reporterName)
            put("target_user_id", targetUserId)
            put("target_user_name", targetUserName)
            if (!messageId.isNullOrBlank()) put("message_id", messageId)
            put("action_type", actionType)
            put("reason", reason.trim().ifBlank { if (actionType == "block") "حظر مستخدم" else "بلاغ عن محتوى مخالف" })
        }
        postWithSchemaAdaptation(
            table = TABLE_BLOCKS_REPORTS,
            payload = payload,
            prefer = "return=representation"
        ).map { }
    }

    suspend fun fetchBlockedUserIds(reporterId: String): Result<Set<String>> =
        withContext(Dispatchers.IO) {
            if (!isConfigured() || reporterId.isBlank()) return@withContext Result.success(emptySet())
            val url = restBaseHttpUrl(TABLE_BLOCKS_REPORTS)?.newBuilder()
                ?.addQueryParameter("select", "target_user_id,action_type")
                ?.addQueryParameter("reporter_id", "eq.$reporterId")
                ?.addQueryParameter("action_type", "eq.block")
                ?.build()
                ?: return@withContext Result.success(emptySet())

            try {
                val request = Request.Builder()
                    .url(url)
                    .withSupabaseHeaders()
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.success(emptySet())
                    }
                    val arr = JSONArray(response.body?.string().orEmpty().ifBlank { "[]" })
                    val ids = mutableSetOf<String>()
                    for (i in 0 until arr.length()) {
                        val target = arr.optJSONObject(i)?.optStringNonNull("target_user_id").orEmpty()
                        if (target.isNotBlank()) ids.add(target)
                    }
                    Result.success(ids)
                }
            } catch (_: Exception) {
                Result.success(emptySet())
            }
        }

    // =========================================================================
    // 5. Matchmakers (`matchmakers`) & Posts (`posts`) Sync
    // =========================================================================

    suspend fun upsertMatchmaker(matchmaker: MatchmakerEntity): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) return@withContext Result.success(Unit)
            val payload = JSONObject().apply {
                put("id", matchmaker.id.toString())
                put("username", matchmaker.username)
                put("full_name", matchmaker.fullName)
                put("country", matchmaker.country)
                put("city", matchmaker.city)
                put("phone", matchmaker.phone)
                put("whatsapp", matchmaker.whatsapp)
                put("bio", matchmaker.bio)
                put("is_verified", matchmaker.isVerified)
                put("consultation_fee", matchmaker.consultationFee)
                put("rating", matchmaker.rating)
                put("total_success_matches", matchmaker.totalSuccessMatches)
                put("avatar_url", matchmaker.avatarUrl)
            }
            postWithSchemaAdaptation(
                table = TABLE_MATCHMAKERS,
                payload = payload,
                queryParams = mapOf("on_conflict" to "id"),
                prefer = "resolution=merge-duplicates,return=representation"
            ).map { }
        }

    suspend fun deleteMatchmaker(matchmakerId: Long): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) return@withContext Result.success(Unit)
            deleteByField(TABLE_MATCHMAKERS, "id", matchmakerId.toString())
        }

    suspend fun upsertPost(listing: MarriageListingEntity): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) return@withContext Result.success(Unit)
            val payload = JSONObject().apply {
                put("id", listing.id.toString())
                put("matchmaker_id", listing.matchmakerId.toString())
                put("title", listing.title)
                put("gender", listing.gender)
                put("age", listing.age)
                put("country", listing.country)
                put("city", listing.city)
                put("nationality", listing.nationality)
                put("tribe_family", listing.tribeFamily)
                put("marital_status", listing.maritalStatus)
                put("education", listing.education)
                put("job", listing.job)
                put("height", listing.height)
                put("weight", listing.weight)
                put("religious_status", listing.religiousStatus)
                put("housing_status", listing.housingStatus)
                put("mahr_conditions", listing.mahrConditions)
                put("specifications_sought", listing.specificationsSought)
                put("notes", listing.notes)
                put("is_active", listing.isActive)
            }
            postWithSchemaAdaptation(
                table = TABLE_POSTS,
                payload = payload,
                queryParams = mapOf("on_conflict" to "id"),
                prefer = "resolution=merge-duplicates,return=representation"
            ).map { }
        }

    suspend fun deletePost(listingId: Long): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) return@withContext Result.success(Unit)
            deleteByField(TABLE_POSTS, "id", listingId.toString())
        }

    // =========================================================================
    // 6. Private Conversations (`conversations`) & Messages (`messages`) Sync
    // =========================================================================

    fun buildUnifiedConversationId(userA: String, userB: String): String {
        val a = userA.trim()
        val b = userB.trim()
        return "${minOf(a, b)}_${maxOf(a, b)}"
    }

    suspend fun upsertConversation(
        conversation: ConversationEntity,
        lastSenderId: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext Result.success(Unit)
        val p1Id = conversation.visitorUid
        val p2Id = conversation.matchmakerUsername.ifBlank {
            if (conversation.matchmakerId > 0L) "matchmaker_${conversation.matchmakerId}" else ""
        }
        val payload = JSONObject().apply {
            put("id", conversation.id)
            put("participant_1_id", p1Id)
            put("participant_1_name", conversation.visitorName)
            put("participant_2_id", p2Id)
            put("participant_2_name", conversation.matchmakerName)
            put("user1_id", p1Id)
            put("user1_name", conversation.visitorName)
            put("user2_id", p2Id)
            put("user2_name", conversation.matchmakerName)
            put("visitor_uid", conversation.visitorUid)
            put("visitor_name", conversation.visitorName)
            put("visitor_email", conversation.visitorEmail)
            if (conversation.matchmakerId > 0L) put("matchmaker_id", conversation.matchmakerId.toString())
            put("matchmaker_username", conversation.matchmakerUsername)
            put("matchmaker_name", conversation.matchmakerName)
            conversation.listingId?.let { put("listing_id", it.toString()) }
            conversation.listingTitle?.let { put("listing_title", it) }
            put("last_message", conversation.lastMessage)
            put("last_message_at", formatIsoNow(conversation.lastMessageAt))
            if (lastSenderId.isNotBlank()) put("last_sender_id", lastSenderId)
            put("unread_by_visitor", conversation.unreadByVisitor)
            put("unread_by_matchmaker", conversation.unreadByMatchmaker)
            put("unread_by_p1", conversation.unreadByVisitor)
            put("unread_by_p2", conversation.unreadByMatchmaker)
            put("updated_at", formatIsoNow(conversation.lastMessageAt))
        }
        postWithSchemaAdaptation(
            table = TABLE_CONVERSATIONS,
            payload = payload,
            queryParams = mapOf("on_conflict" to "id"),
            prefer = "resolution=merge-duplicates,return=representation"
        ).map { }
    }

    suspend fun insertPrivateMessage(message: ChatMessageEntity): Result<ChatMessageEntity> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) return@withContext Result.success(message)
            val payload = JSONObject().apply {
                put("conversation_id", message.conversationId)
                put("sender_id", message.senderId)
                put("sender_name", message.senderName)
                put("sender_role", message.senderRole)
                if (message.receiverId.isNotBlank()) put("receiver_id", message.receiverId)
                put("text", message.text.ifBlank { if (message.imageUrl.isNotBlank()) ChatMessageCodec.PHOTO_PREVIEW_LABEL else "" })
                put("content", message.text.ifBlank { if (message.imageUrl.isNotBlank()) ChatMessageCodec.PHOTO_PREVIEW_LABEL else "" })
                if (message.imageUrl.isNotBlank()) {
                    put("image_url", message.imageUrl)
                    put("message_type", "image")
                }
                put("status", message.status)
                put("is_read", message.status == "read")
            }
            val result = postWithSchemaAdaptation(
                table = TABLE_MESSAGES,
                payload = payload,
                prefer = "return=representation",
                onColumnDropped = { droppedCol, workingPayload ->
                    if (droppedCol == "image_url" && message.imageUrl.isNotBlank()) {
                        val encoded = ChatMessageCodec.encodeFallbackText(message.imageUrl, message.text)
                        if (workingPayload.has("text")) workingPayload.put("text", encoded)
                        if (workingPayload.has("content")) workingPayload.put("content", encoded)
                    }
                }
            )
            result.map { body ->
                try {
                    val trimmed = body.trim()
                    val parsed = if (trimmed.startsWith("[")) {
                        val arr = JSONArray(trimmed)
                        if (arr.length() > 0) parsePrivateMessage(arr.getJSONObject(0), message.conversationId)
                        else message.copy(status = "delivered")
                    } else if (trimmed.startsWith("{")) {
                        parsePrivateMessage(JSONObject(trimmed), message.conversationId)
                    } else {
                        message.copy(status = "delivered")
                    }
                    if (parsed.imageUrl.isBlank() && message.imageUrl.isNotBlank()) {
                        parsed.copy(imageUrl = message.imageUrl, text = message.text)
                    } else {
                        parsed
                    }
                } catch (_: Exception) {
                    message.copy(status = "delivered")
                }
            }
        }

    /**
     * Fetches private conversations for the given user identifiers from Supabase `conversations`.
     */
    suspend fun fetchConversationsForUser(
        userIdentifiers: Set<String>
    ): Result<List<ConversationEntity>> = withContext(Dispatchers.IO) {
        if (!isConfigured() || userIdentifiers.isEmpty()) return@withContext Result.success(emptyList())

        val cleanIds = userIdentifiers.map { it.trim() }.filter { it.isNotBlank() }.toSet()
        if (cleanIds.isEmpty()) return@withContext Result.success(emptyList())

        // Fetch recent conversations and match on participant columns or unified ID
        val orderAttempts = listOf("updated_at.desc", "last_message_at.desc", "created_at.desc", "")
        var lastError = "تعذر جلب المحادثات"

        for (orderParam in orderAttempts) {
            val urlBuilder = restBaseHttpUrl(TABLE_CONVERSATIONS)?.newBuilder()
                ?.addQueryParameter("select", "*")
                ?.addQueryParameter("limit", "150")
                ?: return@withContext Result.failure(IllegalStateException("رابط Supabase غير صالح"))

            if (orderParam.isNotBlank()) {
                urlBuilder.addQueryParameter("order", orderParam)
            }

            try {
                val request = Request.Builder()
                    .url(urlBuilder.build())
                    .withSupabaseHeaders()
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (response.isSuccessful) {
                        val arr = JSONArray(body.ifBlank { "[]" })
                        val matched = mutableListOf<ConversationEntity>()
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val conv = parseConversation(obj) ?: continue
                            val matchesUser = cleanIds.any { uid ->
                                conv.visitorUid == uid ||
                                    conv.matchmakerUsername == uid ||
                                    conv.matchmakerId.toString() == uid ||
                                    "matchmaker_${conv.matchmakerId}" == uid ||
                                    conv.id.split("_").contains(uid) ||
                                    conv.id.contains(uid)
                            }
                            if (matchesUser) {
                                matched.add(conv)
                            }
                        }
                        return@withContext Result.success(matched.sortedByDescending { it.lastMessageAt })
                    } else {
                        lastError = extractReadableError(response.code, body)
                        // If column doesn't exist for order, try next order column
                        if (response.code == 400 && (body.contains("does not exist") || body.contains("Could not find"))) {
                            continue
                        }
                        return@withContext Result.failure(IOException(lastError))
                    }
                }
            } catch (e: IOException) {
                return@withContext Result.failure(IOException("تعذر الاتصال بالإنترنت"))
            } catch (e: Exception) {
                return@withContext Result.failure(e)
            }
        }
        Result.failure(IOException(lastError))
    }

    /**
     * Fetches all private messages belonging to `conversationId` from Supabase `messages`.
     */
    suspend fun fetchPrivateMessages(
        conversationId: String,
        limit: Int = 200
    ): Result<List<ChatMessageEntity>> = withContext(Dispatchers.IO) {
        if (!isConfigured() || conversationId.isBlank()) return@withContext Result.success(emptyList())
        val url = restBaseHttpUrl(TABLE_MESSAGES)?.newBuilder()
            ?.addQueryParameter("select", "*")
            ?.addQueryParameter("conversation_id", "eq.$conversationId")
            ?.addQueryParameter("order", "created_at.asc")
            ?.addQueryParameter("limit", limit.toString())
            ?.build()
            ?: return@withContext Result.failure(IllegalStateException("رابط Supabase غير صالح"))

        try {
            val request = Request.Builder()
                .url(url)
                .withSupabaseHeaders()
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IOException(extractReadableError(response.code, body)))
                }
                val arr = JSONArray(body.ifBlank { "[]" })
                val list = mutableListOf<ChatMessageEntity>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    list.add(parsePrivateMessage(obj, conversationId))
                }
                Result.success(list.sortedBy { it.createdAt })
            }
        } catch (e: IOException) {
            Result.failure(IOException("تعذر الاتصال بالإنترنت"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markConversationReadInSupabase(
        conversationId: String,
        readerUid: String,
        isParticipantOne: Boolean
    ) = withContext(Dispatchers.IO) {
        if (!isConfigured() || conversationId.isBlank()) return@withContext
        // 1. Mark incoming messages as read
        try {
            val msgUrl = restBaseHttpUrl(TABLE_MESSAGES)?.newBuilder()
                ?.addQueryParameter("conversation_id", "eq.$conversationId")
                ?.addQueryParameter("sender_id", "neq.$readerUid")
                ?.build()
            if (msgUrl != null) {
                val patchPayload = JSONObject().apply {
                    put("status", "read")
                    put("is_read", true)
                }
                patchWithSchemaAdaptation(msgUrl, patchPayload)
            }
        } catch (_: Exception) {}

        // 2. Clear unread counter on conversation row
        try {
            val convUrl = restBaseHttpUrl(TABLE_CONVERSATIONS)?.newBuilder()
                ?.addQueryParameter("id", "eq.$conversationId")
                ?.build()
            if (convUrl != null) {
                val convPatch = JSONObject().apply {
                    if (isParticipantOne) {
                        put("unread_by_visitor", 0)
                        put("unread_by_p1", 0)
                    } else {
                        put("unread_by_matchmaker", 0)
                        put("unread_by_p2", 0)
                    }
                }
                patchWithSchemaAdaptation(convUrl, convPatch)
            }
        } catch (_: Exception) {}
    }

    /**
     * Publishes real typing heartbeat for `userId` on `conversations` row (schema-adaptive).
     */
    suspend fun updateTypingStatus(
        conversationId: String,
        userId: String,
        isTyping: Boolean
    ) = withContext(Dispatchers.IO) {
        if (!isConfigured() || conversationId.isBlank() || userId.isBlank()) return@withContext
        try {
            val convUrl = restBaseHttpUrl(TABLE_CONVERSATIONS)?.newBuilder()
                ?.addQueryParameter("id", "eq.$conversationId")
                ?.build() ?: return@withContext
            val patch = JSONObject().apply {
                put("typing_user_id", if (isTyping) userId else "")
                put("typing_at", if (isTyping) formatIsoNow() else "")
            }
            patchWithSchemaAdaptation(convUrl, patch)
        } catch (_: Exception) {}
    }

    /**
     * Checks whether the remote participant in `conversationId` sent a recent typing heartbeat.
     */
    suspend fun fetchOtherParticipantTyping(
        conversationId: String,
        myUid: String
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured() || conversationId.isBlank() || myUid.isBlank()) return@withContext false
        val url = restBaseHttpUrl(TABLE_CONVERSATIONS)?.newBuilder()
            ?.addQueryParameter("select", "*")
            ?.addQueryParameter("id", "eq.$conversationId")
            ?.addQueryParameter("limit", "1")
            ?.build() ?: return@withContext false
        return@withContext try {
            val request = Request.Builder()
                .url(url)
                .withSupabaseHeaders()
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use false
                val arr = JSONArray(response.body?.string().orEmpty().ifBlank { "[]" })
                if (arr.length() == 0) return@use false
                val obj = arr.optJSONObject(0) ?: return@use false
                val typingUid = obj.optStringNonNull("typing_user_id")
                val typingAtRaw = obj.optStringNonNull("typing_at")
                if (typingUid.isBlank() || typingUid == myUid || typingAtRaw.isBlank()) {
                    false
                } else {
                    val typingMillis = typingAtRaw.toLongOrNull() ?: parseIsoTimestampToMillis(typingAtRaw)
                    (System.currentTimeMillis() - typingMillis) in 0L..7000L
                }
            }
        } catch (_: Exception) {
            false
        }
    }

    // =========================================================================
    // Internal HTTP & JSON Helpers
    // =========================================================================

    private fun postWithSchemaAdaptation(
        table: String,
        payload: JSONObject,
        queryParams: Map<String, String> = emptyMap(),
        prefer: String = "return=representation",
        onColumnDropped: ((String, JSONObject) -> Unit)? = null
    ): Result<String> {
        val workingPayload = JSONObject(payload.toString())
        val currentQueryParams = queryParams.toMutableMap()
        val missingColumnRegex = Regex("Could not find the '([^']+)' column")
        val pgColumnDoesNotExistRegex = Regex("column \"([^\"]+)\" of relation \"[^\"]+\" does not exist")
        val uuidSyntaxRegex = Regex("invalid input syntax for type uuid", RegexOption.IGNORE_CASE)
        val noUniqueConstraintRegex = Regex("no unique or exclusion constraint matching", RegexOption.IGNORE_CASE)

        var lastError = "تعذر حفظ البيانات في السحابة"
        for (attempt in 0 until 12) {
            val urlBuilder = restBaseHttpUrl(table)?.newBuilder()
                ?: return Result.failure(IllegalStateException("رابط Supabase غير صالح"))
            currentQueryParams.forEach { (k, v) -> urlBuilder.addQueryParameter(k, v) }
            val url = urlBuilder.build()

            try {
                val request = Request.Builder()
                    .url(url)
                    .withSupabaseHeaders(prefer = prefer)
                    .post(workingPayload.toString().toRequestBody(JSON_MEDIA_TYPE))
                    .build()

                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (response.isSuccessful) {
                        return Result.success(body)
                    }

                    lastError = extractReadableError(response.code, body)
                    Log.w(TAG, "POST $table attempt $attempt failed (${response.code}): $body")

                    // Retry 1: Missing optional column in PostgREST schema
                    val colMatch = missingColumnRegex.find(body) ?: pgColumnDoesNotExistRegex.find(body)
                    if (colMatch != null) {
                        val missingCol = colMatch.groupValues[1]
                        if (workingPayload.has(missingCol)) {
                            workingPayload.remove(missingCol)
                            onColumnDropped?.invoke(missingCol, workingPayload)
                            continue
                        }
                    }

                    // Retry 2: If id column expects DB-generated UUID or integer, drop client id
                    if (uuidSyntaxRegex.containsMatchIn(body) && workingPayload.has("id")) {
                        workingPayload.remove("id")
                        currentQueryParams.remove("on_conflict")
                        continue
                    }

                    // Retry 3: If on_conflict target has no unique constraint, fall back to plain insert
                    if (noUniqueConstraintRegex.containsMatchIn(body) && currentQueryParams.containsKey("on_conflict")) {
                        currentQueryParams.remove("on_conflict")
                        continue
                    }

                    return Result.failure(IOException(lastError))
                }
            } catch (e: IOException) {
                return Result.failure(IOException("تعذر الاتصال بالإنترنت، يرجى التحقق من الشبكة"))
            } catch (e: Exception) {
                return Result.failure(e)
            }
        }
        return Result.failure(IOException(lastError))
    }

    private fun patchWithSchemaAdaptation(
        url: okhttp3.HttpUrl,
        payload: JSONObject
    ) {
        val workingPayload = JSONObject(payload.toString())
        val missingColumnRegex = Regex("Could not find the '([^']+)' column")
        val pgColumnDoesNotExistRegex = Regex("column \"([^\"]+)\" of relation \"[^\"]+\" does not exist")

        for (attempt in 0 until 6) {
            if (workingPayload.length() == 0) return
            val request = Request.Builder()
                .url(url)
                .withSupabaseHeaders(prefer = "return=representation")
                .patch(workingPayload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) return
                val body = response.body?.string().orEmpty()
                val colMatch = missingColumnRegex.find(body) ?: pgColumnDoesNotExistRegex.find(body)
                if (colMatch != null) {
                    val missingCol = colMatch.groupValues[1]
                    if (workingPayload.has(missingCol)) {
                        workingPayload.remove(missingCol)
                        continue
                    }
                }
                return
            }
        }
    }

    private fun deleteByField(table: String, column: String, value: String): Result<Unit> {
        val url = restBaseHttpUrl(table)?.newBuilder()
            ?.addQueryParameter(column, "eq.$value")
            ?.build()
            ?: return Result.success(Unit)
        return try {
            val request = Request.Builder()
                .url(url)
                .withSupabaseHeaders()
                .delete()
                .build()
            client.newCall(request).execute().use {
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Log.w(TAG, "DELETE $table failed: ${e.message}")
            Result.failure(e)
        }
    }

    private fun extractReadableError(httpCode: Int, rawBody: String): String {
        val detail = try {
            val obj = JSONObject(rawBody)
            val msg = obj.optStringNonNull("message")
            val hint = obj.optStringNonNull("hint")
            val details = obj.optStringNonNull("details")
            listOf(msg, details, hint).filter { it.isNotBlank() }.joinToString(" — ")
        } catch (_: Exception) {
            rawBody.trim().take(180)
        }
        return if (detail.isNotBlank()) {
            "خطأ في الخادم ($httpCode): $detail"
        } else {
            "خطأ في الخادم (HTTP $httpCode)"
        }
    }

    private fun parsePublicChatMessage(obj: JSONObject): PublicChatMessage {
        val id = obj.optStringNonNull("id").ifBlank { UUID.randomUUID().toString() }
        val senderId = obj.optStringNonNull("sender_id")
            .ifBlank { obj.optStringNonNull("user_id") }
        val senderName = obj.optStringNonNull("sender_name")
            .ifBlank { obj.optStringNonNull("user_name") }
            .ifBlank { obj.optStringNonNull("username") }
            .ifBlank { "عضو" }
        val senderRole = obj.optStringNonNull("sender_role")
            .ifBlank { obj.optStringNonNull("role") }
            .ifBlank { "member" }
        val senderAvatar = obj.optStringNonNull("sender_avatar")
            .ifBlank { obj.optStringNonNull("avatar_url") }
        val senderGender = obj.optStringNonNull("sender_gender")
        val senderCountry = obj.optStringNonNull("sender_country")
        val content = obj.optStringNonNull("text")
            .ifBlank { obj.optStringNonNull("content") }
            .ifBlank { obj.optStringNonNull("message") }
            .ifBlank { obj.optStringNonNull("body") }
        val replyToId = obj.optStringNonNull("reply_to_id")
            .ifBlank { obj.optStringNonNull("reply_to_message_id") }
            .takeIf { it.isNotBlank() }
        val replyToSender = obj.optStringNonNull("reply_to_sender")
            .ifBlank { obj.optStringNonNull("reply_sender_name") }
            .takeIf { it.isNotBlank() }
        val replyToText = obj.optStringNonNull("reply_to_text")
            .ifBlank { obj.optStringNonNull("reply_preview") }
            .takeIf { it.isNotBlank() }
        val createdAtIso = obj.optStringNonNull("created_at")
        val createdAtMillis = parseIsoTimestampToMillis(createdAtIso)

        return PublicChatMessage(
            id = id,
            senderId = senderId,
            senderName = senderName,
            senderRole = senderRole,
            senderAvatar = senderAvatar,
            senderGender = senderGender,
            senderCountry = senderCountry,
            content = content,
            replyToId = replyToId,
            replyToSender = replyToSender,
            replyToText = replyToText,
            createdAtIso = createdAtIso,
            createdAtMillis = createdAtMillis,
            isPending = false
        )
    }

    private fun parseConversation(obj: JSONObject): ConversationEntity? {
        val id = obj.optStringNonNull("id")
        if (id.isBlank()) return null

        val p1Id = obj.optStringNonNull("participant_1_id")
            .ifBlank { obj.optStringNonNull("user1_id") }
            .ifBlank { obj.optStringNonNull("visitor_uid") }
            .ifBlank { id.substringBefore("_", "") }
        val p1Name = obj.optStringNonNull("participant_1_name")
            .ifBlank { obj.optStringNonNull("user1_name") }
            .ifBlank { obj.optStringNonNull("visitor_name") }
            .ifBlank { "عضو" }
        val p2Id = obj.optStringNonNull("participant_2_id")
            .ifBlank { obj.optStringNonNull("user2_id") }
            .ifBlank { obj.optStringNonNull("matchmaker_username") }
            .ifBlank { id.substringAfter("_", "") }
        val p2Name = obj.optStringNonNull("participant_2_name")
            .ifBlank { obj.optStringNonNull("user2_name") }
            .ifBlank { obj.optStringNonNull("matchmaker_name") }
            .ifBlank { "عضو" }

        val matchmakerId = obj.optStringNonNull("matchmaker_id").toLongOrNull() ?: 0L
        val listingId = obj.optStringNonNull("listing_id").toLongOrNull()
        val listingTitle = obj.optStringNonNull("listing_title").takeIf { it.isNotBlank() }
        val lastMessage = obj.optStringNonNull("last_message")
        val lastAtRaw = obj.optStringNonNull("last_message_at")
            .ifBlank { obj.optStringNonNull("updated_at") }
            .ifBlank { obj.optStringNonNull("created_at") }
        val lastAtMillis = lastAtRaw.toLongOrNull() ?: parseIsoTimestampToMillis(lastAtRaw)
        val createdRaw = obj.optStringNonNull("created_at")
        val createdMillis = createdRaw.toLongOrNull() ?: parseIsoTimestampToMillis(createdRaw)

        val unread1 = if (obj.has("unread_by_p1") && !obj.isNull("unread_by_p1")) {
            obj.optInt("unread_by_p1", 0)
        } else {
            obj.optInt("unread_by_visitor", 0)
        }
        val unread2 = if (obj.has("unread_by_p2") && !obj.isNull("unread_by_p2")) {
            obj.optInt("unread_by_p2", 0)
        } else {
            obj.optInt("unread_by_matchmaker", 0)
        }

        return ConversationEntity(
            id = id,
            visitorUid = p1Id,
            visitorName = p1Name,
            visitorEmail = obj.optStringNonNull("visitor_email"),
            matchmakerId = matchmakerId,
            matchmakerUsername = p2Id,
            matchmakerName = p2Name,
            listingId = listingId,
            listingTitle = listingTitle,
            lastMessage = lastMessage,
            lastMessageAt = lastAtMillis,
            unreadByVisitor = unread1,
            unreadByMatchmaker = unread2,
            createdAt = createdMillis
        )
    }

    private fun parsePrivateMessage(obj: JSONObject, fallbackConvId: String): ChatMessageEntity {
        val id = obj.optStringNonNull("id").ifBlank { UUID.randomUUID().toString() }
        val convId = obj.optStringNonNull("conversation_id").ifBlank { fallbackConvId }
        val rawText = obj.optStringNonNull("text")
            .ifBlank { obj.optStringNonNull("content") }
            .ifBlank { obj.optStringNonNull("message") }
        val rawImageUrl = obj.optStringNonNull("image_url")
            .ifBlank { obj.optStringNonNull("imageUrl") }
            .ifBlank { obj.optStringNonNull("media_url") }
        val (decodedText, decodedImageUrl) = ChatMessageCodec.decode(rawText, rawImageUrl)
        val finalText = if (decodedImageUrl.isNotBlank() && decodedText == ChatMessageCodec.PHOTO_PREVIEW_LABEL) {
            ""
        } else {
            decodedText
        }
        val isRead = obj.optBoolean("is_read", false)
        val status = obj.optStringNonNull("status").ifBlank { if (isRead) "read" else "delivered" }
        val createdRaw = obj.optStringNonNull("created_at")
        val createdMillis = createdRaw.toLongOrNull() ?: parseIsoTimestampToMillis(createdRaw)

        return ChatMessageEntity(
            id = id,
            conversationId = convId,
            senderId = obj.optStringNonNull("sender_id"),
            senderName = obj.optStringNonNull("sender_name"),
            senderRole = obj.optStringNonNull("sender_role").ifBlank { "member" },
            receiverId = obj.optStringNonNull("receiver_id"),
            text = finalText,
            imageUrl = decodedImageUrl,
            status = status,
            createdAt = createdMillis
        )
    }

    private fun JSONObject.optStringNonNull(key: String): String {
        if (!has(key) || isNull(key)) return ""
        val value = optString(key, "")
        return if (value == "null") "" else value
    }

    private fun parseIsoTimestampToMillis(iso: String): Long {
        if (iso.isBlank()) return System.currentTimeMillis()
        val normalized = iso.trim()
            .replace("Z", "+0000")
            .replace(Regex("([+-]\\d\\d):(\\d\\d)$"), "$1$2")
            .replace(Regex("\\.(\\d{3})\\d+"), ".$1")

        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
            "yyyy-MM-dd'T'HH:mm:ssZ",
            "yyyy-MM-dd'T'HH:mm:ss.SSS",
            "yyyy-MM-dd'T'HH:mm:ss"
        )
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(normalized)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // Try next pattern
            }
        }
        return System.currentTimeMillis()
    }
}
