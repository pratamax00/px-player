# PX-Player ProGuard / R8 rules
-keep class com.pratamax.pxplayer.** { *; }
-keep class dev.jdtech.mpv.** { *; }
-keep class `is`.xyz.mpv.** { *; }

# Keep Jellyfin Media3 FFmpeg decoder & Media3 extensions loaded via reflection
-keep class androidx.media3.decoder.ffmpeg.** { *; }
-keep class org.jellyfin.media3.** { *; }
-keep class androidx.media3.exoplayer.** { *; }
-keep class androidx.media3.ui.** { *; }
-keep class androidx.media3.extractor.** { *; }

# Keep AndroidX FileProvider & Kotlin metadata
-keep class androidx.core.content.FileProvider { *; }
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keep class kotlin.Metadata { *; }

# Suppress optional reflection warnings from Media3 / FFmpeg / Coroutines
-dontwarn androidx.media3.**
-dontwarn org.jellyfin.media3.**
-dontwarn dev.jdtech.mpv.**
-dontwarn `is`.xyz.mpv.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn org.checkerframework.**
-dontwarn javax.annotation.**
