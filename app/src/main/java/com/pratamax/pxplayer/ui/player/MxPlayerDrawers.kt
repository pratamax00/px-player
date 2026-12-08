package com.pratamax.pxplayer.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pratamax.pxplayer.core.storage.PxPlayerSettings
import com.pratamax.pxplayer.ui.theme.PxColors

enum class MxDrawerPage {
    NONE,
    MAIN_GRID,
    DISPLAY_SETTINGS,
    EQUALIZER,
    SLEEP_TIMER,
    BOOKMARKS,
    PLAYLIST
}

data class VideoBookmark(
    val id: String,
    val positionMs: Long,
    val label: String
)

val EQ_PRESET_NAMES = listOf(
    "Normal (Datar)",
    "Bass Boost",
    "Vokal & Dialog",
    "Sinema / Film",
    "Rock",
    "Pop"
)

/**
 * Container panel kanan semi-transparan identik referensi MX Player (2.jpeg - 13.jpeg)
 * sehingga latar video tetap terlihat samar di belakang menu.
 */
@Composable
fun MxSemiTransparentRightDrawer(
    visible: Boolean,
    elapsedText: String,
    batteryClockText: String,
    hasActiveAlertDot: Boolean,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    if (!visible) return

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x55000000))
            .clickable(onClick = onDismiss)
    ) {
        // Sudut kiri atas: waktu berlalu
        if (elapsedText.isNotBlank()) {
            Text(
                text = elapsedText,
                color = Color(0xCCFFFFFF),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 14.dp, top = 10.dp)
            )
        }

        // Panel kanan semi-transparan
        Surface(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .fillMaxWidth(0.56f)
                .clickable(enabled = false) {},
            color = Color(0xD90E0E11),
            shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp),
            border = BorderStroke(1.dp, Color(0x40FFFFFF))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                if (batteryClockText.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hasActiveAlertDot) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEF4444))
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = batteryClockText,
                            color = Color(0xB3FFFFFF),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
                content()
            }
        }
    }
}

/**
 * Menu Grid 4 kolom ala MX Player (referensi 2.jpeg).
 */
@Composable
fun MxMainToolsGridContent(
    longPressSpeed: Float,
    eqActive: Boolean,
    sleepTimerLabel: String?,
    repeatMode: Int,
    nightMode: Boolean,
    hasPlaylist: Boolean,
    onAspectRatio: () -> Unit,
    onCycleLongPressSpeed: () -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onOpenPlaylist: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onCaptureScreenshot: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleNightMode: () -> Unit,
    onToggleOrientation: () -> Unit,
    onShare: () -> Unit,
    onShowMediaInfo: () -> Unit,
    onLockScreen: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Alat Pemutar",
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )

        // Baris 1 (4 ikon)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            MxGridToolButton(Icons.Rounded.AspectRatio, "Aspek Rasio", onClick = onAspectRatio)
            MxGridToolButton(
                icon = Icons.Rounded.FastForward,
                label = "Speed ${longPressSpeed}X",
                showRedDot = longPressSpeed != 2.0f,
                onClick = onCycleLongPressSpeed
            )
            MxGridToolButton(Icons.Rounded.Tune, "Pengaturan\nTampilan", onClick = onOpenDisplaySettings)
            MxGridToolButton(
                icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                label = "Daftar Putar",
                enabled = hasPlaylist,
                onClick = onOpenPlaylist
            )
        }

        // Baris 2 (4 ikon)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            MxGridToolButton(
                icon = Icons.Rounded.Equalizer,
                label = "Ekualiser",
                active = eqActive,
                onClick = onOpenEqualizer
            )
            MxGridToolButton(
                icon = Icons.Rounded.Bedtime,
                label = sleepTimerLabel ?: "Pewaktu\nTidur",
                active = sleepTimerLabel != null,
                showRedDot = sleepTimerLabel != null,
                onClick = onOpenSleepTimer
            )
            MxGridToolButton(Icons.Rounded.Bookmark, "Bookmark", onClick = onOpenBookmarks)
            MxGridToolButton(Icons.Rounded.CameraAlt, "Screenshot", onClick = onCaptureScreenshot)
        }

        // Baris 3 (4 ikon)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            val repLabel = when (repeatMode) {
                1 -> "Ulangi 1"
                2 -> "Ulangi Semua"
                else -> "Ulangi"
            }
            MxGridToolButton(
                icon = Icons.Rounded.Repeat,
                label = repLabel,
                active = repeatMode != 0,
                onClick = onCycleRepeat
            )
            MxGridToolButton(
                icon = Icons.Rounded.Nightlight,
                label = "Mode Malam",
                active = nightMode,
                onClick = onToggleNightMode
            )
            MxGridToolButton(Icons.Rounded.ScreenRotation, "Rotasi Layar", onClick = onToggleOrientation)
            MxGridToolButton(Icons.Rounded.Info, "Informasi", onClick = onShowMediaInfo)
        }

        // Baris 4 (aksi tambahan)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            MxGridToolButton(Icons.Rounded.Share, "Bagikan", onClick = onShare)
            MxGridToolButton(Icons.Rounded.Lock, "Kunci Layar", onClick = onLockScreen)
            Spacer(modifier = Modifier.width(68.dp))
            Spacer(modifier = Modifier.width(68.dp))
        }
    }
}

@Composable
private fun MxGridToolButton(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    showRedDot: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val alpha = if (enabled) 1f else 0.35f
    Column(
        modifier = Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = if (active) PxColors.DirectPlayGreen.copy(alpha = 0.22f) else Color(0x33FFFFFF),
                border = BorderStroke(1.dp, if (active) PxColors.DirectPlayGreen else Color(0x44FFFFFF))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (active) PxColors.DirectPlayGreen else Color.White.copy(alpha = alpha),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (showRedDot) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444))
                )
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = if (enabled) 0.9f else 0.4f),
            fontSize = 10.sp,
            lineHeight = 12.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Pengaturan Tampilan 4 Tab (Layar | Kendali | Navigasi | Teks) persis referensi MX Player (4.jpeg - 11.jpeg).
 */
@Composable
fun MxDisplaySettingsDrawerContent(
    settings: PxPlayerSettings,
    currentBrightness: Float,
    onBrightnessChange: (Float) -> Unit,
    onUpdateSettings: (PxPlayerSettings) -> Unit,
    onBack: () -> Unit
) {
    var tabIdx by remember { mutableIntStateOf(0) }
    val tabs = listOf("Layar", "Kendali", "Navigasi", "Teks")

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(32.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali", tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(6.dp))
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                tabs.forEachIndexed { idx, title ->
                    val sel = idx == tabIdx
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { tabIdx = idx }
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = title,
                            color = if (sel) Color.White else Color(0xFF8A8A8A),
                            fontSize = 13.sp,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .width(34.dp)
                                .height(2.dp)
                                .background(if (sel) Color.White else Color.Transparent)
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = Color(0x28FFFFFF))
        Spacer(modifier = Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (tabIdx) {
                // TAB 0: LAYAR (SS 4 & 5)
                0 -> {
                    MxDrawerCheckRow(
                        label = "Tampilkan Baterai & Jam di OSD",
                        checked = settings.showBatteryClock
                    ) { onUpdateSettings(settings.copy(showBatteryClock = !settings.showBatteryClock)) }

                    MxDrawerCheckRow(
                        label = "Tampilkan Waktu Berlalu di Sudut Kiri",
                        checked = settings.showElapsedCorner
                    ) { onUpdateSettings(settings.copy(showElapsedCorner = !settings.showElapsedCorner)) }

                    MxDrawerCheckRow(
                        label = "Letakkan Bilah Kemajuan di Bawah Tombol",
                        checked = settings.seekbarBelowControls
                    ) { onUpdateSettings(settings.copy(seekbarBelowControls = !settings.seekbarBelowControls)) }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Kecerahan Layar", color = Color.White, fontSize = 12.5.sp)
                            Text("${(currentBrightness * 100).toInt()}%", color = PxColors.DirectPlayGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = currentBrightness,
                            onValueChange = onBrightnessChange,
                            valueRange = 0.05f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color(0x44FFFFFF)
                            )
                        )
                    }
                }

                // TAB 1: KENDALI (SS 6 & 7)
                1 -> {
                    MxDrawerCheckRow(
                        label = "Geser Horizontal (Mencari Posisi)",
                        checked = settings.swipeSeekEnabled
                    ) { onUpdateSettings(settings.copy(swipeSeekEnabled = !settings.swipeSeekEnabled)) }

                    MxDrawerCheckRow(
                        label = "Geser Kanan (Volume & Boost 200%)",
                        checked = settings.volumeSwipeEnabled
                    ) { onUpdateSettings(settings.copy(volumeSwipeEnabled = !settings.volumeSwipeEnabled)) }

                    MxDrawerCheckRow(
                        label = "Geser Kiri (Kecerahan Layar)",
                        checked = settings.brightnessSwipeEnabled
                    ) { onUpdateSettings(settings.copy(brightnessSwipeEnabled = !settings.brightnessSwipeEnabled)) }

                    MxDrawerCheckRow(
                        label = "Cubit 2 Jari (Perbesaran Video)",
                        checked = settings.pinchZoomEnabled
                    ) { onUpdateSettings(settings.copy(pinchZoomEnabled = !settings.pinchZoomEnabled)) }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Sembunyikan Otomatis OSD", color = Color.White, fontSize = 12.5.sp)
                            Text("${settings.osdAutoHideSec} detik", color = PxColors.DirectPlayGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = settings.osdAutoHideSec.toFloat(),
                            onValueChange = { onUpdateSettings(settings.copy(osdAutoHideSec = it.toInt().coerceIn(2, 8))) },
                            valueRange = 2f..8f,
                            steps = 5,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color(0x44FFFFFF)
                            )
                        )
                    }
                }

                // TAB 2: NAVIGASI (SS 8)
                2 -> {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Interval Ketuk Ganda (FF/RW)", color = Color.White, fontSize = 12.5.sp)
                            Text("${settings.doubleTapSeekSec} detik", color = PxColors.DirectPlayGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = settings.doubleTapSeekSec.toFloat(),
                            onValueChange = {
                                val snapped = ((it / 5f).toInt() * 5).coerceIn(5, 30)
                                onUpdateSettings(settings.copy(doubleTapSeekSec = snapped))
                            },
                            valueRange = 5f..30f,
                            steps = 4,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color(0x44FFFFFF)
                            )
                        )
                    }

                    MxDrawerCheckRow(
                        label = "Tampilkan Tombol Sebelum / Berikut",
                        checked = settings.showPrevNextButtons
                    ) { onUpdateSettings(settings.copy(showPrevNextButtons = !settings.showPrevNextButtons)) }
                }

                // TAB 3: TEKS / SUBTITLE (SS 9, 10, 11)
                else -> {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Ukuran Subtitle", color = Color.White, fontSize = 12.5.sp)
                            Text("${settings.subtitleScalePercent}%", color = PxColors.DirectPlayGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = settings.subtitleScalePercent.toFloat(),
                            onValueChange = { onUpdateSettings(settings.copy(subtitleScalePercent = it.toInt().coerceIn(60, 180))) },
                            valueRange = 60f..180f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color(0x44FFFFFF)
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Warna Teks", color = Color.White, fontSize = 12.5.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("#FFFFFF", "#FACC15", "#38BDF8", "#4ADE80").forEach { hex ->
                                val c = Color(android.graphics.Color.parseColor(hex))
                                val sel = settings.subtitleColorHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .border(if (sel) 2.5.dp else 1.dp, if (sel) PxColors.DirectPlayGreen else Color(0x66FFFFFF), CircleShape)
                                        .clickable { onUpdateSettings(settings.copy(subtitleColorHex = hex)) }
                                )
                            }
                        }
                    }

                    MxDrawerCheckRow(
                        label = "Teks Tebal (Bold)",
                        checked = settings.subtitleBold
                    ) { onUpdateSettings(settings.copy(subtitleBold = !settings.subtitleBold)) }

                    MxDrawerCheckRow(
                        label = "Tepian / Outline Hitam",
                        checked = settings.subtitleOutlineEnabled
                    ) { onUpdateSettings(settings.copy(subtitleOutlineEnabled = !settings.subtitleOutlineEnabled)) }

                    MxDrawerCheckRow(
                        label = "Kotak Latar Belakang Subtitle",
                        checked = settings.subtitleBgEnabled
                    ) { onUpdateSettings(settings.copy(subtitleBgEnabled = !settings.subtitleBgEnabled)) }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Batas Bawah Subtitle", color = Color.White, fontSize = 12.5.sp)
                            Text("${settings.subtitleBottomPaddingPercent}%", color = PxColors.DirectPlayGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = settings.subtitleBottomPaddingPercent.toFloat(),
                            onValueChange = { onUpdateSettings(settings.copy(subtitleBottomPaddingPercent = it.toInt().coerceIn(2, 25))) },
                            valueRange = 2f..25f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color(0x44FFFFFF)
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MxDrawerCheckRow(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            modifier = Modifier.size(19.dp),
            shape = RoundedCornerShape(5.dp),
            color = if (checked) Color.White else Color.Transparent,
            border = BorderStroke(1.5.dp, if (checked) Color.White else Color(0x88FFFFFF))
        ) {
            if (checked) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Check, null, tint = Color.Black, modifier = Modifier.size(13.dp))
                }
            }
        }
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.5.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun MxEqualizerDrawerContent(
    selectedPreset: Int,
    onSelectPreset: (Int) -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        MxDrawerHeader("Ekualiser Audio (5-Band)", onBack)
        Spacer(modifier = Modifier.height(8.dp))
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EQ_PRESET_NAMES.forEachIndexed { idx, name ->
                val sel = idx == selectedPreset
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectPreset(idx) },
                    color = if (sel) PxColors.DirectPlayGreen.copy(alpha = 0.2f) else Color(0x1EFFFFFF),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (sel) PxColors.DirectPlayGreen else Color(0x28FFFFFF))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = name,
                            color = if (sel) PxColors.DirectPlayGreen else Color.White,
                            fontSize = 13.sp,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                        )
                        if (sel) Text("✓", color = PxColors.DirectPlayGreen, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun MxSleepTimerDrawerContent(
    remainingMinutes: Int?,
    stopAtEndOfVideo: Boolean,
    onSelectMinutes: (Int?) -> Unit,
    onToggleEndOfVideo: () -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        MxDrawerHeader("Pewaktu Tidur", onBack)
        Spacer(modifier = Modifier.height(8.dp))
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val presets = listOf(
                null to "Mati",
                15 to "15 Menit",
                30 to "30 Menit",
                45 to "45 Menit",
                60 to "60 Menit",
                90 to "90 Menit"
            )
            presets.forEach { (mins, label) ->
                val sel = !stopAtEndOfVideo && remainingMinutes == mins
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectMinutes(mins) },
                    color = if (sel) PxColors.DirectPlayGreen.copy(alpha = 0.2f) else Color(0x1EFFFFFF),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (sel) PxColors.DirectPlayGreen else Color(0x28FFFFFF))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(label, color = if (sel) PxColors.DirectPlayGreen else Color.White, fontSize = 13.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium)
                        if (sel) Text("✓", color = PxColors.DirectPlayGreen, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleEndOfVideo),
                color = if (stopAtEndOfVideo) PxColors.TranscodeAmber.copy(alpha = 0.2f) else Color(0x1EFFFFFF),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (stopAtEndOfVideo) PxColors.TranscodeAmber else Color(0x28FFFFFF))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Berhenti di Akhir Video", color = if (stopAtEndOfVideo) PxColors.TranscodeAmber else Color.White, fontSize = 13.sp, fontWeight = if (stopAtEndOfVideo) FontWeight.Bold else FontWeight.Medium)
                    if (stopAtEndOfVideo) Text("✓", color = PxColors.TranscodeAmber, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun MxBookmarksDrawerContent(
    bookmarks: List<VideoBookmark>,
    currentPositionLabel: String,
    onAddBookmark: () -> Unit,
    onJumpBookmark: (Long) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MxDrawerHeader("Bookmark Video", onBack)
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAddBookmark),
                color = Color.White,
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Add, null, tint = Color.Black, modifier = Modifier.size(14.dp))
                    Text("Tandai $currentPositionLabel", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        if (bookmarks.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Belum ada bookmark pada video ini.", color = Color(0xFF999999), fontSize = 12.sp)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(bookmarks, key = { _, b -> b.id }) { _, bm ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onJumpBookmark(bm.positionMs) },
                        color = Color(0x1EFFFFFF),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0x28FFFFFF))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bm.label, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                Text("Ketuk untuk lompat ke menit ini", color = Color(0xFF999999), fontSize = 10.5.sp)
                            }
                            IconButton(onClick = { onDeleteBookmark(bm.id) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.DeleteOutline, "Hapus", tint = PxColors.Destructive, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MxPlaylistDrawerContent(
    titles: List<String>,
    currentIndex: Int,
    onSelectIndex: (Int) -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        MxDrawerHeader("Daftar Putar (${titles.size})", onBack)
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(titles) { idx, title ->
                val active = idx == currentIndex
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectIndex(idx) },
                    color = if (active) PxColors.DirectPlayGreen.copy(alpha = 0.2f) else Color(0x1EFFFFFF),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (active) PxColors.DirectPlayGreen else Color(0x28FFFFFF))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${idx + 1}. ",
                            color = if (active) PxColors.DirectPlayGreen else Color(0xFF888888),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = title,
                            color = if (active) PxColors.DirectPlayGreen else Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MxDrawerHeader(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.size(30.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali", tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(title, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
    }
}
