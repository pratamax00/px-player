package com.pratamax.pxplayer.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.pratamax.pxplayer.core.network.NetworkBrowserClient
import com.pratamax.pxplayer.core.network.NetworkMediaEntry
import com.pratamax.pxplayer.core.storage.NetworkProtocol
import com.pratamax.pxplayer.core.storage.NetworkServerConfig
import com.pratamax.pxplayer.ui.components.CircleIconAction
import com.pratamax.pxplayer.ui.components.SmallPillTag
import com.pratamax.pxplayer.ui.theme.PxColors
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun NetworkBrowserScreen(
    servers: List<NetworkServerConfig>,
    onAddServer: (NetworkServerConfig) -> Unit,
    onRemoveServer: (String) -> Unit,
    onPlayNetworkVideo: (title: String, uri: Uri, headers: Map<String, String>) -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var showAddDialog by remember { mutableStateOf(false) }
    var activeServer by remember { mutableStateOf<NetworkServerConfig?>(null) }
    var pathStack by remember { mutableStateOf<List<String>>(emptyList()) }
    var entries by remember { mutableStateOf<List<NetworkMediaEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun loadDir(srv: NetworkServerConfig, targetUrl: String?) {
        scope.launch {
            isLoading = true
            errorMessage = null
            NetworkBrowserClient.listDirectory(srv, targetUrl)
                .onSuccess { (resolvedUrl, list) ->
                    entries = list
                    if (pathStack.isEmpty() || pathStack.last() != resolvedUrl) {
                        pathStack = pathStack + resolvedUrl
                    }
                }
                .onFailure { err ->
                    errorMessage = err.message ?: "Gagal membuka folder jaringan"
                }
            isLoading = false
        }
    }

    BackHandler {
        when {
            activeServer != null && pathStack.size > 1 -> {
                val prev = pathStack.dropLast(1)
                pathStack = prev
                loadDir(activeServer!!, prev.last())
            }
            activeServer != null -> {
                activeServer = null
                pathStack = emptyList()
                entries = emptyList()
                errorMessage = null
            }
            else -> onBack()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PxColors.Background)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                CircleIconAction(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    onClick = {
                        if (activeServer != null && pathStack.size > 1) {
                            val prev = pathStack.dropLast(1)
                            pathStack = prev
                            loadDir(activeServer!!, prev.last())
                        } else if (activeServer != null) {
                            activeServer = null
                            pathStack = emptyList()
                            entries = emptyList()
                            errorMessage = null
                        } else {
                            onBack()
                        }
                    }
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = activeServer?.name?.uppercase() ?: "JARINGAN LOKAL (LAN/NAS)",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = PxColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = pathStack.lastOrNull() ?: "SMB Windows Share • WebDAV • HTTP Folder",
                        fontSize = 11.sp,
                        color = PxColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (activeServer == null) {
                CircleIconAction(icon = Icons.Rounded.Add, tint = PxColors.DirectPlayGreen) {
                    showAddDialog = true
                }
            } else {
                CircleIconAction(icon = Icons.Rounded.Refresh) {
                    loadDir(activeServer!!, pathStack.lastOrNull())
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (activeServer == null) {
            if (servers.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.Lan, null, tint = PxColors.DirectPlayGreen, modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Belum Ada Server Jaringan", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = PxColors.TextPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Putar video langsung dari folder sharing PC (SMB), NAS, router, atau WebDAV di Wi-Fi rumah tanpa copy file ke HP.",
                        fontSize = 12.sp,
                        color = PxColors.TextMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PxColors.Primary, contentColor = PxColors.OnPrimary)
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tambah Server Jaringan", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(servers, key = { it.id }) { srv ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    activeServer = srv
                                    pathStack = emptyList()
                                    loadDir(srv, null)
                                },
                            color = PxColors.Surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, PxColors.Border)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    modifier = Modifier.size(42.dp),
                                    color = PxColors.SurfaceElevated,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Lan, null, tint = PxColors.DirectPlayGreen, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(srv.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PxColors.TextPrimary)
                                    val sub = buildString {
                                        append(srv.protocol.name)
                                        append(" • ")
                                        append(srv.hostOrUrl)
                                        if (srv.sharePath.isNotBlank()) append("/${srv.sharePath}")
                                    }
                                    Text(sub, fontSize = 11.sp, color = PxColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(
                                    onClick = { onRemoveServer(srv.id) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, "Hapus", tint = PxColors.Destructive, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // DIRECTORY BROWSER
            if (isLoading) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PxColors.Primary, strokeWidth = 2.5.dp, modifier = Modifier.size(32.dp))
                }
            } else if (errorMessage != null) {
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("Gagal Terhubung", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = PxColors.TextPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(errorMessage.orEmpty(), fontSize = 12.sp, color = PxColors.Destructive, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { loadDir(activeServer!!, pathStack.lastOrNull()) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PxColors.Primary, contentColor = PxColors.OnPrimary)
                    ) { Text("Coba Lagi", fontWeight = FontWeight.Bold) }
                }
            } else if (entries.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text("Tidak ada folder atau video di lokasi ini.", color = PxColors.TextMuted, fontSize = 13.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(entries, key = { it.fullPathOrUrl }) { entry ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .clickable {
                                    if (entry.isDirectory) {
                                        loadDir(activeServer!!, entry.fullPathOrUrl)
                                    } else {
                                        onPlayNetworkVideo(
                                            entry.name,
                                            Uri.parse(entry.fullPathOrUrl),
                                            entry.httpHeaders
                                        )
                                    }
                                },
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
                                        Icon(
                                            imageVector = if (entry.isDirectory) Icons.Rounded.Folder else Icons.Rounded.Movie,
                                            contentDescription = null,
                                            tint = if (entry.isDirectory) PxColors.Primary else PxColors.DirectPlayGreen,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.name,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PxColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = if (entry.isDirectory) {
                                        "Folder Jaringan"
                                    } else if (entry.sizeBytes > 0L) {
                                        "%.1f MB".format(entry.sizeBytes / (1024f * 1024f))
                                    } else {
                                        entry.name.substringAfterLast('.', "VIDEO").uppercase()
                                    }
                                    Text(sub, fontSize = 11.sp, color = PxColors.TextMuted)
                                }
                                if (entry.isDirectory) {
                                    Icon(Icons.Rounded.ChevronRight, null, tint = PxColors.TextMuted, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var protocol by remember { mutableStateOf(NetworkProtocol.SMB) }
        var name by remember { mutableStateOf("") }
        var hostOrUrl by remember { mutableStateOf("") }
        var sharePath by remember { mutableStateOf("") }
        var username by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }

        Dialog(onDismissRequest = { showAddDialog = false }) {
            Surface(
                color = PxColors.Surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, PxColors.Border)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Tambah Server Jaringan", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PxColors.TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallPillTag("SMB / PC", protocol == NetworkProtocol.SMB) { protocol = NetworkProtocol.SMB }
                        SmallPillTag("WebDAV", protocol == NetworkProtocol.WEBDAV) { protocol = NetworkProtocol.WEBDAV }
                        SmallPillTag("HTTP", protocol == NetworkProtocol.HTTP_INDEX) { protocol = NetworkProtocol.HTTP_INDEX }
                    }
                    val tfColors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = PxColors.Background,
                        unfocusedContainerColor = PxColors.Background,
                        focusedBorderColor = PxColors.Primary,
                        unfocusedBorderColor = PxColors.Border,
                        focusedTextColor = PxColors.TextPrimary,
                        unfocusedTextColor = PxColors.TextPrimary
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = { Text("Nama (mis. PC Rumah / NAS)", color = PxColors.TextMuted, fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = tfColors
                    )
                    OutlinedTextField(
                        value = hostOrUrl,
                        onValueChange = { hostOrUrl = it },
                        placeholder = {
                            Text(
                                text = when (protocol) {
                                    NetworkProtocol.SMB -> "IP / Host (mis. 192.168.1.5)"
                                    NetworkProtocol.WEBDAV -> "http://192.168.1.5:5005/dav/"
                                    NetworkProtocol.HTTP_INDEX -> "http://192.168.1.5:8080/movies/"
                                },
                                color = PxColors.TextMuted,
                                fontSize = 12.sp
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = tfColors
                    )
                    if (protocol == NetworkProtocol.SMB) {
                        OutlinedTextField(
                            value = sharePath,
                            onValueChange = { sharePath = it },
                            placeholder = { Text("Nama Share Folder (mis. Movies)", color = PxColors.TextMuted, fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = tfColors
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            placeholder = { Text("User (opsional)", color = PxColors.TextMuted, fontSize = 11.5.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                            colors = tfColors
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            placeholder = { Text("Sandi", color = PxColors.TextMuted, fontSize = 11.5.sp) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                            colors = tfColors
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showAddDialog = false },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PxColors.SurfaceElevated, contentColor = PxColors.TextPrimary)
                        ) { Text("Batal") }
                        Button(
                            onClick = {
                                if (hostOrUrl.isBlank()) return@Button
                                onAddServer(
                                    NetworkServerConfig(
                                        id = UUID.randomUUID().toString(),
                                        name = name.trim().ifBlank { hostOrUrl.trim() },
                                        protocol = protocol,
                                        hostOrUrl = hostOrUrl.trim(),
                                        sharePath = sharePath.trim(),
                                        username = username.trim(),
                                        password = password
                                    )
                                )
                                showAddDialog = false
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PxColors.Primary, contentColor = PxColors.OnPrimary)
                        ) { Text("Simpan", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}
