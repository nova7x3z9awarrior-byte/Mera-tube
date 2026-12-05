# Suii Tube ProGuard / R8 Rules
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# Coroutines & Kotlin Serialization
-keepattributes SourceFile,LineNumberTable
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keepclasseswithmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}

# MediaServiceCore & embedded JavaScript / JSON models
-keep class com.liskovsoft.youtubeapi.** { *; }
-keepclassmembers class com.liskovsoft.youtubeapi.** { *; }
-keep class com.example.data.media.** { *; }
-keep class com.example.account.** { *; }
-keep class com.example.diagnostics.** { *; }

# WebView JS bridge (if ChallengeSolver uses WebView evaluation)
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# UPnPCast & NanoHTTPD
-keep class com.yinnho.upnpcast.** { *; }
-keep class fi.iki.elonen.** { *; }

# Media3 / ExoPlayer
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Room & Koin
-keep class * extends androidx.room.RoomDatabase
-dontwarn com.google.errorprone.annotations.**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
