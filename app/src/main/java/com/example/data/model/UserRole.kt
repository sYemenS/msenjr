package com.example.data.model

enum class UserRole(val titleArabic: String) {
    ADMIN("الإدارة"),
    MATCHMAKER("الخطّابة"),
    VISITOR("زائر / باحث عن زواج")
}

data class UserSession(
    val role: UserRole,
    val matchmakerId: Long? = null,
    val matchmakerName: String? = null,
    val visitorName: String = "زائر كريم",
    val visitorUid: String = "",
    val visitorEmail: String = "",
    val isEmailVerified: Boolean = false
) {
    val isVerifiedVisitor: Boolean
        get() = role == UserRole.VISITOR && visitorUid.isNotBlank() && isEmailVerified
}
