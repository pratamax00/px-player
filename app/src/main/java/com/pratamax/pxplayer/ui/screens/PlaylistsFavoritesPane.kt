package com.pratamax.pxplayer.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.pratamax.pxplayer.core.sources.LocalVideoItem
import com.pratamax.pxplayer.core.storage.CustomPlaylist
import com.pratamax.pxplayer.ui.components.CircleIconAction
import com.pratamax.pxplayer.ui.theme.PxColors

@Composable
fun PlaylistsFavoritesPane(
    allVideos: List<LocalVideoItem>,
    favoriteUris: List<String>,
    playlists: List<CustomPlaylist>,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onRemoveFromPlaylist: (String, String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onPlayVideos: (LocalVideoItem, List<LocalVideoItem>) -> Unit
) {
    val videoByUri = remember(allVideos) { allVideos.associateBy { it.uri.toString() } }
    val favoriteVideos = remember(allVideos, favoriteUris) {
        favoriteUris.mapNotNull { videoByUri[it] }
    }

    var openedCollectionId by remember { mutableStateOf<String?>(null) } // "FAVORITES" or playlist.id
    var showCreateDialog by remember { mutableStateOf(false) }

    if (openedCollectionId != null) {
        val isFav = openedCollectionId == "FAVORITES"
        val activePlaylist = if (isFav) null else playlists.firstOrNull { it.id == openedCollectionId }
        val itemsList = if (isFav) {
            favoriteVideos
        } else {
            activePlaylist?.videoUris?.mapNotNull { videoByUri[it] }.orEmpty()
        }
        val headerTitle = if (isFav) "Video Favorit" else activePlaylist?.name ?: "Playlist"

        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircleIconAction(icon = Icons.AutoMirrored.Rounded.ArrowBack) { openedCollectionId = null }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(headerTitle, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PxColors.TextPrimary)
                    Text("${itemsList.size} video", fontSize = 11.5.sp, color = PxColors.TextMuted)
                }
            }
            if (itemsList.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Belum ada video di koleksi ini.", color = PxColors.TextMuted, fontSize = 13.sp)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(itemsList, key = { it.uri.toString() }) { v ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .clickable { onPlayVideos(v, itemsList) },
                            color = PxColors.Surface,
                            shape = RoundedCornerShape(13.dp),
                            border = BorderStroke(1.dp, PxColors.Border)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    modifier = Modifier.size(40.dp),
                                    color = PxColors.SurfaceElevated,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Movie, null, tint = PxColors.DirectPlayGreen, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(v.cleanTitle, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = PxColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${v.folderName} • ${v.durationLabel}", fontSize = 11.sp, color = PxColors.TextMuted)
                                }
                                IconButton(
                                    onClick = {
                                        if (isFav) onToggleFavorite(v.uri.toString())
                                        else activePlaylist?.let { onRemoveFromPlaylist(it.id, v.uri.toString()) }
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, "Hapus", tint = PxColors.TextMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "favorites_card") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .clickable { openedCollectionId = "FAVORITES" },
                color = PxColors.Surface,
                shape = RoundedCornerShape(13.dp),
                border = BorderStroke(1.dp, PxColors.Border)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(42.dp),
                        color = PxColors.TranscodeAmber.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Star, null, tint = PxColors.TranscodeAmber, modifier = Modifier.size(22.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Video Favorit", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = PxColors.TextPrimary)
                        Text("${favoriteVideos.size} video ditandai bintang", fontSize = 11.5.sp, color = PxColors.TextMuted)
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = PxColors.TextMuted, modifier = Modifier.size(20.dp))
                }
            }
        }

        item(key = "create_playlist_btn") {
            Button(
                onClick = { showCreateDialog = true },
                modifier = Modifier.fillMaxWidth().height(42.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PxColors.SurfaceElevated,
                    contentColor = PxColors.TextPrimary
                )
            ) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Buat Playlist Kustom Baru", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        items(playlists, key = { it.id }) { pl ->
            val count = pl.videoUris.count { it in videoByUri }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .clickable { openedCollectionId = pl.id },
                color = PxColors.Surface,
                shape = RoundedCornerShape(13.dp),
                border = BorderStroke(1.dp, PxColors.Border)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(42.dp),
                        color = PxColors.SurfaceElevated,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, null, tint = PxColors.DirectPlayGreen, modifier = Modifier.size(24.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(pl.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PxColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("$count video", fontSize = 11.5.sp, color = PxColors.TextMuted)
                    }
                    IconButton(onClick = { onDeletePlaylist(pl.id) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, "Hapus Playlist", tint = PxColors.Destructive, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showCreateDialog = false }) {
            Surface(
                color = PxColors.Surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, PxColors.Border)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Buat Playlist Baru", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PxColors.TextPrimary)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = { Text("Nama playlist (mis. Tonton Nanti)", color = PxColors.TextMuted, fontSize = 12.5.sp) },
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
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showCreateDialog = false },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PxColors.SurfaceElevated, contentColor = PxColors.TextPrimary)
                        ) { Text("Batal") }
                        Button(
                            onClick = {
                                if (name.isNotBlank()) {
                                    onCreatePlaylist(name.trim())
                                    showCreateDialog = false
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PxColors.Primary, contentColor = PxColors.OnPrimary)
                        ) { Text("Buat", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}

@Composable
fun AddToPlaylistDialog(
    playlists: List<CustomPlaylist>,
    onSelectPlaylist: (String) -> Unit,
    onCreateAndAdd: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newName by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = PxColors.Surface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, PxColors.Border)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Tambah ke Playlist", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PxColors.TextPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                if (playlists.isNotEmpty()) {
                    playlists.forEachIndexed { idx, pl ->
                        if (idx > 0) HorizontalDivider(color = PxColors.Divider)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectPlaylist(pl.id) }
                                .padding(vertical = 11.dp, horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(pl.name, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = PxColors.TextPrimary)
                            Text("${pl.videoUris.size} video", fontSize = 11.sp, color = PxColors.TextMuted)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = PxColors.Divider)
                    Spacer(modifier = Modifier.height(10.dp))
                }
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = { Text("Atau buat playlist baru...", color = PxColors.TextMuted, fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PxColors.SurfaceElevated, contentColor = PxColors.TextPrimary)
                    ) { Text("Tutup") }
                    Button(
                        onClick = { if (newName.isNotBlank()) onCreateAndAdd(newName.trim()) },
                        enabled = newName.isNotBlank(),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PxColors.Primary, contentColor = PxColors.OnPrimary)
                    ) { Text("Buat & Tambah", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                }
            }
        }
    }
}
