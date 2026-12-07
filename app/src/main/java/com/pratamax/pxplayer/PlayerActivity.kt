package com.pratamax.pxplayer

import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.pratamax.pxplayer.core.player.Media3Engine
import com.pratamax.pxplayer.core.player.PlayableMedia
import com.pratamax.pxplayer.core.storage.AspectRatioMode
import com.pratamax.pxplayer.core.storage.DecoderMode
import com.pratamax.pxplayer.core.storage.WatchHistoryEntry
import com.pratamax.pxplayer.ui.theme.PxColors
import com.pratamax.pxplayer.ui.theme.PxPlayerTheme
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
class PlayerActivity : ComponentActivity() {

    companion object {
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MEDIA_KEY = "extra_media_key"
        const val EXTRA_SOURCE_TYPE = "extra_source_type"
        const val EXTRA_START_POS_MS = "extra_start_pos_ms"
    }

    private lateinit var engine: Media3Engine
    private var bgPlayEnabled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBars()

        val app = application as PxPlayerApplication
        val settings = app.store.load().settings
        engine = Media3Engine(this)

        val uri = intent?.data ?: run {
            finish()
            return
        }
        val title = intent.getStringExtra(EXTRA_TITLE) ?: uri.lastPathSegment ?: "PX-Player Video"
        val mediaKey = intent.getStringExtra(EXTRA_MEDIA_KEY) ?: "uri:${uri.toString().hashCode()}"
        val sourceType = intent.getStringExtra(EXTRA_SOURCE_TYPE) ?: "LOCAL"
        val startPos = intent.getLongExtra(EXTRA_START_POS_MS, 0L)

        engine.load(
            PlayableMedia(
                mediaKey = mediaKey,
                title = title,
                uri = uri,
                sourceType = sourceType,
                startPositionMs = startPos,
                playbackBadge = if (sourceType == "JELLYFIN") "DIRECT" else sourceType
            ),
            settings.decoderMode
        )

        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager

        setContent {
            PxPlayerTheme {
                MxStylePlayerScreen(
                    engine = engine,
                    onBack = { finish() },
                    onToggleOrientation = {
                        requestedOrientation = if (requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE) {
                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                        } else {
                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        }
                    },
                    onToggleBgPlay = { enabled -> bgPlayEnabled = enabled },
                    onEnterPip = { enterPipMode() },
                    onBrightnessChange = { value ->
                        val lp = window.attributes
                        lp.screenBrightness = value.coerceIn(0.05f, 1.0f)
                        window.attributes = lp
                    },
                    onSystemVolumeFraction = { fraction ->
                        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                        val target = (fraction.coerceIn(0f, 1f) * maxVol).toInt()
                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
                    }
                )
            }
        }
    }

    override fun onPause() {
        super.onPause()
        saveCurrentProgress()
        if (!bgPlayEnabled && !isInPictureInPictureMode) {
            engine.pause()
        }
    }

    override fun onDestroy() {
        saveCurrentProgress()
        engine.release()
        super.onDestroy()
    }

    private fun saveCurrentProgress() {
        val state = engine.state.value
        val media = state.media ?: return
        if (state.positionMs > 5_000L && state.durationMs > 0L) {
            val app = application as PxPlayerApplication
            app.store.upsertHistory(
                WatchHistoryEntry(
                    mediaKey = media.mediaKey,
                    title = media.title,
                    uri = media.uri.toString(),
                    sourceType = media.sourceType,
                    positionMs = state.positionMs,
                    durationMs = state.durationMs,
                    lastEngine = state.decoderMode.name
                )
            )
        }
    }

    private fun enterPipMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            enterPictureInPictureMode(params)
        }
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun MxStylePlayerScreen(
    engine: Media3Engine,
    onBack: () -> Unit,
    onToggleOrientation: () -> Unit,
    onToggleBgPlay: (Boolean) -> Unit,
    onEnterPip: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onSystemVolumeFraction: (Float) -> Unit
) {
    val uiState by engine.state.collectAsState()
    var showOsd by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var bgPlay by remember { mutableStateOf(false) }
    var nightMode by remember { mutableStateOf(false) }
    var brightness by remember { mutableFloatStateOf(0.75f) }
    var volumePercent by remember { mutableFloatStateOf(100f) }
    var showHudIndicator by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            engine.pollPosition()
            delay(500L)
        }
    }

    LaunchedEffect(showHudIndicator) {
        if (showHudIndicator) {
            delay(1400L)
            showHudIndicator = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Video Render Surface (Media3 PlayerView)
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    player = engine.exoPlayer
                }
            },
            update = { view ->
                view.player = engine.exoPlayer
                view.resizeMode = when (uiState.aspectMode) {
                    AspectRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    AspectRatioMode.STRETCH -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                    AspectRatioMode.CROP -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    AspectRatioMode.ORIGINAL_100 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT
                }
            }
        )

        // Night Mode Dimmer Overlay
        if (nightMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x55000000))
            )
        }

        // Gesture Layer (Tap OSD, Double-Tap Seek, Vertical Brightness Kiri / Volume Boost 200% Kanan)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isLocked) {
                    detectTapGestures(
                        onTap = { showOsd = !showOsd },
                        onDoubleTap = { offset ->
                            if (!isLocked) {
                                if (offset.x < size.width / 2f) engine.seekBy(-10_000L)
                                else engine.seekBy(10_000L)
                            }
                        }
                    )
                }
                .pointerInput(isLocked) {
                    if (!isLocked) {
                        detectVerticalDragGestures { change, dragAmount ->
                            val isLeft = change.position.x < size.width / 2f
                            val delta = -dragAmount / size.height.coerceAtLeast(1)
                            if (isLeft) {
                                brightness = (brightness + delta).coerceIn(0.05f, 1f)
                                onBrightnessChange(brightness)
                            } else {
                                volumePercent = (volumePercent + delta * 200f).coerceIn(0f, 200f)
                                onSystemVolumeFraction((volumePercent / 100f).coerceIn(0f, 1f))
                                engine.setVolumeBoostPercent(volumePercent.toInt())
                            }
                            showHudIndicator = true
                        }
                    }
                }
        )

        // Gesture Vertical HUD (Kiri Brightness, Kanan Volume Boost 0..200%)
        if (showOsd || showHudIndicator) {
            VerticalHudPill(
                label = "${(brightness * 100).toInt()}%",
                fraction = brightness,
                barColor = Color.White,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 18.dp)
            )
            VerticalHudPill(
                label = "${volumePercent.toInt()}%",
                fraction = (volumePercent / 200f).coerceIn(0f, 1f),
                barColor = if (volumePercent > 100f) PxColors.DirectPlayGreen else Color.White,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 18.dp)
            )
        }

        // Lock Screen Only Button
        if (isLocked && showOsd) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(24.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xCC000000))
                    .border(1.dp, PxColors.Border, RoundedCornerShape(14.dp))
                    .clickable { isLocked = false }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text("🔒 Buka Kunci", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Full MX-Style OSD Overlay
        if (!isLocked && showOsd) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Bar: Back, Judul, Badge Direct, Decoder Pill (HW/HW+/SW/MPV), Audio/Sub
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xBF000000))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "←",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable(onClick = onBack)
                            .padding(end = 6.dp)
                    )
                    Text(
                        text = uiState.media?.title ?: "PX-Player",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    OsdPill(
                        text = uiState.media?.playbackBadge ?: "LOCAL",
                        bgColor = PxColors.DirectPlayGreen.copy(alpha = 0.16f),
                        borderColor = PxColors.DirectPlayGreen,
                        textColor = PxColors.DirectPlayGreen,
                        onClick = {}
                    )
                    OsdPill(
                        text = uiState.decoderMode.name.replace("_", "+"),
                        bgColor = Color.White,
                        borderColor = Color.White,
                        textColor = Color.Black,
                        onClick = {
                            val modes = DecoderMode.entries
                            val next = modes[(modes.indexOf(uiState.decoderMode) + 1) % modes.size]
                            engine.switchDecoderMode(next)
                        }
                    )
                }

                // MX Player Quick-Access Toolbar
                Row(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OsdPill("↻ Rotate", onClick = onToggleOrientation)
                    OsdPill(
                        text = "${uiState.playbackSpeed}x",
                        onClick = {
                            val speeds = listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f)
                            val next = speeds[(speeds.indexOf(uiState.playbackSpeed).coerceAtLeast(0) + 1) % speeds.size]
                            engine.setSpeed(next)
                        }
                    )
                    OsdPill(
                        text = if (bgPlay) "BG Play: ON" else "BG Play",
                        borderColor = if (bgPlay) PxColors.DirectPlayGreen else PxColors.Border,
                        textColor = if (bgPlay) PxColors.DirectPlayGreen else Color.White,
                        onClick = {
                            bgPlay = !bgPlay
                            onToggleBgPlay(bgPlay)
                        }
                    )
                    OsdPill(
                        text = when {
                            uiState.abLoopEndMs != null -> "A-B: ON"
                            uiState.abLoopStartMs != null -> "Set B"
                            else -> "A-B Loop"
                        },
                        borderColor = if (uiState.abLoopStartMs != null) PxColors.TranscodeAmber else PxColors.Border,
                        textColor = if (uiState.abLoopStartMs != null) PxColors.TranscodeAmber else Color.White,
                        onClick = { engine.toggleAbLoopPoint() }
                    )
                    OsdPill(
                        text = if (nightMode) "Night: ON" else "Night",
                        borderColor = if (nightMode) PxColors.TranscodeAmber else PxColors.Border,
                        onClick = { nightMode = !nightMode }
                    )
                }

                // Center Play / Seek Controls
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(32.dp)
                    ) {
                        Text(
                            text = "↺ 10s",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { engine.seekBy(-10_000L) }
                                .padding(12.dp)
                        )
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable { engine.togglePlayPause() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (uiState.isPlaying) "❚❚" else "▶",
                                color = Color.Black,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "10s ↻",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { engine.seekBy(10_000L) }
                                .padding(12.dp)
                        )
                    }
                }

                // Bottom Bar: Seekbar + Lock, Timestamp, Aspect Ratio, PiP
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xCC000000))
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    val dur = uiState.durationMs.coerceAtLeast(1L)
                    Slider(
                        value = uiState.positionMs.toFloat().coerceIn(0f, dur.toFloat()),
                        onValueChange = { engine.seekTo(it.toLong()) },
                        valueRange = 0f..dur.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White,
                            inactiveTrackColor = Color(0xFF333333)
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "🔒 Kunci",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { isLocked = true }
                            )
                            Text(
                                text = "${formatTime(uiState.positionMs)} / ${formatTime(uiState.durationMs)}",
                                color = PxColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "⛶ ${uiState.aspectMode.name}",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable {
                                    val modes = AspectRatioMode.entries
                                    val next = modes[(modes.indexOf(uiState.aspectMode) + 1) % modes.size]
                                    engine.setAspectMode(next)
                                }
                            )
                            Text(
                                text = "⧉ PiP",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable(onClick = onEnterPip)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OsdPill(
    text: String,
    bgColor: Color = Color(0xAA141414),
    borderColor: Color = PxColors.Border,
    textColor: Color = Color.White,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(text = text, color = textColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun VerticalHudPill(
    label: String,
    fraction: Float,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(34.dp)
            .height(120.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(Color(0xA6000000))
            .border(1.dp, PxColors.Border, RoundedCornerShape(17.dp))
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .width(6.dp)
                .weight(1f)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFF262626)),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(fraction.coerceIn(0.05f, 1f))
                    .clip(RoundedCornerShape(3.dp))
                    .background(barColor)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = label, color = barColor, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

private fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) "%02d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}
