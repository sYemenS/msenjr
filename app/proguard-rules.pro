# =============================================================================
# ProGuard / R8 Rules for خطابات الوطن العربي (Fast Release Minification)
# =============================================================================

# Preserve stack trace metadata, annotations, and generic signatures
-keepattributes SourceFile,LineNumberTable,Signature,InnerClasses,EnclosingMethod,*Annotation*

# Preserve Kotlin metadata and enum reflection methods
-keep class kotlin.Metadata { *; }
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# =============================================================================
# Application Data Models, Room Local DB, Remote Sync & Billing
# =============================================================================
-keep class com.example.data.model.** { *; }
-keep class com.example.data.local.** { *; }
-keep class com.example.data.remote.** { *; }
-keep class com.example.data.billing.** { *; }

# Keep Room Database & generated *_Impl classes
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class * implements androidx.room.RoomOpenHelper$Delegate { *; }
-dontwarn androidx.room.paging.**

# =============================================================================
# OkHttp / Okio
# =============================================================================
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement

# =============================================================================
# Firebase (Firestore & Auth) - consumer AAR rules already cover internals;
# keep custom Firestore annotated members only so R8 shrinks fast & cleanly.
# =============================================================================
-keepclassmembers class * {
    @com.google.firebase.firestore.* <fields>;
    @com.google.firebase.firestore.* <methods>;
}
-dontwarn com.google.firebase.**
-dontwarn com.google.firestore.**
-dontwarn com.google.android.gms.**
-dontwarn io.grpc.**
-dontwarn com.google.errorprone.annotations.**

# =============================================================================
# Google Play Billing
# =============================================================================
-keep class com.android.billingclient.** { *; }
-keep class com.android.vending.billing.** { *; }
-dontwarn com.android.billingclient.**

# =============================================================================
# org.json
# =============================================================================
-keep class org.json.** { *; }
-dontwarn org.json.**

# =============================================================================
# Kotlin Coroutines
# =============================================================================
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-keepclassmembernames class kotlinx.** {
    volatile <fields>;
}
-dontwarn kotlinx.coroutines.**
