# LifeOS ProGuard/R8 rules.
# NOTE: not verified by an actual release build (no JDK in the authoring environment).
# Before tagging a release, run `./gradlew assembleRelease` and smoke-test AI chat,
# news (RSS), Room screens and settings on a device.

-keepattributes Signature, *Annotation*, EnclosingMethod, InnerClasses, RuntimeVisibleAnnotations

# Retrofit (consumer rules ship with the library; keep only what reflection needs)
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn retrofit2.**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keep,allowobfuscation,allowshrinking class retrofit2.Response

# OkHttp / Okio (ship their own rules)
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Gson: models are (de)serialized by reflection using their field names (e.g. max_tokens,
# finish_reason), so those fields must keep their names.
-keep class com.lifeos.app.feature.ai.data.** { <fields>; }
-keep class com.lifeos.app.**.model.** { <fields>; }
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# Room (generated code references these; library also ships rules)
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao interface *
-dontwarn androidx.room.paging.**

# Hilt / Dagger ship consumer rules. Keep Android entry points only.
-keep @dagger.hilt.android.AndroidEntryPoint class *
-keep @dagger.hilt.android.HiltAndroidApp class *

# Kotlinx Serialization
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class com.lifeos.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.lifeos.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.lifeos.app.**$$serializer { *; }

# Jsoup (RSS/HTML parsing)
-dontwarn org.jspecify.annotations.**
-dontwarn javax.annotation.**

# Security Crypto / Tink (EncryptedSharedPreferences)
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.concurrent.**
-keep class androidx.security.crypto.** { *; }
-keep class com.google.crypto.tink.** { *; }

# WorkManager
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Services declared in the manifest are kept automatically (VpnService, pedometer).
# VLESS: parser data classes are used by tests/UI only; keep the package until libXray is integrated.
-keep class com.lifeos.app.feature.vless.** { *; }

# Readable crash traces
-keepattributes SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile

# libXray (gomobile) is called through reflection and from native code
-keep class libXray.** { *; }
-keep class go.** { *; }
-dontwarn libXray.**
-keep class com.lifeos.app.feature.calculator.HistoryItem { <fields>; }
