# =============================================================================
# ProGuard / R8 Rules for خطابات الوطن العربي (Release Minification & Shrinking)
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
# Application Entrypoints, BuildConfig, Data Models, Supabase & Billing
# =============================================================================
-keep class com.example.KhatabatApplication { *; }
-keep class com.example.BuildConfig { *; }
-keep class com.example.data.model.** { *; }
-keep class com.example.data.local.** { *; }
-keep class com.example.data.remote.** { *; }
-keep class com.example.data.billing.** { *; }

# =============================================================================
# Room Local Database (Entities, DAOs, Relations, Generated *_Impl classes)
# =============================================================================
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class * extends androidx.room.RoomDatabase$Callback { *; }
-keep class * implements androidx.room.RoomOpenHelper$Delegate { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.example.data.local.*_Impl { *; }
-keepclassmembers class * {
    @androidx.room.Embedded <fields>;
    @androidx.room.Relation <fields>;
    @androidx.room.ColumnInfo <fields>;
    @androidx.room.PrimaryKey <fields>;
}
-dontwarn androidx.room.paging.**
-dontwarn androidx.sqlite.**

# =============================================================================
# Supabase REST/Storage Networking (OkHttp / Okio / org.json)
# =============================================================================
-keep class com.example.data.remote.SupabaseSyncManager { *; }
-keep class org.json.** { *; }
-dontwarn org.json.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement

# =============================================================================
# Coil Image Loader & Global Disk/Memory Cache
# =============================================================================
-keep class * implements coil.ImageLoaderFactory { *; }
-keep class coil.util.** { *; }
-dontwarn coil.**

# =============================================================================
# Firebase (Firestore & Auth)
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
