package com.pratamax.pxplayer.ui

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pratamax.pxplayer.BuildConfig
import com.pratamax.pxplayer.core.jellyfin.JellyfinPlaybackPolicy
import com.pratamax.pxplayer.core.sources.LocalMediaRepository
import com.pratamax.pxplayer.core.sources.LocalVideoItem
import com.pratamax.pxplayer.core.sources.VideoThumbnailCache
import com.pratamax.pxplayer.core.storage.DecoderMode
import com.pratamax.pxplayer.core.storage.JellyfinPolicyMode
import com.pratamax.pxplayer.core.storage.PxPlayerStore
import com.pratamax.pxplayer.core.storage.WatchHistoryEntry
import com.pratamax.pxplayer.core.updater.GitHubUpdater
import com.pratamax.pxplayer.core.updater.ReleaseInfo
import com.pratamax.pxplayer.ui.components.FloatingUpdateBanner
import com.pratamax.pxplayer.ui.components.PxPlayerLogoBox
import com.pratamax.pxplayer.ui.components.PxSplashScreen
import com.pratamax.pxplayer.ui.theme.PxColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PxPlayerApp(
    store: PxPlayerStore,
    localRepo: LocalMediaRepository,
    updater: GitHubUpdater,
    refreshNonce: Int,
    onRequestPermission: () -> Unit,
    onPlayMedia: (title: String, uri: Uri, mediaKey: String, sourceType: String, startPosMs: Long) -> Unit
) {
    val scope = rememberCoroutineScope()
    var showSplash by remember { mutableStateOf(true) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Beranda, 1: Lokal, 2: Jellyfin, 3: Setelan
    var snapshot by remember { mutableStateOf(store.load()) }
    var localVideos by remember { mutableStateOf<List<LocalVideoItem>>(emptyList()) }
    var showUrlDialog by remember { mutableStateOf(false) }
    var directUrlInput by remember { mutableStateOf("") }

    // State In-App Updater
    var availableRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    var updateBannerDismissed by remember { mutableStateOf(false) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var updateStatusMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        delay(550L)
        showSplash = false
        updater.checkLatestRelease().onSuccess { rel ->
            if (rel.isNewerThanCurrent && rel.apkDownloadUrl != null) {
                availableRelease = rel
            }
        }
    }

    LaunchedEffect(refreshNonce) {
        snapshot = store.load()
        localVideos = localRepo.scanVideos()
    }

    if (showSplash) {
        PxSplashScreen()
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PxColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Header identik DNA PX-Clone + tombol cepat Stream URL
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PxPlayerLogoBox(boxWidth = 40.dp, boxHeight = 44.dp, cornerRadius = 10.dp, compact = true)
                Column {
                    Text(
                        text = "PX-PLAYER",
                        color = PxColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = "${localVideos.size} Video · ${snapshot.settings.decoderMode.name.replace("_", "+")}",
                        color = PxColors.TextMuted,
                        fontSize = 11.sp
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(PxColors.Surface)
                        .border(1.dp, PxColors.Border, RoundedCornerShape(12.dp))
                        .clickable { showUrlDialog = true }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = "Stream URL",
                            tint = PxColors.TextPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text("URL", color = PxColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Notifikasi Update In-App Floating Banner
        val rel = availableRelease
        if (rel != null && !updateBannerDismissed) {
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                FloatingUpdateBanner(
                    release = rel,
                    isDownloading = isDownloadingUpdate,
                    downloadProgress = downloadProgress,
                    onUpdateClick = {
                        val url = rel.apkDownloadUrl ?: return@FloatingUpdateBanner
                        scope.launch {
                            isDownloadingUpdate = true
                            updater.downloadApk(url) { p -> downloadProgress = p }
                                .onSuccess { file ->
                                    isDownloadingUpdate = false
                                    updater.launchApkInstaller(file)
                                }
                                .onFailure { err ->
                                    isDownloadingUpdate = false
                                    updateStatusMessage = err.message
                                }
                        }
                    },
                    onDismiss = { updateBannerDismissed = true }
                )
            }
        }

        // Konten Tab Aktif
        Box(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                0 -> HomeHubTab(
                    history = snapshot.history,
                    localVideos = localVideos,
                    policyMode = snapshot.settings.jellyfinPolicy,
                    onOpenLocal = { selectedTab = 1 },
                    onOpenJellyfin = { selectedTab = 2 },
                    onRequestPermission = onRequestPermission,
                    onPlayVideo = { v ->
                        val prevPos = snapshot.history.firstOrNull { it.mediaKey == v.mediaKey }?.positionMs ?: 0L
                        onPlayMedia(v.title, v.uri, v.mediaKey, "LOCAL", prevPos)
                    },
                    onResumeHistory = { item ->
                        onPlayMedia(item.title, Uri.parse(item.uri), item.mediaKey, item.sourceType, item.positionMs)
                    }
                )
                1 -> LocalVideosTab(
                    videos = localVideos,
                    historyMap = snapshot.history.associateBy { it.mediaKey },
                    onRefresh = { scope.launch { localVideos = localRepo.scanVideos() } },
                    onRequestPermission = onRequestPermission,
                    onPlayVideo = { v ->
                        val prevPos = snapshot.history.firstOrNull { it.mediaKey == v.mediaKey }?.positionMs ?: 0L
                        onPlayMedia(v.title, v.uri, v.mediaKey, "LOCAL", prevPos)
                    }
                )
                2 -> JellyfinPolicyTab(
                    currentPolicy = snapshot.settings.jellyfinPolicy,
                    bitrateMbps = snapshot.settings.transcodeMaxBitrateMbps,
                    onSelectPolicy = { mode ->
                        snapshot = store.updateSettings { it.copy(jellyfinPolicy = mode) }
                    },
                    onSelectBitrate = { mbps ->
                        snapshot = store.updateSettings { it.copy(transcodeMaxBitrateMbps = mbps) }
                    }
                )
                else -> SettingsTab(
                    currentDecoder = snapshot.settings.decoderMode,
                    updateStatusMessage = updateStatusMessage,
                    onSelectDecoder = { mode ->
                        snapshot = store.updateSettings { it.copy(decoderMode = mode) }
                    },
                    onCheckUpdate = {
                        scope.launch {
                            updateStatusMessage = "Memeriksa rilis terbaru di GitHub..."
                            updater.checkLatestRelease()
                                .onSuccess { info ->
                                    if (info.isNewerThanCurrent && info.apkDownloadUrl != null) {
                                        availableRelease = info
                                        updateBannerDismissed = false
                                        updateStatusMessage = "Versi baru ${info.tagName} tersedia!"
                                    } else {
                                        updateStatusMessage = "Sudah versi terbaru (v${BuildConfig.VERSION_NAME})."
                                    }
                                }
                                .onFailure { err ->
                                    updateStatusMessage = err.message ?: "Gagal memeriksa pembaruan."
                                }
                        }
                    }
                )
            }
        }

        // Bottom Navigation Bar dengan Material Icons asli
        HorizontalDivider(color = PxColors.Border, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PxColors.NavBarBg)
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavTabItem(Icons.Rounded.Home, "Beranda", selectedTab == 0) { selectedTab = 0 }
            NavTabItem(Icons.Rounded.VideoLibrary, "Lokal", selectedTab == 1) { selectedTab = 1 }
            NavTabItem(Icons.Rounded.Dns, "Jellyfin", selectedTab == 2) { selectedTab = 2 }
            NavTabItem(Icons.Rounded.Settings, "Setelan", selectedTab == 3) { selectedTab = 3 }
        }
    }

    // Dialog Putar Direct URL (rapi, tidak mengotori layar utama)
    if (showUrlDialog) {
        AlertDialog(
            onDismissRequest = { showUrlDialog = false },
            containerColor = PxColors.Surface,
            title = { Text("Putar Stream URL", color = PxColors.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Masukkan tautan video langsung (HTTP/HTTPS, HLS .m3u8, DASH .mpd).",
                        color = PxColors.TextSecondary,
                        fontSize = 12.sp
                    )
                    OutlinedTextField(
                        value = directUrlInput,
                        onValueChange = { directUrlInput = it },
                        placeholder = { Text("https://.../video.m3u8", color = PxColors.TextMuted, fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val clean = directUrlInput.trim()
                        if (clean.startsWith("http://") || clean.startsWith("https://")) {
                            showUrlDialog = false
                            val name = clean.substringAfterLast('/').substringBefore('?').ifBlank { "Stream URL" }
                            onPlayMedia(name, Uri.parse(clean), "url:${clean.hashCode()}", "URL", 0L)
                        }
                    }
                ) {
                    Text("Putar", color = PxColors.DirectPlayGreen, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUrlDialog = false }) {
                    Text("Batal", color = PxColors.TextMuted)
                }
            }
        )
    }
}

@Composable
private fun NavTabItem(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) PxColors.TextPrimary else PxColors.TextMuted,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = if (active) PxColors.TextPrimary else PxColors.TextMuted,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun VideoThumbnailBox(
    uri: Uri,
    cacheKey: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bitmap by remember(cacheKey) { mutableStateOf<Bitmap?>(VideoThumbnailCache.getCached(cacheKey)) }

    LaunchedEffect(cacheKey) {
        if (bitmap == null) {
            bitmap = VideoThumbnailCache.loadThumbnail(context, uri, cacheKey)
        }
    }

    Box(
        modifier = modifier.background(Color(0xFF17171B)),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Movie,
                contentDescription = null,
                tint = Color(0xFF3A3A40),
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun HomeHubTab(
    history: List<WatchHistoryEntry>,
    localVideos: List<LocalVideoItem>,
    policyMode: JellyfinPolicyMode,
    onOpenLocal: () -> Unit,
    onOpenJellyfin: () -> Unit,
    onRequestPermission: () -> Unit,
    onPlayVideo: (LocalVideoItem) -> Unit,
    onResumeHistory: (WatchHistoryEntry) -> Unit
) {
    val heroHistory = history.firstOrNull()
    val heroLocal = if (heroHistory == null) localVideos.firstOrNull() else null
    val folderCount = remember(localVideos) { localVideos.map { it.folderName }.distinct().size }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section Hero Card: Lanjutkan Menonton (dengan Thumbnail Asli 16:9!)
        item {
            Text(
                text = if (heroHistory != null) "Lanjutkan Menonton" else "Siap Diputar",
                color = PxColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))

            when {
                heroHistory != null -> {
                    val progress = if (heroHistory.durationMs > 0L) {
                        (heroHistory.positionMs.toFloat() / heroHistory.durationMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    HeroMediaCard(
                        title = heroHistory.title,
                        subtitle = "${heroHistory.sourceType} · ${heroHistory.lastEngine} · ${formatDuration(heroHistory.positionMs)} / ${formatDuration(heroHistory.durationMs)}",
                        badgeLeft = if (heroHistory.sourceType == "JELLYFIN") "DIRECT PLAY" else heroHistory.sourceType,
                        badgeRight = heroHistory.lastEngine,
                        uri = Uri.parse(heroHistory.uri),
                        cacheKey = heroHistory.mediaKey,
                        progress = progress,
                        onClick = { onResumeHistory(heroHistory) }
                    )
                }
                heroLocal != null -> {
                    HeroMediaCard(
                        title = heroLocal.title,
                        subtitle = "${heroLocal.folderName} · ${heroLocal.resolutionLabel} · ${heroLocal.durationLabel} · ${heroLocal.sizeLabel}",
                        badgeLeft = "LOKAL",
                        badgeRight = heroLocal.resolutionLabel,
                        uri = heroLocal.uri,
                        cacheKey = heroLocal.mediaKey,
                        progress = 0f,
                        onClick = { onPlayVideo(heroLocal) }
                    )
                }
                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(PxColors.Surface)
                            .border(1.dp, PxColors.Border, RoundedCornerShape(16.dp))
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.VideoLibrary, null, tint = PxColors.TextMuted, modifier = Modifier.size(34.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Belum ada video terdeteksi", color = PxColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Berikan izin penyimpanan video atau putar lewat tombol URL di pojok kanan atas.", color = PxColors.TextSecondary, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(PxColors.Primary)
                                .clickable(onClick = onRequestPermission)
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text("Izinkan Akses Video", color = PxColors.OnPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Section Pustaka & Sumber
        item {
            Text("Pustaka & Sumber", color = PxColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val jfSub = when (policyMode) {
                    JellyfinPolicyMode.DIRECT_PLAY_ONLY -> "Direct Play Only"
                    JellyfinPolicyMode.SMART_AUTO -> "Smart Auto"
                    JellyfinPolicyMode.FORCE_TRANSCODE -> "Force Transcode"
                }
                val jfColor = if (policyMode == JellyfinPolicyMode.FORCE_TRANSCODE) PxColors.TranscodeAmber else PxColors.DirectPlayGreen
                SourceTileCard(
                    icon = Icons.Rounded.Dns,
                    title = "Jellyfin Native",
                    accentText = jfSub,
                    accentColor = jfColor,
                    detail = "Direct ↔ Transcode",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenJellyfin
                )
                SourceTileCard(
                    icon = Icons.Rounded.Folder,
                    title = "Video Lokal",
                    accentText = "$folderCount Folder",
                    accentColor = PxColors.TextSecondary,
                    detail = "${localVideos.size} Video Siap",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenLocal
                )
            }
        }

        // Section Video Terbaru (dengan thumbnail 16:9 asli!)
        if (localVideos.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Video Terbaru", color = PxColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Lihat Semua",
                        color = PxColors.DirectPlayGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable(onClick = onOpenLocal)
                    )
                }
            }
            val historyMap = history.associateBy { it.mediaKey }
            items(localVideos.take(8), key = { it.mediaKey }) { v ->
                val saved = historyMap[v.mediaKey]
                val progress = if (saved != null && v.durationMs > 0L) {
                    (saved.positionMs.toFloat() / v.durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f
                VideoListRowCard(video = v, progress = progress, onClick = { onPlayVideo(v) })
            }
        }
    }
}

@Composable
private fun HeroMediaCard(
    title: String,
    subtitle: String,
    badgeLeft: String,
    badgeRight: String,
    uri: Uri,
    cacheKey: String,
    progress: Float,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(PxColors.Surface)
            .border(1.dp, PxColors.Border, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) {
            VideoThumbnailBox(uri = uri, cacheKey = cacheKey, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0x55000000), Color(0x11000000), Color(0xCC000000))
                        )
                    )
            )
            // Badge kiri atas
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(PxColors.DirectPlayGreen.copy(alpha = 0.2f))
                    .border(1.dp, PxColors.DirectPlayGreen, RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(badgeLeft, color = PxColors.DirectPlayGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            // Badge kanan atas
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xB3000000))
                    .border(1.dp, Color(0xFF404040), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(badgeRight, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            }
            // Tombol Play putih tengah
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(30.dp))
            }
            // Progress bar tipis di dasar thumbnail
            if (progress > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color(0xFF333333))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(3.dp)
                            .background(Color.White)
                    )
                }
            }
        }
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, color = PxColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(3.dp))
            Text(subtitle, color = PxColors.TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SourceTileCard(
    icon: ImageVector,
    title: String,
    accentText: String,
    accentColor: Color,
    detail: String,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(PxColors.Surface)
            .border(1.dp, PxColors.Border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Icon(icon, null, tint = PxColors.TextPrimary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.height(10.dp))
        Text(title, color = PxColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(2.dp))
        Text(accentText, color = accentColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(4.dp))
        Text(detail, color = PxColors.TextMuted, fontSize = 11.sp)
    }
}

@Composable
private fun VideoListRowCard(
    video: LocalVideoItem,
    progress: Float,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(PxColors.Surface)
            .border(1.dp, PxColors.Border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .width(116.dp)
                .height(66.dp)
                .clip(RoundedCornerShape(8.dp))
        ) {
            VideoThumbnailBox(uri = video.uri, cacheKey = video.mediaKey, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xCC000000))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(video.durationLabel, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
            if (progress > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color(0xFF333333))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(3.dp)
                            .background(Color.White)
                    )
                }
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = video.title,
                color = PxColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(PxColors.SurfaceElevated)
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(video.resolutionLabel, color = PxColors.TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "${video.folderName} · ${video.sizeLabel}",
                    color = PxColors.TextMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun VideoGridCard(
    video: LocalVideoItem,
    progress: Float,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(PxColors.Surface)
            .border(1.dp, PxColors.Border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
        ) {
            VideoThumbnailBox(uri = video.uri, cacheKey = video.mediaKey, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xB3000000))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(video.resolutionLabel, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xCC000000))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(video.durationLabel, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
            if (progress > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color(0xFF333333))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(3.dp)
                            .background(Color.White)
                    )
                }
            }
        }
        Column(modifier = Modifier.padding(10.dp)) {
            Text(video.title, color = PxColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(2.dp))
            Text("${video.folderName} · ${video.sizeLabel}", color = PxColors.TextMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun LocalVideosTab(
    videos: List<LocalVideoItem>,
    historyMap: Map<String, WatchHistoryEntry>,
    onRefresh: () -> Unit,
    onRequestPermission: () -> Unit,
    onPlayVideo: (LocalVideoItem) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFolder by remember { mutableStateOf("Semua") }
    var isGridView by remember { mutableStateOf(false) }

    val folders = remember(videos) {
        listOf("Semua") + videos.map { it.folderName }.distinct().sorted()
    }

    val filtered = remember(videos, searchQuery, selectedFolder) {
        videos.filter { v ->
            val matchFolder = selectedFolder == "Semua" || v.folderName == selectedFolder
            val matchQuery = searchQuery.isBlank() || v.title.contains(searchQuery, ignoreCase = true)
            matchFolder && matchQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        // Search Bar + Toggle List/Grid + Refresh
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PxColors.Surface)
                    .border(1.dp, PxColors.Border, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, null, tint = PxColors.TextMuted, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text("Cari video lokal...", color = PxColors.TextMuted, fontSize = 13.sp)
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = PxColors.TextPrimary, fontSize = 13.sp),
                        cursorBrush = SolidColor(Color.White),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        Icons.Rounded.Close,
                        null,
                        tint = PxColors.TextMuted,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { searchQuery = "" }
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PxColors.Surface)
                    .border(1.dp, PxColors.Border, RoundedCornerShape(12.dp))
                    .clickable { isGridView = !isGridView },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isGridView) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                    contentDescription = "Mode tampilan",
                    tint = PxColors.TextPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PxColors.Surface)
                    .border(1.dp, PxColors.Border, RoundedCornerShape(12.dp))
                    .clickable(onClick = onRefresh),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Refresh, "Segarkan", tint = PxColors.TextPrimary, modifier = Modifier.size(19.dp))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Filter Folder Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            folders.forEach { folder ->
                val active = selectedFolder == folder
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (active) PxColors.Primary else PxColors.Surface)
                        .border(1.dp, if (active) PxColors.Primary else PxColors.Border, RoundedCornerShape(16.dp))
                        .clickable { selectedFolder = folder }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = folder,
                        color = if (active) PxColors.OnPrimary else PxColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Tidak ada video ditemukan", color = PxColors.TextSecondary, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(PxColors.Surface)
                            .border(1.dp, PxColors.Border, RoundedCornerShape(10.dp))
                            .clickable(onClick = onRequestPermission)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text("Cek Izin Penyimpanan", color = PxColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        } else if (isGridView) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.mediaKey }) { v ->
                    val saved = historyMap[v.mediaKey]
                    val progress = if (saved != null && v.durationMs > 0L) {
                        (saved.positionMs.toFloat() / v.durationMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    VideoGridCard(video = v, progress = progress, onClick = { onPlayVideo(v) })
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.mediaKey }) { v ->
                    val saved = historyMap[v.mediaKey]
                    val progress = if (saved != null && v.durationMs > 0L) {
                        (saved.positionMs.toFloat() / v.durationMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    VideoListRowCard(video = v, progress = progress, onClick = { onPlayVideo(v) })
                }
            }
        }
    }
}

@Composable
private fun JellyfinPolicyTab(
    currentPolicy: JellyfinPolicyMode,
    bitrateMbps: Int,
    onSelectPolicy: (JellyfinPolicyMode) -> Unit,
    onSelectBitrate: (Int) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 20.dp)
    ) {
        item {
            Text("Jellyfin Native", color = PxColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Atur kebijakan Direct Play vs Transcode kamu. Login server, Quick Connect, dan browser library hadir penuh di v0.2.0.",
                color = PxColors.TextSecondary,
                fontSize = 12.sp
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    Triple(JellyfinPolicyMode.DIRECT_PLAY_ONLY, "Direct Play Only (Tanpa Transcode)", PxColors.DirectPlayGreen),
                    Triple(JellyfinPolicyMode.SMART_AUTO, "Smart Auto (Direct → Remux → Transcode)", PxColors.TextPrimary),
                    Triple(JellyfinPolicyMode.FORCE_TRANSCODE, "Force Transcode (Hemat Kuota)", PxColors.TranscodeAmber)
                ).forEach { (mode, label, color) ->
                    val selected = currentPolicy == mode
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) color.copy(alpha = 0.14f) else PxColors.Surface)
                            .border(1.dp, if (selected) color else PxColors.Border, RoundedCornerShape(12.dp))
                            .clickable { onSelectPolicy(mode) }
                            .padding(14.dp)
                    ) {
                        Text(
                            text = if (selected) "●  $label" else "○  $label",
                            color = if (selected) color else PxColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
        item {
            Text("Batas Bitrate Transcode", color = PxColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(2, 4, 8, 15, 40).forEach { mbps ->
                    val active = bitrateMbps == mbps
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) PxColors.Primary else PxColors.Surface)
                            .border(1.dp, if (active) PxColors.Primary else PxColors.Border, RoundedCornerShape(10.dp))
                            .clickable { onSelectBitrate(mbps) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            "${mbps}M",
                            color = if (active) PxColors.OnPrimary else PxColors.TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsTab(
    currentDecoder: DecoderMode,
    updateStatusMessage: String?,
    onSelectDecoder: (DecoderMode) -> Unit,
    onCheckUpdate: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 20.dp)
    ) {
        item {
            Text("Pengaturan Sistem", color = PxColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(PxColors.Surface)
                    .border(1.dp, PxColors.Border, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Text("Decoder Default (MX-Style)", color = PxColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Pilih mode dekoder awal saat membuka video.", color = PxColors.TextSecondary, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DecoderMode.entries.forEach { mode ->
                        val active = currentDecoder == mode
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) PxColors.Primary else PxColors.Background)
                                .border(1.dp, if (active) PxColors.Primary else PxColors.Border, RoundedCornerShape(10.dp))
                                .clickable { onSelectDecoder(mode) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = mode.name.replace("_", "+"),
                                color = if (active) PxColors.OnPrimary else PxColors.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(PxColors.Surface)
                    .border(1.dp, PxColors.Border, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.SystemUpdate, null, tint = PxColors.DirectPlayGreen, modifier = Modifier.size(20.dp))
                    Text("Pembaruan Aplikasi", color = PxColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("Versi terpasang: v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})", color = PxColors.TextSecondary, fontSize = 12.sp)
                if (updateStatusMessage != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(updateStatusMessage, color = PxColors.DirectPlayGreen, fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(PxColors.Primary)
                        .clickable(onClick = onCheckUpdate)
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Text("Periksa Pembaruan", color = PxColors.OnPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}
