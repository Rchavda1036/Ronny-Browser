# Keep JavascriptInterface methods for Media Sniffer bridge
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes JavascriptInterface
-keepattributes *Annotation*

# Keep Room entities, DAOs, and generated classes
-keep class com.ronnyapps.ronnybrowser.data.local.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-dontwarn androidx.room.paging.**

# Keep Data models & Media3
-keep class com.ronnyapps.ronnybrowser.media.** { *; }
-keep class com.ronnyapps.ronnybrowser.download.** { *; }
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# Coroutines
-dontwarn kotlinx.coroutines.**

# Webkit
-keep class androidx.webkit.** { *; }
-dontwarn androidx.webkit.**
