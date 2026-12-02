package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

/**
 * Live remote configuration synchronized silently via Firestore (`app_config/general_settings`)
 * and cached locally in SharedPreferences.
 *
 * Any change applied by the administrator reflects immediately across all user devices
 * as a natural part of the app experience without displaying admin notices or attribution.
 */
data class AppRemoteConfig(
    val appName: String = DEFAULT_DYNAMIC_APP_NAME,
    val appTagline: String = "الوساطة الشرعية للزواج الموثّق في الوطن العربي",
    val announcementEnabled: Boolean = false,
    val announcementText: String = "",
    val liveChatEnabled: Boolean = true,
    val liveChatLocked: Boolean = false,
    val allowPrivateMessaging: Boolean = true,
    val allowQuickLogin: Boolean = true,
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "نعمل حالياً على تحديث وتحسين خدمات التطبيق، يرجى المحاولة بعد قليل.",
    val customGuidelinesText: String = "",
    val supportWhatsapp: String = "",
    val featuredMatchmakerId: Long = 0L,
    val pinnedListingIds: Set<Long> = emptySet(),
    val bannedUserIds: Set<String> = emptySet(),
    val bannedUserNames: Map<String, String> = emptyMap()
) {
    fun toJsonString(): String {
        val obj = JSONObject()
        obj.put("appName", appName)
        obj.put("appTagline", appTagline)
        obj.put("announcementEnabled", announcementEnabled)
        obj.put("announcementText", announcementText)
        obj.put("liveChatEnabled", liveChatEnabled)
        obj.put("liveChatLocked", liveChatLocked)
        obj.put("allowPrivateMessaging", allowPrivateMessaging)
        obj.put("allowQuickLogin", allowQuickLogin)
        obj.put("maintenanceMode", maintenanceMode)
        obj.put("maintenanceMessage", maintenanceMessage)
        obj.put("customGuidelinesText", customGuidelinesText)
        obj.put("supportWhatsapp", supportWhatsapp)
        obj.put("featuredMatchmakerId", featuredMatchmakerId)
        obj.put("pinnedListingIds", JSONArray(pinnedListingIds.toList()))
        obj.put("bannedUserIds", JSONArray(bannedUserIds.toList()))
        val namesObj = JSONObject()
        bannedUserNames.forEach { (k, v) -> namesObj.put(k, v) }
        obj.put("bannedUserNames", namesObj)
        return obj.toString()
    }

    fun toFirestoreMap(): HashMap<String, Any> {
        return hashMapOf(
            "appName" to appName,
            "appTagline" to appTagline,
            "announcementEnabled" to announcementEnabled,
            "announcementText" to announcementText,
            "liveChatEnabled" to liveChatEnabled,
            "liveChatLocked" to liveChatLocked,
            "allowPrivateMessaging" to allowPrivateMessaging,
            "allowQuickLogin" to allowQuickLogin,
            "maintenanceMode" to maintenanceMode,
            "maintenanceMessage" to maintenanceMessage,
            "customGuidelinesText" to customGuidelinesText,
            "supportWhatsapp" to supportWhatsapp,
            "featuredMatchmakerId" to featuredMatchmakerId,
            "pinnedListingIds" to pinnedListingIds.toList(),
            "bannedUserIds" to bannedUserIds.toList(),
            "bannedUserNames" to bannedUserNames,
            "updatedAt" to System.currentTimeMillis()
        )
    }

    companion object {
        fun fromJsonString(raw: String?): AppRemoteConfig {
            if (raw.isNullOrBlank()) return AppRemoteConfig()
            return try {
                val obj = JSONObject(raw)
                val pinned = mutableSetOf<Long>()
                obj.optJSONArray("pinnedListingIds")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val id = arr.optLong(i, -1L)
                        if (id > 0L) pinned.add(id)
                    }
                }
                val banned = mutableSetOf<String>()
                obj.optJSONArray("bannedUserIds")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val uid = arr.optString(i, "").trim()
                        if (uid.isNotBlank()) banned.add(uid)
                    }
                }
                val names = mutableMapOf<String, String>()
                obj.optJSONObject("bannedUserNames")?.let { mapObj ->
                    val keys = mapObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = mapObj.optString(k, "").trim()
                        if (k.isNotBlank() && v.isNotBlank()) names[k] = v
                    }
                }
                AppRemoteConfig(
                    appName = obj.optString("appName", DEFAULT_DYNAMIC_APP_NAME).ifBlank { DEFAULT_DYNAMIC_APP_NAME },
                    appTagline = obj.optString("appTagline", AppRemoteConfig().appTagline),
                    announcementEnabled = obj.optBoolean("announcementEnabled", false),
                    announcementText = obj.optString("announcementText", ""),
                    liveChatEnabled = obj.optBoolean("liveChatEnabled", true),
                    liveChatLocked = obj.optBoolean("liveChatLocked", false),
                    allowPrivateMessaging = obj.optBoolean("allowPrivateMessaging", true),
                    allowQuickLogin = obj.optBoolean("allowQuickLogin", true),
                    maintenanceMode = obj.optBoolean("maintenanceMode", false),
                    maintenanceMessage = obj.optString("maintenanceMessage", AppRemoteConfig().maintenanceMessage),
                    customGuidelinesText = obj.optString("customGuidelinesText", ""),
                    supportWhatsapp = obj.optString("supportWhatsapp", ""),
                    featuredMatchmakerId = obj.optLong("featuredMatchmakerId", 0L),
                    pinnedListingIds = pinned,
                    bannedUserIds = banned,
                    bannedUserNames = names
                )
            } catch (_: Exception) {
                AppRemoteConfig()
            }
        }
    }
}
