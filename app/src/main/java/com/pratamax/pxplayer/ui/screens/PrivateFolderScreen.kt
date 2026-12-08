package com.pratamax.pxplayer.ui.screens

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pratamax.pxplayer.core.sources.LocalVideoItem
import com.pratamax.pxplayer.ui.components.CircleIconAction
import com.pratamax.pxplayer.ui.theme.PxColors

@Composable
fun PrivateFolderScreen(
    hasPinConfigured: Boolean,
    privateVideos: List<LocalVideoItem>,
    onVerifyPin: (String) -> Boolean,
    onSaveNewPin: (String) -> Unit,
    onPlayPrivateVideo: (LocalVideoItem) -> Unit,
    onRestoreVideoToPublic: (LocalVideoItem) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var isUnlocked by remember { mutableStateOf(false) }
    var isSettingNewPin by remember { mutableStateOf(!hasPinConfigured) }
    var firstPinDraft by remember { mutableStateOf<String?>(null) }
    var enteredPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val deviceCredentialLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            isUnlocked = true
            errorMsg = null
        }
    }

    val keyguardManager = remember {
        context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    }
    val canUseDeviceLock = remember(keyguardManager) {
        keyguardManager?.isDeviceSecure == true
    }

    BackHandler { onBack() }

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleIconAction(icon = Icons.AutoMirrored.Rounded.ArrowBack, onClick = onBack)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "FOLDER PRIVAT",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = PxColors.TextPrimary
                    )
                    Text(
                        text = if (isUnlocked) "${privateVideos.size} video terlindungi" else "Terkunci dengan PIN / Biometrik",
                        fontSize = 11.5.sp,
                        color = PxColors.TextMuted
                    )
                }
            }
            if (isUnlocked) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            isSettingNewPin = true
                            firstPinDraft = null
                            enteredPin = ""
                            isUnlocked = false
                        },
                    color = PxColors.Surface,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, PxColors.Border)
                ) {
                    Text(
                        text = "Ganti PIN",
                        color = PxColors.TextPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (!isUnlocked) {
            // PIN SETUP / UNLOCK KEYPAD
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    modifier = Modifier.size(56.dp),
                    color = PxColors.SurfaceElevated,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, PxColors.Border)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = PxColors.DirectPlayGreen,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                val promptTitle = when {
                    isSettingNewPin && firstPinDraft == null -> "Buat PIN Folder Privat (4 Digit)"
                    isSettingNewPin && firstPinDraft != null -> "Ulangi PIN untuk Konfirmasi"
                    else -> "Masukkan PIN Folder Privat"
                }
                Text(
                    text = promptTitle,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = PxColors.TextPrimary,
                    textAlign = TextAlign.Center
                )
                if (errorMsg != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = errorMsg.orEmpty(),
                        fontSize = 12.sp,
                        color = PxColors.Destructive
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 4 PIN Dots
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    repeat(4) { idx ->
                        val filled = idx < enteredPin.length
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(if (filled) PxColors.Primary else Color.Transparent)
                                .border(1.5.dp, if (filled) PxColors.Primary else PxColors.TextMuted, CircleShape)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(26.dp))

                fun onDigit(d: String) {
                    if (enteredPin.length >= 4) return
                    errorMsg = null
                    val next = enteredPin + d
                    enteredPin = next
                    if (next.length == 4) {
                        if (isSettingNewPin) {
                            val draft = firstPinDraft
                            if (draft == null) {
                                firstPinDraft = next
                                enteredPin = ""
                            } else if (draft == next) {
                                onSaveNewPin(next)
                                isSettingNewPin = false
                                isUnlocked = true
                                enteredPin = ""
                            } else {
                                errorMsg = "PIN tidak cocok, coba lagi"
                                firstPinDraft = null
                                enteredPin = ""
                            }
                        } else {
                            if (onVerifyPin(next)) {
                                isUnlocked = true
                                enteredPin = ""
                            } else {
                                errorMsg = "PIN salah"
                                enteredPin = ""
                            }
                        }
                    }
                }

                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("BIO", "0", "DEL")
                )
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                            row.forEach { key ->
                                when (key) {
                                    "BIO" -> {
                                        if (!isSettingNewPin && canUseDeviceLock) {
                                            Surface(
                                                modifier = Modifier
                                                    .size(64.dp)
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        @Suppress("DEPRECATION")
                                                        val intent = keyguardManager?.createConfirmDeviceCredentialIntent(
                                                            "Buka Folder Privat",
                                                            "Verifikasi sidik jari atau kunci layar untuk membuka video privat"
                                                        )
                                                        if (intent != null) {
                                                            deviceCredentialLauncher.launch(intent)
                                                        }
                                                    },
                                                color = PxColors.Surface,
                                                shape = CircleShape,
                                                border = BorderStroke(1.dp, PxColors.Border)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(Icons.Rounded.Fingerprint, "Biometrik", tint = PxColors.DirectPlayGreen, modifier = Modifier.size(26.dp))
                                                }
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.size(64.dp))
                                        }
                                    }
                                    "DEL" -> {
                                        Surface(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    if (enteredPin.isNotEmpty()) {
                                                        enteredPin = enteredPin.dropLast(1)
                                                    }
                                                },
                                            color = PxColors.Surface,
                                            shape = CircleShape,
                                            border = BorderStroke(1.dp, PxColors.Border)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.AutoMirrored.Rounded.Backspace, "Hapus", tint = PxColors.TextPrimary, modifier = Modifier.size(22.dp))
                                            }
                                        }
                                    }
                                    else -> {
                                        Surface(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(CircleShape)
                                                .clickable { onDigit(key) },
                                            color = PxColors.Surface,
                                            shape = CircleShape,
                                            border = BorderStroke(1.dp, PxColors.Border)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = key,
                                                    fontSize = 20.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = PxColors.TextPrimary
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
        } else {
            // UNLOCKED PRIVATE VIDEOS LIST
            if (privateVideos.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.LockOpen, null, tint = PxColors.TextMuted, modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Folder Privat Masih Kosong", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = PxColors.TextPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Ketuk menu ⋮ pada video mana saja di tab Lokal lalu pilih \"Sembunyikan ke Folder Privat\".",
                        fontSize = 12.sp,
                        color = PxColors.TextMuted,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(privateVideos, key = { it.uri.toString() }) { video ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .clickable { onPlayPrivateVideo(video) },
                            color = PxColors.Surface,
                            shape = RoundedCornerShape(13.dp),
                            border = BorderStroke(1.dp, PxColors.Border)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    modifier = Modifier.size(44.dp),
                                    color = PxColors.SurfaceElevated,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Movie, null, tint = PxColors.DirectPlayGreen, modifier = Modifier.size(22.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = video.title,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PxColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${video.folderName} • ${video.resolutionLabel.ifBlank { "Video" }}",
                                        fontSize = 11.sp,
                                        color = PxColors.TextMuted
                                    )
                                }
                                IconButton(
                                    onClick = { onRestoreVideoToPublic(video) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Visibility,
                                        contentDescription = "Keluarkan dari Privat",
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
