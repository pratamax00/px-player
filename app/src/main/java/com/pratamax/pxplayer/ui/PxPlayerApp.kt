package com.pratamax.pxplayer.ui

import android.net.Uri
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pratamax.pxplayer.BuildConfig
import com.pratamax.pxplayer.core.jellyfin.JellyfinPlaybackPolicy
import com.pratamax.pxplayer.core.sources.LocalMediaRepository
import com.pratamax.pxplayer.core.sources.LocalVideoItem
import com.pratamax.pxplayer.core.storage.DecoderMode
import com.pratamax.pxplayer.core.storage.JellyfinPolicyMode
import com.pratamax.pxplayer.core.storage.PxPlayerStore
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
    onPlayMedia: (title: String, uri: Uri, mediaKey: String, sourceType: String, startPosMs: Long) -> Unit
) {
    val scope = rememberCoroutineScope()
    var showSplash by remember { mutableStateOf(true) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Beranda, 1: Lokal, 2: Jellyfin, 3: Setelan
    var snapshot by remember { mutableStateOf(store.load()) }
    var localVideos by remember { mutableStateOf<List<LocalVideoItem>>(emptyList()) }
    var directUrlInput by remember { mutableStateOf("") }

    // State In-App Updater (otomatis cek GitHub Releases saat startup)
    var availableRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    var updateBannerDismissed by remember { mutableStateOf(false) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var updateStatusMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        delay(650L)
        showSplash = false
        localVideos = localRepo.scanVideos()
        updater.checkLatestRelease().onSuccess { rel ->
            if (rel.isNewerThanCurrent && rel.apkDownloadUrl != null) {
                availableRelease = rel
            }
        }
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
        // Header identik PX-Clone (Logo Geometris PX + PLAYER + Judul PX-PLAYER)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PxPlayerLogoBox(boxWidth = 40.dp, boxHeight = 44.dp, cornerRadius = 10.dp, compact = true)
                Text(
                    text = "PX-PLAYER",
                    color = PxColors.TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }
            val policyDecision = JellyfinPlaybackPolicy.resolve(
                snapshot.settings.jellyfinPolicy,
                snapshot.settings.transcodeMaxBitrateMbps
            )
            val badgeColor = if (snapshot.settings.jellyfinPolicy == JellyfinPolicyMode.FORCE_TRANSCODE) {
                PxColors.TranscodeAmber
            } else {
                PxColors.DirectPlayGreen
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(PxColors.Surface)
                    .border(1.dp, PxColors.Border, RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "● ${policyDecision.badgeLabel}",
                    color = badgeColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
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
                    localCount = localVideos.size,
                    directUrlInput = directUrlInput,
                    onDirectUrlChange = { directUrlInput = it },
                    onPlayDirectUrl = {
                        val clean = directUrlInput.trim()
                        if (clean.startsWith("http://") || clean.startsWith("https://")) {
                            onPlayMedia(clean.substringAfterLast('/').ifBlank { "Stream URL" }, Uri.parse(clean), "url:${clean.hashCode()}", "URL", 0L)
                        }
                    },
                    onOpenLocal = { selectedTab = 1 },
                    onOpenJellyfin = { selectedTab = 2 },
                    onResumeHistory = { item ->
                        onPlayMedia(item.title, Uri.parse(item.uri), item.mediaKey, item.sourceType, item.positionMs)
                    }
                )
                1 -> LocalVideosTab(
                    videos = localVideos,
                    onRefresh = { scope.launch { localVideos = localRepo.scanVideos() } },
                    onPlayVideo = { v ->
                        val prevPos = snapshot.history.firstOrNull { it.mediaKey == v.mediaKey }?.positionMs ?: 0L
                        onPlayMedia(v.title, v.uri, v.mediaKey, "LOCAL", prevPos)
                    }
                )
                2 -> JellyfinPolicyTab(
                    currentPolicy = snapshot.settings.jellyfinPolicy,
                    onSelectPolicy = { mode ->
                        snapshot = store.updateSettings { it.copy(jellyfinPolicy = mode) }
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

        // Bottom Navigation Bar AMOLED
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PxColors.NavBarBg)
                .border(1.dp, PxColors.Border)
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            listOf("Beranda", "Lokal", "Jellyfin", "Setelan").forEachIndexed { idx, label ->
                val active = selectedTab == idx
                Text(
                    text = if (active) "● $label" else label,
                    color = if (active) PxColors.TextPrimary else PxColors.TextMuted,
                    fontSize = 12.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier
                        .clickable { selectedTab = idx }
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeHubTab(
    history: List<com.pratamax.pxplayer.core.storage.WatchHistoryEntry>,
    localCount: Int,
    directUrlInput: String,
    onDirectUrlChange: (String) -> Unit,
    onPlayDirectUrl: () -> Unit,
    onOpenLocal: () -> Unit,
    onOpenJellyfin: () -> Unit,
    onResumeHistory: (com.pratamax.pxplayer.core.storage.WatchHistoryEntry) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Putar Direct URL (HTTP / HLS / DASH)", color = PxColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = directUrlInput,
                    onValueChange = onDirectUrlChange,
                    placeholder = { Text("https://.../stream.m3u8", color = PxColors.TextMuted, fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(PxColors.Primary)
                        .clickable(onClick = onPlayDirectUrl)
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Text("Putar", color = PxColors.OnPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SourceCard("Jellyfin Native", "Direct Play / Transcode", PxColors.DirectPlayGreen, Modifier.weight(1f), onOpenJellyfin)
                SourceCard("Video Lokal", "$localCount Video Terdeteksi", PxColors.TextSecondary, Modifier.weight(1f), onOpenLocal)
            }
        }

        item {
            Text("Baru Diputar", color = PxColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }

        if (history.isEmpty()) {
            item {
                Text("Belum ada riwayat pemutaran. Pilih video dari tab Lokal atau masukkan URL di atas.", color = PxColors.TextMuted, fontSize = 12.sp)
            }
        } else {
            items(history) { item ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(PxColors.Surface)
                        .border(1.dp, PxColors.Border, RoundedCornerShape(12.dp))
                        .clickable { onResumeHistory(item) }
                        .padding(14.dp)
                ) {
                    Text(item.title, color = PxColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("${item.sourceType} · ${item.lastEngine}", color = PxColors.TextSecondary, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun SourceCard(title: String, sub: String, subColor: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(PxColors.Surface)
            .border(1.dp, PxColors.Border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Text(title, color = PxColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(6.dp))
        Text(sub, color = subColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun LocalVideosTab(
    videos: List<LocalVideoItem>,
    onRefresh: () -> Unit,
    onPlayVideo: (LocalVideoItem) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Video Lokal (${videos.size})", color = PxColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("Segarkan", color = PxColors.DirectPlayGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onRefresh))
            }
        }
        items(videos) { v ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(PxColors.Surface)
                    .border(1.dp, PxColors.Border, RoundedCornerShape(12.dp))
                    .clickable { onPlayVideo(v) }
                    .padding(14.dp)
            ) {
                Text(v.title, color = PxColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(4.dp))
                Text("${v.folderName} · ${v.resolutionLabel}", color = PxColors.TextSecondary, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun JellyfinPolicyTab(
    currentPolicy: JellyfinPolicyMode,
    onSelectPolicy: (JellyfinPolicyMode) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Kebijakan Pemutaran Jellyfin", color = PxColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text("Login server & browser library penuh hadir di Fase 2 (v0.2.0). Atur kebijakan Direct Play / Transcode default kamu di sini:", color = PxColors.TextSecondary, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(4.dp))
        listOf(
            Triple(JellyfinPolicyMode.DIRECT_PLAY_ONLY, "Direct Play Only (Tanpa Transcode)", PxColors.DirectPlayGreen),
            Triple(JellyfinPolicyMode.SMART_AUTO, "Smart Auto (Direct → Remux → Transcode)", PxColors.TextPrimary),
            Triple(JellyfinPolicyMode.FORCE_TRANSCODE, "Force Transcode (Pilih Bitrate)", PxColors.TranscodeAmber)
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

@Composable
private fun SettingsTab(
    currentDecoder: DecoderMode,
    updateStatusMessage: String?,
    onSelectDecoder: (DecoderMode) -> Unit,
    onCheckUpdate: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Pengaturan Sistem", color = PxColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text("Decoder & Engine Default (MX-Style)", color = PxColors.TextSecondary, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DecoderMode.entries.forEach { mode ->
                val active = currentDecoder == mode
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) PxColors.Primary else PxColors.Surface)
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

        Spacer(modifier = Modifier.height(8.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(PxColors.Surface)
                .border(1.dp, PxColors.Border, RoundedCornerShape(14.dp))
                .padding(14.dp)
        ) {
            Text("Pembaruan Aplikasi (GitHub Releases)", color = PxColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Versi terpasang: v${BuildConfig.VERSION_NAME}", color = PxColors.TextSecondary, fontSize = 12.sp)
            if (updateStatusMessage != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(updateStatusMessage, color = PxColors.DirectPlayGreen, fontSize = 12.sp)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(PxColors.Primary)
                    .clickable(onClick = onCheckUpdate)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text("Periksa Pembaruan", color = PxColors.OnPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
