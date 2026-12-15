# ---------------------------------------------------------------------------
# AI Oplosan - ProGuard / R8 rules
# Release builds currently ship with minification disabled, but these rules keep
# the project ready for `isMinifyEnabled = true` in the future.
# ---------------------------------------------------------------------------

# Keep line numbers for readable crash reports.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Room
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# Kotlin coroutines
-dontwarn kotlinx.coroutines.debug.**

# Tink / security-crypto
-dontwarn com.google.errorprone.annotations.**
-keep class com.google.crypto.tink.** { *; }

# App model classes serialized to/from JSON.
-keep class ai.bayurizki.oplosan.data.** { *; }
