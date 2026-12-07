package com.pratamax.pxplayer.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

@Immutable
data class PxPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val sheetBg: Color,
    val navBarBg: Color,
    val border: Color,
    val divider: Color,
    val primary: Color,
    val onPrimary: Color,
    val directPlayGreen: Color,
    val transcodeAmber: Color,
    val destructive: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val badgeIdleBg: Color,
    val badgeIdleFg: Color
)

private val AmoledPalette = PxPalette(
    isDark = true,
    background = Color(0xFF000000),
    surface = Color(0xFF141414),
    surfaceElevated = Color(0xFF1F1F1F),
    sheetBg = Color(0xFF121212),
    navBarBg = Color(0xFF0A0A0A),
    border = Color(0xFF262626),
    divider = Color(0xFF222222),
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF000000),
    directPlayGreen = Color(0xFF22C55E),
    transcodeAmber = Color(0xFFF59E0B),
    destructive = Color(0xFFEF4444),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFA3A3A3),
    textMuted = Color(0xFF737373),
    badgeIdleBg = Color(0xFF242424),
    badgeIdleFg = Color(0xFFD4D4D4)
)

private val DarkPalette = PxPalette(
    isDark = true,
    background = Color(0xFF0F1115),
    surface = Color(0xFF181B22),
    surfaceElevated = Color(0xFF232732),
    sheetBg = Color(0xFF161920),
    navBarBg = Color(0xFF13161C),
    border = Color(0xFF2C313E),
    divider = Color(0xFF262B36),
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF0F1115),
    directPlayGreen = Color(0xFF22C55E),
    transcodeAmber = Color(0xFFF59E0B),
    destructive = Color(0xFFEF4444),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFA1A8B8),
    textMuted = Color(0xFF70788A),
    badgeIdleBg = Color(0xFF282D3A),
    badgeIdleFg = Color(0xFFD8DEE9)
)

private val LightPalette = PxPalette(
    isDark = false,
    background = Color(0xFFF8FAFC),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFF1F5F9),
    sheetBg = Color(0xFFFFFFFF),
    navBarBg = Color(0xFFFFFFFF),
    border = Color(0xFFE2E8F0),
    divider = Color(0xFFE2E8F0),
    primary = Color(0xFF0F172A),
    onPrimary = Color(0xFFFFFFFF),
    directPlayGreen = Color(0xFF16A34A),
    transcodeAmber = Color(0xFFD97706),
    destructive = Color(0xFFDC2626),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textMuted = Color(0xFF64748B),
    badgeIdleBg = Color(0xFFE2E8F0),
    badgeIdleFg = Color(0xFF334155)
)

val LocalPxColors = staticCompositionLocalOf { AmoledPalette }

object PxColors {
    val IsDark: Boolean @Composable @ReadOnlyComposable get() = LocalPxColors.current.isDark
    val Background: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.background
    val Surface: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.surface
    val SurfaceElevated: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.surfaceElevated
    val SheetBg: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.sheetBg
    val NavBarBg: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.navBarBg
    val Border: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.border
    val Divider: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.divider
    val Primary: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.primary
    val OnPrimary: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.onPrimary
    val DirectPlayGreen: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.directPlayGreen
    val TranscodeAmber: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.transcodeAmber
    val Destructive: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.destructive
    val TextPrimary: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.textPrimary
    val TextSecondary: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.textSecondary
    val TextMuted: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.textMuted
    val BadgeIdleBg: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.badgeIdleBg
    val BadgeIdleFg: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.badgeIdleFg
}

private val PxTypography = Typography(
    headlineSmall = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    bodyMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal),
    labelMedium = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun PxPlayerTheme(
    themeMode: String = "AMOLED",
    content: @Composable () -> Unit
) {
    val sysDark = isSystemInDarkTheme()
    val palette = when (themeMode.uppercase()) {
        "DARK" -> DarkPalette
        "LIGHT" -> LightPalette
        "SYSTEM" -> if (sysDark) AmoledPalette else LightPalette
        else -> AmoledPalette
    }

    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            error = palette.destructive
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            error = palette.destructive
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !palette.isDark
                isAppearanceLightNavigationBars = !palette.isDark
            }
        }
    }

    CompositionLocalProvider(LocalPxColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PxTypography,
            content = content
        )
    }
}
