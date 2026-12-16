package com.pratamax.pxplayer

import android.app.PictureInPictureParams
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Rational
import android.view.PixelCopy
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FeaturedVideo
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import androidx.media3.ui.SubtitleView
import com.pratamax.pxplayer.core.jellyfin.JellyfinApiClient
import com.pratamax.pxplayer.core.jellyfin.JellyfinMediaSegment
import com.pratamax.pxplayer.core.player.ExternalSubtitleSpec
import com.pratamax.pxplayer.core.player.Media3Engine
import com.pratamax.pxplayer.core.player.PlayableMedia
import com.pratamax.pxplayer.core.storage.AspectRatioMode
import com.pratamax.pxplayer.core.storage.DEFAULT_QUICK_BAR_ITEMS
import com.pratamax.pxplayer.core.storage.DecoderMode
import com.pratamax.pxplayer.core.storage.ForcedAspectRatio
import com.pratamax.pxplayer.core.storage.JellyfinServerAccount
import com.pratamax.pxplayer.core.storage.JellyfinStreamMode
import com.pratamax.pxplayer.core.storage.PxPlayerSettings
import com.pratamax.pxplayer.core.storage.WatchHistoryEntry
import com.pratamax.pxplayer.ui.PlayRequest
import com.pratamax.pxplayer.ui.components.InAppMiniPlayerBus
import com.pratamax.pxplayer.ui.player.EQ_PRESET_NAMES
import com.pratamax.pxplayer.ui.player.MxBookmarksDrawerContent
import com.pratamax.pxplayer.ui.player.MxDisplaySettingsDrawerContent
import com.pratamax.pxplayer.ui.player.MxDrawerPage
import com.pratamax.pxplayer.ui.player.MxEqualizerDrawerContent
import com.pratamax.pxplayer.ui.player.MxMainToolsGridContent
import com.pratamax.pxplayer.ui.player.MxPlaylistDrawerContent
import com.pratamax.pxplayer.ui.player.MxSemiTransparentRightDrawer
import com.pratamax.pxplayer.ui.player.MxSleepTimerDrawerContent
import com.pratamax.pxplayer.ui.player.VideoBookmark
import com.pratamax.pxplayer.ui.theme.PxColors
import com.pratamax.pxplayer.ui.theme.PxPlayerTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

@OptIn(UnstableApi::class)
class PlayerActivity : ComponentActivity() {

    companion object {
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MEDIA_KEY = "extra_media_key"
        const val EXTRA_SOURCE_TYPE = "extra_source_type"
        const val EXTRA_START_POS_MS = "extra_start_pos_ms"
        const val EXTRA_OVERRIDE_DECODER = "extra_override_decoder"
        const val EXTRA_FORCE_BG_PLAY = "extra_force_bg_play"
        const val EXTRA_PLAYLIST_URIS = "extra_playlist_uris"
        const val EXTRA_PLAYLIST_TITLES = "extra_playlist_titles"
        const val EXTRA_PLAYLIST_KEYS = "extra_playlist_keys"
        const val EXTRA_PLAYLIST_JELLYFIN_IDS = "extra_playlist_jellyfin_ids"
        const val EXTRA_PLAYLIST_INDEX = "extra_playlist_index"
        const val EXTRA_JELLYFIN_ITEM_ID = "extra_jellyfin_item_id"
        const val EXTRA_JELLYFIN_MEDIA_SOURCE_ID = "extra_jellyfin_media_source_id"
        const val EXTRA_JELLYFIN_PLAY_SESSION_ID = "extra_jellyfin_play_session_id"
        const val EXTRA_JELLYFIN_BADGE = "extra_jellyfin_badge"
        const val EXTRA_HTTP_HEADER_KEYS = "extra_http_header_keys"
        const val EXTRA_HTTP_HEADER_VALUES = "extra_http_header_values"
        const val EXTRA_SERVER_SUB_URLS = "extra_server_sub_urls"
        const val EXTRA_SERVER_SUB_MIMES = "extra_server_sub_mimes"
        const val EXTRA_SERVER_SUB_LABELS = "extra_server_sub_labels"
    }

    private lateinit var engine: Media3Engine
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var bgPlayEnabled = false
    private var autoPipAllowed = true

    private var activeJellyfinAccount: JellyfinServerAccount? = null
    private var currentJellyfinItemId: String = ""
    private var currentJellyfinMediaSourceId: String = ""
    private var currentJellyfinSessionId: String = ""

    private var rawExternalSubText: String? = null
    private var rawExternalSubExt: String = "srt"
    private var rawExternalSubLabel: String = "Subtitle Eksternal"
    private var externalSubDelayMs by mutableLongStateOf(0L)

    private val pickExternalSubtitleLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        runCatching {
            val rawName = uri.lastPathSegment?.substringAfterLast('/') ?: "subtitle.srt"
            val ext = rawName.substringAfterLast('.', "srt").lowercase()
            val text = contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                ?: return@registerForActivityResult
            rawExternalSubText = text
            rawExternalSubExt = ext
            rawExternalSubLabel = rawName
            externalSubDelayMs = 0L
            applyExternalSubtitleWithDelay(0L)
        }
    }

    private fun applyExternalSubtitleWithDelay(delayMs: Long) {
        val raw = rawExternalSubText ?: return
        externalSubDelayMs = delayMs
        val shifted = if (delayMs == 0L || (rawExternalSubExt != "srt" && rawExternalSubExt != "vtt")) {
            raw
        } else {
            shiftSrtOrVttTimestamps(raw, delayMs)
        }
        val subDir = File(cacheDir, "subs").apply { mkdirs() }
        val outFile = File(subDir, "px_ext_sub.$rawExternalSubExt")
        outFile.writeText(shifted, Charsets.UTF_8)
        val mime = when (rawExternalSubExt) {
            "vtt" -> MimeTypes.TEXT_VTT
            "ass", "ssa" -> MimeTypes.TEXT_SSA
            else -> MimeTypes.APPLICATION_SUBRIP
        }
        val delayTag = if (delayMs == 0L) "" else " (${if (delayMs > 0) "+" else ""}${delayMs / 1000f}s)"
        engine.attachExternalSubtitle(Uri.fromFile(outFile), mime, "$rawExternalSubLabel$delayTag")
    }

    private fun shiftSrtOrVttTimestamps(content: String, deltaMs: Long): String {
        val regex = Regex("(\\d{2}):(\\d{2}):(\\d{2})([,.])(\\d{3})")
        return regex.replace(content) { m ->
            val h = m.groupValues[1].toLong()
            val min = m.groupValues[2].toLong()
            val s = m.groupValues[3].toLong()
            val sep = m.groupValues[4]
            val ms = m.groupValues[5].toLong()
            val total = (h * 3_600_000L + min * 60_000L + s * 1_000L + ms + deltaMs).coerceAtLeast(0L)
            val nh = total / 3_600_000L
            val nmin = (total % 3_600_000L) / 60_000L
            val ns = (total % 60_000L) / 1_000L
            val nms = total % 1_000L
            "%02d:%02d:%02d%s%03d".format(Locale.US, nh, nmin, ns, sep, nms)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBars()

        val app = application as PxPlayerApplication
        val snapshot = app.store.load()
        val settings = snapshot.settings
        activeJellyfinAccount = snapshot.activeJellyfinAccount
        autoPipAllowed = settings.autoPip
        bgPlayEnabled = intent.getBooleanExtra(EXTRA_FORCE_BG_PLAY, false) || settings.backgroundPlayDefault

        if (settings.rememberBrightness && settings.savedBrightness in 0.05f..1.0f) {
            val lp = window.attributes
            lp.screenBrightness = settings.savedBrightness
            window.attributes = lp
        }

        engine = Media3Engine(this)

        val initialUri = intent?.data ?: run {
            finish()
            return
        }
        val initialTitle = intent.getStringExtra(EXTRA_TITLE) ?: initialUri.lastPathSegment ?: "Video"
        val initialKey = intent.getStringExtra(EXTRA_MEDIA_KEY) ?: "uri:${initialUri.toString().hashCode()}"
        val sourceType = intent.getStringExtra(EXTRA_SOURCE_TYPE) ?: "LOCAL"
        val startPos = intent.getLongExtra(EXTRA_START_POS_MS, 0L)
        val initialDecoder = intent.getStringExtra(EXTRA_OVERRIDE_DECODER)
            ?.let { runCatching { DecoderMode.valueOf(it) }.getOrNull() }
            ?: settings.decoderMode

        currentJellyfinItemId = intent.getStringExtra(EXTRA_JELLYFIN_ITEM_ID).orEmpty()
        currentJellyfinMediaSourceId = intent.getStringExtra(EXTRA_JELLYFIN_MEDIA_SOURCE_ID).orEmpty()
        currentJellyfinSessionId = intent.getStringExtra(EXTRA_JELLYFIN_PLAY_SESSION_ID).orEmpty()
        val initialBadge = intent.getStringExtra(EXTRA_JELLYFIN_BADGE)?.takeIf { it.isNotBlank() } ?: sourceType

        val playlistUris = intent.getStringArrayListExtra(EXTRA_PLAYLIST_URIS)?.toList().orEmpty()
        val playlistTitles = intent.getStringArrayListExtra(EXTRA_PLAYLIST_TITLES)?.toList().orEmpty()
        val playlistKeys = intent.getStringArrayListExtra(EXTRA_PLAYLIST_KEYS)?.toList().orEmpty()
        val playlistJfIds = intent.getStringArrayListExtra(EXTRA_PLAYLIST_JELLYFIN_IDS)?.toList().orEmpty()
        val startIndex = intent.getIntExtra(EXTRA_PLAYLIST_INDEX, 0)

        val extraHeaderKeys = intent.getStringArrayListExtra(EXTRA_HTTP_HEADER_KEYS).orEmpty()
        val extraHeaderVals = intent.getStringArrayListExtra(EXTRA_HTTP_HEADER_VALUES).orEmpty()
        val customHeaders = extraHeaderKeys.zip(extraHeaderVals).toMap()

        val initialHeaders = when {
            sourceType == "JELLYFIN" -> activeJellyfinAccount?.let { JellyfinApiClient.buildPlaybackHeaders(it) }.orEmpty()
            customHeaders.isNotEmpty() -> customHeaders
            else -> emptyMap()
        }

        val serverSubUrls = intent.getStringArrayListExtra(EXTRA_SERVER_SUB_URLS).orEmpty()
        val serverSubMimes = intent.getStringArrayListExtra(EXTRA_SERVER_SUB_MIMES).orEmpty()
        val serverSubLabels = intent.getStringArrayListExtra(EXTRA_SERVER_SUB_LABELS).orEmpty()
        val initialServerSubs = serverSubUrls.mapIndexed { idx, url ->
            ExternalSubtitleSpec(
                uri = Uri.parse(url),
                mimeType = serverSubMimes.getOrElse(idx) { MimeTypes.APPLICATION_SUBRIP },
                label = serverSubLabels.getOrElse(idx) { "Subtitle Server #${idx + 1}" },
                isDefault = idx == 0
            )
        }

        engine.load(
            PlayableMedia(
                mediaKey = initialKey,
                title = initialTitle,
                uri = initialUri,
                sourceType = sourceType,
                startPositionMs = startPos,
                playbackBadge = initialBadge,
                httpHeaders = initialHeaders,
                serverSubtitles = initialServerSubs
            ),
            initialDecoder
        )

        reportJellyfinEvent("start", startPos, isPaused = false)

        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val initialSysVol = run {
            val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            (cur.toFloat() / max.toFloat() * 100f).coerceIn(0f, 100f)
        }
        val initialBright = if (settings.rememberBrightness && settings.savedBrightness in 0.05f..1f) {
            settings.savedBrightness
        } else 0.7f

        setContent {
            PxPlayerTheme(themeMode = "AMOLED") {
                val uiScope = rememberCoroutineScope()
                var liveSettings by remember { mutableStateOf(settings) }
                var currentPlaylistIdx by remember { mutableIntStateOf(startIndex) }
                var activeJfItemId by remember { mutableStateOf(currentJellyfinItemId) }
                var isSwitchingStream by remember { mutableStateOf(false) }
                var mediaSegments by remember { mutableStateOf<List<JellyfinMediaSegment>>(emptyList()) }

                LaunchedEffect(activeJfItemId) {
                    val acc = activeJellyfinAccount
                    mediaSegments = if (acc != null && activeJfItemId.isNotBlank()) {
                        JellyfinApiClient.getMediaSegments(acc, activeJfItemId)
                    } else emptyList()
                }

                fun playAtIndex(newIdx: Int) {
                    if (newIdx !in playlistUris.indices) return
                    saveCurrentProgress(reportStopToJellyfin = true)
                    currentPlaylistIdx = newIdx
                    val nextTitle = playlistTitles.getOrElse(newIdx) { "Episode ${newIdx + 1}" }
                    val nextKey = playlistKeys.getOrElse(newIdx) { "idx:$newIdx" }
                    val nextJfId = playlistJfIds.getOrElse(newIdx) { "" }
                    activeJfItemId = nextJfId
                    currentJellyfinItemId = nextJfId

                    val resumePos = if (settings.autoResume) {
                        app.store.load().history.firstOrNull { it.mediaKey == nextKey }?.positionMs ?: 0L
                    } else 0L

                    val jfAcc = activeJellyfinAccount
                    if (nextJfId.isNotBlank() && jfAcc != null) {
                        uiScope.launch {
                            isSwitchingStream = true
                            val curSettings = app.store.load().settings
                            JellyfinApiClient.resolvePlaybackStream(
                                account = jfAcc,
                                itemId = nextJfId,
                                mode = curSettings.jellyfinStreamMode,
                                maxBitrateMbps = curSettings.transcodeMaxBitrateMbps
                            ).onSuccess { resolved ->
                                currentJellyfinMediaSourceId = resolved.mediaSourceId
                                currentJellyfinSessionId = resolved.playSessionId
                                engine.load(
                                    PlayableMedia(
                                        mediaKey = nextKey,
                                        title = nextTitle,
                                        uri = Uri.parse(resolved.streamUrl),
                                        sourceType = "JELLYFIN",
                                        startPositionMs = resumePos,
                                        playbackBadge = resolved.badgeLabel,
                                        httpHeaders = JellyfinApiClient.buildPlaybackHeaders(jfAcc),
                                        serverSubtitles = resolved.externalSubtitles.map { sub ->
                                            ExternalSubtitleSpec(
                                                uri = Uri.parse(sub.url),
                                                mimeType = sub.mimeType,
                                                label = sub.label,
                                                language = sub.language,
                                                isDefault = sub.isDefault
                                            )
                                        }
                                    ),
                                    engine.state.value.decoderMode
                                )
                                reportJellyfinEvent("start", resumePos, isPaused = false)
                            }
                            isSwitchingStream = false
                        }
                    } else {
                        val nextUri = Uri.parse(playlistUris[newIdx])
                        engine.load(
                            PlayableMedia(
                                mediaKey = nextKey,
                                title = nextTitle,
                                uri = nextUri,
                                sourceType = sourceType,
                                startPositionMs = resumePos,
                                playbackBadge = sourceType
                            ),
                            engine.state.value.decoderMode
                        )
                    }
                }

                MxPlayerWindow(
                    engine = engine,
                    settings = liveSettings,
                    onUpdateSettings = { updated ->
                        liveSettings = app.store.updateSettings { updated }.settings
                    },
                    isJellyfinMedia = activeJfItemId.isNotBlank() && activeJellyfinAccount != null,
                    isSwitchingStream = isSwitchingStream,
                    mediaSegments = mediaSegments,
                    externalSubDelayMs = externalSubDelayMs,
                    hasExternalSubtitle = rawExternalSubText != null,
                    onPickExternalSubtitle = {
                        pickExternalSubtitleLauncher.launch(arrayOf("*/*"))
                    },
                    onAdjustSubtitleDelay = { deltaMs ->
                        val next = (externalSubDelayMs + deltaMs).coerceIn(-30_000L, 30_000L)
                        applyExternalSubtitleWithDelay(next)
                    },
                    onResetSubtitleDelay = {
                        applyExternalSubtitleWithDelay(0L)
                    },
                    initialBrightness = initialBright,
                    initialVolumePercent = initialSysVol,
                    initialBgPlay = bgPlayEnabled,
                    hasPrev = playlistUris.size > 1 && currentPlaylistIdx > 0,
                    hasNext = playlistUris.size > 1 && currentPlaylistIdx < playlistUris.lastIndex,
                    playlistTitles = playlistTitles,
                    currentPlaylistIndex = currentPlaylistIdx,
                    onSelectPlaylistIndex = { idx -> playAtIndex(idx) },
                    onPrev = { playAtIndex(currentPlaylistIdx - 1) },
                    onNext = { playAtIndex(currentPlaylistIdx + 1) },
                    onBack = { finish() },
                    onShareCurrent = {
                        val cur = engine.state.value.media
                        if (cur != null && cur.sourceType == "LOCAL") {
                            runCatching {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "video/*"
                                    putExtra(Intent.EXTRA_STREAM, cur.uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                startActivity(Intent.createChooser(intent, "Bagikan ${cur.title}"))
                            }
                        }
                    },
                    onCaptureScreenshot = { onResult ->
                        captureScreenFrame(onResult)
                    },
                    onSwitchJellyfinMode = { newMode, bitrateMbps ->
                        val jfAcc = activeJellyfinAccount ?: return@MxPlayerWindow
                        if (activeJfItemId.isBlank()) return@MxPlayerWindow
                        val curMedia = engine.state.value.media ?: return@MxPlayerWindow
                        val curPos = engine.state.value.positionMs
                        val curSpeed = engine.state.value.playbackSpeed
                        app.store.updateSettings {
                            it.copy(jellyfinStreamMode = newMode, transcodeMaxBitrateMbps = bitrateMbps)
                        }
                        uiScope.launch {
                            isSwitchingStream = true
                            JellyfinApiClient.resolvePlaybackStream(
                                account = jfAcc,
                                itemId = activeJfItemId,
                                mode = newMode,
                                maxBitrateMbps = bitrateMbps
                            ).onSuccess { resolved ->
                                currentJellyfinMediaSourceId = resolved.mediaSourceId
                                currentJellyfinSessionId = resolved.playSessionId
                                engine.load(
                                    curMedia.copy(
                                        uri = Uri.parse(resolved.streamUrl),
                                        startPositionMs = curPos,
                                        playbackBadge = resolved.badgeLabel,
                                        httpHeaders = JellyfinApiClient.buildPlaybackHeaders(jfAcc),
                                        serverSubtitles = resolved.externalSubtitles.map { sub ->
                                            ExternalSubtitleSpec(
                                                uri = Uri.parse(sub.url),
                                                mimeType = sub.mimeType,
                                                label = sub.label,
                                                language = sub.language,
                                                isDefault = sub.isDefault
                                            )
                                        }
                                    ),
                                    engine.state.value.decoderMode
                                )
                                engine.setSpeed(curSpeed)
                            }
                            isSwitchingStream = false
                        }
                    },
                    onPeriodicJellyfinPing = { posMs, paused ->
                        reportJellyfinEvent("progress", posMs, paused)
                    },
                    onToggleOrientation = {
                        val isCurrentlyLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                        requestedOrientation = if (isCurrentlyLandscape) {
                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                        } else {
                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        }
                    },
                    onApplySmartOrientation = { isPortrait ->
                        requestedOrientation = if (isPortrait) {
                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                        } else {
                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        }
                    },
                    onToggleBgPlay = { enabled -> bgPlayEnabled = enabled },
                    onEnterPip = { enterPipMode() },
                    onEnterInAppWindow = {
                        val s = engine.state.value
                        val m = s.media
                        if (m != null) {
                            InAppMiniPlayerBus.activeRequest = PlayRequest(
                                title = m.title,
                                uri = m.uri,
                                mediaKey = m.mediaKey,
                                sourceType = m.sourceType,
                                startPosMs = s.positionMs.coerceAtLeast(0L),
                                overrideDecoder = s.decoderMode,
                                jellyfinItemId = currentJellyfinItemId,
                                jellyfinMediaSourceId = currentJellyfinMediaSourceId,
                                jellyfinPlaySessionId = currentJellyfinSessionId,
                                jellyfinBadge = m.playbackBadge,
                                playlistUris = playlistUris,
                                playlistTitles = playlistTitles,
                                playlistKeys = playlistKeys,
                                playlistJellyfinIds = playlistJfIds,
                                playlistIndex = currentPlaylistIdx,
                                httpHeaders = m.httpHeaders
                            )
                            finish()
                        }
                    },
                    onBrightnessChange = { value ->
                        val clamped = value.coerceIn(0.05f, 1.0f)
                        val lp = window.attributes
                        lp.screenBrightness = clamped
                        window.attributes = lp
                        if (settings.rememberBrightness) {
                            app.store.updateSettings { it.copy(savedBrightness = clamped) }
                        }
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

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (autoPipAllowed && engine.state.value.isPlaying && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            enterPipMode()
        }
    }

    override fun onPause() {
        super.onPause()
        saveCurrentProgress(reportStopToJellyfin = false)
        if (!bgPlayEnabled && !isInPictureInPictureMode) {
            engine.pause()
        }
    }

    override fun onDestroy() {
        saveCurrentProgress(reportStopToJellyfin = true)
        engine.release()
        super.onDestroy()
    }

    private fun reportJellyfinEvent(eventType: String, posMs: Long, isPaused: Boolean) {
        val acc = activeJellyfinAccount ?: return
        val itemId = currentJellyfinItemId.takeIf { it.isNotBlank() } ?: return
        val msId = currentJellyfinMediaSourceId
        val sessId = currentJellyfinSessionId
        ioScope.launch {
            JellyfinApiClient.reportPlaybackProgress(
                account = acc,
                itemId = itemId,
                mediaSourceId = msId,
                playSessionId = sessId,
                positionMs = posMs,
                isPaused = isPaused,
                eventType = eventType
            )
        }
    }

    private fun saveCurrentProgress(reportStopToJellyfin: Boolean) {
        val state = engine.state.value
        val media = state.media ?: return
        if (reportStopToJellyfin) {
            reportJellyfinEvent("stop", state.positionMs, isPaused = true)
        }
        if (state.positionMs > 2_000L && state.durationMs > 0L) {
            val app = application as PxPlayerApplication
            app.store.upsertHistory(
                WatchHistoryEntry(
                    mediaKey = media.mediaKey,
                    title = media.title,
                    uri = media.uri.toString(),
                    sourceType = media.sourceType,
                    positionMs = state.positionMs,
                    durationMs = state.durationMs,
                    jellyfinItemId = currentJellyfinItemId,
                    lastEngine = state.decoderMode.name.replace("_", "+")
                )
            )
        }
    }

    private fun enterPipMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val s = engine.state.value
            val ratio = if (s.videoWidth > 0 && s.videoHeight > 0) {
                Rational(s.videoWidth.coerceIn(100, 2390), s.videoHeight.coerceIn(100, 1000))
            } else {
                Rational(16, 9)
            }
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(ratio)
                .build()
            runCatching { enterPictureInPictureMode(params) }
        }
    }

    private fun captureScreenFrame(onDone: (String) -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            onDone("Screenshot butuh Android 8+")
            return
        }
        val view = window.decorView
        val w = view.width.coerceAtLeast(1)
        val h = view.height.coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        runCatching {
            PixelCopy.request(
                window,
                bmp,
                { copyResult ->
                    if (copyResult == PixelCopy.SUCCESS) {
                        ioScope.launch {
                            val saved = runCatching {
                                val fname = "PX_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.png"
                                val cv = ContentValues().apply {
                                    put(MediaStore.Images.Media.DISPLAY_NAME, fname)
                                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/PX-Player")
                                    }
                                }
                                val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv)
                                    ?: error("insert failed")
                                contentResolver.openOutputStream(uri)?.use { out ->
                                    bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
                                }
                                true
                            }.getOrDefault(false)
                            Handler(Looper.getMainLooper()).post {
                                onDone(if (saved) "Screenshot disimpan ke Pictures/PX-Player" else "Gagal menyimpan screenshot")
                            }
                        }
                    } else {
                        onDone("Gagal mengambil frame video")
                    }
                },
                Handler(Looper.getMainLooper())
            )
        }.onFailure {
            onDone("Gagal mengambil screenshot")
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

private enum class ActiveGestureHud { NONE, BRIGHTNESS, VOLUME }
private enum class GestureAxis { UNDETERMINED, HORIZONTAL, VERTICAL_LEFT, VERTICAL_RIGHT, PINCH_ZOOM, PAN_ZOOMED }

@kotlin.OptIn(ExperimentalFoundationApi::class)
@OptIn(UnstableApi::class)
@Composable
private fun MxPlayerWindow(
    engine: Media3Engine,
    settings: PxPlayerSettings,
    onUpdateSettings: (PxPlayerSettings) -> Unit,
    isJellyfinMedia: Boolean,
    isSwitchingStream: Boolean,
    mediaSegments: List<JellyfinMediaSegment>,
    externalSubDelayMs: Long,
    hasExternalSubtitle: Boolean,
    onPickExternalSubtitle: () -> Unit,
    onAdjustSubtitleDelay: (Long) -> Unit,
    onResetSubtitleDelay: () -> Unit,
    initialBrightness: Float,
    initialVolumePercent: Float,
    initialBgPlay: Boolean,
    hasPrev: Boolean,
    hasNext: Boolean,
    playlistTitles: List<String>,
    currentPlaylistIndex: Int,
    onSelectPlaylistIndex: (Int) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onShareCurrent: () -> Unit,
    onCaptureScreenshot: ((String) -> Unit) -> Unit,
    onSwitchJellyfinMode: (JellyfinStreamMode, Int) -> Unit,
    onPeriodicJellyfinPing: (Long, Boolean) -> Unit,
    onToggleOrientation: () -> Unit,
    onApplySmartOrientation: (Boolean) -> Unit,
    onToggleBgPlay: (Boolean) -> Unit,
    onEnterPip: () -> Unit,
    onEnterInAppWindow: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onSystemVolumeFraction: (Float) -> Unit
) {
    val context = LocalContext.current
    val uiState by engine.state.collectAsState()
    var showOsd by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var quickToolsExpanded by remember { mutableStateOf(false) }
    var showRemainingTime by remember { mutableStateOf(false) }

    var bgPlay by remember { mutableStateOf(initialBgPlay) }
    var nightMode by remember { mutableStateOf(false) }
    var brightness by remember { mutableFloatStateOf(initialBrightness) }
    var volumePercent by remember { mutableFloatStateOf(initialVolumePercent) }

    // Live Battery & Clock (MX Player Top-Right Status)
    var batteryPercent by remember { mutableIntStateOf(100) }
    var isCharging by remember { mutableStateOf(false) }
    var clockText by remember {
        mutableStateOf(SimpleDateFormat("HH.mm", Locale.getDefault()).format(Date()))
    }

    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH.mm", Locale.getDefault())
        while (true) {
            clockText = fmt.format(Date())
            runCatching {
                val batIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                if (batIntent != null) {
                    val lvl = batIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = batIntent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                    if (lvl >= 0) batteryPercent = (lvl * 100) / scale
                    val status = batIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL
                }
            }
            delay(15_000L)
        }
    }

    // Sleep Timer, Bookmarks & Up Next Countdown (v0.8.0)
    var sleepTimerRemainingSec by remember { mutableStateOf<Int?>(null) }
    var sleepAtEndOfVideo by remember { mutableStateOf(false) }
    var bookmarks by remember { mutableStateOf<List<VideoBookmark>>(emptyList()) }
    var cancelledUpNextKey by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(sleepTimerRemainingSec != null) {
        while (sleepTimerRemainingSec != null) {
            delay(1000L)
            val cur = sleepTimerRemainingSec ?: break
            if (cur <= 1) {
                sleepTimerRemainingSec = null
                engine.pause()
                break
            } else {
                sleepTimerRemainingSec = cur - 1
            }
        }
    }

    // Transient Overlays (Anti-Stuck: isGestureActive + hudNonce + finally!)
    var isGestureActive by remember { mutableStateOf(false) }
    var activeHud by remember { mutableStateOf(ActiveGestureHud.NONE) }
    var hudNonce by remember { mutableIntStateOf(0) }
    var centerToastText by remember { mutableStateOf<String?>(null) }
    var toastNonce by remember { mutableIntStateOf(0) }
    var isHoldSpeedActive by remember { mutableStateOf(false) }
    var normalSpeedBeforeHold by remember { mutableFloatStateOf(1.0f) }

    // Horizontal Swipe Seek
    var isSwipeSeeking by remember { mutableStateOf(false) }
    var swipeSeekStartMs by remember { mutableLongStateOf(0L) }
    var swipeSeekTargetMs by remember { mutableLongStateOf(0L) }

    // Seekbar Scrub Thumbnail Preview (v0.7.0)
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPreviewMs by remember { mutableLongStateOf(0L) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var scrubPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var seekbarRowWidthPx by remember { mutableIntStateOf(0) }
    val scrubFrameCache = remember(uiState.media?.mediaKey) { android.util.LruCache<Long, Bitmap>(24) }

    // Smart Auto-Orientation: terapkan 1x per video berdasarkan dimensi asli + rotasi
    var lastSmartOrientKey by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(
        uiState.media?.mediaKey,
        uiState.videoWidth,
        uiState.videoHeight,
        uiState.videoUnappliedRotation,
        settings.smartAutoOrientation
    ) {
        val mKey = uiState.media?.mediaKey ?: return@LaunchedEffect
        if (!settings.smartAutoOrientation || lastSmartOrientKey == mKey) return@LaunchedEffect
        if (uiState.videoWidth > 0 && uiState.videoHeight > 0) {
            val rotated = uiState.videoUnappliedRotation == 90 || uiState.videoUnappliedRotation == 270
            val effW = if (rotated) uiState.videoHeight else uiState.videoWidth
            val effH = if (rotated) uiState.videoWidth else uiState.videoHeight
            onApplySmartOrientation(effH > effW)
            lastSmartOrientKey = mKey
        }
    }

    // Ekstraksi frame keyframe lokal secara asinkron saat pengguna menggeser seekbar
    val activeMediaUri = uiState.media?.uri
    val isLocalScrubEligible = remember(activeMediaUri) {
        val s = activeMediaUri?.scheme?.lowercase()
        s == "content" || s == "file"
    }
    var scrubRetriever by remember { mutableStateOf<MediaMetadataRetriever?>(null) }
    DisposableEffect(activeMediaUri, isLocalScrubEligible) {
        val r = if (isLocalScrubEligible && activeMediaUri != null) {
            runCatching {
                MediaMetadataRetriever().apply { setDataSource(context, activeMediaUri) }
            }.getOrNull()
        } else null
        scrubRetriever = r
        onDispose {
            runCatching { r?.release() }
            scrubRetriever = null
        }
    }
    LaunchedEffect(isScrubbing, scrubPreviewMs, scrubRetriever) {
        if (!isScrubbing) {
            scrubPreviewBitmap = null
            return@LaunchedEffect
        }
        val ret = scrubRetriever ?: return@LaunchedEffect
        val secKey = (scrubPreviewMs / 1000L).coerceAtLeast(0L)
        scrubFrameCache.get(secKey)?.let { cached ->
            scrubPreviewBitmap = cached
            return@LaunchedEffect
        }
        delay(35L)
        val bmp = kotlinx.coroutines.withContext(Dispatchers.IO) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    ret.getScaledFrameAtTime(
                        secKey * 1_000_000L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                        280,
                        160
                    )
                } else {
                    ret.getFrameAtTime(secKey * 1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                }
            }.getOrNull()
        }
        if (bmp != null) {
            scrubFrameCache.put(secKey, bmp)
            scrubPreviewBitmap = bmp
        }
    }

    // Pinch Zoom & Pan
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    // Modal Dialogs & MX Right-Side Semi-Transparent Drawer
    var showDecoderDialog by remember { mutableStateOf(false) }
    var showJellyfinStreamDialog by remember { mutableStateOf(false) }
    var showAudioDialog by remember { mutableStateOf(false) }
    var showSubtitleDialog by remember { mutableStateOf(false) }
    var showZoomDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showQuickBarCustomizeDialog by remember { mutableStateOf(false) }
    var showMoreMenuDialog by remember { mutableStateOf(false) }
    var drawerPage by remember { mutableStateOf(MxDrawerPage.NONE) }

    fun flashCenterToast(msg: String) {
        centerToastText = msg
        toastNonce++
    }

    LaunchedEffect(Unit) {
        var tick = 0
        while (true) {
            engine.pollPosition()
            tick++
            if (isJellyfinMedia && tick % 25 == 0) {
                val s = engine.state.value
                onPeriodicJellyfinPing(s.positionMs, !s.isPlaying)
            }
            delay(350L)
        }
    }

    LaunchedEffect(uiState.isEnded) {
        if (uiState.isEnded) {
            if (sleepAtEndOfVideo) {
                sleepAtEndOfVideo = false
                engine.pause()
                flashCenterToast("Pewaktu Tidur: Berhenti")
            } else if (hasNext && cancelledUpNextKey != uiState.media?.mediaKey) {
                onNext()
            }
        }
    }

    val anyDialogOpen = showDecoderDialog || showJellyfinStreamDialog || showAudioDialog ||
        showSubtitleDialog || showZoomDialog || showSpeedDialog || showQuickBarCustomizeDialog || showMoreMenuDialog || drawerPage != MxDrawerPage.NONE
    LaunchedEffect(showOsd, uiState.isPlaying, anyDialogOpen, isSwipeSeeking, isScrubbing, settings.osdAutoHideSec) {
        if (showOsd && uiState.isPlaying && !anyDialogOpen && !isSwipeSeeking && !isScrubbing) {
            delay((settings.osdAutoHideSec.coerceIn(2, 8) * 1000L))
            showOsd = false
        }
    }

    // Safety Watchdog: HUD Volume/Kecerahan & Swipe Seek langsung hilang instan saat jari dilepas (!isGestureActive)
    LaunchedEffect(activeHud, isGestureActive) {
        if (!isGestureActive && activeHud != ActiveGestureHud.NONE) {
            activeHud = ActiveGestureHud.NONE
        }
    }

    LaunchedEffect(isSwipeSeeking, isGestureActive) {
        if (!isGestureActive && isSwipeSeeking) {
            isSwipeSeeking = false
        }
    }

    LaunchedEffect(centerToastText, toastNonce) {
        if (centerToastText != null) {
            delay(950L)
            centerToastText = null
        }
    }

    val maxVolPercent = if (settings.volumeBoostEnabled) 200f else 100f
    val tabularStyle = TextStyle(fontFeatureSettings = "tnum")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // 1. VIDEO SURFACE
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoomScale
                    scaleY = zoomScale
                    translationX = panOffset.x
                    translationY = panOffset.y
                },
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    player = engine.exoPlayer
                    subtitleView?.apply {
                        setApplyEmbeddedStyles(false)
                        setApplyEmbeddedFontSizes(false)
                        setStyle(
                            CaptionStyleCompat(
                                android.graphics.Color.WHITE,
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.TRANSPARENT,
                                CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                                android.graphics.Color.BLACK,
                                android.graphics.Typeface.DEFAULT_BOLD
                            )
                        )
                        setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * 1.05f)
                        setBottomPaddingFraction(0.08f)
                    }
                }
            },
            update = { view ->
                view.player = engine.exoPlayer
                view.resizeMode = when (uiState.aspectMode) {
                    AspectRatioMode.FIT, AspectRatioMode.CUSTOM, AspectRatioMode.ORIGINAL_100 -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    AspectRatioMode.CROP -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    AspectRatioMode.STRETCH -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                }
                val contentFrame = view.findViewById<AspectRatioFrameLayout>(androidx.media3.ui.R.id.exo_content_frame)
                val prevForced = view.tag as? ForcedAspectRatio ?: ForcedAspectRatio.AUTO
                val forced = uiState.forcedAspectRatio.ratio
                if (forced != null) {
                    contentFrame?.setAspectRatio(forced)
                    view.tag = uiState.forcedAspectRatio
                } else if (prevForced != ForcedAspectRatio.AUTO) {
                    if (uiState.videoWidth > 0 && uiState.videoHeight > 0) {
                        var naturalRatio = (uiState.videoWidth.toFloat() * uiState.videoPixelWidthHeightRatio) / uiState.videoHeight.toFloat()
                        if (uiState.videoUnappliedRotation == 90 || uiState.videoUnappliedRotation == 270) {
                            if (naturalRatio > 0f) naturalRatio = 1f / naturalRatio
                        }
                        if (naturalRatio > 0.1f && naturalRatio < 10f) {
                            contentFrame?.setAspectRatio(naturalRatio)
                        }
                    }
                    view.tag = ForcedAspectRatio.AUTO
                }
                view.subtitleView?.apply {
                    val fgColor = runCatching { android.graphics.Color.parseColor(settings.subtitleColorHex) }
                        .getOrDefault(android.graphics.Color.WHITE)
                    val bgColor = if (settings.subtitleBgEnabled) android.graphics.Color.argb(145, 0, 0, 0)
                    else android.graphics.Color.TRANSPARENT
                    val edgeType = if (settings.subtitleOutlineEnabled) CaptionStyleCompat.EDGE_TYPE_OUTLINE
                    else CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW
                    val typeface = if (settings.subtitleBold) android.graphics.Typeface.DEFAULT_BOLD
                    else android.graphics.Typeface.DEFAULT
                    setApplyEmbeddedStyles(false)
                    setApplyEmbeddedFontSizes(false)
                    setStyle(
                        CaptionStyleCompat(
                            fgColor,
                            bgColor,
                            android.graphics.Color.TRANSPARENT,
                            edgeType,
                            android.graphics.Color.BLACK,
                            typeface
                        )
                    )
                    setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * (settings.subtitleScalePercent / 100f))
                    setBottomPaddingFraction(settings.subtitleBottomPaddingPercent / 100f)
                }
            }
        )

        if (nightMode) {
            Box(modifier = Modifier.fillMaxSize().background(Color(0x5E000000)))
        }

        // 2. UNIFIED GESTURE SURFACE (1-finger Swipe Seek/Brightness/Volume + 2-finger Pinch Zoom + Tap/DoubleTap/Hold)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isLocked, settings.doubleTapSeekSec, settings.longPressSpeed) {
                    detectTapGestures(
                        onTap = { showOsd = !showOsd },
                        onDoubleTap = { offset ->
                            if (!isLocked) {
                                val stepMs = settings.doubleTapSeekSec * 1000L
                                val third = size.width / 3f
                                when {
                                    offset.x < third -> {
                                        engine.seekBy(-stepMs)
                                        centerToastText = "−${settings.doubleTapSeekSec} dtk"
                                    }
                                    offset.x > third * 2f -> {
                                        engine.seekBy(stepMs)
                                        centerToastText = "+${settings.doubleTapSeekSec} dtk"
                                    }
                                    else -> engine.togglePlayPause()
                                }
                            }
                        },
                        onLongPress = {
                            if (!isLocked && !isSwipeSeeking && activeHud == ActiveGestureHud.NONE) {
                                normalSpeedBeforeHold = engine.state.value.playbackSpeed
                                isHoldSpeedActive = true
                                engine.setSpeed(settings.longPressSpeed)
                            }
                        },
                        onPress = {
                            tryAwaitRelease()
                            if (isHoldSpeedActive) {
                                isHoldSpeedActive = false
                                engine.setSpeed(normalSpeedBeforeHold)
                            }
                        }
                    )
                }
                .pointerInput(
                    isLocked,
                    maxVolPercent,
                    settings.swipeSeekEnabled,
                    settings.pinchZoomEnabled,
                    settings.volumeSwipeEnabled,
                    settings.brightnessSwipeEnabled
                ) {
                    if (isLocked) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startX = down.position.x
                        val slop = viewConfiguration.touchSlop
                        var axis = GestureAxis.UNDETERMINED
                        var accDx = 0f
                        var accDy = 0f
                        var wasHoldSpeed = false
                        isGestureActive = true

                        try {
                            do {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.isEmpty()) break

                                // Anti-bug 2x hold seek mundur: abaikan seluruh geseran jari saat hold 2x aktif
                                if (isHoldSpeedActive) {
                                    wasHoldSpeed = true
                                    isSwipeSeeking = false
                                    axis = GestureAxis.UNDETERMINED
                                    activeHud = ActiveGestureHud.NONE
                                    continue
                                }
                                if (wasHoldSpeed) continue

                                // 2+ fingers -> Pinch Zoom & Pan
                                if (pressed.size >= 2 && settings.pinchZoomEnabled) {
                                    if (axis == GestureAxis.HORIZONTAL && isSwipeSeeking) {
                                        isSwipeSeeking = false
                                    }
                                    axis = GestureAxis.PINCH_ZOOM
                                    val z = event.calculateZoom()
                                    val p = event.calculatePan()
                                    if (abs(z - 1f) > 0.004f || p != Offset.Zero) {
                                        val newScale = (zoomScale * z).coerceIn(0.5f, 2.5f)
                                        zoomScale = newScale
                                        panOffset = if (newScale > 1.02f) {
                                            Offset(
                                                x = (panOffset.x + p.x).coerceIn(-650f, 650f),
                                                y = (panOffset.y + p.y).coerceIn(-380f, 380f)
                                            )
                                        } else Offset.Zero
                                        flashCenterToast("${(newScale * 100).toInt()}%")
                                    }
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                    continue
                                }

                                if (axis == GestureAxis.PINCH_ZOOM) continue
                                val change = pressed.first()
                                val delta = change.positionChange()
                                if (delta == Offset.Zero) continue

                                if (axis == GestureAxis.UNDETERMINED) {
                                    accDx += delta.x
                                    accDy += delta.y
                                    if (abs(accDx) > slop || abs(accDy) > slop) {
                                        axis = when {
                                            zoomScale > 1.05f -> GestureAxis.PAN_ZOOMED
                                            abs(accDx) > abs(accDy) * 1.1f && settings.swipeSeekEnabled -> {
                                                val cur = engine.state.value.positionMs
                                                swipeSeekStartMs = cur
                                                swipeSeekTargetMs = cur
                                                isSwipeSeeking = true
                                                GestureAxis.HORIZONTAL
                                            }
                                            startX < size.width / 2f && settings.brightnessSwipeEnabled -> GestureAxis.VERTICAL_LEFT
                                            startX >= size.width / 2f && settings.volumeSwipeEnabled -> GestureAxis.VERTICAL_RIGHT
                                            else -> GestureAxis.UNDETERMINED
                                        }
                                    }
                                }

                                when (axis) {
                                    GestureAxis.HORIZONTAL -> {
                                        change.consume()
                                        val dur = engine.state.value.durationMs.coerceAtLeast(60_000L)
                                        val spanMs = minOf(dur, 90_000L)
                                        val stepMs = ((delta.x / size.width.coerceAtLeast(1)) * spanMs).toLong()
                                        val maxDur = engine.state.value.durationMs.takeIf { it > 0L } ?: (swipeSeekStartMs + 3_600_000L)
                                        swipeSeekTargetMs = (swipeSeekTargetMs + stepMs).coerceIn(0L, maxDur)
                                    }
                                    GestureAxis.VERTICAL_LEFT -> {
                                        change.consume()
                                        val dFrac = -delta.y / (size.height.coerceAtLeast(1) * 0.72f)
                                        brightness = (brightness + dFrac).coerceIn(0.05f, 1f)
                                        onBrightnessChange(brightness)
                                        activeHud = ActiveGestureHud.BRIGHTNESS
                                        hudNonce++
                                    }
                                    GestureAxis.VERTICAL_RIGHT -> {
                                        change.consume()
                                        val dVol = (-delta.y / (size.height.coerceAtLeast(1) * 0.72f)) * maxVolPercent
                                        volumePercent = (volumePercent + dVol).coerceIn(0f, maxVolPercent)
                                        onSystemVolumeFraction((volumePercent / 100f).coerceIn(0f, 1f))
                                        engine.setVolumeBoostPercent(volumePercent.toInt())
                                        activeHud = ActiveGestureHud.VOLUME
                                        hudNonce++
                                    }
                                    GestureAxis.PAN_ZOOMED -> {
                                        change.consume()
                                        panOffset = Offset(
                                            x = (panOffset.x + delta.x).coerceIn(-650f, 650f),
                                            y = (panOffset.y + delta.y).coerceIn(-380f, 380f)
                                        )
                                    }
                                    else -> Unit
                                }
                            } while (true)
                        } finally {
                            isGestureActive = false
                            if (!wasHoldSpeed && !isHoldSpeedActive && axis == GestureAxis.HORIZONTAL && isSwipeSeeking &&
                                abs(swipeSeekTargetMs - swipeSeekStartMs) >= 400L
                            ) {
                                engine.seekTo(swipeSeekTargetMs)
                            }
                            isSwipeSeeking = false
                            activeHud = ActiveGestureHud.NONE
                        }
                    }
                }
        )

        // 3. TRANSIENT FEEDBACK OVERLAYS
        if (uiState.isBuffering || isSwitchingStream) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.5.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(38.dp)
            )
        }

        AnimatedVisibility(
            visible = isHoldSpeedActive,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 20.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xD9121212))
                    .border(1.dp, Color(0xFF333333), RoundedCornerShape(999.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.FastForward, null, tint = PxColors.DirectPlayGreen, modifier = Modifier.size(16.dp))
                Text("${settings.longPressSpeed}x", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (isSwipeSeeking) {
            val diffMs = swipeSeekTargetMs - swipeSeekStartMs
            val sign = if (diffMs >= 0) "+" else "−"
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xE0101010))
                    .border(1.dp, Color(0xFF333333), RoundedCornerShape(14.dp))
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = formatTime(swipeSeekTargetMs),
                    style = tabularStyle,
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "[ $sign${formatTime(abs(diffMs))} ]",
                    style = tabularStyle,
                    color = PxColors.DirectPlayGreen,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else if (centerToastText != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xD9101010))
                    .border(1.dp, Color(0xFF333333), RoundedCornerShape(12.dp))
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = centerToastText.orEmpty(),
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (activeHud == ActiveGestureHud.BRIGHTNESS) {
            MxGestureSideBar(
                icon = Icons.Rounded.Brightness6,
                title = "Kecerahan",
                valueText = "${(brightness * 100).toInt()}%",
                fraction = brightness,
                accentColor = Color.White,
                modifier = Modifier.align(Alignment.Center)
            )
        } else if (activeHud == ActiveGestureHud.VOLUME) {
            val isBoosted = volumePercent > 100f
            MxGestureSideBar(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                title = if (isBoosted) "Boost" else "Volume",
                valueText = "${volumePercent.toInt()}%",
                fraction = (volumePercent / maxVolPercent).coerceIn(0f, 1f),
                accentColor = if (isBoosted) PxColors.DirectPlayGreen else Color.White,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // 4. LOCKED OVERLAY
        AnimatedVisibility(
            visible = isLocked && showOsd,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(20.dp)
        ) {
            Surface(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { isLocked = false },
                color = Color(0xCC141414),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFF333333))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Lock, "Buka Kunci", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }

        // 5. FULL MX PLAYER OSD (TRANSPARENT / SEMI-TRANSPARENT GRADIENT + BATTERY & CLOCK)
        val batteryClockLabel = if (settings.showBatteryClock) {
            "${if (isCharging) "⚡" else ""}${batteryPercent}%  $clockText"
        } else ""
        val hasRedAlertDot = sleepTimerRemainingSec != null || sleepAtEndOfVideo || uiState.eqPresetIndex != 0

        if (settings.showElapsedCorner && !showOsd && !isLocked && drawerPage == MxDrawerPage.NONE) {
            Text(
                text = "${formatTime(uiState.positionMs)} / ${formatTime(uiState.durationMs)}",
                style = tabularStyle,
                color = Color(0xCCFFFFFF),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 14.dp, top = 10.dp)
            )
        }

        AnimatedVisibility(
            visible = !isLocked && showOsd && drawerPage == MxDrawerPage.NONE,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // TOP BAR (GRADIENT SEMI-TRANSPARAN + BATERAI & JAM + TITIK MERAH)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x99000000), Color(0x38000000), Color.Transparent)
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali", tint = Color.White)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = uiState.media?.title ?: "PX-Player",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))

                    // Baterai & Jam (MX Style: "26%  23.18" + titik merah notifikasi aktif)
                    if (settings.showBatteryClock) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(end = 6.dp)
                        ) {
                            if (hasRedAlertDot) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFEF4444))
                                )
                            }
                            Text(
                                text = batteryClockLabel,
                                style = tabularStyle,
                                color = Color(0xE6FFFFFF),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Live Jellyfin Stream Mode Pill (Direct Play <-> Transcode on-the-fly!)
                    if (isJellyfinMedia) {
                        val badge = uiState.media?.playbackBadge ?: "DIRECT PLAY"
                        val isTrans = badge.contains("TRANSCODE", ignoreCase = true)
                        val pillColor = if (isTrans) PxColors.TranscodeAmber else PxColors.DirectPlayGreen
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showJellyfinStreamDialog = true },
                            color = pillColor.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, pillColor)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Tune, null, tint = pillColor, modifier = Modifier.size(13.dp))
                                Text(badge, color = pillColor, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    // MX Decoder Pill (HW+ / HW / SW)
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showDecoderDialog = true },
                        color = Color(0xD9FFFFFF),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = when (uiState.decoderMode) {
                                DecoderMode.HW_PLUS -> "HW+"
                                DecoderMode.HW -> "HW"
                                DecoderMode.SW -> "SW"
                            },
                            color = Color.Black,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(2.dp))
                    IconButton(onClick = { showAudioDialog = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Audiotrack, "Audio", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .combinedClickable(
                                onClick = { showSubtitleDialog = true },
                                onLongClick = { drawerPage = MxDrawerPage.DISPLAY_SETTINGS }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Subtitles, "Subtitle", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { drawerPage = MxDrawerPage.MAIN_GRID }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.MoreVert, "Alat MX", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }

                // COLLAPSIBLE QUICK STRIP PERSIS MX PLAYER (1.jpeg = ikon saja | 15.jpeg = expanded dengan detail teks)
                Row(
                    modifier = Modifier
                        .padding(horizontal = 14.dp)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (quickToolsExpanded) 12.dp else 10.dp)
                ) {
                    if (!quickToolsExpanded) {
                        // Mode Ringkas (1.jpeg & 14.jpeg): 5 ikon kustom pengguna tanpa teks + ">"
                        val pinnedTools = settings.quickBarItems.ifEmpty { DEFAULT_QUICK_BAR_ITEMS }.take(5)
                        pinnedTools.forEach { toolId ->
                            when (toolId) {
                                "EQ" -> MxIconOnlyTool(
                                    icon = Icons.Rounded.Equalizer,
                                    activeColor = if (uiState.eqPresetIndex != 0) PxColors.DirectPlayGreen else null,
                                    onClick = { drawerPage = MxDrawerPage.EQUALIZER }
                                )
                                "SPEED" -> MxSpeedTextTool(
                                    speed = uiState.playbackSpeed,
                                    showLabel = false,
                                    onClick = {
                                        val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                                        val next = speeds[(speeds.indexOf(uiState.playbackSpeed).coerceAtLeast(0) + 1) % speeds.size]
                                        engine.setSpeed(next)
                                        flashCenterToast("Kecepatan ${next}x")
                                    },
                                    onLongClick = { showSpeedDialog = true }
                                )
                                "SCREENSHOT" -> MxIconOnlyTool(
                                    icon = Icons.Rounded.CameraAlt,
                                    showRedDot = hasRedAlertDot,
                                    onClick = {
                                        showOsd = false
                                        onCaptureScreenshot { msg -> flashCenterToast(msg) }
                                    }
                                )
                                "BG_PLAY" -> MxIconOnlyTool(
                                    icon = Icons.Rounded.Headphones,
                                    activeColor = if (bgPlay) PxColors.DirectPlayGreen else null,
                                    onClick = {
                                        bgPlay = !bgPlay
                                        onToggleBgPlay(bgPlay)
                                        flashCenterToast(if (bgPlay) "Putar Latar: AKTIF" else "Putar Latar: MATI")
                                    }
                                )
                                "ROTATE" -> MxIconOnlyTool(
                                    icon = Icons.Rounded.ScreenRotation,
                                    onClick = onToggleOrientation
                                )
                                "SLEEP" -> MxIconOnlyTool(
                                    icon = Icons.Rounded.Bedtime,
                                    activeColor = if (sleepTimerRemainingSec != null || sleepAtEndOfVideo) PxColors.TranscodeAmber else null,
                                    onClick = { drawerPage = MxDrawerPage.SLEEP_TIMER }
                                )
                                "PIP" -> MxIconOnlyTool(
                                    icon = Icons.Rounded.PictureInPictureAlt,
                                    onClick = onEnterPip
                                )
                                "AB_LOOP" -> MxIconOnlyTool(
                                    icon = Icons.Rounded.Repeat,
                                    activeColor = if (uiState.abLoopStartMs != null) PxColors.TranscodeAmber else null,
                                    onClick = { engine.toggleAbLoopPoint() }
                                )
                                "NIGHT" -> MxIconOnlyTool(
                                    icon = Icons.Rounded.Nightlight,
                                    activeColor = if (nightMode) PxColors.TranscodeAmber else null,
                                    onClick = { nightMode = !nightMode }
                                )
                                "MUTE" -> MxIconOnlyTool(
                                    icon = if (uiState.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    activeColor = if (uiState.isMuted) PxColors.Destructive else null,
                                    onClick = { engine.setMuted(!uiState.isMuted) }
                                )
                                "SKIP_85" -> MxIconOnlyTool(
                                    icon = Icons.Rounded.FastForward,
                                    onClick = {
                                        engine.seekBy(85_000L)
                                        flashCenterToast("+85 DETIK (OP)")
                                    }
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable { quickToolsExpanded = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.ChevronRight, "Perluas", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                    } else {
                        // Mode Diperluas (15.jpeg): semua alat lengkap dengan ikon di atas & detail teks di bawah + "<"
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable { quickToolsExpanded = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.ChevronLeft, "Lipat", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        MxExpandedToolItem(
                            icon = Icons.Rounded.Nightlight,
                            label = "Mode\nmalam",
                            activeColor = if (nightMode) PxColors.TranscodeAmber else null
                        ) { nightMode = !nightMode }

                        MxExpandedToolItem(
                            icon = Icons.Rounded.Repeat,
                            label = when (uiState.repeatMode) {
                                1 -> "Ulangi 1"
                                2 -> "Ulangi\nSemua"
                                else -> "Ulangi"
                            },
                            activeColor = if (uiState.repeatMode != 0) PxColors.DirectPlayGreen else null
                        ) {
                            val next = (uiState.repeatMode + 1) % 3
                            engine.setRepeatMode(next)
                            flashCenterToast(when (next) { 1 -> "Ulangi 1 Video"; 2 -> "Ulangi Semua"; else -> "Ulangi: Mati" })
                        }

                        MxExpandedToolItem(
                            icon = if (uiState.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            label = "Bisu",
                            activeColor = if (uiState.isMuted) PxColors.Destructive else null
                        ) { engine.setMuted(!uiState.isMuted) }

                        val sleepLabel = when {
                            sleepAtEndOfVideo -> "Akhir\nVideo"
                            sleepTimerRemainingSec != null -> "${(sleepTimerRemainingSec!! + 59) / 60} mnt"
                            else -> "Pewaktu\ntidur"
                        }
                        MxExpandedToolItem(
                            icon = Icons.Rounded.Bedtime,
                            label = sleepLabel,
                            activeColor = if (sleepTimerRemainingSec != null || sleepAtEndOfVideo) PxColors.TranscodeAmber else null
                        ) { drawerPage = MxDrawerPage.SLEEP_TIMER }

                        MxExpandedToolItem(
                            icon = Icons.Rounded.Repeat,
                            label = when {
                                uiState.abLoopEndMs != null -> "A-B\nAktif"
                                uiState.abLoopStartMs != null -> "Set B"
                                else -> "Ulangi A-B"
                            },
                            activeColor = if (uiState.abLoopStartMs != null) PxColors.TranscodeAmber else null
                        ) { engine.toggleAbLoopPoint() }

                        MxExpandedToolItem(
                            icon = Icons.Rounded.Equalizer,
                            label = "Ekualiser",
                            activeColor = if (uiState.eqPresetIndex != 0) PxColors.DirectPlayGreen else null
                        ) { drawerPage = MxDrawerPage.EQUALIZER }

                        MxSpeedTextTool(
                            speed = uiState.playbackSpeed,
                            showLabel = true,
                            onClick = { showSpeedDialog = true },
                            onLongClick = { showSpeedDialog = true }
                        )

                        MxExpandedToolItem(
                            icon = Icons.Rounded.CameraAlt,
                            label = "Screenshot",
                            showRedDot = hasRedAlertDot
                        ) {
                            showOsd = false
                            onCaptureScreenshot { msg -> flashCenterToast(msg) }
                        }

                        MxExpandedToolItem(
                            icon = Icons.Rounded.Headphones,
                            label = "Mainkan\ndi Latar",
                            activeColor = if (bgPlay) PxColors.DirectPlayGreen else null
                        ) {
                            bgPlay = !bgPlay
                            onToggleBgPlay(bgPlay)
                            flashCenterToast(if (bgPlay) "Putar Latar: AKTIF" else "Putar Latar: MATI")
                        }

                        MxExpandedToolItem(
                            icon = Icons.Rounded.FastForward,
                            label = "Lewati\n+85 dtk"
                        ) {
                            engine.seekBy(85_000L)
                            flashCenterToast("+85 DETIK (OP)")
                        }

                        MxExpandedToolItem(
                            icon = Icons.Rounded.ScreenRotation,
                            label = "Rotasi\nLayar",
                            onClick = onToggleOrientation
                        )

                        MxExpandedToolItem(
                            icon = Icons.Rounded.FeaturedVideo,
                            label = "Jendela\nIn-App",
                            onClick = onEnterInAppWindow
                        )

                        MxExpandedToolItem(
                            icon = Icons.Rounded.Tune,
                            label = "Atur\nQuick-Bar"
                        ) { showQuickBarCustomizeDialog = true }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // BOTTOM TRANSPORT BAR (SEMI-TRANSPARAN GRADIENT)
                val seekbarSection: @Composable () -> Unit = {
                    val dur = uiState.durationMs.coerceAtLeast(1L)
                    val shownPosMs = if (isScrubbing) scrubPreviewMs else uiState.positionMs
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Thumbnail Preview Melayang di atas Seekbar saat menggeser (v0.7.0)
                        if (isScrubbing) {
                            val cardWidthPx = with(androidx.compose.ui.platform.LocalDensity.current) { 136.dp.toPx() }
                            val maxOffset = (seekbarRowWidthPx - cardWidthPx).coerceAtLeast(0f)
                            val targetOffsetX = (scrubFraction * seekbarRowWidthPx - cardWidthPx / 2f).coerceIn(0f, maxOffset)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .offset { IntOffset(targetOffsetX.toInt(), 0) }
                                        .width(136.dp)
                                        .height(if (scrubPreviewBitmap != null) 80.dp else 38.dp),
                                    color = Color(0xE60F0F12),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.2.dp, Color(0x80FFFFFF))
                                ) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        val bmp = scrubPreviewBitmap
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .padding(bottom = 4.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(Color(0xCC000000))
                                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = formatTime(scrubPreviewMs),
                                                    style = tabularStyle,
                                                    color = Color.White,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = formatTime(scrubPreviewMs),
                                                style = tabularStyle,
                                                color = Color.White,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSizeChanged { seekbarRowWidthPx = it.width },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = formatTime(shownPosMs),
                                style = tabularStyle,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            MxSlimSeekBar(
                                positionMs = shownPosMs,
                                durationMs = dur,
                                onSeekTo = { engine.seekTo(it) },
                                onScrubStart = { isScrubbing = true },
                                onScrubChange = { ms, frac ->
                                    isScrubbing = true
                                    scrubPreviewMs = ms
                                    scrubFraction = frac
                                },
                                onScrubEnd = { finalMs ->
                                    isScrubbing = false
                                    engine.seekTo(finalMs)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(26.dp)
                            )
                            val rightTime = if (showRemainingTime && uiState.durationMs > 0L) {
                                "−${formatTime((uiState.durationMs - shownPosMs).coerceAtLeast(0L))}"
                            } else {
                                formatTime(uiState.durationMs)
                            }
                            Text(
                                text = rightTime,
                                style = tabularStyle,
                                color = Color(0xFFD4D4D4),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.clickable { showRemainingTime = !showRemainingTime }
                            )
                        }
                    }
                }

                val controlsSection: @Composable () -> Unit = {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.align(Alignment.CenterStart),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconButton(onClick = { isLocked = true }) {
                                Icon(Icons.Rounded.LockOpen, "Kunci", tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                            IconButton(
                                onClick = {
                                    lastSmartOrientKey = uiState.media?.mediaKey
                                    onToggleOrientation()
                                    val willBePortrait = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                                    flashCenterToast(if (willBePortrait) "Rotasi: Potret" else "Rotasi: Landscape")
                                }
                            ) {
                                Icon(Icons.Rounded.ScreenRotation, "Putar Layar Manual", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }

                        Row(
                            modifier = Modifier.align(Alignment.Center),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(24.dp)
                        ) {
                            if (settings.showPrevNextButtons) {
                                IconButton(onClick = onPrev, enabled = hasPrev) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipPrevious,
                                        contentDescription = "Sebelumnya",
                                        tint = if (hasPrev) Color.White else Color(0x44FFFFFF),
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .clickable { engine.togglePlayPause() },
                                color = Color.White,
                                shape = CircleShape
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (uiState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = "Putar/Jeda",
                                        tint = Color.Black,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            if (settings.showPrevNextButtons) {
                                IconButton(onClick = onNext, enabled = hasNext) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = "Berikutnya",
                                        tint = if (hasNext) Color.White else Color(0x44FFFFFF),
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.align(Alignment.CenterEnd),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(onClick = onEnterPip) {
                                Icon(Icons.Rounded.PictureInPictureAlt, "PiP", tint = Color.White, modifier = Modifier.size(21.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        onClick = {
                                            val cycleModes = listOf(
                                                AspectRatioMode.FIT,
                                                AspectRatioMode.STRETCH,
                                                AspectRatioMode.CROP,
                                                AspectRatioMode.ORIGINAL_100
                                            )
                                            zoomScale = 1f
                                            panOffset = Offset.Zero
                                            val curIdx = cycleModes.indexOf(uiState.aspectMode).coerceAtLeast(0)
                                            val next = cycleModes[(curIdx + 1) % cycleModes.size]
                                            engine.setAspectMode(next)
                                            flashCenterToast(
                                                when (next) {
                                                    AspectRatioMode.FIT -> "PAS KE LAYAR"
                                                    AspectRatioMode.STRETCH -> "RENTANGKAN"
                                                    AspectRatioMode.CROP -> "POTONG"
                                                    AspectRatioMode.ORIGINAL_100 -> "100%"
                                                    AspectRatioMode.CUSTOM -> "KUSTOM ${(zoomScale * 100).toInt()}%"
                                                }
                                            )
                                        },
                                        onLongClick = { showZoomDialog = true }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.AspectRatio, "Perbesaran Video", tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0x33000000), Color(0x9E000000))
                            )
                        )
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp)
                ) {
                    if (settings.seekbarBelowControls) {
                        controlsSection()
                        Spacer(modifier = Modifier.height(4.dp))
                        seekbarSection()
                    } else {
                        seekbarSection()
                        Spacer(modifier = Modifier.height(4.dp))
                        controlsSection()
                    }
                }
            }
        }

        // 5A. TOMBOL LEWATI INTRO / OUTRO OTOMATIS JELLYFIN
        val activeSegment = remember(uiState.positionMs, mediaSegments) {
            mediaSegments.firstOrNull { seg ->
                uiState.positionMs in seg.startMs until seg.endMs
            }
        }
        AnimatedVisibility(
            visible = activeSegment != null && !isLocked && drawerPage == MxDrawerPage.NONE,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = if (showOsd) 116.dp else 28.dp)
        ) {
            activeSegment?.let { seg ->
                val label = when {
                    seg.type.equals("Outro", true) -> "Lewati Outro"
                    seg.type.equals("Recap", true) -> "Lewati Recap"
                    else -> "Lewati Intro"
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            engine.seekTo(seg.endMs)
                            flashCenterToast(label.uppercase())
                        },
                    color = Color(0xD9FFFFFF),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, Color.White)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(label, color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Icon(Icons.Rounded.SkipNext, null, tint = Color.Black, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // 5B. PANEL KANAN SEMI-TRANSPARAN MX PLAYER (2.jpeg - 13.jpeg)
        MxSemiTransparentRightDrawer(
            visible = drawerPage != MxDrawerPage.NONE,
            elapsedText = "${formatTime(uiState.positionMs)} / ${formatTime(uiState.durationMs)}",
            batteryClockText = batteryClockLabel,
            hasActiveAlertDot = hasRedAlertDot,
            onDismiss = { drawerPage = MxDrawerPage.NONE }
        ) {
            when (drawerPage) {
                MxDrawerPage.MAIN_GRID -> {
                    val sleepLabel = when {
                        sleepAtEndOfVideo -> "Akhir Video"
                        sleepTimerRemainingSec != null -> "${(sleepTimerRemainingSec!! + 59) / 60} mnt"
                        else -> null
                    }
                    MxMainToolsGridContent(
                        longPressSpeed = settings.longPressSpeed,
                        eqActive = uiState.eqPresetIndex != 0,
                        sleepTimerLabel = sleepLabel,
                        repeatMode = uiState.repeatMode,
                        nightMode = nightMode,
                        hasPlaylist = playlistTitles.size > 1,
                        onAspectRatio = {
                            drawerPage = MxDrawerPage.NONE
                            showZoomDialog = true
                        },
                        onCycleLongPressSpeed = {
                            val opts = listOf(1.5f, 2.0f, 2.5f, 3.0f)
                            val next = opts[(opts.indexOf(settings.longPressSpeed).coerceAtLeast(0) + 1) % opts.size]
                            onUpdateSettings(settings.copy(longPressSpeed = next))
                            flashCenterToast("Tekan Tahan: ${next}x")
                        },
                        onOpenDisplaySettings = { drawerPage = MxDrawerPage.DISPLAY_SETTINGS },
                        onOpenPlaylist = { drawerPage = MxDrawerPage.PLAYLIST },
                        onOpenEqualizer = { drawerPage = MxDrawerPage.EQUALIZER },
                        onOpenSleepTimer = { drawerPage = MxDrawerPage.SLEEP_TIMER },
                        onOpenBookmarks = { drawerPage = MxDrawerPage.BOOKMARKS },
                        onCaptureScreenshot = {
                            drawerPage = MxDrawerPage.NONE
                            showOsd = false
                            onCaptureScreenshot { msg -> flashCenterToast(msg) }
                        },
                        onCycleRepeat = {
                            val next = (uiState.repeatMode + 1) % 3
                            engine.setRepeatMode(next)
                            flashCenterToast(
                                when (next) {
                                    1 -> "Ulangi 1 Video"
                                    2 -> "Ulangi Semua"
                                    else -> "Ulangi: Mati"
                                }
                            )
                        },
                        onToggleNightMode = {
                            nightMode = !nightMode
                            flashCenterToast(if (nightMode) "Mode Malam: AKTIF" else "Mode Malam: MATI")
                        },
                        onToggleOrientation = {
                            drawerPage = MxDrawerPage.NONE
                            onToggleOrientation()
                        },
                        onShare = {
                            drawerPage = MxDrawerPage.NONE
                            onShareCurrent()
                        },
                        onShowMediaInfo = {
                            drawerPage = MxDrawerPage.NONE
                            showMoreMenuDialog = true
                        },
                        onLockScreen = {
                            drawerPage = MxDrawerPage.NONE
                            isLocked = true
                        }
                    )
                }

                MxDrawerPage.DISPLAY_SETTINGS -> {
                    MxDisplaySettingsDrawerContent(
                        settings = settings,
                        currentBrightness = brightness,
                        onBrightnessChange = {
                            brightness = it
                            onBrightnessChange(it)
                        },
                        onUpdateSettings = onUpdateSettings,
                        onBack = { drawerPage = MxDrawerPage.MAIN_GRID }
                    )
                }

                MxDrawerPage.EQUALIZER -> {
                    MxEqualizerDrawerContent(
                        selectedPreset = uiState.eqPresetIndex,
                        onSelectPreset = { idx ->
                            engine.setEqualizerPreset(idx)
                            flashCenterToast("EQ: ${EQ_PRESET_NAMES[idx]}")
                        },
                        onBack = { drawerPage = MxDrawerPage.MAIN_GRID }
                    )
                }

                MxDrawerPage.SLEEP_TIMER -> {
                    MxSleepTimerDrawerContent(
                        remainingMinutes = sleepTimerRemainingSec?.let { (it + 59) / 60 },
                        stopAtEndOfVideo = sleepAtEndOfVideo,
                        onSelectMinutes = { mins ->
                            sleepAtEndOfVideo = false
                            sleepTimerRemainingSec = mins?.times(60)
                            flashCenterToast(if (mins != null) "Tidur dalam $mins menit" else "Pewaktu Tidur Mati")
                            drawerPage = MxDrawerPage.NONE
                        },
                        onToggleEndOfVideo = {
                            sleepTimerRemainingSec = null
                            sleepAtEndOfVideo = !sleepAtEndOfVideo
                            flashCenterToast(if (sleepAtEndOfVideo) "Berhenti di Akhir Video" else "Pewaktu Tidur Mati")
                            drawerPage = MxDrawerPage.NONE
                        },
                        onBack = { drawerPage = MxDrawerPage.MAIN_GRID }
                    )
                }

                MxDrawerPage.BOOKMARKS -> {
                    MxBookmarksDrawerContent(
                        bookmarks = bookmarks,
                        currentPositionLabel = formatTime(uiState.positionMs),
                        onAddBookmark = {
                            val pos = uiState.positionMs
                            val label = "Bookmark ${bookmarks.size + 1} • ${formatTime(pos)}"
                            bookmarks = bookmarks + VideoBookmark(UUID.randomUUID().toString(), pos, label)
                            flashCenterToast("Bookmark disimpan (${formatTime(pos)})")
                        },
                        onJumpBookmark = { pos ->
                            engine.seekTo(pos)
                            drawerPage = MxDrawerPage.NONE
                            flashCenterToast("Lompat ke ${formatTime(pos)}")
                        },
                        onDeleteBookmark = { id ->
                            bookmarks = bookmarks.filterNot { it.id == id }
                        },
                        onBack = { drawerPage = MxDrawerPage.MAIN_GRID }
                    )
                }

                MxDrawerPage.PLAYLIST -> {
                    MxPlaylistDrawerContent(
                        titles = playlistTitles,
                        currentIndex = currentPlaylistIndex,
                        onSelectIndex = { idx ->
                            drawerPage = MxDrawerPage.NONE
                            onSelectPlaylistIndex(idx)
                        },
                        onBack = { drawerPage = MxDrawerPage.MAIN_GRID }
                    )
                }

                MxDrawerPage.NONE -> Unit
            }
        }

        // 5B. KARTU "EPISODE / VIDEO BERIKUTNYA" DENGAN HITUNG MUNDUR 5-10 DETIK (ALA NETFLIX/JELLYFIN)
        val remainingMs = (uiState.durationMs - uiState.positionMs).coerceAtLeast(0L)
        val nextTitle = playlistTitles.getOrNull(currentPlaylistIndex + 1).orEmpty()
        val showUpNextCard = hasNext &&
            !sleepAtEndOfVideo &&
            !isLocked &&
            drawerPage == MxDrawerPage.NONE &&
            activeSegment == null &&
            uiState.durationMs > 20_000L &&
            remainingMs in 1L..10_000L &&
            cancelledUpNextKey != uiState.media?.mediaKey &&
            nextTitle.isNotBlank()

        AnimatedVisibility(
            visible = showUpNextCard,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = if (showOsd) 118.dp else 24.dp)
        ) {
            val secLeft = ((remainingMs + 999L) / 1000L).coerceIn(1L, 10L)
            Surface(
                color = Color(0xE6141418),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0x55FFFFFF)),
                modifier = Modifier.width(248.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "BERIKUTNYA DALAM $secLeft DTK",
                        color = PxColors.DirectPlayGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = nextTitle,
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onNext() },
                            color = Color.White,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Box(modifier = Modifier.padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
                                Text("Putar Sekarang", color = Color.Black, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { cancelledUpNextKey = uiState.media?.mediaKey },
                            color = Color(0xFF28282E),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), contentAlignment = Alignment.Center) {
                                Text("Batal", color = Color(0xFFD4D4D4), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // 5. ERROR OVERLAY DIAGNOSTIK (TIDAK PERNAH LAYAR HITAM BISU LAGI!)
        val playbackError = uiState.errorMessage
        if (playbackError != null && !isSwitchingStream) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xD9000000))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = Color(0xFF141414),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, Color(0xFF2E2E2E)),
                    modifier = Modifier.fillMaxWidth(0.86f)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Gagal Memutar Media",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = playbackError,
                            color = Color(0xFFA3A3A3),
                            fontSize = 12.sp,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onBack,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF242424),
                                    contentColor = Color.White
                                )
                            ) { Text("Kembali", fontSize = 12.sp) }

                            Button(
                                onClick = {
                                    uiState.media?.let { m -> engine.load(m, uiState.decoderMode) }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color.Black
                                )
                            ) { Text("Coba Lagi", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        }
                        if (isJellyfinMedia) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    onSwitchJellyfinMode(JellyfinStreamMode.TRANSCODE, settings.transcodeMaxBitrateMbps)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PxColors.TranscodeAmber,
                                    contentColor = Color.Black
                                )
                            ) {
                                Text(
                                    text = "Putar dengan Transcode (${settings.transcodeMaxBitrateMbps} Mbps H.264)",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // DIALOG GANTI MODE STREAM JELLYFIN LANGSUNG DI PLAYER (Direct Play vs Transcode)
    if (showJellyfinStreamDialog) {
        val currentBadge = uiState.media?.playbackBadge.orEmpty()
        MxOverlayDialog(title = "Mode Streaming Jellyfin", onDismiss = { showJellyfinStreamDialog = false }) {
            val isDirect = !currentBadge.contains("TRANSCODE", true)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        showJellyfinStreamDialog = false
                        onSwitchJellyfinMode(JellyfinStreamMode.DIRECT_PLAY, 60)
                    }
                    .padding(vertical = 11.dp, horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Direct Play (Tanpa Transcode)", color = if (isDirect) PxColors.DirectPlayGreen else Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("Kualitas asli berkas server • 0% beban CPU server", color = Color(0xFF8A8A8A), fontSize = 11.sp)
                }
                if (isDirect) Text("✓", color = PxColors.DirectPlayGreen, fontWeight = FontWeight.Bold)
            }

            JellyfinApiClient.transcodePresets.forEach { preset ->
                HorizontalDivider(color = Color(0xFF222222))
                val active = currentBadge == "TRANSCODE ${preset.mbps}M"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showJellyfinStreamDialog = false
                            onSwitchJellyfinMode(JellyfinStreamMode.TRANSCODE, preset.mbps)
                        }
                        .padding(vertical = 11.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Transcode • ${preset.label}", color = if (active) PxColors.TranscodeAmber else Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        Text("Encode ulang HLS H.264/AAC dari server Jellyfin", color = Color(0xFF8A8A8A), fontSize = 11.sp)
                    }
                    if (active) Text("✓", color = PxColors.TranscodeAmber, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showDecoderDialog) {
        MxOverlayDialog(title = "Pilih Dekoder", onDismiss = { showDecoderDialog = false }) {
            listOf(
                Triple(DecoderMode.HW_PLUS, "Dekoder HW+", "Akselerasi hardware + fallback ekstensi"),
                Triple(DecoderMode.HW, "Dekoder HW", "Murni decoder hardware sistem"),
                Triple(DecoderMode.SW, "Dekoder SW", "Prioritas decoder software")
            ).forEachIndexed { idx, (mode, label, sub) ->
                if (idx > 0) HorizontalDivider(color = Color(0xFF222222))
                val active = uiState.decoderMode == mode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            engine.switchDecoderMode(mode)
                            showDecoderDialog = false
                            centerToastText = label.uppercase()
                        }
                        .padding(vertical = 11.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(label, color = if (active) PxColors.DirectPlayGreen else Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(sub, color = Color(0xFF8A8A8A), fontSize = 11.sp)
                    }
                    if (active) Text("✓", color = PxColors.DirectPlayGreen, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showAudioDialog) {
        MxOverlayDialog(title = "Audio & Sinkronisasi", onDismiss = { showAudioDialog = false }) {
            if (uiState.audioTracks.isEmpty()) {
                Text("Hanya trek audio utama yang tersedia.", color = Color(0xFFA3A3A3), fontSize = 12.5.sp)
            } else {
                uiState.audioTracks.forEachIndexed { idx, t ->
                    if (idx > 0) HorizontalDivider(color = Color(0xFF222222))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                engine.selectAudioTrack(t.id)
                                showAudioDialog = false
                            }
                            .padding(vertical = 12.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(t.label, color = if (t.isSelected) PxColors.DirectPlayGreen else Color.White, fontSize = 13.5.sp)
                        if (t.isSelected) Text("✓", color = PxColors.DirectPlayGreen, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = Color(0xFF222222))
            Spacer(modifier = Modifier.height(10.dp))

            val delaySign = if (uiState.audioDelayMs > 0) "+" else ""
            Text(
                text = "Sinkronisasi Audio (TWS / Bluetooth): ${delaySign}${uiState.audioDelayMs} ms",
                color = Color(0xFFA3A3A3),
                fontSize = 11.5.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(-100 to "-100", -50 to "-50", 0 to "0ms", 50 to "+50", 100 to "+100").forEach { (delta, lbl) ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                val next = if (delta == 0) 0 else (uiState.audioDelayMs + delta).coerceIn(-1000, 1000)
                                engine.setAudioDelayMs(next)
                                flashCenterToast("Audio Delay: ${if (next > 0) "+" else ""}${next}ms")
                            },
                        color = if (delta == 0 && uiState.audioDelayMs == 0) Color.White else Color(0xFF222222),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lbl,
                                color = if (delta == 0 && uiState.audioDelayMs == 0) Color.Black else Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSubtitleDialog) {
        MxOverlayDialog(title = "Trek Subtitle", onDismiss = { showSubtitleDialog = false }) {
            val anySubSelected = uiState.subtitleTracks.any { it.isSelected }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        engine.selectSubtitleTrack(null)
                        showSubtitleDialog = false
                    }
                    .padding(vertical = 12.dp, horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Matikan Subtitle", color = if (!anySubSelected) PxColors.DirectPlayGreen else Color.White, fontSize = 13.5.sp)
                if (!anySubSelected) Text("✓", color = PxColors.DirectPlayGreen, fontWeight = FontWeight.Bold)
            }
            uiState.subtitleTracks.forEach { t ->
                HorizontalDivider(color = Color(0xFF222222))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            engine.selectSubtitleTrack(t.id)
                            showSubtitleDialog = false
                        }
                        .padding(vertical = 12.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(t.label, color = if (t.isSelected) PxColors.DirectPlayGreen else Color.White, fontSize = 13.5.sp)
                    if (t.isSelected) Text("✓", color = PxColors.DirectPlayGreen, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = Color(0xFF222222))
            Spacer(modifier = Modifier.height(10.dp))

            // Muat Subtitle Eksternal (.srt / .vtt / .ass) dari HP
            Button(
                onClick = {
                    showSubtitleDialog = false
                    onPickExternalSubtitle()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color.Black
                )
            ) {
                Text("Muat Subtitle dari HP (.srt / .vtt / .ass)", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }

            // Sinkronisasi Delay Subtitle (±0.1s / ±0.5s) untuk subtitle eksternal
            if (hasExternalSubtitle) {
                Spacer(modifier = Modifier.height(10.dp))
                val delaySecStr = "%+.1f dtk".format(Locale.US, externalSubDelayMs / 1000f)
                Text("Sinkronisasi Delay Subtitle: $delaySecStr", color = Color(0xFFA3A3A3), fontSize = 11.5.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(-500L to "-0.5s", -100L to "-0.1s", 0L to "0s", 100L to "+0.1s", 500L to "+0.5s").forEach { (delta, lbl) ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    if (delta == 0L) onResetSubtitleDelay() else onAdjustSubtitleDelay(delta)
                                },
                            color = Color(0xFF222222),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(lbl, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    // DIALOG PERBESARAN VIDEO PERSIS MX PLAYER (14.jpeg: Pas ke Layar / Rentangkan / Potong / 100% / Kustom)
    if (showZoomDialog) {
        MxOverlayDialog(title = "Perbesaran Video", onDismiss = { showZoomDialog = false }) {
            val zoomOpts = listOf(
                AspectRatioMode.FIT to "Pas ke Layar",
                AspectRatioMode.STRETCH to "Rentangkan",
                AspectRatioMode.CROP to "Potong",
                AspectRatioMode.ORIGINAL_100 to "100%",
                AspectRatioMode.CUSTOM to "Kustom (${(zoomScale * 100).toInt()}%)"
            )
            zoomOpts.forEachIndexed { idx, (mode, label) ->
                if (idx > 0) HorizontalDivider(color = Color(0xFF222222))
                val active = uiState.aspectMode == mode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            engine.setAspectMode(mode)
                            if (mode != AspectRatioMode.CUSTOM) {
                                zoomScale = 1f
                                panOffset = Offset.Zero
                                showZoomDialog = false
                                flashCenterToast(label.uppercase())
                            } else if (zoomScale == 1f) {
                                zoomScale = 1.15f
                            }
                        }
                        .padding(vertical = 12.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .border(1.8.dp, if (active) Color.White else Color(0xFF666666), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (active) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                        }
                    }
                    Text(
                        text = label,
                        color = if (active) Color.White else Color(0xFFD4D4D4),
                        fontSize = 14.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
            if (uiState.aspectMode == AspectRatioMode.CUSTOM) {
                Spacer(modifier = Modifier.height(6.dp))
                Slider(
                    value = zoomScale,
                    onValueChange = { zoomScale = it.coerceIn(0.5f, 2.5f) },
                    valueRange = 0.5f..2.5f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color(0x44FFFFFF)
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = Color(0xFF222222))
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Rasio Aspek (Atasi Video Kotak / HandBrake)",
                color = Color(0xFFA3A3A3),
                fontSize = 11.5.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ForcedAspectRatio.entries.forEach { ratioOpt ->
                    val active = uiState.forcedAspectRatio == ratioOpt
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                engine.setForcedAspectRatio(ratioOpt)
                                flashCenterToast("Rasio: ${ratioOpt.label}")
                            },
                        color = if (active) Color.White else Color(0xFF222222),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = ratioOpt.label,
                            color = if (active) Color.Black else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }

    // DIALOG KUSTOMISASI QUICK-BAR (Pilih & Urutkan 5 Ikon Ringkas)
    if (showQuickBarCustomizeDialog) {
        val allQuickTools = listOf(
            "EQ" to "Ekualiser",
            "SPEED" to "Kecepatan (1X)",
            "SCREENSHOT" to "Screenshot",
            "BG_PLAY" to "Putar Latar",
            "ROTATE" to "Rotasi Layar",
            "SLEEP" to "Pewaktu Tidur",
            "PIP" to "Picture-in-Picture",
            "AB_LOOP" to "Ulangi A-B",
            "NIGHT" to "Mode Malam",
            "MUTE" to "Bisu",
            "SKIP_85" to "Lewati +85 dtk"
        )
        val currentPinned = settings.quickBarItems.ifEmpty { DEFAULT_QUICK_BAR_ITEMS }
        MxOverlayDialog(
            title = "Atur 5 Ikon Quick-Bar",
            onDismiss = { showQuickBarCustomizeDialog = false }
        ) {
            Text(
                text = "Aktifkan hingga 5 ikon favorit & atur urutannya untuk bilah ringkas.",
                color = Color(0xFFA3A3A3),
                fontSize = 11.5.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            // Pinned items with reorder arrows
            currentPinned.forEachIndexed { idx, id ->
                val label = allQuickTools.firstOrNull { it.first == id }?.second ?: id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${idx + 1}. $label", color = PxColors.DirectPlayGreen, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = {
                                if (idx > 0) {
                                    val m = currentPinned.toMutableList()
                                    val tmp = m[idx - 1]
                                    m[idx - 1] = m[idx]
                                    m[idx] = tmp
                                    onUpdateSettings(settings.copy(quickBarItems = m))
                                }
                            },
                            enabled = idx > 0,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, "Naik", tint = if (idx > 0) Color.White else Color(0x44FFFFFF), modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = {
                                if (idx < currentPinned.lastIndex) {
                                    val m = currentPinned.toMutableList()
                                    val tmp = m[idx + 1]
                                    m[idx + 1] = m[idx]
                                    m[idx] = tmp
                                    onUpdateSettings(settings.copy(quickBarItems = m))
                                }
                            },
                            enabled = idx < currentPinned.lastIndex,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, "Turun", tint = if (idx < currentPinned.lastIndex) Color.White else Color(0x44FFFFFF), modifier = Modifier.size(16.dp))
                        }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    if (currentPinned.size > 1) {
                                        onUpdateSettings(settings.copy(quickBarItems = currentPinned.filterNot { it == id }))
                                    }
                                },
                            color = Color(0xFF282828),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text("Hapus", color = Color(0xFFEF4444), fontSize = 10.5.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }
            }

            val unpinned = allQuickTools.filterNot { it.first in currentPinned }
            if (unpinned.isNotEmpty() && currentPinned.size < 5) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = Color(0xFF222222))
                Spacer(modifier = Modifier.height(8.dp))
                Text("Tambah Ikon (${5 - currentPinned.size} slot tersisa):", color = Color(0xFFA3A3A3), fontSize = 11.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    unpinned.forEach { (id, label) ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onUpdateSettings(settings.copy(quickBarItems = (currentPinned + id).take(5)))
                                },
                            color = Color(0xFF222222),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("+ $label", color = Color.White, fontSize = 11.5.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }
            }
        }
    }

    // DIALOG KECEPATAN PEMUTARAN (Hold tombol 1X)
    if (showSpeedDialog) {
        MxOverlayDialog(title = "Kecepatan Pemutaran", onDismiss = { showSpeedDialog = false }) {
            Text("Kecepatan Video Saat Ini (${uiState.playbackSpeed}x)", color = Color(0xFFA3A3A3), fontSize = 11.5.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f, 4.0f).forEach { sp ->
                    val active = uiState.playbackSpeed == sp
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                engine.setSpeed(sp)
                                flashCenterToast("Kecepatan ${sp}x")
                            },
                        color = if (active) Color.White else Color(0xFF1F1F1F),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${sp}x",
                            color = if (active) Color.Black else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = Color(0xFF222222))
            Spacer(modifier = Modifier.height(10.dp))
            Text("Kecepatan Tekan-Tahan Layar (${settings.longPressSpeed}x)", color = Color(0xFFA3A3A3), fontSize = 11.5.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1.5f, 2.0f, 2.5f, 3.0f).forEach { sp ->
                    val active = settings.longPressSpeed == sp
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onUpdateSettings(settings.copy(longPressSpeed = sp)) },
                        color = if (active) PxColors.DirectPlayGreen else Color(0xFF1F1F1F),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${sp}x",
                            color = if (active) Color.Black else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }

    if (showMoreMenuDialog) {
        MxOverlayDialog(title = "Opsi Pemutaran", onDismiss = { showMoreMenuDialog = false }) {
            Text("Kecepatan Pemutaran", color = Color(0xFF8A8A8A), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f).forEach { sp ->
                    val active = uiState.playbackSpeed == sp
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                engine.setSpeed(sp)
                                showMoreMenuDialog = false
                            },
                        color = if (active) Color.White else Color(0xFF1F1F1F),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${sp}x",
                            color = if (active) Color.Black else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = Color(0xFF222222))
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Info, null, tint = Color(0xFF8A8A8A), modifier = Modifier.size(16.dp))
                val resInfo = if (uiState.videoWidth > 0) "${uiState.videoWidth}×${uiState.videoHeight}" else "Auto"
                Text(
                    text = "Resolusi: $resInfo • Dekoder: ${uiState.decoderMode.name.replace("_", "+")} • Boost: ${uiState.volumeBoostPercent}%",
                    color = Color(0xFFA3A3A3),
                    fontSize = 11.5.sp
                )
            }
        }
    }
}

/**
 * Seekbar tipis & presisi ala MX Player (3dp track + 12dp circular thumb, responsif tap & drag).
 */
@Composable
private fun MxSlimSeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeekTo: (Long) -> Unit,
    onScrubStart: () -> Unit = {},
    onScrubChange: (Long, Float) -> Unit = { _, _ -> },
    onScrubEnd: (Long) -> Unit = onSeekTo,
    modifier: Modifier = Modifier
) {
    val safeDur = durationMs.coerceAtLeast(1L)
    val fraction = (positionMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
    var lastDragMs by remember { mutableLongStateOf(positionMs) }
    Box(
        modifier = modifier
            .pointerInput(safeDur) {
                detectTapGestures { offset ->
                    val ratio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeekTo((ratio * safeDur).toLong())
                }
            }
            .pointerInput(safeDur) {
                detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
                        val ratio = (startOffset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        lastDragMs = (ratio * safeDur).toLong()
                        onScrubStart()
                        onScrubChange(lastDragMs, ratio)
                    },
                    onDragEnd = { onScrubEnd(lastDragMs) },
                    onDragCancel = { onScrubEnd(lastDragMs) }
                ) { change, _ ->
                    change.consume()
                    val ratio = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    lastDragMs = (ratio * safeDur).toLong()
                    onScrubChange(lastDragMs, ratio)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val padX = 6.dp.toPx()
            val trackW = (size.width - padX * 2f).coerceAtLeast(1f)
            val thumbX = padX + trackW * fraction
            val strokeW = 3.dp.toPx()

            // Track background
            drawLine(
                color = Color(0x55FFFFFF),
                start = Offset(padX, cy),
                end = Offset(padX + trackW, cy),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
            // Active progress
            drawLine(
                color = Color.White,
                start = Offset(padX, cy),
                end = Offset(thumbX, cy),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
            // Crisp circular thumb
            drawCircle(
                color = Color.White,
                radius = 6.dp.toPx(),
                center = Offset(thumbX, cy)
            )
        }
    }
}

@Composable
private fun MxIconOnlyTool(
    icon: ImageVector,
    activeColor: Color? = null,
    showRedDot: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = activeColor ?: Color.White,
            modifier = Modifier.size(22.dp)
        )
        if (showRedDot) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .align(Alignment.TopEnd)
                    .padding(top = 1.dp, end = 1.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFEF4444))
            )
        }
    }
}

@kotlin.OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MxSpeedTextTool(
    speed: Float,
    showLabel: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val labelVal = if (speed == speed.toInt().toFloat()) "${speed.toInt()}X" else "${speed}X"
    val tint = if (speed != 1.0f) PxColors.DirectPlayGreen else Color.White
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.height(26.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = labelVal,
                color = tint,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "Kecepatan",
                color = Color(0xE6FFFFFF),
                fontSize = 10.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun MxExpandedToolItem(
    icon: ImageVector,
    label: String,
    activeColor: Color? = null,
    showRedDot: Boolean = false,
    onClick: () -> Unit
) {
    val tint = activeColor ?: Color.White
    Column(
        modifier = Modifier
            .width(56.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
            if (showRedDot) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444))
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = if (activeColor != null) activeColor else Color(0xE6FFFFFF),
            fontSize = 10.sp,
            lineHeight = 12.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            maxLines = 2
        )
    }
}

@Composable
private fun MxGestureSideBar(
    icon: ImageVector,
    title: String,
    valueText: String,
    fraction: Float,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.width(176.dp),
        color = Color(0xB80D0D10),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color(0x38FFFFFF))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, null, tint = accentColor, modifier = Modifier.size(18.dp))
                Text("$title  $valueText", color = accentColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFF2E2E2E))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceIn(0.02f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(accentColor)
                )
            }
        }
    }
}

@Composable
private fun MxOverlayDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color(0xFF141414),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Color(0xFF262626))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(modifier = Modifier.height(12.dp))
                content()
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF222222),
                        contentColor = Color.White
                    )
                ) { Text("Tutup", fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}
