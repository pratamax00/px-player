package com.pratamax.pxplayer.ui

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.pratamax.pxplayer.core.storage.MediaSourceMode
import com.pratamax.pxplayer.core.storage.PxPlayerStore
import com.pratamax.pxplayer.core.storage.SortOrderMode
import com.pratamax.pxplayer.core.storage.WatchHistoryEntry
import com.pratamax.pxplayer.core.updater.GitHubUpdater
import com.pratamax.pxplayer.core.updater.ReleaseInfo
import com.pratamax.pxplayer.ui.components.CircleIconAction
import com.pratamax.pxplayer.ui.components.FloatingUpdateBanner
import com.pratamax.pxplayer.ui.components.InAppFloatingWindowOverlay
import com.pratamax.pxplayer.ui.components.InAppMiniPlayerBus
import com.pratamax.pxplayer.ui.components.PxPlayerLogoBox
import com.pratamax.pxplayer.ui.components.PxSplashScreen
import com.pratamax.pxplayer.ui.components.SegmentedTabItem
import com.pratamax.pxplayer.ui.components.pxPressClickable
import com.pratamax.pxplayer.ui.screens.AddToPlaylistDialog
import com.pratamax.pxplayer.ui.screens.JellyfinLibraryScreen
import com.pratamax.pxplayer.ui.screens.JellyfinPlayPayload
import com.pratamax.pxplayer.ui.screens.NetworkBrowserScreen
import com.pratamax.pxplayer.ui.screens.PlaylistsFavoritesPane
import com.pratamax.pxplayer.ui.screens.PrivateFolderScreen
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
    val jellyfinItemId: String = "",
    val jellyfinMediaSourceId: String = "",
    val jellyfinPlaySessionId: String = "",
    val jellyfinBadge: String = "",
    val playlistUris: List<String> = emptyList(),
    val playlistTitles: List<String> = emptyList(),
    val playlistKeys: List<String> = emptyList(),
    val playlistJellyfinIds: List<String> = emptyList(),
    val playlistIndex: Int = 0,
    val httpHeaders: Map<String, String> = emptyMap(),
    val serverSubUrls: List<String> = emptyList(),
    val serverSubMimes: List<String> = emptyList(),
    val serverSubLabels: List<String> = emptyList()
)

private const val TAB_LOCAL = 0
private const val TAB_JELLYFIN = 1
private const val TAB_SETTINGS = 2

@Composable
fun PxPlayerApp(
    store: PxPlayerStore,
    localRepo: LocalMediaRepository,
    updater: GitHubUpdater,
    refreshNonce: Int,
    externalFeedback: String?,
    onConsumeFeedback: () -> Unit,
    onRequestPermission: () -> Unit,
    onPlayMedia: (PlayRequest) -> Unit,
    onRenameLocalVideo: (Uri, String, String) -> Unit = { _, _, _ -> },
    onDeleteLocalVideo: (Uri, String) -> Unit = { _, _ -> },
    onShareLocalVideo: (Uri, String) -> Unit = { _, _ -> },
    onOpenExternalVideo: (Uri, String) -> Unit = { _, _ -> }
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    fun showNotice(msg: String) {
        snackbarHostState.currentSnackbarData?.dismiss()
        scope.launch {
            snackbarHostState.showSnackbar(
                message = msg,
                duration = SnackbarDuration.Short
            )
        }
    }

    var snapshot by remember { mutableStateOf(store.load()) }
    var showSplash by remember { mutableStateOf(true) }
    var isScanning by remember { mutableStateOf(true) }
    var localVideos by remember { mutableStateOf<List<LocalVideoItem>>(emptyList()) }

    // Jika preferredSource == UNSET, tampilkan pemilih sumber pustaka saat aplikasi dibuka
    var hasChosenSessionSource by remember {
        mutableStateOf(snapshot.settings.preferredSource != MediaSourceMode.UNSET)
    }

    // Tab utama simetris: 0 = Lokal, 1 = Jellyfin, 2 = Setelan
    var activeTab by remember {
        mutableIntStateOf(
            if (snapshot.settings.preferredSource == MediaSourceMode.JELLYFIN) TAB_JELLYFIN else TAB_LOCAL
        )
    }

    // Sub-tab di dalam Pustaka Lokal: 0 = Folder (MX default), 1 = Semua Video
    var localSegment by remember {
        mutableIntStateOf(if (snapshot.settings.defaultLocalView == "ALL_VIDEOS") 1 else 0)
    }
    var openedFolderName by remember { mutableStateOf<String?>(null) }

    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isGridView by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }
    var showStreamDialog by remember { mutableStateOf(false) }
    var showPrivateFolder by remember { mutableStateOf(false) }
    var showNetworkBrowser by remember { mutableStateOf(false) }
    var selectedBatchUris by remember { mutableStateOf<Set<String>>(emptySet()) }
    var pendingPlaylistAddUris by remember { mutableStateOf<List<String>?>(null) }
    var dismissedResumeKey by remember { mutableStateOf<String?>(null) }

    fun launchFullscreenPlayer(req: PlayRequest) {
        InAppMiniPlayerBus.activeRequest = null
        onPlayMedia(req)
    }
    var selectedVideoForMenu by remember { mutableStateOf<LocalVideoItem?>(null) }
    var selectedVideoForProps by remember { mutableStateOf<LocalVideoItem?>(null) }
    var selectedVideoForRename by remember { mutableStateOf<LocalVideoItem?>(null) }
    var selectedVideoForDeleteConfirm by remember { mutableStateOf<LocalVideoItem?>(null) }

    // In-App Updater state
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var availableRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    var updateBannerDismissed by remember { mutableStateOf(false) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var updateStatusMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(externalFeedback) {
        if (externalFeedback != null) {
            showNotice(externalFeedback)
            onConsumeFeedback()
        }
    }

    LaunchedEffect(Unit) {
        delay(420L)
        showSplash = false
    }

    // Cek pembaruan langsung saat aplikasi dibuka (paralel dengan splash) dan tampilkan notifikasi instan
    LaunchedEffect(Unit) {
        updater.checkLatestRelease().onSuccess { rel ->
            if (rel.isNewerThanCurrent && rel.apkDownloadUrl != null) {
                availableRelease = rel
                updateBannerDismissed = false
                showNotice("Pembaruan PX-Player ${rel.tagName} tersedia!")
            }
        }
    }

    LaunchedEffect(refreshNonce) {
        snapshot = store.load()
        isScanning = true
        localVideos = localRepo.scanVideos()
        isScanning = false
    }

    // BackHandler bertingkat untuk Pustaka Lokal & tab Setelan
    BackHandler(
        enabled = hasChosenSessionSource && (
            selectedBatchUris.isNotEmpty() ||
                activeTab == TAB_SETTINGS ||
                (activeTab == TAB_LOCAL && (openedFolderName != null || showSearchBar))
            )
    ) {
        when {
            selectedBatchUris.isNotEmpty() -> selectedBatchUris = emptySet()
            activeTab == TAB_SETTINGS -> {
                activeTab = if (snapshot.settings.preferredSource == MediaSourceMode.JELLYFIN) TAB_JELLYFIN else TAB_LOCAL
            }
            activeTab == TAB_LOCAL && showSearchBar -> {
                showSearchBar = false
                searchQuery = ""
            }
            activeTab == TAB_LOCAL && openedFolderName != null -> {
                openedFolderName = null
            }
        }
    }

    PxPlayerTheme(themeMode = snapshot.settings.themeMode) {
        if (showSplash) {
            PxSplashScreen()
            return@PxPlayerTheme
        }

        // PEMILIH PUSTAKA AWAL (LOKAL ATAU SERVER JELLYFIN)
        if (!hasChosenSessionSource) {
            OnboardingSourceChooserScreen(
                localVideoCount = localVideos.size,
                savedJellyfinServerName = snapshot.activeJellyfinAccount?.serverName,
                onSelectSource = { chosenMode, rememberAsDefault ->
                    if (rememberAsDefault) {
                        snapshot = store.updateSettings { it.copy(preferredSource = chosenMode) }
                    }
                    activeTab = if (chosenMode == MediaSourceMode.JELLYFIN) TAB_JELLYFIN else TAB_LOCAL
                    hasChosenSessionSource = true
                }
            )
            return@PxPlayerTheme
        }

        val updateBannerContent: @Composable () -> Unit = {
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
                                            showNotice(err.message ?: "Gagal mengunduh APK")
                                        }
                                }
                            },
                            onDismiss = { updateBannerDismissed = true }
                        )
                    }
                }
            }
        }

        Scaffold(
            containerColor = PxColors.Background,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(14.dp),
                        containerColor = PxColors.SurfaceElevated,
                        contentColor = PxColors.TextPrimary
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PxColors.Background)
                    .padding(bottom = innerPadding.calculateBottomPadding())
                    .statusBarsPadding()
            ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // MAIN TAB CONTENT WITH PX-CLONE SPRING TRANSITION
                Box(modifier = Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = {
                            val forward = targetState > initialState
                            (fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                                slideInHorizontally(
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    ),
                                    initialOffsetX = { if (forward) it / 8 else -it / 8 }
                                )) togetherWith
                                (fadeOut(spring(stiffness = Spring.StiffnessMedium)) +
                                    slideOutHorizontally(
                                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                        targetOffsetX = { if (forward) -it / 12 else it / 12 }
                                    ))
                        },
                        label = "px_player_tab_transition"
                    ) { currentTab ->
                        when {
                            showPrivateFolder -> {
                                val privVideos = remember(localVideos, snapshot.privateVideoUris) {
                                    val set = snapshot.privateVideoUris.toSet()
                                    localVideos.filter { it.uri.toString() in set }
                                }
                                PrivateFolderScreen(
                                    hasPinConfigured = snapshot.settings.privatePinHash.isNotBlank(),
                                    privateVideos = privVideos,
                                    onVerifyPin = { pin -> store.verifyPrivatePin(pin) },
                                    onSaveNewPin = { pin ->
                                        snapshot = store.setPrivatePin(pin)
                                        showNotice("PIN Folder Privat tersimpan")
                                    },
                                    onPlayPrivateVideo = { video ->
                                        onPlayMedia(
                                            PlayRequest(
                                                title = video.cleanTitle,
                                                uri = video.uri,
                                                mediaKey = video.mediaKey,
                                                sourceType = "LOCAL",
                                                startPosMs = 0L
                                            )
                                        )
                                    },
                                    onRestoreVideoToPublic = { video ->
                                        snapshot = store.setVideoPrivate(video.uri.toString(), false)
                                        showNotice("Video dikembalikan ke Pustaka Lokal")
                                    },
                                    onBack = { showPrivateFolder = false }
                                )
                            }

                            showNetworkBrowser -> {
                                NetworkBrowserScreen(
                                    servers = snapshot.networkServers,
                                    onAddServer = { srv ->
                                        snapshot = store.upsertNetworkServer(srv)
                                        showNotice("Server ${srv.name} ditambahkan")
                                    },
                                    onRemoveServer = { id ->
                                        snapshot = store.removeNetworkServer(id)
                                        showNotice("Server jaringan dihapus")
                                    },
                                    onPlayNetworkVideo = { title, uri, headers ->
                                        onPlayMedia(
                                            PlayRequest(
                                                title = title,
                                                uri = uri,
                                                mediaKey = "net:${uri.toString().hashCode()}",
                                                sourceType = "STREAM",
                                                startPosMs = 0L,
                                                httpHeaders = headers
                                            )
                                        )
                                    },
                                    onBack = { showNetworkBrowser = false }
                                )
                            }

                            currentTab == TAB_LOCAL -> {
                                val visibleLocalVideos = remember(localVideos, snapshot.privateVideoUris) {
                                    val hidden = snapshot.privateVideoUris.toSet()
                                    if (hidden.isEmpty()) localVideos else localVideos.filterNot { it.uri.toString() in hidden }
                                }
                                LocalLibraryPane(
                                    snapshot = snapshot,
                                    localVideos = visibleLocalVideos,
                                    isScanning = isScanning,
                                    localSegment = localSegment,
                                    onSelectSegment = { localSegment = it },
                                    openedFolderName = openedFolderName,
                                    onOpenFolder = { openedFolderName = it },
                                    showSearchBar = showSearchBar,
                                    onToggleSearchBar = {
                                        showSearchBar = !showSearchBar
                                        if (!showSearchBar) searchQuery = ""
                                    },
                                    searchQuery = searchQuery,
                                    onSearchQueryChange = { searchQuery = it },
                                    isGridView = isGridView,
                                    onToggleGridView = { isGridView = !isGridView },
                                    onOpenSortDialog = { showSortDialog = true },
                                    onOpenStreamDialog = { showStreamDialog = true },
                                    onOpenPrivateFolder = { showPrivateFolder = true },
                                    onOpenNetworkBrowser = { showNetworkBrowser = true },
                                    selectedBatchUris = selectedBatchUris,
                                    onToggleBatchUri = { uriStr ->
                                        selectedBatchUris = if (uriStr in selectedBatchUris) {
                                            selectedBatchUris - uriStr
                                        } else {
                                            selectedBatchUris + uriStr
                                        }
                                    },
                                    onSelectAllBatch = { allUris -> selectedBatchUris = allUris.toSet() },
                                    onClearBatch = { selectedBatchUris = emptySet() },
                                    onBatchHidePrivate = {
                                        val count = selectedBatchUris.size
                                        snapshot = store.setVideosPrivateBatch(selectedBatchUris, true)
                                        selectedBatchUris = emptySet()
                                        showNotice("$count video disembunyikan ke Folder Privat")
                                    },
                                    onBatchAddToPlaylist = {
                                        pendingPlaylistAddUris = selectedBatchUris.toList()
                                    },
                                    onCreatePlaylist = { name ->
                                        snapshot = store.createPlaylist(name)
                                        showNotice("Playlist \"$name\" dibuat")
                                    },
                                    onDeletePlaylist = { id ->
                                        snapshot = store.deletePlaylist(id)
                                        showNotice("Playlist dihapus")
                                    },
                                    onRemoveFromPlaylist = { plId, uriStr ->
                                        snapshot = store.removeVideoFromPlaylist(plId, uriStr)
                                    },
                                    onToggleFavorite = { uriStr ->
                                        snapshot = store.toggleFavoriteVideo(uriStr)
                                    },
                                    onRefreshLocal = {
                                        scope.launch {
                                            isScanning = true
                                            localVideos = localRepo.scanVideos()
                                            isScanning = false
                                        }
                                    },
                                    onRequestPermission = onRequestPermission,
                                    dismissedResumeKey = dismissedResumeKey,
                                    onDismissResume = { key -> dismissedResumeKey = key },
                                    onPlayHistoryEntry = { entry ->
                                        launchFullscreenPlayer(
                                            PlayRequest(
                                                title = entry.title,
                                                uri = Uri.parse(entry.uri),
                                                mediaKey = entry.mediaKey,
                                                sourceType = entry.sourceType,
                                                startPosMs = entry.positionMs
                                            )
                                        )
                                    },
                                    onPlayLocalVideo = { video, listContext, fromStart, overrideDec, bgOnly ->
                                        val historyMap = snapshot.history.associateBy { it.mediaKey }
                                        val savedPos = if (fromStart || !snapshot.settings.autoResume) 0L else {
                                            val prev = historyMap[video.mediaKey]
                                            if (prev != null && video.durationMs > 0L && prev.positionMs < (video.durationMs * 95 / 100)) {
                                                prev.positionMs
                                            } else 0L
                                        }
                                        val idx = listContext.indexOfFirst { it.mediaKey == video.mediaKey }.coerceAtLeast(0)
                                        launchFullscreenPlayer(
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
                                    },
                                    onOpenVideoMenu = { selectedVideoForMenu = it },
                                    updateBannerSlot = updateBannerContent
                                )
                            }

                            currentTab == TAB_JELLYFIN -> {
                                JellyfinLibraryScreen(
                                    accounts = snapshot.jellyfinAccounts,
                                    activeAccount = snapshot.activeJellyfinAccount,
                                    deviceId = snapshot.deviceId,
                                    defaultStreamMode = snapshot.settings.jellyfinStreamMode,
                                    defaultBitrateMbps = snapshot.settings.transcodeMaxBitrateMbps,
                                    onAccountAdded = { newAcc ->
                                        snapshot = store.upsertJellyfinAccount(newAcc)
                                        showNotice("Terhubung ke ${newAcc.serverName}")
                                    },
                                    onSelectAccount = { accId ->
                                        snapshot = store.selectJellyfinAccount(accId)
                                    },
                                    onRemoveAccount = { accId ->
                                        snapshot = store.removeJellyfinAccount(accId)
                                        showNotice("Server Jellyfin dihapus")
                                    },
                                    onUpdateDefaultStreamMode = { mode, mbps ->
                                        snapshot = store.updateSettings {
                                            it.copy(jellyfinStreamMode = mode, transcodeMaxBitrateMbps = mbps)
                                        }
                                    },
                                    onLaunchPlayback = { payload: JellyfinPlayPayload ->
                                        val hasEpisodePlaylist = payload.episodePlaylistIds.size > 1
                                        val epUris = if (hasEpisodePlaylist) {
                                            payload.episodePlaylistIds.mapIndexed { idx, id ->
                                                if (idx == payload.episodeIndex) payload.resolved.streamUrl else "jellyfin://$id"
                                            }
                                        } else emptyList()
                                        val epKeys = if (hasEpisodePlaylist) {
                                            payload.episodePlaylistIds.map { "jf:$it" }
                                        } else emptyList()

                                        onPlayMedia(
                                            PlayRequest(
                                                title = payload.title,
                                                uri = Uri.parse(payload.resolved.streamUrl),
                                                mediaKey = "jf:${payload.itemId}",
                                                sourceType = "JELLYFIN",
                                                startPosMs = payload.startPositionMs,
                                                jellyfinItemId = payload.itemId,
                                                jellyfinMediaSourceId = payload.resolved.mediaSourceId,
                                                jellyfinPlaySessionId = payload.resolved.playSessionId,
                                                jellyfinBadge = payload.resolved.badgeLabel,
                                                playlistUris = epUris,
                                                playlistTitles = payload.episodePlaylistTitles,
                                                playlistKeys = epKeys,
                                                playlistJellyfinIds = payload.episodePlaylistIds,
                                                playlistIndex = payload.episodeIndex,
                                                serverSubUrls = payload.resolved.externalSubtitles.map { it.url },
                                                serverSubMimes = payload.resolved.externalSubtitles.map { it.mimeType },
                                                serverSubLabels = payload.resolved.externalSubtitles.map { it.label }
                                            )
                                        )
                                    },
                                    onNotify = { msg -> showNotice(msg) },
                                    updateBannerSlot = updateBannerContent
                                )
                            }

                            else -> {
                                SettingsScreen(
                                    settings = snapshot.settings,
                                    historyCount = snapshot.history.size,
                                    isCheckingUpdate = isCheckingUpdate,
                                    updateStatusMessage = updateStatusMessage,
                                    onUpdateSettings = { newSettings ->
                                        snapshot = store.updateSettings { newSettings }
                                        if (newSettings.defaultLocalView == "ALL_VIDEOS" && openedFolderName == null) {
                                            localSegment = 1
                                        } else if (newSettings.defaultLocalView == "FOLDERS" && openedFolderName == null) {
                                            localSegment = 0
                                        }
                                    },
                                    onResetSettings = {
                                        snapshot = store.resetSettings()
                                        showNotice("Setelan dikembalikan ke default")
                                    },
                                    onClearHistory = {
                                        snapshot = store.clearHistory()
                                        showNotice("Riwayat tontonan dibersihkan")
                                    },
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
                                                        showNotice("Pembaruan ${info.tagName} tersedia")
                                                        activeTab = if (snapshot.settings.preferredSource == MediaSourceMode.JELLYFIN) {
                                                            TAB_JELLYFIN
                                                        } else TAB_LOCAL
                                                    } else {
                                                        updateStatusMessage = "Sudah versi terbaru (v${BuildConfig.VERSION_NAME})"
                                                        showNotice("Sudah versi terbaru (v${BuildConfig.VERSION_NAME})")
                                                    }
                                                }
                                                .onFailure { err ->
                                                    isCheckingUpdate = false
                                                    val msg = err.message ?: "Gagal memeriksa pembaruan"
                                                    updateStatusMessage = msg
                                                    showNotice(msg)
                                                }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                // DOCKED BOTTOM NAVIGATION BAR 68dp IDENTIK PX-CLONE (Lokal | Jellyfin | Setelan)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = PxColors.NavBarBg
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        HorizontalDivider(thickness = 1.dp, color = PxColors.Divider)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PxBottomNavItem(
                                label = "Lokal",
                                icon = Icons.Rounded.Folder,
                                selected = activeTab == TAB_LOCAL,
                                badgeDot = activeTab == TAB_LOCAL && localVideos.isNotEmpty(),
                                modifier = Modifier.weight(1f)
                            ) {
                                showPrivateFolder = false
                                showNetworkBrowser = false
                                if (activeTab == TAB_LOCAL) {
                                    openedFolderName = null
                                } else {
                                    activeTab = TAB_LOCAL
                                }
                            }

                            PxBottomNavItem(
                                label = "Server",
                                icon = Icons.Rounded.Dns,
                                selected = activeTab == TAB_JELLYFIN,
                                badgeDot = snapshot.activeJellyfinAccount != null,
                                modifier = Modifier.weight(1f)
                            ) {
                                showPrivateFolder = false
                                showNetworkBrowser = false
                                activeTab = TAB_JELLYFIN
                            }

                            PxBottomNavItem(
                                label = "Setelan",
                                icon = Icons.Rounded.Settings,
                                selected = activeTab == TAB_SETTINGS,
                                modifier = Modifier.weight(1f)
                            ) {
                                showPrivateFolder = false
                                showNetworkBrowser = false
                                activeTab = TAB_SETTINGS
                            }
                        }
                    }
                }
            }

            // IN-APP FLOATING MINI-PLAYER WINDOW (DRAGGABLE DI ATAS SEMUA TAB)
            InAppMiniPlayerBus.activeRequest?.let { miniReq ->
                InAppFloatingWindowOverlay(
                    request = miniReq,
                    decoderMode = snapshot.settings.decoderMode,
                    onExpandToFullscreen = { expandedReq ->
                        launchFullscreenPlayer(expandedReq)
                    },
                    onClose = {
                        InAppMiniPlayerBus.activeRequest = null
                    }
                )
            }
            }
        }

        // DIALOG TAMBAH KE PLAYLIST KUSTOM (SINGLE & MULTI-SELECT)
        pendingPlaylistAddUris?.let { urisToAdd ->
            AddToPlaylistDialog(
                playlists = snapshot.customPlaylists,
                onSelectPlaylist = { plId ->
                    snapshot = store.addVideosToPlaylist(plId, urisToAdd)
                    pendingPlaylistAddUris = null
                    selectedBatchUris = emptySet()
                    showNotice("${urisToAdd.size} video ditambahkan ke playlist")
                },
                onCreateAndAdd = { newName ->
                    snapshot = store.createPlaylist(newName, urisToAdd)
                    pendingPlaylistAddUris = null
                    selectedBatchUris = emptySet()
                    showNotice("Playlist \"$newName\" dibuat (${urisToAdd.size} video)")
                },
                onDismiss = { pendingPlaylistAddUris = null }
            )
        }

        // DIALOG URUTKAN VIDEO LOKAL
        if (showSortDialog) {
            Dialog(onDismissRequest = { showSortDialog = false }) {
                Surface(
                    color = PxColors.Surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, PxColors.Border)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Urutkan Video Lokal",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PxColors.TextPrimary
                        )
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

        // DIALOG STREAM URL CEPAT (HTTP / HLS / MKV)
        if (showStreamDialog) {
            NetworkStreamDialog(
                onDismiss = { showStreamDialog = false },
                onPlayUrl = { url ->
                    showStreamDialog = false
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

        // DIALOG OPSI VIDEO LOKAL (⋮)
        selectedVideoForMenu?.let { video ->
            val historyMap = remember(snapshot.history) { snapshot.history.associateBy { it.mediaKey } }
            val currentList = remember(openedFolderName, localVideos) {
                if (openedFolderName != null) localVideos.filter { it.folderName == openedFolderName } else localVideos
            }
            val hasHistory = historyMap.containsKey(video.mediaKey)

            fun launchWithOptions(fromStart: Boolean = false, overrideDec: DecoderMode? = null, bgOnly: Boolean = false) {
                val savedPos = if (fromStart || !snapshot.settings.autoResume) 0L else {
                    val prev = historyMap[video.mediaKey]
                    if (prev != null && video.durationMs > 0L && prev.positionMs < (video.durationMs * 95 / 100)) {
                        prev.positionMs
                    } else 0L
                }
                val idx = currentList.indexOfFirst { it.mediaKey == video.mediaKey }.coerceAtLeast(0)
                onPlayMedia(
                    PlayRequest(
                        title = video.cleanTitle,
                        uri = video.uri,
                        mediaKey = video.mediaKey,
                        sourceType = "LOCAL",
                        startPosMs = savedPos,
                        overrideDecoder = overrideDec,
                        forceBackgroundPlay = bgOnly,
                        playlistUris = currentList.map { it.uri.toString() },
                        playlistTitles = currentList.map { it.cleanTitle },
                        playlistKeys = currentList.map { it.mediaKey },
                        playlistIndex = idx
                    )
                )
            }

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
                        Spacer(modifier = Modifier.height(2.dp))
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
                                    launchWithOptions(fromStart = true)
                                }
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = PxColors.Divider)
                                QuickActionRow("Putar dengan Dekoder HW+") {
                                    selectedVideoForMenu = null
                                    launchWithOptions(overrideDec = DecoderMode.HW_PLUS)
                                }
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = PxColors.Divider)
                                QuickActionRow("Putar dengan Dekoder SW (Software)") {
                                    selectedVideoForMenu = null
                                    launchWithOptions(overrideDec = DecoderMode.SW)
                                }
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = PxColors.Divider)
                                QuickActionRow("Putar Audio di Latar Belakang") {
                                    selectedVideoForMenu = null
                                    launchWithOptions(bgOnly = true)
                                }
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = PxColors.Divider)
                                QuickActionRow("Putar di Jendela Mengambang (In-App)") {
                                    selectedVideoForMenu = null
                                    InAppMiniPlayerBus.activeRequest = PlayRequest(
                                        title = video.cleanTitle,
                                        uri = video.uri,
                                        mediaKey = video.mediaKey,
                                        sourceType = "LOCAL",
                                        startPosMs = 0L
                                    )
                                }
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = PxColors.Divider)
                                val isFavNow = video.uri.toString() in snapshot.favoriteVideoUris
                                QuickActionRow(if (isFavNow) "Hapus dari Favorit (★)" else "Tandai Favorit (★)") {
                                    selectedVideoForMenu = null
                                    snapshot = store.toggleFavoriteVideo(video.uri.toString())
                                    showNotice(if (isFavNow) "Dihapus dari Favorit" else "Ditambahkan ke Favorit")
                                }
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = PxColors.Divider)
                                QuickActionRow("Tambah ke Playlist") {
                                    selectedVideoForMenu = null
                                    pendingPlaylistAddUris = listOf(video.uri.toString())
                                }
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = PxColors.Divider)
                                QuickActionRow("Sembunyikan ke Folder Privat") {
                                    selectedVideoForMenu = null
                                    snapshot = store.setVideoPrivate(video.uri.toString(), true)
                                    showNotice("Video disembunyikan ke Folder Privat")
                                }
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = PxColors.Divider)
                                QuickActionRow("Ganti Nama Berkas (Rename)") {
                                    selectedVideoForMenu = null
                                    selectedVideoForRename = video
                                }
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = PxColors.Divider)
                                QuickActionRow("Bagikan Video") {
                                    selectedVideoForMenu = null
                                    onShareLocalVideo(video.uri, video.cleanTitle)
                                }
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = PxColors.Divider)
                                QuickActionRow("Buka di Aplikasi Lain") {
                                    selectedVideoForMenu = null
                                    onOpenExternalVideo(video.uri, video.cleanTitle)
                                }
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = PxColors.Divider)
                                QuickActionRow("Properti & Detail Berkas") {
                                    selectedVideoForMenu = null
                                    selectedVideoForProps = video
                                }
                                if (hasHistory) {
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = PxColors.Divider)
                                    QuickActionRow("Hapus Posisi Resume") {
                                        snapshot = store.removeHistoryItem(video.mediaKey)
                                        selectedVideoForMenu = null
                                        showNotice("Posisi resume dihapus")
                                    }
                                }
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = PxColors.Divider)
                                QuickActionRow("Hapus Video Permanen", color = PxColors.Destructive) {
                                    selectedVideoForMenu = null
                                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                                        onDeleteLocalVideo(video.uri, video.mediaKey)
                                    } else {
                                        selectedVideoForDeleteConfirm = video
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // DIALOG GANTI NAMA BERKAS (RENAME)
        selectedVideoForRename?.let { video ->
            RenameLocalVideoDialog(
                initialName = video.cleanTitle,
                extensionLabel = video.extensionLabel,
                onDismiss = { selectedVideoForRename = null },
                onConfirm = { newName ->
                    selectedVideoForRename = null
                    onRenameLocalVideo(video.uri, newName, video.title)
                }
            )
        }

        // DIALOG KONFIRMASI HAPUS (Android < 11)
        selectedVideoForDeleteConfirm?.let { video ->
            Dialog(onDismissRequest = { selectedVideoForDeleteConfirm = null }) {
                Surface(
                    color = PxColors.Surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, PxColors.Border)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Hapus Video?",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PxColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Berkas \"${video.title}\" (${video.sizeLabel}) akan dihapus permanen dari perangkat.",
                            fontSize = 12.5.sp,
                            color = PxColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { selectedVideoForDeleteConfirm = null },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PxColors.SurfaceElevated)
                            ) { Text("Batal", color = PxColors.TextPrimary) }
                            Button(
                                onClick = {
                                    selectedVideoForDeleteConfirm = null
                                    onDeleteLocalVideo(video.uri, video.mediaKey)
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PxColors.Destructive,
                                    contentColor = Color.White
                                )
                            ) { Text("Hapus", fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
        }

        // DIALOG PROPERTI BERKAS LOKAL
        selectedVideoForProps?.let { video ->
            Dialog(onDismissRequest = { selectedVideoForProps = null }) {
                Surface(
                    color = PxColors.Surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, PxColors.Border)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Properti Media",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PxColors.TextPrimary
                        )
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
                                PropLine(
                                    "Resolusi",
                                    if (video.width > 0) "${video.width} × ${video.height} (${video.resolutionLabel})"
                                    else video.resolutionLabel.ifBlank { "-" }
                                )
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

/**
 * Layar awal pemilih sumber pustaka (Lokal vs Server Jellyfin).
 */
@Composable
private fun OnboardingSourceChooserScreen(
    localVideoCount: Int,
    savedJellyfinServerName: String?,
    onSelectSource: (MediaSourceMode, Boolean) -> Unit
) {
    var rememberDefault by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PxColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PxPlayerLogoBox(boxSize = 84.dp, cornerRadius = 20.dp)
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Pilih Sumber Pustaka",
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                color = PxColors.TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Setiap sumber memiliki daftar pustakanya sendiri. Kamu tetap bisa berpindah kapan saja lewat tab bawah.",
                fontSize = 12.5.sp,
                color = PxColors.TextSecondary,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(26.dp))

            // Kartu 1: Pustaka Lokal
            SourceOptionCard(
                icon = Icons.Rounded.Folder,
                iconTint = PxColors.Primary,
                title = "Penyimpanan Lokal",
                badge = if (localVideoCount > 0) "$localVideoCount VIDEO" else "PERANGKAT",
                badgeColor = PxColors.DirectPlayGreen,
                description = "Jelajahi seluruh folder & berkas video di perangkatmu ala MX Player dengan dekoder HW+.",
                onClick = { onSelectSource(MediaSourceMode.LOCAL, rememberDefault) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Kartu 2: Server Jellyfin
            SourceOptionCard(
                icon = Icons.Rounded.Dns,
                iconTint = PxColors.DirectPlayGreen,
                title = "Server Jellyfin",
                badge = savedJellyfinServerName?.uppercase() ?: "NATIVE API",
                badgeColor = PxColors.DirectPlayGreen,
                description = "Buka koleksi film, anime & serial dari server Jellyfin pribadimu (Direct Play / Transcode).",
                onClick = { onSelectSource(MediaSourceMode.JELLYFIN, rememberDefault) }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Toggle ingat pilihan
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { rememberDefault = !rememberDefault },
                color = PxColors.Surface,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, PxColors.Border)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(18.dp),
                        shape = RoundedCornerShape(5.dp),
                        color = if (rememberDefault) PxColors.Primary else Color.Transparent,
                        border = BorderStroke(1.5.dp, if (rememberDefault) PxColors.Primary else PxColors.Border)
                    ) {
                        if (rememberDefault) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = PxColors.OnPrimary,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "Jadikan pustaka utama saat aplikasi dibuka",
                        fontSize = 12.sp,
                        color = PxColors.TextSecondary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun SourceOptionCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    badge: String,
    badgeColor: Color,
    description: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .pxPressClickable(pressedScale = 0.96f, onClick = onClick),
        color = PxColors.Surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, PxColors.Border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                color = PxColors.SurfaceElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, PxColors.Border)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = PxColors.TextPrimary
                    )
                    MetaBadge(badge, badgeColor.copy(alpha = 0.16f), badgeColor)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    fontSize = 11.5.sp,
                    color = PxColors.TextMuted,
                    lineHeight = 16.sp
                )
            }

            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = PxColors.TextMuted,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun PxBottomNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    badgeDot: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .pxPressClickable(pressedScale = 0.93f, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) PxColors.TextPrimary else PxColors.TextSecondary,
                modifier = Modifier.size(22.dp)
            )
            if (badgeDot) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(PxColors.DirectPlayGreen)
                )
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) PxColors.TextPrimary else PxColors.TextSecondary,
            maxLines = 1
        )
    }
}

/**
 * Pustaka Lokal MX Player (Folder-first + Semua Video + Kartu Resume Rapi Tanpa Menumpuk).
 */
@Composable
private fun LocalLibraryPane(
    snapshot: com.pratamax.pxplayer.core.storage.PxPlayerSnapshot,
    localVideos: List<LocalVideoItem>,
    isScanning: Boolean,
    localSegment: Int,
    onSelectSegment: (Int) -> Unit,
    openedFolderName: String?,
    onOpenFolder: (String?) -> Unit,
    showSearchBar: Boolean,
    onToggleSearchBar: () -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    isGridView: Boolean,
    onToggleGridView: () -> Unit,
    onOpenSortDialog: () -> Unit,
    onOpenStreamDialog: () -> Unit,
    onOpenPrivateFolder: () -> Unit,
    onOpenNetworkBrowser: () -> Unit,
    selectedBatchUris: Set<String>,
    onToggleBatchUri: (String) -> Unit,
    onSelectAllBatch: (List<String>) -> Unit,
    onClearBatch: () -> Unit,
    onBatchHidePrivate: () -> Unit,
    onBatchAddToPlaylist: () -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onRemoveFromPlaylist: (String, String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRefreshLocal: () -> Unit,
    onRequestPermission: () -> Unit,
    dismissedResumeKey: String?,
    onDismissResume: (String) -> Unit,
    onPlayHistoryEntry: (WatchHistoryEntry) -> Unit,
    onPlayLocalVideo: (LocalVideoItem, List<LocalVideoItem>, Boolean, DecoderMode?, Boolean) -> Unit,
    onOpenVideoMenu: (LocalVideoItem) -> Unit,
    updateBannerSlot: @Composable () -> Unit
) {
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

    val latestLocalHistory = remember(snapshot.history, dismissedResumeKey, snapshot.privateVideoUris) {
        val hiddenSet = snapshot.privateVideoUris.toSet()
        snapshot.history.firstOrNull {
            it.sourceType != "JELLYFIN" &&
                it.uri !in hiddenSet &&
                it.mediaKey != dismissedResumeKey &&
                it.positionMs > 3_000L &&
                (it.durationMs <= 0L || it.positionMs < (it.durationMs * 95 / 100))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // HEADER PUSTAKA LOKAL
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Spacer(modifier = Modifier.height(10.dp))
            if (selectedBatchUris.isNotEmpty()) {
                // MULTI-SELECT BATCH ACTION BAR (v0.8.0)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircleIconAction(icon = Icons.Rounded.Close, onClick = onClearBatch)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "${selectedBatchUris.size} dipilih",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = PxColors.DirectPlayGreen
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CircleIconAction(
                            icon = Icons.Rounded.SelectAll,
                            tint = PxColors.TextPrimary,
                            onClick = {
                                val currentTargetList = activeFolder?.videos ?: sortedVideos
                                onSelectAllBatch(currentTargetList.map { it.uri.toString() })
                            }
                        )
                        CircleIconAction(
                            icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            tint = PxColors.DirectPlayGreen,
                            onClick = onBatchAddToPlaylist
                        )
                        CircleIconAction(
                            icon = Icons.Rounded.Lock,
                            tint = PxColors.TranscodeAmber,
                            onClick = onBatchHidePrivate
                        )
                    }
                }
            } else Row(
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
                        ) { onOpenFolder(null) }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeFolder.name,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = PxColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${activeFolder.videos.size} video • ${activeFolder.totalSizeLabel}",
                                fontSize = 11.5.sp,
                                color = PxColors.TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PxPlayerLogoBox(boxSize = 42.dp, cornerRadius = 11.dp, compact = true)
                        Spacer(modifier = Modifier.width(11.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pustaka Lokal",
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = PxColors.TextPrimary,
                                maxLines = 1
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.5.dp)
                                        .clip(CircleShape)
                                        .background(if (localVideos.isNotEmpty()) PxColors.DirectPlayGreen else PxColors.TextMuted)
                                )
                                Text(
                                    text = "${folders.size} folder • ${localVideos.size} video • ${snapshot.settings.decoderMode.name.replace("_", "+")}",
                                    fontSize = 11.5.sp,
                                    color = PxColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CircleIconAction(
                        icon = Icons.Rounded.Search,
                        tint = if (showSearchBar) PxColors.DirectPlayGreen else PxColors.TextPrimary,
                        onClick = onToggleSearchBar
                    )
                    if (activeFolder == null) {
                        CircleIconAction(
                            icon = Icons.Rounded.Lan,
                            tint = PxColors.TextPrimary,
                            onClick = onOpenNetworkBrowser
                        )
                        CircleIconAction(
                            icon = Icons.Rounded.Lock,
                            tint = if (snapshot.privateVideoUris.isNotEmpty()) PxColors.DirectPlayGreen else PxColors.TextPrimary,
                            onClick = onOpenPrivateFolder
                        )
                        CircleIconAction(
                            icon = Icons.Rounded.Link,
                            tint = PxColors.TextPrimary,
                            onClick = onOpenStreamDialog
                        )
                    }
                    CircleIconAction(
                        icon = Icons.AutoMirrored.Rounded.Sort,
                        tint = PxColors.TextPrimary,
                        onClick = onOpenSortDialog
                    )
                    if (activeFolder != null || localSegment == 1) {
                        CircleIconAction(
                            icon = if (isGridView) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                            tint = PxColors.TextPrimary,
                            onClick = onToggleGridView
                        )
                    } else {
                        CircleIconAction(
                            icon = Icons.Rounded.Refresh,
                            tint = PxColors.TextPrimary,
                            onClick = onRefreshLocal
                        )
                    }
                }
            }

            // IN-FLOW FLOATING UPDATE BANNER DI BAWAH HEADER (100% IDENTIK PX-CLONE)
            updateBannerSlot()

            // Collapsible Search Bar
            AnimatedVisibility(
                visible = showSearchBar,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        placeholder = { Text("Cari folder atau judul video lokal...", color = PxColors.TextMuted, fontSize = 13.sp) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = PxColors.TextMuted, modifier = Modifier.size(18.dp))
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, tint = PxColors.TextMuted, modifier = Modifier.size(18.dp))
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

            // Segmented Switcher 3 Tab Simetris: Folder | Semua | Playlist
            if (activeFolder == null && selectedBatchUris.isEmpty()) {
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
                            selected = localSegment == 0,
                            modifier = Modifier.weight(1f)
                        ) { onSelectSegment(0) }

                        SegmentedTabItem(
                            label = "Semua (${sortedVideos.size})",
                            selected = localSegment == 1,
                            modifier = Modifier.weight(1f)
                        ) { onSelectSegment(1) }

                        SegmentedTabItem(
                            label = "Playlist",
                            selected = localSegment == 2,
                            modifier = Modifier.weight(1f)
                        ) { onSelectSegment(2) }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }

        // DAFTAR FOLDER / VIDEO LOKAL
        Box(modifier = Modifier.weight(1f)) {
            val resumeBanner = if (activeFolder == null && searchQuery.isBlank()) latestLocalHistory else null

            when {
                activeFolder != null -> {
                    MxVideoCollectionView(
                        videos = activeFolder.videos,
                        historyMap = historyMap,
                        favoriteUris = snapshot.favoriteVideoUris.toSet(),
                        selectedBatchUris = selectedBatchUris,
                        isGridView = isGridView,
                        resumeEntry = null,
                        onPlayResume = {},
                        onDismissResume = {},
                        onRequestPermission = onRequestPermission,
                        onVideoClick = { v ->
                            if (selectedBatchUris.isNotEmpty()) onToggleBatchUri(v.uri.toString())
                            else onPlayLocalVideo(v, activeFolder.videos, false, null, false)
                        },
                        onVideoLongClick = { v -> onToggleBatchUri(v.uri.toString()) },
                        onVideoMenuClick = onOpenVideoMenu
                    )
                }
                localSegment == 0 -> {
                    MxFolderListView(
                        folders = folders,
                        historyMap = historyMap,
                        isScanning = isScanning,
                        resumeEntry = resumeBanner,
                        onPlayResume = onPlayHistoryEntry,
                        onDismissResume = onDismissResume,
                        onRequestPermission = onRequestPermission,
                        onOpenFolder = { folder -> onOpenFolder(folder.name) }
                    )
                }
                localSegment == 2 -> {
                    PlaylistsFavoritesPane(
                        allVideos = localVideos,
                        favoriteUris = snapshot.favoriteVideoUris,
                        playlists = snapshot.customPlaylists,
                        onCreatePlaylist = onCreatePlaylist,
                        onDeletePlaylist = onDeletePlaylist,
                        onRemoveFromPlaylist = onRemoveFromPlaylist,
                        onToggleFavorite = onToggleFavorite,
                        onPlayVideos = { video, list -> onPlayLocalVideo(video, list, false, null, false) }
                    )
                }
                else -> {
                    MxVideoCollectionView(
                        videos = sortedVideos,
                        historyMap = historyMap,
                        favoriteUris = snapshot.favoriteVideoUris.toSet(),
                        selectedBatchUris = selectedBatchUris,
                        isGridView = isGridView,
                        resumeEntry = resumeBanner,
                        onPlayResume = onPlayHistoryEntry,
                        onDismissResume = onDismissResume,
                        onRequestPermission = onRequestPermission,
                        onVideoClick = { v ->
                            if (selectedBatchUris.isNotEmpty()) onToggleBatchUri(v.uri.toString())
                            else onPlayLocalVideo(v, sortedVideos, false, null, false)
                        },
                        onVideoLongClick = { v -> onToggleBatchUri(v.uri.toString()) },
                        onVideoMenuClick = onOpenVideoMenu
                    )
                }
            }

            // FLOATING CIRCULAR PLAY BUTTON (56dp, persis 16.jpeg: langsung putar & lanjutkan video terakhir)
            val quickResumeEntry = snapshot.history.firstOrNull { it.sourceType != "JELLYFIN" }
                ?: snapshot.history.firstOrNull()
            if (quickResumeEntry != null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 18.dp, bottom = 18.dp)
                        .size(56.dp)
                        .shadow(12.dp, CircleShape)
                        .clip(CircleShape)
                        .pxPressClickable(pressedScale = 0.91f) {
                            onPlayHistoryEntry(quickResumeEntry)
                        },
                    color = PxColors.Primary,
                    shape = CircleShape
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Lanjutkan Video Terakhir",
                            tint = PxColors.OnPrimary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Kartu Lanjutkan Menonton in-flow (rapi, tidak menumpuk di atas daftar folder/video).
 */
@Composable
private fun LocalResumeCard(
    entry: WatchHistoryEntry,
    onPlay: () -> Unit,
    onDismiss: () -> Unit
) {
    val progress = if (entry.durationMs > 0L) {
        (entry.positionMs.toFloat() / entry.durationMs.toFloat()).coerceIn(0.03f, 1f)
    } else 0f

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .pxPressClickable(pressedScale = 0.97f, onClick = onPlay),
        color = PxColors.Surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, PxColors.Border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, top = 9.dp, bottom = 9.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(82.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(PxColors.SurfaceElevated)
            ) {
                if (entry.sourceType == "LOCAL") {
                    VideoThumbnailBox(
                        uri = Uri.parse(entry.uri),
                        cacheKey = entry.mediaKey,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x55000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier.size(24.dp),
                        shape = CircleShape,
                        color = PxColors.Primary
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = PxColors.OnPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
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
                    text = "LANJUTKAN MENONTON",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    color = PxColors.DirectPlayGreen
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = entry.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PxColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val durText = if (entry.durationMs > 0L) {
                    "${formatShortTime(entry.positionMs)} / ${formatShortTime(entry.durationMs)}"
                } else formatShortTime(entry.positionMs)
                Text(
                    text = durText,
                    fontSize = 11.sp,
                    color = PxColors.TextMuted
                )
            }

            IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Tutup",
                    tint = PxColors.TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun MxFolderListView(
    folders: List<LocalVideoFolder>,
    historyMap: Map<String, WatchHistoryEntry>,
    isScanning: Boolean,
    resumeEntry: WatchHistoryEntry?,
    onPlayResume: (WatchHistoryEntry) -> Unit,
    onDismissResume: (String) -> Unit,
    onRequestPermission: () -> Unit,
    onOpenFolder: (LocalVideoFolder) -> Unit
) {
    if (folders.isEmpty()) {
        EmptyMediaState(isScanning = isScanning, onRequestPermission = onRequestPermission)
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (resumeEntry != null) {
            item(key = "resume_local_card") {
                LocalResumeCard(
                    entry = resumeEntry,
                    onPlay = { onPlayResume(resumeEntry) },
                    onDismiss = { onDismissResume(resumeEntry.mediaKey) }
                )
            }
        }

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
                    .pxPressClickable(pressedScale = 0.97f) { onOpenFolder(folder) },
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
                                MetaBadge(
                                    text = "$unwatchedNewCount BARU",
                                    bg = PxColors.DirectPlayGreen.copy(alpha = 0.18f),
                                    fg = PxColors.DirectPlayGreen
                                )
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
    favoriteUris: Set<String> = emptySet(),
    selectedBatchUris: Set<String> = emptySet(),
    isGridView: Boolean,
    resumeEntry: WatchHistoryEntry?,
    onPlayResume: (WatchHistoryEntry) -> Unit,
    onDismissResume: (String) -> Unit,
    onRequestPermission: () -> Unit,
    onVideoClick: (LocalVideoItem) -> Unit,
    onVideoLongClick: (LocalVideoItem) -> Unit = {},
    onVideoMenuClick: (LocalVideoItem) -> Unit
) {
    if (videos.isEmpty()) {
        EmptyMediaState(isScanning = false, onRequestPermission = onRequestPermission)
        return
    }

    if (isGridView) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 88.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (resumeEntry != null) {
                item(key = "resume_grid_card", span = { GridItemSpan(2) }) {
                    LocalResumeCard(
                        entry = resumeEntry,
                        onPlay = { onPlayResume(resumeEntry) },
                        onDismiss = { onDismissResume(resumeEntry.mediaKey) }
                    )
                }
            }
            items(videos, key = { it.mediaKey }) { v ->
                val saved = historyMap[v.mediaKey]
                val progress = if (saved != null && v.durationMs > 0L) {
                    (saved.positionMs.toFloat() / v.durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f
                MxVideoGridCard(
                    video = v,
                    progress = progress,
                    isWatchedBefore = saved != null,
                    isFavorite = v.uri.toString() in favoriteUris,
                    isSelected = v.uri.toString() in selectedBatchUris,
                    onClick = { onVideoClick(v) },
                    onLongClick = { onVideoLongClick(v) },
                    onMenuClick = { onVideoMenuClick(v) }
                )
            }
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (resumeEntry != null) {
                item(key = "resume_list_card") {
                    LocalResumeCard(
                        entry = resumeEntry,
                        onPlay = { onPlayResume(resumeEntry) },
                        onDismiss = { onDismissResume(resumeEntry.mediaKey) }
                    )
                }
            }
            items(videos, key = { it.mediaKey }) { v ->
                val saved = historyMap[v.mediaKey]
                val progress = if (saved != null && v.durationMs > 0L) {
                    (saved.positionMs.toFloat() / v.durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f
                MxVideoListRow(
                    video = v,
                    progress = progress,
                    isWatchedBefore = saved != null,
                    isFavorite = v.uri.toString() in favoriteUris,
                    isSelected = v.uri.toString() in selectedBatchUris,
                    onClick = { onVideoClick(v) },
                    onLongClick = { onVideoLongClick(v) },
                    onMenuClick = { onVideoMenuClick(v) }
                )
            }
        }
    }
}

@kotlin.OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MxVideoListRow(
    video: LocalVideoItem,
    progress: Float,
    isWatchedBefore: Boolean,
    isFavorite: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onMenuClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        color = if (isSelected) PxColors.DirectPlayGreen.copy(alpha = 0.14f) else PxColors.Surface,
        shape = RoundedCornerShape(13.dp),
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) PxColors.DirectPlayGreen else PxColors.Border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, top = 9.dp, bottom = 9.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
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

@kotlin.OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MxVideoGridCard(
    video: LocalVideoItem,
    progress: Float,
    isWatchedBefore: Boolean,
    isFavorite: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onMenuClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        color = if (isSelected) PxColors.DirectPlayGreen.copy(alpha = 0.14f) else PxColors.Surface,
        shape = RoundedCornerShape(13.dp),
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) PxColors.DirectPlayGreen else PxColors.Border)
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
private fun RenameLocalVideoDialog(
    initialName: String,
    extensionLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var nameText by remember(initialName) { mutableStateOf(initialName) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = PxColors.Surface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, PxColors.Border)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Ganti Nama Berkas", style = MaterialTheme.typography.headlineSmall, color = PxColors.TextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Ekstensi .$extensionLabel akan dipertahankan secara otomatis.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PxColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = nameText,
                    onValueChange = { nameText = it },
                    placeholder = { Text("Masukkan nama video baru...", color = PxColors.TextMuted) },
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
                            val clean = nameText.trim()
                            if (clean.isNotEmpty()) onConfirm(clean)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PxColors.Primary,
                            contentColor = PxColors.OnPrimary
                        )
                    ) { Text("Simpan", fontWeight = FontWeight.SemiBold) }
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
                    Text("Stream URL Langsung", style = MaterialTheme.typography.headlineSmall, color = PxColors.TextPrimary)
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
                    "Putar tautan video HTTP/HTTPS, HLS (.m3u8), DASH (.mpd), atau MKV/MP4 jarak jauh.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PxColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = urlText,
                    onValueChange = { urlText = it },
                    placeholder = { Text("https://example.com/stream.m3u8", color = PxColors.TextMuted) },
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
                color = PxColors.TextMuted,
                textAlign = TextAlign.Center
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
