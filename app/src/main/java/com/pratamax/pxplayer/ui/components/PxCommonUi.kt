package com.pratamax.pxplayer.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.pratamax.pxplayer.BuildConfig
import com.pratamax.pxplayer.core.updater.ReleaseInfo
import com.pratamax.pxplayer.ui.theme.PxColors

/**
 * Logo geometris PX 1:1 seragam antar produk PX + wordmark "PLAYER".
 */
@Composable
fun PxPlayerLogoBox(
    boxSize: Dp = 92.dp,
    cornerRadius: Dp = 22.dp,
    compact: Boolean = false
) {
    Column(
        modifier = Modifier
            .size(boxSize)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color.Black)
            .border(1.dp, Color(0xFF262626), RoundedCornerShape(cornerRadius)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(
            modifier = Modifier.size(
                width = if (compact) 25.dp else 56.dp,
                height = if (compact) 18.dp else 40.dp
            )
        ) {
            val sx = size.width / 62f
            val sy = size.height / 44f
            fun px(x: Float) = (x - 23f) * sx
            fun py(y: Float) = (y - 32f) * sy

            val pPath = Path().apply {
                fillType = PathFillType.EvenOdd
                moveTo(px(24f), py(33f))
                lineTo(px(44f), py(33f))
                cubicTo(px(51.5f), py(33f), px(55f), py(37.5f), px(55f), py(44.5f))
                cubicTo(px(55f), py(51.5f), px(51.5f), py(56f), px(44f), py(56f))
                lineTo(px(33f), py(56f))
                lineTo(px(33f), py(75f))
                lineTo(px(24f), py(75f))
                close()

                moveTo(px(33f), py(40.5f))
                lineTo(px(42.5f), py(40.5f))
                cubicTo(px(45.5f), py(40.5f), px(46.8f), py(42f), px(46.8f), py(44.5f))
                cubicTo(px(46.8f), py(47f), px(45.5f), py(48.5f), px(42.5f), py(48.5f))
                lineTo(px(33f), py(48.5f))
                close()
            }
            val xMain = Path().apply {
                moveTo(px(55f), py(33f))
                lineTo(px(64.5f), py(33f))
                lineTo(px(84f), py(75f))
                lineTo(px(74.5f), py(75f))
                close()
            }
            val xTopWing = Path().apply {
                moveTo(px(74.5f), py(33f))
                lineTo(px(84f), py(33f))
                lineTo(px(75.8f), py(50.6f))
                lineTo(px(71.1f), py(40.3f))
                close()
            }
            val xBotWing = Path().apply {
                moveTo(px(63.2f), py(57.4f))
                lineTo(px(67.9f), py(67.7f))
                lineTo(px(64.5f), py(75f))
                lineTo(px(55f), py(75f))
                close()
            }
            drawPath(pPath, color = Color.White)
            drawPath(xMain, color = Color.White)
            drawPath(xTopWing, color = Color(0xFFD4D4D8))
            drawPath(xBotWing, color = Color(0xFFD4D4D8))
        }
        Spacer(modifier = Modifier.height(if (compact) 2.dp else 6.dp))
        Text(
            text = "PLAYER",
            color = Color(0xFFD4D4D8),
            fontSize = if (compact) 5.5.sp else 9.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = if (compact) 1.0.sp else 2.6.sp
        )
    }
}

@Composable
fun PxSplashScreen() {
    val infiniteTransition = rememberInfiniteTransition(label = "splash_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PxColors.Background)
            .padding(horizontal = 32.dp, vertical = 48.dp)
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.graphicsLayer {
                    scaleX = pulseScale
                    scaleY = pulseScale
                }
            ) {
                PxPlayerLogoBox()
            }
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "PX-PLAYER",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = PxColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Pemutar Video Cepat & Ringan",
                style = MaterialTheme.typography.bodyMedium,
                color = PxColors.TextMuted
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LinearProgressIndicator(
                modifier = Modifier
                    .width(200.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = PxColors.Primary,
                trackColor = PxColors.SurfaceElevated,
                strokeCap = StrokeCap.Round
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Memindai pustaka video...",
                style = MaterialTheme.typography.labelMedium,
                color = PxColors.TextMuted
            )
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "v${BuildConfig.VERSION_NAME}",
                fontSize = 11.sp,
                color = PxColors.TextMuted
            )
        }
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.6.sp,
        color = PxColors.TextMuted,
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp, start = 4.dp)
    )
}

/**
 * Animasi tekan pegas (0.95f) identik PX-Clone untuk seluruh tombol & kartu interaktif.
 */
fun Modifier.pxPressClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.95f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "px_press_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}

@Composable
fun CircleIconAction(
    icon: ImageVector,
    tint: Color = PxColors.TextPrimary,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .pxPressClickable(pressedScale = 0.92f, onClick = onClick),
        color = PxColors.Surface,
        shape = CircleShape,
        border = BorderStroke(1.dp, PxColors.Border)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun SmallPillTag(
    text: String,
    active: Boolean = false,
    onClick: () -> Unit = {}
) {
    Surface(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .pxPressClickable(pressedScale = 0.94f, onClick = onClick),
        color = if (active) PxColors.Primary else PxColors.Surface,
        shape = RoundedCornerShape(10.dp),
        border = if (active) null else BorderStroke(1.dp, PxColors.Border)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                fontSize = 12.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                color = if (active) PxColors.OnPrimary else PxColors.TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SegmentedTabItem(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(32.dp)
            .clip(RoundedCornerShape(9.dp))
            .pxPressClickable(pressedScale = 0.96f, onClick = onClick),
        color = if (selected) PxColors.Primary else Color.Transparent,
        shape = RoundedCornerShape(9.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) PxColors.OnPrimary else PxColors.TextSecondary,
                maxLines = 1
            )
        }
    }
}

/**
 * Floating Update Notification Banner 100% identik PX-Clone (ring 44dp + PX box + live MB + Changelog Dialog).
 */
@Composable
fun FloatingUpdateBanner(
    release: ReleaseInfo,
    isDownloading: Boolean,
    downloadProgress: Float,
    onUpdateClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val totalMb = remember(release.apkSizeBytes) { release.apkSizeBytes / 1_048_576f }
    val downloadedMb = totalMb * downloadProgress
    val subtitleText = when {
        isDownloading && totalMb > 0f ->
            "PX-Player ${release.tagName} • ${"%.1f / %.1f MB".format(downloadedMb, totalMb)}"
        isDownloading ->
            "PX-Player ${release.tagName} • ${(downloadProgress * 100).toInt()}%"
        totalMb > 0f ->
            "PX-Player ${release.tagName} • ${"%.1f MB".format(totalMb)}"
        else ->
            "PX-Player ${release.tagName}"
    }

    var showChangelogDialog by remember { mutableStateOf(false) }
    val glowColor = if (PxColors.IsDark) Color(0x38FFFFFF) else Color(0x220F172A)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = glowColor,
                spotColor = glowColor
            ),
        color = PxColors.Surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (PxColors.IsDark) Color(0xFF34343A) else PxColors.Border
        )
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showChangelogDialog = true }
                        .padding(start = 14.dp, top = 14.dp, end = 34.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isDownloading) {
                            CircularProgressIndicator(
                                progress = { downloadProgress.coerceIn(0.02f, 1f) },
                                modifier = Modifier.size(44.dp),
                                color = PxColors.DirectPlayGreen,
                                trackColor = PxColors.Border,
                                strokeWidth = 2.6.dp
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .border(2.2.dp, PxColors.Border, CircleShape)
                            )
                        }
                        Surface(
                            modifier = Modifier.size(28.dp),
                            color = if (PxColors.IsDark) Color.Black else PxColors.Primary,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, PxColors.Border)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "PX",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (PxColors.IsDark) Color.White else PxColors.OnPrimary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isDownloading) "Mengunduh Pembaruan..." else "Pembaruan Tersedia",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PxColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = subtitleText,
                            fontSize = 12.sp,
                            color = PxColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Surface(
                        modifier = Modifier
                            .height(30.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .pxPressClickable(enabled = !isDownloading, pressedScale = 0.94f, onClick = onUpdateClick),
                        color = if (isDownloading) PxColors.SurfaceElevated else PxColors.Primary,
                        shape = RoundedCornerShape(999.dp),
                        border = if (isDownloading) BorderStroke(1.dp, PxColors.Border) else null
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 13.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isDownloading) "${(downloadProgress * 100).toInt()}%" else "Perbarui",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDownloading) PxColors.DirectPlayGreen else PxColors.OnPrimary
                            )
                        }
                    }
                }

                if (isDownloading) {
                    LinearProgressIndicator(
                        progress = { downloadProgress.coerceIn(0.02f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = PxColors.DirectPlayGreen,
                        trackColor = PxColors.Divider
                    )
                }
            }

            if (!isDownloading) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 6.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Tutup",
                        tint = PxColors.TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }

    if (showChangelogDialog) {
        Dialog(onDismissRequest = { showChangelogDialog = false }) {
            Surface(
                color = PxColors.Surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, PxColors.Border)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Pembaruan Tersedia (${release.tagName})",
                        style = MaterialTheme.typography.titleMedium,
                        color = PxColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitleText,
                        fontSize = 11.sp,
                        color = PxColors.TextMuted
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        color = PxColors.SurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = release.changelog,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PxColors.TextSecondary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showChangelogDialog = false },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PxColors.SurfaceElevated,
                                contentColor = PxColors.TextPrimary
                            )
                        ) { Text("Tutup", fontWeight = FontWeight.Medium) }
                        Button(
                            enabled = !isDownloading,
                            onClick = {
                                showChangelogDialog = false
                                onUpdateClick()
                            },
                            modifier = Modifier.weight(1.2f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PxColors.Primary,
                                contentColor = PxColors.OnPrimary
                            )
                        ) { Text("Perbarui", fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        }
    }
}
