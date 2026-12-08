# PX-Player ProGuard / R8 rules
-keep class com.pratamax.pxplayer.** { *; }
-keep class dev.jdtech.mpv.** { *; }
-keep class is.xyz.mpv.** { *; }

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
-dontwarn is.xyz.mpv.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn org.checkerframework.**
-dontwarn javax.annotation.**

# Keep jCIFS-ng SMB client classes & suppress optional BouncyCastle/SLF4J/JNDI warnings
-keep class jcifs.** { *; }
-dontwarn jcifs.**
-dontwarn org.bouncycastle.**
-dontwarn org.slf4j.**
-dontwarn javax.naming.**
-dontwarn javax.security.**

# Keep AndroidX BiometricPrompt
-keep class androidx.biometric.** { *; }


