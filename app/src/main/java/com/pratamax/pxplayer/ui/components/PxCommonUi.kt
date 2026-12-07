package com.pratamax.pxplayer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pratamax.pxplayer.core.updater.ReleaseInfo
import com.pratamax.pxplayer.ui.theme.PxColors

/**
 * Logo geometris PX identik PX-Clone + teks "PLAYER" tepat di bawahnya.
 */
@Composable
fun PxPlayerLogoBox(
    boxWidth: Dp = 86.dp,
    boxHeight: Dp = 96.dp,
    cornerRadius: Dp = 22.dp,
    compact: Boolean = false
) {
    Column(
        modifier = Modifier
            .size(width = boxWidth, height = boxHeight)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color.Black)
            .border(1.dp, PxColors.Border, RoundedCornerShape(cornerRadius))
            .padding(vertical = if (compact) 4.dp else 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(modifier = Modifier.size(width = if (compact) 26.dp else 58.dp, height = if (compact) 18.dp else 40.dp)) {
            val sx = size.width / 60f
            val sy = size.height / 42f
            fun px(x: Float) = (x - 24f) * sx
            fun py(y: Float) = (y - 33f) * sy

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
        Spacer(modifier = Modifier.height(if (compact) 2.dp else 8.dp))
        Text(
            text = "PLAYER",
            color = Color(0xFFD4D4D8),
            fontSize = if (compact) 6.sp else 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = if (compact) 1.sp else 2.4.sp
        )
    }
}

@Composable
fun PxSplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PxColors.Background)
            .padding(32.dp)
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PxPlayerLogoBox()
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
                text = "Dual Engine · Native Jellyfin Player",
                fontSize = 13.sp,
                color = PxColors.TextMuted
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LinearProgressIndicator(
                modifier = Modifier
                    .width(120.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = PxColors.Primary,
                trackColor = PxColors.Border
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Memuat mesin Media3 & MPV...",
                fontSize = 11.sp,
                color = PxColors.TextMuted
            )
        }
    }
}

@Composable
fun FloatingUpdateBanner(
    release: ReleaseInfo,
    isDownloading: Boolean,
    downloadProgress: Float,
    onUpdateClick: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(PxColors.Surface)
            .border(1.dp, PxColors.DirectPlayGreen.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Pembaruan Tersedia · ${release.tagName}",
                    color = PxColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isDownloading) "Mengunduh APK ${(downloadProgress * 100).toInt()}%..." else "Ketuk Perbarui untuk pasang timpa langsung",
                    color = PxColors.TextSecondary,
                    fontSize = 11.sp
                )
            }
            if (!isDownloading) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Nanti",
                        color = PxColors.TextMuted,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(PxColors.Primary)
                            .clickable(onClick = onUpdateClick)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Perbarui",
                            color = PxColors.OnPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        if (isDownloading) {
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { downloadProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = PxColors.DirectPlayGreen,
                trackColor = PxColors.Border
            )
        }
    }
}
