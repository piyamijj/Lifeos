# Add project specific ProGuard rules here.

# Retrofit
-keepattributes Signature
-keepattributes *Annotation*
-keep class retrofit2.** { *; }
-keep interface retrofit2.** { *; }
-keepclassmembernames interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn retrofit2.**

# OkHttp
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**

# Gson
-keepattributes Signature
-keepattributes EnclosingMethod
-keep class com.google.gson.** { *; }
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer

# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Hilt
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ApplicationComponentManager

# LifeOS data models
-keep class com.lifeos.app.**.model.** { *; }
-keep class com.lifeos.app.**.data.** { *; }
-keep class com.lifeos.app.**.entity.** { *; }

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keep,includedescriptorclasses class com.lifeos.app.**$$serializer { *; }
-keepclassmembers class com.lifeos.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.lifeos.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# CameraX
-keep class androidx.camera.** { *; }

# Security Crypto
-keep class androidx.security.crypto.** { *; }

# WorkManager
-keep class * extends androidx.work.Worker
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context,androidx.work.WorkerParameters);
}

# VLESS / Xray (if native lib)
-keep class com.lifeos.app.feature.vless.** { *; }
-dontwarn com.lifeos.app.feature.vless.**

# Suppress warnings for optional libs
-dontwarn java.lang.instrument.**
-dontwarn sun.misc.**
