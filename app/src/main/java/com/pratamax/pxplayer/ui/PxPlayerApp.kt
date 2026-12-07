package com.pratamax.pxplayer.ui

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.pratamax.pxplayer.BuildConfig
import com.pratamax.pxplayer.core.sources.LocalMediaRepository
import com.pratamax.pxplayer.core.sources.LocalVideoFolder
import com.pratamax.pxplayer.core.sources.LocalVideoItem
import com.pratamax.pxplayer.core.sources.VideoThumbnailCache
import com.pratamax.pxplayer.core.storage.DecoderMode
import com.pratamax.pxplayer.core.storage.JellyfinPolicyMode
import com.pratamax.pxplayer.core.storage.PxPlayerStore
import com.pratamax.pxplayer.core.storage.SortOrderMode
import com.pratamax.pxplayer.core.storage.WatchHistoryEntry
import com.pratamax.pxplayer.core.updater.GitHubUpdater
import com.pratamax.pxplayer.core.updater.ReleaseInfo
import com.pratamax.pxplayer.ui.components.CircleIconAction
import com.pratamax.pxplayer.ui.components.FloatingUpdateBanner
import com.pratamax.pxplayer.ui.components.PxSplashScreen
import com.pratamax.pxplayer.ui.components.SectionLabel
import com.pratamax.pxplayer.ui.components.SegmentedTabItem
import com.pratamax.pxplayer.ui.screens.SettingsScreen
import com.pratamax.pxplayer.ui.theme.PxColors
import com.pratamax.pxplayer.ui.theme.PxPlayerTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class PlayRequest(
    val title: String,
    val uri: Uri,
    val mediaKey: String,
    val sourceType: String,
    val startPosMs: Long,
    val overrideDecoder: DecoderMode? = null,
    val forceBackgroundPlay: Boolean = false,
    val playlistUris: List<String> = emptyList(),
    val playlistTitles: List<String> = emptyList(),
    val playlistKeys: List<String> = emptyList(),
    val playlistIndex: Int = 0
)

@Composable
fun PxPlayerApp(
    store: PxPlayerStore,
    localRepo: LocalMediaRepository,
    updater: GitHubUpdater,
    refreshNonce: Int,
    externalFeedback: String?,
    onConsumeFeedback: () -> Unit,
    onRequestPermission: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onPlayMedia: (PlayRequest) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var snapshot by remember { mutableStateOf(store.load()) }
    var showSplash by remember { mutableStateOf(true) }
    var isScanning by remember { mutableStateOf(true) }
    var localVideos by remember { mutableStateOf<List<LocalVideoItem>>(emptyList()) }

    // Rute utama: "BROWSER" atau "SETTINGS" (persis pola PX-Clone)
    var currentRoute by remember { mutableStateOf("BROWSER") }
    // Sub-tab di dalam Browser: 0 = Folder (MX default), 1 = Semua Video, 2 = Jaringan
    var browserSegment by remember {
        mutableIntStateOf(if (snapshot.settings.defaultHomeView == "ALL_VIDEOS") 1 else 0)
    }
    var openedFolderName by remember { mutableStateOf<String?>(null) }

    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isGridView by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }
    var showStreamDialog by remember { mutableStateOf(false) }
    var selectedVideoForMenu by remember { mutableStateOf<LocalVideoItem?>(null) }
    var selectedVideoForProps by remember { mutableStateOf<LocalVideoItem?>(null) }

    // In-App Updater state
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var availableRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    var updateBannerDismissed by remember { mutableStateOf(false) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var updateStatusMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(externalFeedback) {
        if (externalFeedback != null) {
            Toast.makeText(context, externalFeedback, Toast.LENGTH_SHORT).show()
            onConsumeFeedback()
        }
    }

    LaunchedEffect(Unit) {
        delay(500L)
        showSplash = false
        updater.checkLatestRelease().onSuccess { rel ->
            if (rel.isNewerThanCurrent && rel.apkDownloadUrl != null) {
                availableRelease = rel
            }
        }
    }

    LaunchedEffect(refreshNonce) {
        snapshot = store.load()
        isScanning = true
        localVideos = localRepo.scanVideos()
        isScanning = false
    }

    // BackHandler bertingkat ala MX Player
    BackHandler(enabled = currentRoute == "SETTINGS" || openedFolderName != null || showSearchBar) {
        when {
            currentRoute == "SETTINGS" -> currentRoute = "BROWSER"
            showSearchBar -> {
                showSearchBar = false
                searchQuery = ""
            }
            openedFolderName != null -> openedFolderName = null
        }
    }

    PxPlayerTheme(themeMode = snapshot.settings.themeMode) {
        if (showSplash) {
            PxSplashScreen()
            return@PxPlayerTheme
        }

        if (currentRoute == "SETTINGS") {
            SettingsScreen(
                settings = snapshot.settings,
                historyCount = snapshot.history.size + snapshot.recentStreams.size,
                isCheckingUpdate = isCheckingUpdate,
                updateStatusMessage = updateStatusMessage,
                onUpdateSettings = { newSettings ->
                    snapshot = store.updateSettings { newSettings }
                },
                onResetSettings = {
                    snapshot = store.resetSettings()
                    Toast.makeText(context, "Setelan dikembalikan ke default", Toast.LENGTH_SHORT).show()
                },
                onClearHistory = {
                    snapshot = store.clearHistory()
                    Toast.makeText(context, "Riwayat tontonan dibersihkan", Toast.LENGTH_SHORT).show()
                },
                onExportBackup = onExportBackup,
                onImportBackup = onImportBackup,
                onCheckUpdate = {
                    scope.launch {
                        isCheckingUpdate = true
                        updateStatusMessage = "Memeriksa rilis terbaru di GitHub..."
                        updater.checkLatestRelease()
                            .onSuccess { info ->
                                isCheckingUpdate = false
                                if (info.isNewerThanCurrent && info.apkDownloadUrl != null) {
                                    availableRelease = info
                                    updateBannerDismissed = false
                                    updateStatusMessage = "Versi baru ${info.tagName} tersedia!"
                                    currentRoute = "BROWSER"
                                } else {
                                    updateStatusMessage = "Sudah versi terbaru (v${BuildConfig.VERSION_NAME})"
                                }
                            }
                            .onFailure { err ->
                                isCheckingUpdate = false
                                updateStatusMessage = err.message ?: "Gagal memeriksa pembaruan"
                            }
                    }
                },
                onBack = { currentRoute = "BROWSER" }
            )
            return@PxPlayerTheme
        }

        val historyMap = remember(snapshot.history) { snapshot.history.associateBy { it.mediaKey } }

        val sortedVideos = remember(localVideos, snapshot.settings.sortOrder, searchQuery) {
            val filtered = if (searchQuery.isBlank()) localVideos else {
                localVideos.filter {
                    it.title.contains(searchQuery, ignoreCase = true) ||
                        it.folderName.contains(searchQuery, ignoreCase = true)
                }
            }
            when (snapshot.settings.sortOrder) {
                SortOrderMode.DATE_DESC -> filtered.sortedByDescending { it.dateModifiedSec }
                SortOrderMode.NAME_ASC -> filtered.sortedBy { it.cleanTitle.lowercase() }
                SortOrderMode.SIZE_DESC -> filtered.sortedByDescending { it.sizeBytes }
                SortOrderMode.DURATION_DESC -> filtered.sortedByDescending { it.durationMs }
            }
        }

        val folders = remember(sortedVideos) {
            sortedVideos
                .groupBy { it.folderName }
                .map { (name, items) ->
                    LocalVideoFolder(
                        name = name,
                        pathHint = items.firstOrNull()?.relativePath ?: name,
                        videos = items
                    )
                }
                .sortedByDescending { it.latestModifiedSec }
        }

        val activeFolder = remember(openedFolderName, folders) {
            openedFolderName?.let { target -> folders.firstOrNull { it.name == target } }
        }

        fun playVideoFromList(video: LocalVideoItem, listContext: List<LocalVideoItem>, fromStart: Boolean = false, overrideDec: DecoderMode? = null, bgOnly: Boolean = false) {
            val savedPos = if (fromStart || !snapshot.settings.autoResume) 0L else {
                val prev = historyMap[video.mediaKey]
                if (prev != null && video.durationMs > 0L && prev.positionMs < (video.durationMs * 95 / 100)) {
                    prev.positionMs
                } else 0L
            }
            val idx = listContext.indexOfFirst { it.mediaKey == video.mediaKey }.coerceAtLeast(0)
            onPlayMedia(
                PlayRequest(
                    title = video.cleanTitle,
                    uri = video.uri,
                    mediaKey = video.mediaKey,
                    sourceType = "LOCAL",
                    startPosMs = savedPos,
                    overrideDecoder = overrideDec,
                    forceBackgroundPlay = bgOnly,
                    playlistUris = listContext.map { it.uri.toString() },
                    playlistTitles = listContext.map { it.cleanTitle },
                    playlistKeys = listContext.map { it.mediaKey },
                    playlistIndex = idx
                )
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PxColors.Background)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // TOP BAR (gaya PX-Clone + MX Player Breadcrumb Folder)
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (activeFolder != null) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircleIconAction(
                                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                    tint = PxColors.TextPrimary
                                ) { openedFolderName = null }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = activeFolder.name,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PxColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${activeFolder.videos.size} video • ${activeFolder.totalSizeLabel}",
                                        fontSize = 11.5.sp,
                                        color = PxColors.TextSecondary
                                    )
                                }
                            }
                        } else {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "PX-PLAYER",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PxColors.TextPrimary
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(if (localVideos.isNotEmpty()) PxColors.DirectPlayGreen else PxColors.TextMuted)
                                    )
                                    Text(
                                        text = "${folders.size} folder • ${localVideos.size} video • ${snapshot.settings.decoderMode.name.replace("_", "+")}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = PxColors.TextSecondary
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircleIconAction(
                                icon = Icons.Rounded.Search,
                                tint = if (showSearchBar) PxColors.DirectPlayGreen else PxColors.TextPrimary
                            ) {
                                showSearchBar = !showSearchBar
                                if (!showSearchBar) searchQuery = ""
                            }
                            CircleIconAction(
                                icon = Icons.AutoMirrored.Rounded.Sort,
                                tint = PxColors.TextPrimary
                            ) { showSortDialog = true }
                            if (activeFolder != null || browserSegment == 1) {
                                CircleIconAction(
                                    icon = if (isGridView) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                                    tint = PxColors.TextPrimary
                                ) { isGridView = !isGridView }
                            } else {
                                CircleIconAction(
                                    icon = Icons.Rounded.Refresh,
                                    tint = PxColors.TextPrimary
                                ) {
                                    scope.launch {
                                        isScanning = true
                                        localVideos = localRepo.scanVideos()
                                        isScanning = false
                                    }
                                }
                            }
                        }
                    }

                    // IN-FLOW FLOATING UPDATE BANNER (100% Identik PX-Clone)
                    AnimatedVisibility(
                        visible = availableRelease != null && !updateBannerDismissed,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        availableRelease?.let { rel ->
                            Column {
                                Spacer(modifier = Modifier.height(12.dp))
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
                                                    Toast.makeText(context, err.message ?: "Gagal mengunduh APK", Toast.LENGTH_SHORT).show()
                                                }
                                        }
                                    },
                                    onDismiss = { updateBannerDismissed = true }
                                )
                            }
                        }
                    }

                    // Collapsible Search Bar ala PX-Clone
                    AnimatedVisibility(
                        visible = showSearchBar,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                placeholder = { Text("Cari folder atau judul video...", color = PxColors.TextMuted) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Search, contentDescription = null, tint = PxColors.TextMuted)
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = null, tint = PxColors.TextMuted)
                                        }
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = PxColors.Surface,
                                    unfocusedContainerColor = PxColors.Surface,
                                    focusedBorderColor = PxColors.Primary,
                                    unfocusedBorderColor = PxColors.Border,
                                    focusedTextColor = PxColors.TextPrimary,
                                    unfocusedTextColor = PxColors.TextPrimary
                                )
                            )
                        }
                    }

                    // Segmented Switcher (hanya di root, sembunyi saat sedang masuk ke dalam 1 folder)
                    if (activeFolder == null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = PxColors.Surface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PxColors.Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                SegmentedTabItem(
                                    label = "Folder (${folders.size})",
                                    selected = browserSegment == 0,
                                    modifier = Modifier.weight(1f)
                                ) { browserSegment = 0 }
                                SegmentedTabItem(
                                    label = "Semua Video (${sortedVideos.size})",
                                    selected = browserSegment == 1,
                                    modifier = Modifier.weight(1f)
                                ) { browserSegment = 1 }
                                SegmentedTabItem(
                                    label = "Jaringan",
                                    selected = browserSegment == 2,
                                    modifier = Modifier.weight(1f)
                                ) { browserSegment = 2 }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                }

                // MAIN CONTENT AREA
                Box(modifier = Modifier.weight(1f)) {
                    when {
                        activeFolder != null -> {
                            MxVideoCollectionView(
                                videos = activeFolder.videos,
                                historyMap = historyMap,
                                isGridView = isGridView,
                                onRequestPermission = onRequestPermission,
                                onVideoClick = { v -> playVideoFromList(v, activeFolder.videos) },
                                onVideoMenuClick = { v -> selectedVideoForMenu = v }
                            )
                        }
                        browserSegment == 0 -> {
                            MxFolderListView(
                                folders = folders,
                                historyMap = historyMap,
                                isScanning = isScanning,
                                onRequestPermission = onRequestPermission,
                                onOpenFolder = { folder -> openedFolderName = folder.name }
                            )
                        }
                        browserSegment == 1 -> {
                            MxVideoCollectionView(
                                videos = sortedVideos,
                                historyMap = historyMap,
                                isGridView = isGridView,
                                onRequestPermission = onRequestPermission,
                                onVideoClick = { v -> playVideoFromList(v, sortedVideos) },
                                onVideoMenuClick = { v -> selectedVideoForMenu = v }
                            )
                        }
                        else -> {
                            MxNetworkAndJellyfinView(
                                recentStreams = snapshot.recentStreams,
                                jellyfinUrl = snapshot.settings.jellyfinServerUrl,
                                jellyfinPolicy = snapshot.settings.jellyfinPolicy,
                                bitrateMbps = snapshot.settings.transcodeMaxBitrateMbps,
                                onOpenStreamDialog = { showStreamDialog = true },
                                onPlayStreamUrl = { url ->
                                    snapshot = store.addRecentStream(url)
                                    val name = url.substringAfterLast('/').substringBefore('?').ifBlank { "Stream Jaringan" }
                                    onPlayMedia(
                                        PlayRequest(
                                            title = name,
                                            uri = Uri.parse(url),
                                            mediaKey = "url:${url.hashCode()}",
                                            sourceType = "STREAM",
                                            startPosMs = 0L
                                        )
                                    )
                                },
                                onSaveJellyfinUrl = { newUrl ->
                                    snapshot = store.updateSettings { it.copy(jellyfinServerUrl = newUrl) }
                                    Toast.makeText(context, "Server Jellyfin disimpan", Toast.LENGTH_SHORT).show()
                                },
                                onOpenSettings = { currentRoute = "SETTINGS" }
                            )
                        }
                    }

                    // MX PLAYER FLOATING RESUME BUTTON (Pojok Kanan Bawah)
                    val latestHistory = snapshot.history.firstOrNull()
                    if (latestHistory != null && browserSegment != 2) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 16.dp, bottom = 14.dp)
                                .shadow(10.dp, RoundedCornerShape(999.dp))
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    onPlayMedia(
                                        PlayRequest(
                                            title = latestHistory.title,
                                            uri = Uri.parse(latestHistory.uri),
                                            mediaKey = latestHistory.mediaKey,
                                            sourceType = latestHistory.sourceType,
                                            startPosMs = latestHistory.positionMs
                                        )
                                    )
                                },
                            color = PxColors.Primary,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 14.dp, top = 9.dp, bottom = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Lanjutkan",
                                    tint = PxColors.OnPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = latestHistory.title,
                                        color = PxColors.OnPrimary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.width(120.dp)
                                    )
                                    Text(
                                        text = "Lanjut • ${formatShortTime(latestHistory.positionMs)}",
                                        color = PxColors.OnPrimary.copy(alpha = 0.72f),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // BOTTOM BAR ALA PX-CLONE (Pustaka | Tombol Tengah Stream URL | Setelan)
                HorizontalDivider(color = PxColors.Border, thickness = 1.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PxColors.NavBarBg)
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                openedFolderName = null
                                browserSegment = 0
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VideoLibrary,
                            contentDescription = "Pustaka",
                            tint = if (browserSegment != 2) PxColors.TextPrimary else PxColors.TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Pustaka (${localVideos.size})",
                            fontSize = 12.sp,
                            fontWeight = if (browserSegment != 2) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (browserSegment != 2) PxColors.TextPrimary else PxColors.TextMuted
                        )
                    }

                    // Tombol Aksi Tengah Putih Khas PX-Clone (Stream URL Cepat)
                    Surface(
                        modifier = Modifier
                            .size(width = 52.dp, height = 38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showStreamDialog = true },
                        color = PxColors.Primary,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = "Putar Stream URL",
                                tint = PxColors.OnPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { currentRoute = "SETTINGS" }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Setelan",
                            tint = PxColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Setelan",
                            fontSize = 12.sp,
                            color = PxColors.TextSecondary
                        )
                    }
                }
            }
        }

        // DIALOG URUTKAN (MX PLAYER SORT)
        if (showSortDialog) {
            Dialog(onDismissRequest = { showSortDialog = false }) {
                Surface(
                    color = PxColors.Surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, PxColors.Border)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("Urutkan Video", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = PxColors.TextPrimary)
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = PxColors.SurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                val opts = listOf(
                                    SortOrderMode.DATE_DESC to "Terbaru Ditambahkan",
                                    SortOrderMode.NAME_ASC to "Nama Berkas (A – Z)",
                                    SortOrderMode.SIZE_DESC to "Ukuran Terbesar",
                                    SortOrderMode.DURATION_DESC to "Durasi Terpanjang"
                                )
                                opts.forEachIndexed { idx, (mode, label) ->
                                    if (idx > 0) {
                                        HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = PxColors.Divider)
                                    }
                                    val selected = snapshot.settings.sortOrder == mode
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                snapshot = store.updateSettings { it.copy(sortOrder = mode) }
                                                showSortDialog = false
                                            }
                                            .padding(horizontal = 16.dp, vertical = 13.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 13.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) PxColors.DirectPlayGreen else PxColors.TextPrimary
                                        )
                                        if (selected) {
                                            Text("✓", color = PxColors.DirectPlayGreen, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // DIALOG ALIRAN JARINGAN (MX NETWORK STREAM)
        if (showStreamDialog) {
            NetworkStreamDialog(
                onDismiss = { showStreamDialog = false },
                onPlayUrl = { url ->
                    showStreamDialog = false
                    snapshot = store.addRecentStream(url)
                    val name = url.substringAfterLast('/').substringBefore('?').ifBlank { "Stream Jaringan" }
                    onPlayMedia(
                        PlayRequest(
                            title = name,
                            uri = Uri.parse(url),
                            mediaKey = "url:${url.hashCode()}",
                            sourceType = "STREAM",
                            startPosMs = 0L
                        )
                    )
                }
            )
        }

        // DIALOG MENU OPSI VIDEO (⋮) ALA PX-CLONE
        selectedVideoForMenu?.let { video ->
            val currentList = activeFolder?.videos ?: sortedVideos
            val hasHistory = historyMap.containsKey(video.mediaKey)
            Dialog(onDismissRequest = { selectedVideoForMenu = null }) {
                Surface(
                    color = PxColors.Surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, PxColors.Border)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = video.cleanTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = PxColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${video.folderName} • ${video.durationLabel} • ${video.sizeLabel}",
                            fontSize = 11.sp,
                            color = PxColors.TextMuted
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        Surface(
                            color = PxColors.SurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                QuickActionRow("Putar dari Awal") {
                                    selectedVideoForMenu = null
                                    playVideoFromList(video, currentList, fromStart = true)
                                }
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = PxColors.Divider)
                                QuickActionRow("Putar dengan Dekoder HW+") {
                                    selectedVideoForMenu = null
                                    playVideoFromList(video, currentList, overrideDec = DecoderMode.HW_PLUS)
                                }
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = PxColors.Divider)
                                QuickActionRow("Putar dengan Dekoder SW (Software)") {
                                    selectedVideoForMenu = null
                                    playVideoFromList(video, currentList, overrideDec = DecoderMode.SW)
                                }
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = PxColors.Divider)
                                QuickActionRow("Putar Audio di Latar Belakang") {
                                    selectedVideoForMenu = null
                                    playVideoFromList(video, currentList, bgOnly = true)
                                }
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = PxColors.Divider)
                                QuickActionRow("Properti & Detail Berkas") {
                                    selectedVideoForMenu = null
                                    selectedVideoForProps = video
                                }
                                if (hasHistory) {
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = PxColors.Divider)
                                    QuickActionRow("Hapus Posisi Resume", color = PxColors.Destructive) {
                                        snapshot = store.removeHistoryItem(video.mediaKey)
                                        selectedVideoForMenu = null
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // DIALOG PROPERTI BERKAS (MX PLAYER PROPERTIES)
        selectedVideoForProps?.let { video ->
            Dialog(onDismissRequest = { selectedVideoForProps = null }) {
                Surface(
                    color = PxColors.Surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, PxColors.Border)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("Properti Media", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = PxColors.TextPrimary)
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = PxColors.Background,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PxColors.Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                PropLine("Berkas", video.title)
                                PropLine("Folder", video.relativePath)
                                PropLine("Format", video.extensionLabel)
                                PropLine("Resolusi", if (video.width > 0) "${video.width} × ${video.height} (${video.resolutionLabel})" else video.resolutionLabel.ifBlank { "-" })
                                PropLine("Durasi", video.durationLabel)
                                PropLine("Ukuran", "${video.sizeLabel} (${video.sizeBytes} byte)")
                                if (video.dateLabel.isNotBlank()) PropLine("Diubah", video.dateLabel)
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { selectedVideoForProps = null },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PxColors.Primary,
                                contentColor = PxColors.OnPrimary
                            )
                        ) { Text("Tutup", fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        }
    }
}

@Composable
private fun MxFolderListView(
    folders: List<LocalVideoFolder>,
    historyMap: Map<String, WatchHistoryEntry>,
    isScanning: Boolean,
    onRequestPermission: () -> Unit,
    onOpenFolder: (LocalVideoFolder) -> Unit
) {
    if (folders.isEmpty()) {
        EmptyMediaState(isScanning = isScanning, onRequestPermission = onRequestPermission)
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(folders, key = { it.name }) { folder ->
            val previewVideo = folder.videos.firstOrNull()
            val unwatchedNewCount = folder.videos.count { v ->
                v.isRecentlyAdded && !historyMap.containsKey(v.mediaKey)
            }
            val inProgressCount = folder.videos.count { v -> historyMap.containsKey(v.mediaKey) }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onOpenFolder(folder) },
                color = PxColors.Surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, PxColors.Border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // MX Folder Thumbnail Stack Preview
                    Box(
                        modifier = Modifier
                            .width(74.dp)
                            .height(48.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(PxColors.SurfaceElevated)
                            .border(1.dp, PxColors.Border, RoundedCornerShape(9.dp))
                    ) {
                        if (previewVideo != null) {
                            VideoThumbnailBox(
                                uri = previewVideo.uri,
                                cacheKey = previewVideo.mediaKey,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0x44000000))
                        )
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(4.dp)
                                .size(15.dp)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(4.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xD9000000))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = folder.videos.size.toString(),
                                color = Color.White,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = folder.name,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PxColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (unwatchedNewCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(PxColors.DirectPlayGreen.copy(alpha = 0.18f))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "$unwatchedNewCount BARU",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PxColors.DirectPlayGreen
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        val resumeInfo = if (inProgressCount > 0) " • $inProgressCount ditonton" else ""
                        Text(
                            text = "${folder.videos.size} video • ${folder.totalSizeLabel}$resumeInfo",
                            fontSize = 11.5.sp,
                            color = PxColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = PxColors.TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MxVideoCollectionView(
    videos: List<LocalVideoItem>,
    historyMap: Map<String, WatchHistoryEntry>,
    isGridView: Boolean,
    onRequestPermission: () -> Unit,
    onVideoClick: (LocalVideoItem) -> Unit,
    onVideoMenuClick: (LocalVideoItem) -> Unit
) {
    if (videos.isEmpty()) {
        EmptyMediaState(isScanning = false, onRequestPermission = onRequestPermission)
        return
    }

    if (isGridView) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 84.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(videos, key = { it.mediaKey }) { v ->
                val saved = historyMap[v.mediaKey]
                val progress = if (saved != null && v.durationMs > 0L) {
                    (saved.positionMs.toFloat() / v.durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f
                MxVideoGridCard(
                    video = v,
                    progress = progress,
                    isWatchedBefore = saved != null,
                    onClick = { onVideoClick(v) },
                    onMenuClick = { onVideoMenuClick(v) }
                )
            }
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(videos, key = { it.mediaKey }) { v ->
                val saved = historyMap[v.mediaKey]
                val progress = if (saved != null && v.durationMs > 0L) {
                    (saved.positionMs.toFloat() / v.durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f
                MxVideoListRow(
                    video = v,
                    progress = progress,
                    isWatchedBefore = saved != null,
                    onClick = { onVideoClick(v) },
                    onMenuClick = { onVideoMenuClick(v) }
                )
            }
        }
    }
}

@Composable
private fun MxVideoListRow(
    video: LocalVideoItem,
    progress: Float,
    isWatchedBefore: Boolean,
    onClick: () -> Unit,
    onMenuClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .clickable(onClick = onClick),
        color = PxColors.Surface,
        shape = RoundedCornerShape(13.dp),
        border = BorderStroke(1.dp, PxColors.Border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, top = 9.dp, bottom = 9.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail 16:9 MX Style
            Box(
                modifier = Modifier
                    .width(114.dp)
                    .height(64.dp)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                VideoThumbnailBox(uri = video.uri, cacheKey = video.mediaKey, modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xD9000000))
                        .padding(horizontal = 5.dp, vertical = 1.5.dp)
                ) {
                    Text(video.durationLabel, color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                }
                if (progress > 0f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(Color(0x99262626))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(3.dp)
                                .background(PxColors.DirectPlayGreen)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(11.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.cleanTitle,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (progress >= 0.94f) PxColors.TextSecondary else PxColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(5.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (!isWatchedBefore && video.isRecentlyAdded) {
                        MetaBadge("BARU", PxColors.DirectPlayGreen.copy(alpha = 0.18f), PxColors.DirectPlayGreen)
                    } else if (progress in 0.02f..0.94f) {
                        MetaBadge("${(progress * 100).toInt()}%", PxColors.DirectPlayGreen.copy(alpha = 0.18f), PxColors.DirectPlayGreen)
                    }
                    if (video.resolutionLabel.isNotBlank()) {
                        MetaBadge(video.resolutionLabel, PxColors.BadgeIdleBg, PxColors.BadgeIdleFg)
                    }
                    Text(
                        text = "${video.sizeLabel}${if (video.dateLabel.isNotBlank()) " • ${video.dateLabel}" else ""}",
                        fontSize = 10.5.sp,
                        color = PxColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(onClick = onMenuClick, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Opsi",
                    tint = PxColors.TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun MxVideoGridCard(
    video: LocalVideoItem,
    progress: Float,
    isWatchedBefore: Boolean,
    onClick: () -> Unit,
    onMenuClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .clickable(onClick = onClick),
        color = PxColors.Surface,
        shape = RoundedCornerShape(13.dp),
        border = BorderStroke(1.dp, PxColors.Border)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                VideoThumbnailBox(uri = video.uri, cacheKey = video.mediaKey, modifier = Modifier.fillMaxSize())
                if (!isWatchedBefore && video.isRecentlyAdded) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(PxColors.DirectPlayGreen)
                            .padding(horizontal = 5.dp, vertical = 1.5.dp)
                    ) {
                        Text("BARU", color = Color.Black, fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                } else if (video.resolutionLabel.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xBF000000))
                            .padding(horizontal = 5.dp, vertical = 1.5.dp)
                    ) {
                        Text(video.resolutionLabel, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xD9000000))
                        .padding(horizontal = 5.dp, vertical = 1.5.dp)
                ) {
                    Text(video.durationLabel, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                if (progress > 0f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(Color(0x99262626))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(3.dp)
                                .background(PxColors.DirectPlayGreen)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.cleanTitle,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PxColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${video.folderName} • ${video.sizeLabel}",
                        fontSize = 10.sp,
                        color = PxColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onMenuClick, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.MoreVert, null, tint = PxColors.TextMuted, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun MxNetworkAndJellyfinView(
    recentStreams: List<String>,
    jellyfinUrl: String,
    jellyfinPolicy: JellyfinPolicyMode,
    bitrateMbps: Int,
    onOpenStreamDialog: () -> Unit,
    onPlayStreamUrl: (String) -> Unit,
    onSaveJellyfinUrl: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    var jfInput by remember(jellyfinUrl) { mutableStateOf(jellyfinUrl) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = PxColors.Surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, PxColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Link, null, tint = PxColors.Primary, modifier = Modifier.size(20.dp))
                        Text("Aliran Jaringan (Network Stream)", style = MaterialTheme.typography.titleMedium, color = PxColors.TextPrimary)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Putar langsung tautan video HTTP/HTTPS, HLS (.m3u8), DASH (.mpd), atau MKV/MP4 jarak jauh seperti MX Player.",
                        fontSize = 11.5.sp,
                        color = PxColors.TextMuted
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onOpenStreamDialog,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PxColors.Primary,
                            contentColor = PxColors.OnPrimary
                        )
                    ) {
                        Text("Masukkan URL Stream", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item {
            Surface(
                color = PxColors.Surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, PxColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Dns, null, tint = PxColors.DirectPlayGreen, modifier = Modifier.size(20.dp))
                            Text("Server Jellyfin", style = MaterialTheme.typography.titleMedium, color = PxColors.TextPrimary)
                        }
                        val policyBadge = when (jellyfinPolicy) {
                            JellyfinPolicyMode.DIRECT_PLAY_ONLY -> "DIRECT PLAY"
                            JellyfinPolicyMode.SMART_AUTO -> "SMART AUTO"
                            JellyfinPolicyMode.FORCE_TRANSCODE -> "TRANSCODE ${bitrateMbps}M"
                        }
                        val badgeColor = if (jellyfinPolicy == JellyfinPolicyMode.FORCE_TRANSCODE) PxColors.TranscodeAmber else PxColors.DirectPlayGreen
                        MetaBadge(policyBadge, badgeColor.copy(alpha = 0.18f), badgeColor)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Simpan alamat server Jellyfin dan ubah kebijakan Direct Play / Transcode kapan saja.",
                        fontSize = 11.5.sp,
                        color = PxColors.TextMuted
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = jfInput,
                        onValueChange = { jfInput = it },
                        placeholder = { Text("http://192.168.1.10:8096", color = PxColors.TextMuted, fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(11.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = PxColors.Background,
                            unfocusedContainerColor = PxColors.Background,
                            focusedBorderColor = PxColors.Primary,
                            unfocusedBorderColor = PxColors.Border,
                            focusedTextColor = PxColors.TextPrimary,
                            unfocusedTextColor = PxColors.TextPrimary
                        )
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onSaveJellyfinUrl(jfInput.trim()) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PxColors.SurfaceElevated,
                                contentColor = PxColors.TextPrimary
                            )
                        ) { Text("Simpan Server", fontSize = 12.sp) }
                        Button(
                            onClick = onOpenSettings,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PxColors.SurfaceElevated,
                                contentColor = PxColors.TextPrimary
                            )
                        ) { Text("Atur Transcode", fontSize = 12.sp) }
                    }
                }
            }
        }

        if (recentStreams.isNotEmpty()) {
            item { SectionLabel("Riwayat Stream URL") }
            items(recentStreams) { streamUrl ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onPlayStreamUrl(streamUrl) },
                    color = PxColors.Surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, PxColors.Border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.History, null, tint = PxColors.TextMuted, modifier = Modifier.size(18.dp))
                        Text(
                            text = streamUrl,
                            fontSize = 12.sp,
                            color = PxColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Rounded.PlayArrow, null, tint = PxColors.DirectPlayGreen, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun NetworkStreamDialog(
    onDismiss: () -> Unit,
    onPlayUrl: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var urlText by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = PxColors.Surface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, PxColors.Border)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Aliran Jaringan", style = MaterialTheme.typography.headlineSmall, color = PxColors.TextPrimary)
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                clipboard.getText()?.text?.let { urlText = it.trim() }
                            },
                        color = PxColors.SurfaceElevated,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.ContentPaste, null, tint = PxColors.TextPrimary, modifier = Modifier.size(13.dp))
                            Text("Tempel", fontSize = 11.sp, color = PxColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Masukkan URL jaringan untuk mulai memutar stream video",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PxColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = urlText,
                    onValueChange = { urlText = it },
                    placeholder = { Text("https://example.com/live.m3u8", color = PxColors.TextMuted) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = PxColors.Background,
                        unfocusedContainerColor = PxColors.Background,
                        focusedBorderColor = PxColors.Primary,
                        unfocusedBorderColor = PxColors.Border,
                        focusedTextColor = PxColors.TextPrimary,
                        unfocusedTextColor = PxColors.TextPrimary
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PxColors.SurfaceElevated)
                    ) { Text("Batal", color = PxColors.TextPrimary) }
                    Button(
                        onClick = {
                            val clean = urlText.trim()
                            if (clean.contains("://")) onPlayUrl(clean)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PxColors.Primary,
                            contentColor = PxColors.OnPrimary
                        )
                    ) { Text("Putar", fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

@Composable
private fun EmptyMediaState(
    isScanning: Boolean,
    onRequestPermission: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.Folder,
                contentDescription = null,
                tint = PxColors.TextMuted,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (isScanning) "Memindai folder video..." else "Belum ada video lokal ditemukan",
                style = MaterialTheme.typography.titleMedium,
                color = PxColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Izinkan akses penyimpanan media agar PX-Player dapat menampilkan seluruh folder video di perangkatmu.",
                fontSize = 12.sp,
                color = PxColors.TextMuted
            )
            if (!isScanning) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onRequestPermission,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PxColors.Primary,
                        contentColor = PxColors.OnPrimary
                    )
                ) { Text("Izinkan Akses Video", fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
private fun MetaBadge(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .padding(horizontal = 5.dp, vertical = 1.5.dp)
    ) {
        Text(text = text, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = fg)
    }
}

@Composable
private fun QuickActionRow(
    label: String,
    color: Color = PxColors.TextPrimary,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp)
    ) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = color)
    }
}

@Composable
private fun PropLine(key: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = key,
            fontSize = 11.5.sp,
            color = PxColors.TextMuted,
            modifier = Modifier.width(74.dp)
        )
        Text(
            text = value,
            fontSize = 11.5.sp,
            color = PxColors.TextPrimary,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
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
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

private fun formatShortTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}
