package com.pratamax.pxplayer.ui.screens

import android.graphics.Bitmap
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.pratamax.pxplayer.core.jellyfin.DiscoveredJellyfinServer
import com.pratamax.pxplayer.core.jellyfin.JellyfinApiClient
import com.pratamax.pxplayer.core.jellyfin.JellyfinImageCache
import com.pratamax.pxplayer.core.jellyfin.JellyfinLibraryView
import com.pratamax.pxplayer.core.jellyfin.JellyfinMediaItem
import com.pratamax.pxplayer.core.jellyfin.JellyfinResolvedPlayback
import com.pratamax.pxplayer.core.jellyfin.QuickConnectInit
import com.pratamax.pxplayer.core.storage.JellyfinServerAccount
import com.pratamax.pxplayer.core.storage.JellyfinStreamMode
import com.pratamax.pxplayer.ui.components.CircleIconAction
import com.pratamax.pxplayer.ui.components.SectionLabel
import com.pratamax.pxplayer.ui.components.SmallPillTag
import com.pratamax.pxplayer.ui.components.pxPressClickable
import com.pratamax.pxplayer.ui.theme.PxColors
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

data class JellyfinPlayPayload(
    val title: String,
    val itemId: String,
    val resolved: JellyfinResolvedPlayback,
    val startPositionMs: Long,
    val episodePlaylistTitles: List<String> = emptyList(),
    val episodePlaylistIds: List<String> = emptyList(),
    val episodeIndex: Int = 0
)

@Composable
fun JellyfinLibraryScreen(
    accounts: List<JellyfinServerAccount>,
    activeAccount: JellyfinServerAccount?,
    deviceId: String,
    defaultStreamMode: JellyfinStreamMode,
    defaultBitrateMbps: Int,
    onAccountAdded: (JellyfinServerAccount) -> Unit,
    onSelectAccount: (String) -> Unit,
    onRemoveAccount: (String) -> Unit,
    onUpdateDefaultStreamMode: (JellyfinStreamMode, Int) -> Unit,
    onLaunchPlayback: (JellyfinPlayPayload) -> Unit,
    onNotify: (String) -> Unit = {},
    updateBannerSlot: @Composable () -> Unit = {}
) {
    val scope = rememberCoroutineScope()

    var showAddServerForm by remember { mutableStateOf(false) }
    var showServerSwitcher by remember { mutableStateOf(false) }
    var showStreamPolicyDialog by remember { mutableStateOf(false) }

    // Library browsing states
    var views by remember { mutableStateOf<List<JellyfinLibraryView>>(emptyList()) }
    var selectedView by remember { mutableStateOf<JellyfinLibraryView?>(null) }
    var onlyFavorites by remember { mutableStateOf(false) }
    var resumeItems by remember { mutableStateOf<List<JellyfinMediaItem>>(emptyList()) }
    var nextUpItems by remember { mutableStateOf<List<JellyfinMediaItem>>(emptyList()) }
    var libraryItems by remember { mutableStateOf<List<JellyfinMediaItem>>(emptyList()) }
    var isLoadingLibrary by remember { mutableStateOf(false) }
    var libraryError by remember { mutableStateOf<String?>(null) }

    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    // Drill-down navigation: Movie Detail or Series Seasons/Episodes
    var openedMovie by remember { mutableStateOf<JellyfinMediaItem?>(null) }
    var openedSeries by remember { mutableStateOf<JellyfinMediaItem?>(null) }
    var isResolvingStream by remember { mutableStateOf(false) }

    fun reloadLibrary(acc: JellyfinServerAccount, view: JellyfinLibraryView?, query: String) {
        scope.launch {
            isLoadingLibrary = true
            libraryError = null
            if (views.isEmpty()) {
                val viewRes = JellyfinApiClient.getLibraryViews(acc)
                if (viewRes.isFailure) {
                    libraryError = viewRes.exceptionOrNull()?.message ?: "Server tidak merespons (${acc.baseUrl})"
                    isLoadingLibrary = false
                    return@launch
                }
                views = viewRes.getOrDefault(emptyList())
            }
            coroutineScope {
                val resumeDeferred = if (query.isBlank() && view == null) {
                    async { JellyfinApiClient.getResumeItems(acc).getOrNull() }
                } else null
                val nextUpDeferred = if (query.isBlank() && view == null) {
                    async { JellyfinApiClient.getNextUpItems(acc).getOrNull() }
                } else null
                val itemsDeferred = async {
                    JellyfinApiClient.getLibraryItems(
                        account = acc,
                        parentId = view?.id,
                        collectionType = view?.collectionType,
                        searchQuery = query
                    )
                }

                resumeDeferred?.await()?.let { resumeItems = it }
                nextUpDeferred?.await()?.let { nextUpItems = it }
                itemsDeferred.await()
                    .onSuccess { items -> libraryItems = items }
                    .onFailure { err -> libraryError = err.message ?: "Gagal memuat pustaka server" }
            }
            isLoadingLibrary = false
        }
    }

    LaunchedEffect(activeAccount?.id) {
        views = emptyList()
        selectedView = null
        onlyFavorites = false
        resumeItems = emptyList()
        nextUpItems = emptyList()
        libraryItems = emptyList()
        libraryError = null
    }

    LaunchedEffect(activeAccount?.id, selectedView?.id, searchQuery) {
        val acc = activeAccount ?: return@LaunchedEffect
        reloadLibrary(acc, selectedView, searchQuery)
    }

    BackHandler(enabled = openedMovie != null || openedSeries != null || showAddServerForm || showSearchBar) {
        when {
            openedMovie != null -> openedMovie = null
            openedSeries != null -> openedSeries = null
            showAddServerForm -> showAddServerForm = false
            showSearchBar -> {
                showSearchBar = false
                searchQuery = ""
            }
        }
    }

    // 1. JIKA BELUM ADA AKUN ATAU SEDANG MENAMBAH SERVER BARU
    if (activeAccount == null || showAddServerForm) {
        JellyfinLoginView(
            deviceId = deviceId,
            canCancel = activeAccount != null,
            onCancel = { showAddServerForm = false },
            onLoginSuccess = { newAcc ->
                showAddServerForm = false
                views = emptyList()
                selectedView = null
                onAccountAdded(newAcc)
            }
        )
        return
    }

    // 2. HALAMAN DETAIL FILM / VIDEO JELLYFIN (Pilih Direct Play vs Transcode sebelum putar!)
    openedMovie?.let { item ->
        JellyfinMovieDetailView(
            account = activeAccount,
            item = item,
            initialMode = defaultStreamMode,
            initialBitrateMbps = defaultBitrateMbps,
            isResolving = isResolvingStream,
            onBack = { openedMovie = null },
            onNotify = onNotify,
            onPlay = { chosenMode, chosenMbps, audioIdx, subIdx, startFromZero ->
                onUpdateDefaultStreamMode(chosenMode, chosenMbps)
                scope.launch {
                    isResolvingStream = true
                    JellyfinApiClient.resolvePlaybackStream(
                        account = activeAccount,
                        itemId = item.id,
                        mode = chosenMode,
                        maxBitrateMbps = chosenMbps,
                        audioStreamIndex = audioIdx,
                        subtitleStreamIndex = subIdx
                    ).onSuccess { resolved ->
                        val startPos = if (startFromZero) 0L else item.playbackPositionMs
                        val displayTitle = if (item.seriesName.isNotBlank() && item.episodeCode.isNotBlank()) {
                            "${item.seriesName} • ${item.episodeCode} - ${item.name}"
                        } else item.name
                        onLaunchPlayback(
                            JellyfinPlayPayload(
                                title = displayTitle,
                                itemId = item.id,
                                resolved = resolved,
                                startPositionMs = startPos
                            )
                        )
                    }.onFailure { err ->
                        libraryError = err.message
                        onNotify(err.message ?: "Gagal membuka stream Jellyfin")
                    }
                    isResolvingStream = false
                }
            }
        )
        return
    }

    // 3. HALAMAN SERIAL TV / ANIME (Seasons -> Episodes + Putar Beruntun)
    openedSeries?.let { series ->
        JellyfinSeriesDetailView(
            account = activeAccount,
            series = series,
            streamMode = defaultStreamMode,
            bitrateMbps = defaultBitrateMbps,
            isResolving = isResolvingStream,
            onBack = { openedSeries = null },
            onOpenStreamPolicy = { showStreamPolicyDialog = true },
            onNotify = onNotify,
            onPlayEpisode = { ep, allEpisodes, epIndex ->
                scope.launch {
                    isResolvingStream = true
                    JellyfinApiClient.resolvePlaybackStream(
                        account = activeAccount,
                        itemId = ep.id,
                        mode = defaultStreamMode,
                        maxBitrateMbps = defaultBitrateMbps
                    ).onSuccess { resolved ->
                        val epTitles = allEpisodes.map { e ->
                            val code = e.episodeCode.takeIf { it.isNotBlank() }?.let { "$it - " }.orEmpty()
                            "${series.name} • $code${e.name}"
                        }
                        val epIds = allEpisodes.map { it.id }
                        onLaunchPlayback(
                            JellyfinPlayPayload(
                                title = epTitles.getOrElse(epIndex) { ep.name },
                                itemId = ep.id,
                                resolved = resolved,
                                startPositionMs = ep.playbackPositionMs,
                                episodePlaylistTitles = epTitles,
                                episodePlaylistIds = epIds,
                                episodeIndex = epIndex
                            )
                        )
                    }.onFailure { err ->
                        libraryError = err.message
                        onNotify(err.message ?: "Gagal membuka stream Jellyfin")
                    }
                    isResolvingStream = false
                }
            }
        )
        if (showStreamPolicyDialog) {
            JellyfinQuickStreamPolicyDialog(
                currentMode = defaultStreamMode,
                currentMbps = defaultBitrateMbps,
                onDismiss = { showStreamPolicyDialog = false },
                onSelect = { m, mbps ->
                    onUpdateDefaultStreamMode(m, mbps)
                    showStreamPolicyDialog = false
                }
            )
        }
        return
    }

    // 4. PUSTAKA UTAMA JELLYFIN
    Column(modifier = Modifier.fillMaxSize()) {
        // Header Server Jellyfin Rapi
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeAccount.serverName.uppercase(),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = PxColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(PxColors.DirectPlayGreen)
                        )
                        Text(
                            text = "${activeAccount.username} • ",
                            fontSize = 12.sp,
                            color = PxColors.TextSecondary
                        )
                        val modeText = when (defaultStreamMode) {
                            JellyfinStreamMode.DIRECT_PLAY -> "Direct Play"
                            JellyfinStreamMode.SMART_AUTO -> "Auto"
                            JellyfinStreamMode.TRANSCODE -> "Transcode ${defaultBitrateMbps}M"
                        }
                        val modeColor = if (defaultStreamMode == JellyfinStreamMode.TRANSCODE) {
                            PxColors.TranscodeAmber
                        } else PxColors.DirectPlayGreen
                        Text(
                            text = "$modeText ▾",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = modeColor,
                            modifier = Modifier.clickable { showStreamPolicyDialog = true }
                        )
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
                    CircleIconAction(icon = Icons.Rounded.Refresh) {
                        views = emptyList()
                        reloadLibrary(activeAccount, selectedView, searchQuery)
                    }
                    CircleIconAction(icon = Icons.Rounded.SwapHoriz) {
                        showServerSwitcher = true
                    }
                }
            }

            // IN-FLOW FLOATING UPDATE BANNER DI BAWAH HEADER (IDENTIK PX-CLONE)
            updateBannerSlot()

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
                        placeholder = { Text("Cari film atau serial di Jellyfin...", color = PxColors.TextMuted) },
                        leadingIcon = { Icon(Icons.Rounded.Search, null, tint = PxColors.TextMuted) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, null, tint = PxColors.TextMuted)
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

            // Library Category Chips (Semua + ★ Favorit + Views asli dari Server PX-Stream / Jellyfin)
            if (views.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LibraryChip("Semua", selectedView == null && !onlyFavorites) {
                        selectedView = null
                        onlyFavorites = false
                    }
                    LibraryChip("★ Favorit", onlyFavorites) {
                        onlyFavorites = !onlyFavorites
                        if (onlyFavorites) selectedView = null
                    }
                    views.forEach { v ->
                        LibraryChip(v.name, selectedView?.id == v.id && !onlyFavorites) {
                            onlyFavorites = false
                            selectedView = v
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // Isi Pustaka Jellyfin
        Box(modifier = Modifier.weight(1f)) {
            if (isLoadingLibrary && libraryItems.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PxColors.Primary, strokeWidth = 2.5.dp, modifier = Modifier.size(32.dp))
                }
            } else if (libraryError != null && libraryItems.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("Gagal Memuat Server", style = MaterialTheme.typography.titleMedium, color = PxColors.TextPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(libraryError.orEmpty(), fontSize = 12.sp, color = PxColors.TextMuted)
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { reloadLibrary(activeAccount, selectedView, searchQuery) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PxColors.Primary, contentColor = PxColors.OnPrimary)
                        ) { Text("Coba Lagi", fontWeight = FontWeight.SemiBold) }
                        Button(
                            onClick = { showServerSwitcher = true },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PxColors.SurfaceElevated, contentColor = PxColors.TextPrimary)
                        ) { Text("Ganti Server", fontWeight = FontWeight.SemiBold) }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Baris Lanjutkan Menonton & Next Up (Span penuh 3 kolom)
                    if (selectedView == null && !onlyFavorites && searchQuery.isBlank() && (resumeItems.isNotEmpty() || nextUpItems.isNotEmpty())) {
                        item(span = { GridItemSpan(3) }) {
                            Column {
                                if (resumeItems.isNotEmpty()) {
                                    Text(
                                        text = "Lanjutkan Menonton",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PxColors.TextPrimary
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(resumeItems, key = { "res:${it.id}" }) { resItem ->
                                            JellyfinResumeCard(
                                                account = activeAccount,
                                                item = resItem,
                                                onClick = { openedMovie = resItem }
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                                if (nextUpItems.isNotEmpty()) {
                                    Text(
                                        text = "Berikutnya (Next Up)",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PxColors.TextPrimary
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(nextUpItems, key = { "next:${it.id}" }) { nextItem ->
                                            JellyfinResumeCard(
                                                account = activeAccount,
                                                item = nextItem,
                                                onClick = { openedMovie = nextItem }
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                                Text(
                                    text = "Terbaru di Server",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PxColors.TextPrimary
                                )
                            }
                        }
                    }

                    val displayedItems = if (onlyFavorites) libraryItems.filter { it.isFavorite } else libraryItems
                    items(displayedItems, key = { it.id }) { media ->
                        JellyfinPosterCard(
                            account = activeAccount,
                            item = media,
                            onClick = {
                                if (media.type == "Series") {
                                    openedSeries = media
                                } else {
                                    openedMovie = media
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    // Dialog Pilih/Tambah Server Jellyfin
    if (showServerSwitcher) {
        Dialog(onDismissRequest = { showServerSwitcher = false }) {
            Surface(
                color = PxColors.Surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, PxColors.Border)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Server Jellyfin", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = PxColors.TextPrimary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        accounts.forEach { acc ->
                            val isCurrent = acc.id == activeAccount.id
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        showServerSwitcher = false
                                        views = emptyList()
                                        selectedView = null
                                        onSelectAccount(acc.id)
                                    },
                                color = if (isCurrent) PxColors.SurfaceElevated else PxColors.Background,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (isCurrent) PxColors.Primary else PxColors.Border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(acc.serverName, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = PxColors.TextPrimary)
                                        Text("${acc.username} • ${acc.baseUrl}", fontSize = 11.sp, color = PxColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(
                                        onClick = {
                                            onRemoveAccount(acc.id)
                                            if (accounts.size <= 1) showServerSwitcher = false
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, "Hapus", tint = PxColors.Destructive, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            showServerSwitcher = false
                            showAddServerForm = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PxColors.Primary, contentColor = PxColors.OnPrimary)
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tambah Server Baru", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showStreamPolicyDialog) {
        JellyfinQuickStreamPolicyDialog(
            currentMode = defaultStreamMode,
            currentMbps = defaultBitrateMbps,
            onDismiss = { showStreamPolicyDialog = false },
            onSelect = { m, mbps ->
                onUpdateDefaultStreamMode(m, mbps)
                showStreamPolicyDialog = false
            }
        )
    }
}

@Composable
private fun JellyfinLoginView(
    deviceId: String,
    canCancel: Boolean,
    onCancel: () -> Unit,
    onLoginSuccess: (JellyfinServerAccount) -> Unit
) {
    val scope = rememberCoroutineScope()
    var serverUrl by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isConnecting by remember { mutableStateOf(false) }
    var isScanningLan by remember { mutableStateOf(false) }
    var discoveredServers by remember { mutableStateOf<List<DiscoveredJellyfinServer>>(emptyList()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var quickConnectInit by remember { mutableStateOf<QuickConnectInit?>(null) }

    // Auto-polling Quick Connect saat kode 6 digit sedang aktif
    LaunchedEffect(quickConnectInit?.secret) {
        val qc = quickConnectInit ?: return@LaunchedEffect
        while (quickConnectInit?.secret == qc.secret) {
            kotlinx.coroutines.delay(2_500L)
            val approved = JellyfinApiClient.pollQuickConnect(qc.baseUrl, qc.secret, deviceId).getOrDefault(false)
            if (approved) {
                isConnecting = true
                JellyfinApiClient.authenticateQuickConnect(qc, deviceId)
                    .onSuccess { acc ->
                        quickConnectInit = null
                        onLoginSuccess(acc)
                    }
                    .onFailure { err ->
                        errorMessage = err.message ?: "Gagal autentikasi Quick Connect"
                    }
                isConnecting = false
                break
            }
        }
    }

    // Auto-pindai server Jellyfin di Wi-Fi/LAN saat form dibuka (sama seperti Findroid)
    LaunchedEffect(Unit) {
        isScanningLan = true
        discoveredServers = JellyfinApiClient.discoverLocalServers()
        isScanningLan = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            color = PxColors.Surface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, PxColors.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        modifier = Modifier.size(40.dp),
                        color = PxColors.SurfaceElevated,
                        shape = RoundedCornerShape(11.dp),
                        border = BorderStroke(1.dp, PxColors.Border)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Dns, null, tint = PxColors.DirectPlayGreen, modifier = Modifier.size(20.dp))
                        }
                    }
                    Column {
                        Text("Hubungkan PX-Stream / Jellyfin", style = MaterialTheme.typography.headlineSmall, color = PxColors.TextPrimary)
                        Text("Akses pustaka anime & film langsung dari servermu", fontSize = 11.5.sp, color = PxColors.TextMuted)
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text("Alamat Server", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = PxColors.TextSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = { serverUrl = it },
                    placeholder = { Text("100.99.15.68:7805 atau IP LAN", color = PxColors.TextMuted, fontSize = 12.5.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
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

                // Hasil Auto-Discovery Server LAN/Wi-Fi ala Findroid
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            isScanningLan -> "Memindai server Jellyfin di Wi-Fi/LAN..."
                            discoveredServers.isNotEmpty() -> "Server ditemukan di jaringan lokal:"
                            else -> "Tidak ada server LAN terdeteksi otomatis"
                        },
                        fontSize = 11.sp,
                        color = if (discoveredServers.isNotEmpty()) PxColors.DirectPlayGreen else PxColors.TextMuted
                    )
                    Text(
                        text = if (isScanningLan) "..." else "Pindai Ulang",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PxColors.Primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(enabled = !isScanningLan) {
                                scope.launch {
                                    isScanningLan = true
                                    discoveredServers = JellyfinApiClient.discoverLocalServers()
                                    isScanningLan = false
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (discoveredServers.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        discoveredServers.forEach { srv ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { serverUrl = srv.address },
                                color = PxColors.Background,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (serverUrl == srv.address) PxColors.DirectPlayGreen else PxColors.Border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(srv.name, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = PxColors.TextPrimary)
                                        Text(srv.address, fontSize = 11.sp, color = PxColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text("Pilih", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PxColors.DirectPlayGreen)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text("Nama Pengguna", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = PxColors.TextSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    placeholder = { Text("Username Jellyfin", color = PxColors.TextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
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

                Spacer(modifier = Modifier.height(12.dp))

                Text("Kata Sandi", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = PxColors.TextSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    placeholder = { Text("Kosongkan jika tanpa sandi", color = PxColors.TextMuted) },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = PxColors.TextMuted
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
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

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(errorMessage.orEmpty(), color = PxColors.Destructive, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (canCancel) {
                        Button(
                            onClick = onCancel,
                            enabled = !isConnecting,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PxColors.SurfaceElevated,
                                contentColor = PxColors.TextPrimary
                            )
                        ) { Text("Batal") }
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                isConnecting = true
                                errorMessage = null
                                JellyfinApiClient.login(serverUrl, username, password, deviceId)
                                    .onSuccess { acc -> onLoginSuccess(acc) }
                                    .onFailure { err -> errorMessage = err.message ?: "Gagal terhubung ke server" }
                                isConnecting = false
                            }
                        },
                        enabled = !isConnecting,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PxColors.Primary,
                            contentColor = PxColors.OnPrimary
                        )
                    ) {
                        if (isConnecting) {
                            CircularProgressIndicator(
                                color = PxColors.OnPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Text("Masuk ke Server", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // LOGIN CEPAT QUICK CONNECT (KODE 6 DIGIT PX-STREAM v0.3.0 / JELLYFIN)
                Spacer(modifier = Modifier.height(10.dp))
                if (quickConnectInit != null) {
                    val qc = quickConnectInit!!
                    Surface(
                        color = PxColors.Background,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, PxColors.DirectPlayGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("KODE QUICK CONNECT", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = PxColors.DirectPlayGreen)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = qc.code.chunked(3).joinToString(" "),
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = PxColors.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Setujui kode ini di dashboard ${qc.serverName} (${qc.baseUrl})",
                                fontSize = 11.sp,
                                color = PxColors.TextMuted
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Batalkan Kode",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PxColors.Destructive,
                                modifier = Modifier.clickable { quickConnectInit = null }
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            scope.launch {
                                isConnecting = true
                                errorMessage = null
                                JellyfinApiClient.initiateQuickConnect(serverUrl, deviceId)
                                    .onSuccess { quickConnectInit = it }
                                    .onFailure { err -> errorMessage = err.message ?: "Quick Connect tidak tersedia" }
                                isConnecting = false
                            }
                        },
                        enabled = !isConnecting && serverUrl.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PxColors.SurfaceElevated,
                            contentColor = PxColors.DirectPlayGreen
                        ),
                        border = BorderStroke(1.dp, PxColors.Border)
                    ) {
                        Icon(Icons.Rounded.QrCode2, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Masuk dengan Kode Quick Connect (6 Digit)", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun JellyfinMovieDetailView(
    account: JellyfinServerAccount,
    item: JellyfinMediaItem,
    initialMode: JellyfinStreamMode,
    initialBitrateMbps: Int,
    isResolving: Boolean,
    onBack: () -> Unit,
    onNotify: (String) -> Unit,
    onPlay: (JellyfinStreamMode, Int, Int?, Int?, Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var detail by remember(item.id) { mutableStateOf(item) }
    var chosenMode by remember { mutableStateOf(initialMode) }
    var chosenMbps by remember { mutableIntStateOf(initialBitrateMbps) }
    var isDownloading by remember(item.id) { mutableStateOf(false) }
    var downloadProgress by remember(item.id) { mutableFloatStateOf(0f) }

    val audioTracks = remember(detail.streams) { detail.streams.filter { it.type == "Audio" } }
    val subTracks = remember(detail.streams) { detail.streams.filter { it.type == "Subtitle" } }
    var selectedAudioIdx by remember(audioTracks) {
        mutableStateOf(audioTracks.firstOrNull { it.isDefault }?.index ?: audioTracks.firstOrNull()?.index)
    }
    var selectedSubIdx by remember(subTracks) {
        mutableStateOf(subTracks.firstOrNull { it.isDefault }?.index)
    }

    LaunchedEffect(item.id) {
        JellyfinApiClient.getItemDetail(account, item.id).onSuccess { detail = it }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // Backdrop 16:9
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) {
            RemoteJellyfinImage(
                url = JellyfinApiClient.backdropImageUrl(account, detail),
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0x88000000), Color(0x22000000), PxColors.Background)
                        )
                    )
            )
            Box(modifier = Modifier.padding(14.dp)) {
                CircleIconAction(icon = Icons.AutoMirrored.Rounded.ArrowBack, onClick = onBack)
            }
        }

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            if (detail.seriesName.isNotBlank()) {
                Text(
                    text = "${detail.seriesName} ${detail.episodeCode}".trim(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = PxColors.DirectPlayGreen
                )
                Spacer(modifier = Modifier.height(2.dp))
            }
            Text(
                text = detail.name,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = PxColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))

            val metaParts = buildList {
                detail.productionYear?.let { add(it.toString()) }
                if (detail.durationLabel.isNotBlank()) add(detail.durationLabel)
                detail.communityRating?.let { add("★ %.1f".format(it)) }
                if (detail.techSummary.isNotBlank()) add(detail.techSummary)
            }
            if (metaParts.isNotEmpty()) {
                Text(
                    text = metaParts.joinToString("  •  "),
                    fontSize = 12.sp,
                    color = PxColors.TextSecondary
                )
            }

            // GENRE & STUDIO (AniList / .nfo dari PX-Stream v0.3.0)
            if (detail.genres.isNotEmpty() || detail.studios.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    detail.studios.forEach { st ->
                        SmallPillTag(text = st, active = true) {}
                    }
                    detail.genres.forEach { g ->
                        SmallPillTag(text = g, active = false) {}
                    }
                }
            }

            // TOMBOL 1-KETUK FAVORIT & SUDAH DITONTON (PX-Stream v0.3.0 / Jellyfin)
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            val nextFav = !detail.isFavorite
                            detail = detail.copy(isFavorite = nextFav)
                            scope.launch {
                                JellyfinApiClient.setFavorite(account, detail.id, nextFav)
                                    .onSuccess { onNotify(if (nextFav) "Ditambahkan ke Favorit Server" else "Dihapus dari Favorit Server") }
                                    .onFailure { detail = detail.copy(isFavorite = !nextFav) }
                            }
                        },
                    color = if (detail.isFavorite) PxColors.TranscodeAmber.copy(alpha = 0.16f) else PxColors.Surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (detail.isFavorite) PxColors.TranscodeAmber else PxColors.Border)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (detail.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = null,
                            tint = if (detail.isFavorite) PxColors.TranscodeAmber else PxColors.TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (detail.isFavorite) "Favorit" else "Tandai Favorit",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (detail.isFavorite) PxColors.TranscodeAmber else PxColors.TextPrimary
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            val nextPlayed = !detail.isPlayed
                            detail = detail.copy(isPlayed = nextPlayed)
                            scope.launch {
                                JellyfinApiClient.setPlayed(account, detail.id, nextPlayed)
                                    .onSuccess { onNotify(if (nextPlayed) "Ditandai sudah ditonton" else "Ditandai belum ditonton") }
                                    .onFailure { detail = detail.copy(isPlayed = !nextPlayed) }
                            }
                        },
                    color = if (detail.isPlayed) PxColors.DirectPlayGreen.copy(alpha = 0.16f) else PxColors.Surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (detail.isPlayed) PxColors.DirectPlayGreen else PxColors.Border)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (detail.isPlayed) PxColors.DirectPlayGreen else PxColors.TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (detail.isPlayed) "Sudah Ditonton" else "Tandai Selesai",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (detail.isPlayed) PxColors.DirectPlayGreen else PxColors.TextPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // PILIHAN MODE STREAMING: DIRECT PLAY vs TRANSCODE (Auto Direct Play Only untuk PX-Stream)
            SectionLabel("Mode Pemutaran")
            if (!detail.supportsTranscoding) {
                LaunchedEffect(detail.id) { chosenMode = JellyfinStreamMode.DIRECT_PLAY }
                Surface(
                    color = PxColors.DirectPlayGreen.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, PxColors.DirectPlayGreen),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("PX-Stream • Direct Play Native", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PxColors.DirectPlayGreen)
                            Text("Streaming berkas asli • 0% CPU transcoding", fontSize = 11.sp, color = PxColors.TextSecondary)
                        }
                        Text("✓", color = PxColors.DirectPlayGreen, fontWeight = FontWeight.ExtraBold)
                    }
                }
            } else Surface(
                color = PxColors.Surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, PxColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val directSelected = chosenMode == JellyfinStreamMode.DIRECT_PLAY
                        val transSelected = chosenMode == JellyfinStreamMode.TRANSCODE
                        ModeChoiceButton(
                            title = "Direct Play",
                            subtitle = "Asli • Tanpa Transcode",
                            selected = directSelected,
                            activeColor = PxColors.DirectPlayGreen,
                            modifier = Modifier.weight(1f)
                        ) { chosenMode = JellyfinStreamMode.DIRECT_PLAY }

                        ModeChoiceButton(
                            title = "Transcode",
                            subtitle = "Encode Ulang Server",
                            selected = transSelected,
                            activeColor = PxColors.TranscodeAmber,
                            modifier = Modifier.weight(1f)
                        ) { chosenMode = JellyfinStreamMode.TRANSCODE }
                    }

                    if (chosenMode == JellyfinStreamMode.TRANSCODE) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            JellyfinApiClient.transcodePresets.forEach { preset ->
                                val active = chosenMbps == preset.mbps
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { chosenMbps = preset.mbps },
                                    color = if (active) PxColors.TranscodeAmber else PxColors.SurfaceElevated,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "${preset.mbps} Mbps",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Color.Black else PxColors.TextPrimary,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // TOMBOL PUTAR
            Button(
                onClick = { onPlay(chosenMode, chosenMbps, selectedAudioIdx, selectedSubIdx, false) },
                enabled = !isResolving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PxColors.Primary,
                    contentColor = PxColors.OnPrimary
                )
            ) {
                if (isResolving) {
                    CircularProgressIndicator(color = PxColors.OnPrimary, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    val btnLabel = if (detail.playbackPositionMs > 15_000L) {
                        "Lanjutkan Putar (${formatMinSec(detail.playbackPositionMs)})"
                    } else {
                        "Putar Sekarang"
                    }
                    Text(btnLabel, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (detail.playbackPositionMs > 15_000L && !isResolving) {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { onPlay(chosenMode, chosenMbps, selectedAudioIdx, selectedSubIdx, true) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PxColors.Surface,
                        contentColor = PxColors.TextPrimary
                    ),
                    border = BorderStroke(1.dp, PxColors.Border)
                ) {
                    Text("Putar Ulang dari Awal", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    if (isDownloading) return@Button
                    scope.launch {
                        isDownloading = true
                        downloadProgress = 0f
                        onNotify("Mengunduh ${detail.name} ke penyimpanan lokal...")
                        JellyfinApiClient.downloadItemOffline(
                            context = context,
                            account = account,
                            item = detail
                        ) { p -> downloadProgress = p }
                            .onSuccess { savedName ->
                                onNotify("Tersimpan offline di Movies/PX-Player: $savedName")
                            }
                            .onFailure { err ->
                                onNotify(err.message ?: "Gagal mengunduh video dari Jellyfin")
                            }
                        isDownloading = false
                    }
                },
                enabled = !isDownloading && !isResolving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PxColors.Surface,
                    contentColor = PxColors.DirectPlayGreen
                ),
                border = BorderStroke(1.dp, if (isDownloading) PxColors.DirectPlayGreen else PxColors.Border)
            ) {
                if (isDownloading) {
                    CircularProgressIndicator(
                        color = PxColors.DirectPlayGreen,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Mengunduh Offline (${(downloadProgress * 100).toInt()}%)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Unduh Offline (Movies/PX-Player)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            if (isDownloading) {
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { downloadProgress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = PxColors.DirectPlayGreen,
                    trackColor = PxColors.SurfaceElevated
                )
            }

            if (detail.overview.isNotBlank()) {
                SectionLabel("Sinopsis")
                Text(
                    text = detail.overview,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = PxColors.TextSecondary
                )
            }

            if (audioTracks.size > 1) {
                SectionLabel("Trek Audio (${audioTracks.size})")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    audioTracks.forEach { t ->
                        LibraryChip(t.displayTitle, selectedAudioIdx == t.index) { selectedAudioIdx = t.index }
                    }
                }
            }

            if (subTracks.isNotEmpty()) {
                SectionLabel("Subtitle (${subTracks.size})")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LibraryChip("Mati", selectedSubIdx == null) { selectedSubIdx = null }
                    subTracks.forEach { t ->
                        LibraryChip(t.displayTitle, selectedSubIdx == t.index) { selectedSubIdx = t.index }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun JellyfinSeriesDetailView(
    account: JellyfinServerAccount,
    series: JellyfinMediaItem,
    streamMode: JellyfinStreamMode,
    bitrateMbps: Int,
    isResolving: Boolean,
    onBack: () -> Unit,
    onOpenStreamPolicy: () -> Unit,
    onNotify: (String) -> Unit,
    onPlayEpisode: (JellyfinMediaItem, List<JellyfinMediaItem>, Int) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var seasons by remember { mutableStateOf<List<JellyfinMediaItem>>(emptyList()) }
    var selectedSeason by remember { mutableStateOf<JellyfinMediaItem?>(null) }
    var episodes by remember { mutableStateOf<List<JellyfinMediaItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var downloadingEpisodeId by remember { mutableStateOf<String?>(null) }
    var episodeDownloadProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(series.id) {
        isLoading = true
        JellyfinApiClient.getSeasons(account, series.id).onSuccess { loaded ->
            seasons = loaded
            selectedSeason = loaded.firstOrNull()
        }
        isLoading = false
    }

    LaunchedEffect(series.id, selectedSeason?.id) {
        val seasonId = selectedSeason?.id
        if (seasons.isNotEmpty() && seasonId == null) return@LaunchedEffect
        isLoading = true
        JellyfinApiClient.getEpisodes(account, series.id, seasonId).onSuccess {
            episodes = it
        }
        isLoading = false
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Header Series
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                CircleIconAction(icon = Icons.AutoMirrored.Rounded.ArrowBack, onClick = onBack)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(series.name, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = PxColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = listOfNotNull(series.productionYear?.toString(), "${episodes.size} Episode").joinToString(" • "),
                        fontSize = 11.5.sp,
                        color = PxColors.TextMuted
                    )
                }
            }

            val badgeText = if (streamMode == JellyfinStreamMode.TRANSCODE) "Transcode ${bitrateMbps}M" else "Direct Play"
            val badgeCol = if (streamMode == JellyfinStreamMode.TRANSCODE) PxColors.TranscodeAmber else PxColors.DirectPlayGreen
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenStreamPolicy),
                color = badgeCol.copy(alpha = 0.16f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, badgeCol)
            ) {
                Text(
                    text = "$badgeText ▾",
                    color = badgeCol,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        if (seasons.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                seasons.forEach { s ->
                    LibraryChip(s.name, selectedSeason?.id == s.id) { selectedSeason = s }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (isLoading || isResolving) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PxColors.Primary, strokeWidth = 2.5.dp, modifier = Modifier.size(32.dp))
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(episodes, key = { _, ep -> ep.id }) { idx, ep ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .clickable { onPlayEpisode(ep, episodes, idx) },
                        color = PxColors.Surface,
                        shape = RoundedCornerShape(13.dp),
                        border = BorderStroke(1.dp, PxColors.Border)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(114.dp)
                                    .height(64.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            ) {
                                RemoteJellyfinImage(
                                    url = JellyfinApiClient.backdropImageUrl(account, ep, maxWidth = 360),
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (ep.durationLabel.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(4.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xD9000000))
                                            .padding(horizontal = 5.dp, vertical = 1.5.dp)
                                    ) {
                                        Text(ep.durationLabel, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (ep.progressFraction > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .fillMaxWidth()
                                            .height(3.dp)
                                            .background(Color(0x99262626))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(ep.progressFraction)
                                                .fillMaxHeight()
                                                .background(PxColors.DirectPlayGreen)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                val epNum = ep.episodeNumber?.let { "$it. " }.orEmpty()
                                Text(
                                    text = "$epNum${ep.name}",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PxColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                if (ep.overview.isNotBlank()) {
                                    Text(
                                        text = ep.overview,
                                        fontSize = 11.sp,
                                        color = PxColors.TextMuted,
                                        maxLines = 2,
                                        lineHeight = 15.sp,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else if (ep.techSummary.isNotBlank()) {
                                    Text(ep.techSummary, fontSize = 11.sp, color = PxColors.TextMuted)
                                }
                            }

                            Spacer(modifier = Modifier.width(4.dp))
                            val isThisDownloading = downloadingEpisodeId == ep.id
                            IconButton(
                                onClick = {
                                    if (downloadingEpisodeId != null) return@IconButton
                                    scope.launch {
                                        downloadingEpisodeId = ep.id
                                        episodeDownloadProgress = 0f
                                        onNotify("Mengunduh ${ep.name} untuk ditonton offline...")
                                        JellyfinApiClient.downloadItemOffline(
                                            context = context,
                                            account = account,
                                            item = ep
                                        ) { p -> episodeDownloadProgress = p }
                                            .onSuccess { savedName ->
                                                onNotify("Tersimpan offline: $savedName")
                                            }
                                            .onFailure { err ->
                                                onNotify(err.message ?: "Gagal mengunduh episode")
                                            }
                                        downloadingEpisodeId = null
                                    }
                                },
                                enabled = downloadingEpisodeId == null,
                                modifier = Modifier.size(34.dp)
                            ) {
                                if (isThisDownloading) {
                                    CircularProgressIndicator(
                                        progress = { episodeDownloadProgress.coerceIn(0.05f, 1f) },
                                        color = PxColors.DirectPlayGreen,
                                        strokeWidth = 2.2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = "Unduh Offline",
                                        tint = PxColors.TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JellyfinResumeCard(
    account: JellyfinServerAccount,
    item: JellyfinMediaItem,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(204.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        color = PxColors.Surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, PxColors.Border)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                RemoteJellyfinImage(
                    url = JellyfinApiClient.backdropImageUrl(account, item, maxWidth = 480),
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xD9FFFFFF)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(20.dp))
                }
                if (item.progressFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(Color(0x99262626))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(item.progressFraction)
                                .fillMaxHeight()
                                .background(PxColors.DirectPlayGreen)
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                val title = if (item.seriesName.isNotBlank()) item.seriesName else item.name
                val sub = if (item.seriesName.isNotBlank()) "${item.episodeCode} • ${item.name}" else item.durationLabel
                Text(title, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = PxColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (sub.isNotBlank()) {
                    Text(sub, fontSize = 10.5.sp, color = PxColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun JellyfinPosterCard(
    account: JellyfinServerAccount,
    item: JellyfinMediaItem,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(11.dp))
                .border(1.dp, PxColors.Border, RoundedCornerShape(11.dp))
        ) {
            RemoteJellyfinImage(
                url = JellyfinApiClient.primaryImageUrl(account, item, maxWidth = 340),
                modifier = Modifier.fillMaxSize()
            )
            if (item.videoResolutionLabel.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xCC000000))
                        .padding(horizontal = 5.dp, vertical = 1.5.dp)
                ) {
                    Text(item.videoResolutionLabel, color = Color.White, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (item.isPlayed) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(PxColors.DirectPlayGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Check, null, tint = Color.Black, modifier = Modifier.size(12.dp))
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.name,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = PxColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        val sub = item.productionYear?.toString() ?: if (item.type == "Series") "Serial" else ""
        if (sub.isNotBlank()) {
            Text(sub, fontSize = 10.5.sp, color = PxColors.TextMuted, maxLines = 1)
        }
    }
}

@Composable
private fun ModeChoiceButton(
    title: String,
    subtitle: String,
    selected: Boolean,
    activeColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .pxPressClickable(pressedScale = 0.96f, onClick = onClick),
        color = if (selected) activeColor.copy(alpha = 0.16f) else PxColors.Background,
        shape = RoundedCornerShape(11.dp),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) activeColor else PxColors.Border)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (selected) activeColor else PxColors.TextPrimary)
            Text(subtitle, fontSize = 10.5.sp, color = PxColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun LibraryChip(label: String, selected: Boolean, onClick: () -> Unit) {
    SmallPillTag(text = label, active = selected, onClick = onClick)
}

@Composable
private fun JellyfinQuickStreamPolicyDialog(
    currentMode: JellyfinStreamMode,
    currentMbps: Int,
    onDismiss: () -> Unit,
    onSelect: (JellyfinStreamMode, Int) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = PxColors.Surface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, PxColors.Border)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Mode Streaming Jellyfin", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = PxColors.TextPrimary)
                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    color = PxColors.SurfaceElevated,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        val isDirect = currentMode == JellyfinStreamMode.DIRECT_PLAY
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(JellyfinStreamMode.DIRECT_PLAY, currentMbps) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Direct Play (Tanpa Transcode)", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = if (isDirect) PxColors.DirectPlayGreen else PxColors.TextPrimary)
                                Text("Putar berkas asli server • Kualitas penuh", fontSize = 11.sp, color = PxColors.TextMuted)
                            }
                            if (isDirect) Text("✓", color = PxColors.DirectPlayGreen, fontWeight = FontWeight.Bold)
                        }

                        JellyfinApiClient.transcodePresets.forEach { p ->
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = PxColors.Divider)
                            val active = currentMode == JellyfinStreamMode.TRANSCODE && currentMbps == p.mbps
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(JellyfinStreamMode.TRANSCODE, p.mbps) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Transcode • ${p.label}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (active) PxColors.TranscodeAmber else PxColors.TextPrimary)
                                    Text("Encode ulang HLS H.264/AAC", fontSize = 11.sp, color = PxColors.TextMuted)
                                }
                                if (active) Text("✓", color = PxColors.TranscodeAmber, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RemoteJellyfinImage(
    url: String,
    modifier: Modifier = Modifier
) {
    var bitmap by remember(url) { mutableStateOf<Bitmap?>(JellyfinImageCache.get(url)) }

    LaunchedEffect(url) {
        if (bitmap == null && url.isNotBlank()) {
            bitmap = JellyfinImageCache.load(url)
        }
    }

    Box(
        modifier = modifier.background(PxColors.SurfaceElevated),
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
            Icon(Icons.Rounded.Movie, null, tint = PxColors.TextMuted.copy(alpha = 0.4f), modifier = Modifier.size(26.dp))
        }
    }
}

private fun formatMinSec(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}
