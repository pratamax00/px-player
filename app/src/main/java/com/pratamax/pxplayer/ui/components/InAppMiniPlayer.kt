package com.pratamax.pxplayer.ui.components

import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.pratamax.pxplayer.core.player.Media3Engine
import com.pratamax.pxplayer.core.player.PlayableMedia
import com.pratamax.pxplayer.core.storage.DecoderMode
import com.pratamax.pxplayer.ui.PlayRequest
import com.pratamax.pxplayer.ui.theme.PxColors
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Shared bus for seamless fullscreen PlayerActivity <-> In-App Floating Window handoff.
 */
object InAppMiniPlayerBus {
    var activeRequest by mutableStateOf<PlayRequest?>(null)
}

@OptIn(UnstableApi::class)
@Composable
fun InAppFloatingWindowOverlay(
    request: PlayRequest,
    decoderMode: DecoderMode,
    onExpandToFullscreen: (PlayRequest) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val config = LocalConfiguration.current

    val winW = 224.dp
    val winH = 128.dp
    val screenWpx = with(density) { config.screenWidthDp.dp.toPx() }
    val screenHpx = with(density) { config.screenHeightDp.dp.toPx() }
    val winWpx = with(density) { winW.toPx() }
    val winHpx = with(density) { winH.toPx() }
    val marginPx = with(density) { 12.dp.toPx() }

    var offsetX by remember { mutableFloatStateOf((screenWpx - winWpx - marginPx).coerceAtLeast(marginPx)) }
    var offsetY by remember { mutableFloatStateOf((screenHpx - winHpx - with(density) { 112.dp.toPx() }).coerceAtLeast(marginPx)) }
    var showControls by remember { mutableStateOf(true) }

    val engine = remember(context) { Media3Engine(context) }
    val uiState by engine.state.collectAsState()

    DisposableEffect(request.mediaKey, request.uri) {
        engine.load(
            PlayableMedia(
                mediaKey = request.mediaKey,
                title = request.title,
                uri = request.uri,
                sourceType = request.sourceType,
                startPositionMs = request.startPosMs,
                playbackBadge = request.jellyfinBadge.ifBlank { request.sourceType },
                httpHeaders = request.httpHeaders
            ),
            request.overrideDecoder ?: decoderMode
        )
        onDispose {
            engine.release()
        }
    }

    LaunchedEffect(engine) {
        while (true) {
            engine.pollPosition()
            delay(500L)
        }
    }

    LaunchedEffect(showControls, uiState.isPlaying) {
        if (showControls && uiState.isPlaying) {
            delay(2800L)
            showControls = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .width(winW)
                .height(winH)
                .shadow(16.dp, RoundedCornerShape(14.dp))
                .pointerInput(screenWpx, screenHpx) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        offsetX = (offsetX + dragAmount.x).coerceIn(marginPx, (screenWpx - winWpx - marginPx).coerceAtLeast(marginPx))
                        offsetY = (offsetY + dragAmount.y).coerceIn(marginPx, (screenHpx - winHpx - marginPx).coerceAtLeast(marginPx))
                    }
                }
                .clickable { showControls = !showControls },
            color = Color.Black,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.2.dp, Color(0x66FFFFFF))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            player = engine.exoPlayer
                        }
                    },
                    update = { view ->
                        view.player = engine.exoPlayer
                    }
                )

                if (showControls) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x66000000))
                    ) {
                        // Top bar: Title + Expand + Close
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = request.title,
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 4.dp, end = 4.dp)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x88000000))
                                        .clickable {
                                            val livePos = engine.state.value.positionMs.coerceAtLeast(0L)
                                            onExpandToFullscreen(request.copy(startPosMs = livePos))
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.OpenInFull, "Layar Penuh", tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x88000000))
                                        .clickable(onClick = onClose),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Close, "Tutup", tint = Color.White, modifier = Modifier.size(15.dp))
                                }
                            }
                        }

                        // Center Play/Pause
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xCCFFFFFF))
                                .clickable { engine.togglePlayPause() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (uiState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Putar/Jeda",
                                tint = Color.Black,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Bottom thin progress bar
                val progress = if (uiState.durationMs > 0L) {
                    (uiState.positionMs.toFloat() / uiState.durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color(0x55FFFFFF))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .background(PxColors.DirectPlayGreen)
                    )
                }
            }
        }
    }
}
