package com.pratamax.pxplayer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object PxColors {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF141414)
    val SurfaceElevated = Color(0xFF1F1F1F)
    val NavBarBg = Color(0xFF0B0B0B)
    val Border = Color(0xFF262626)
    val Primary = Color(0xFFFFFFFF)
    val OnPrimary = Color(0xFF000000)
    val DirectPlayGreen = Color(0xFF22C55E)
    val TranscodeAmber = Color(0xFFF59E0B)
    val Destructive = Color(0xFFEF4444)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFA3A3A3)
    val TextMuted = Color(0xFF737373)
}

private val PxAmoledColorScheme = darkColorScheme(
    primary = PxColors.Primary,
    onPrimary = PxColors.OnPrimary,
    background = PxColors.Background,
    onBackground = PxColors.TextPrimary,
    surface = PxColors.Surface,
    onSurface = PxColors.TextPrimary,
    surfaceVariant = PxColors.SurfaceElevated,
    onSurfaceVariant = PxColors.TextSecondary,
    outline = PxColors.Border,
    error = PxColors.Destructive
)

@Composable
fun PxPlayerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PxAmoledColorScheme,
        content = content
    )
}
