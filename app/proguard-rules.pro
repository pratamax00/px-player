# PX-Player ProGuard rules
-keep class com.pratamax.pxplayer.** { *; }
-keep class dev.jdtech.mpv.** { *; }
-keep class `is`.xyz.mpv.** { *; }

# Keep Jellyfin Media3 FFmpeg decoder loaded via reflection by DefaultRenderersFactory
-keep class androidx.media3.decoder.ffmpeg.** { *; }
-keep class org.jellyfin.media3.** { *; }
