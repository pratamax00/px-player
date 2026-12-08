package com.pratamax.pxplayer.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.pratamax.pxplayer.BuildConfig
import com.pratamax.pxplayer.core.storage.DecoderMode
import com.pratamax.pxplayer.core.storage.JellyfinStreamMode
import com.pratamax.pxplayer.core.storage.MediaSourceMode
import com.pratamax.pxplayer.core.storage.PxPlayerSettings
import com.pratamax.pxplayer.ui.components.SectionLabel
import com.pratamax.pxplayer.ui.theme.PxColors

@Composable
fun SettingsScreen(
    settings: PxPlayerSettings,
    historyCount: Int,
    isCheckingUpdate: Boolean,
    updateStatusMessage: String?,
    onUpdateSettings: (PxPlayerSettings) -> Unit,
    onResetSettings: () -> Unit,
    onClearHistory: () -> Unit,
    onCheckUpdate: () -> Unit
) {
    var infoDialogContent by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showThemePicker by remember { mutableStateOf(false) }
    var showStartupSourcePicker by remember { mutableStateOf(false) }
    var showLocalViewPicker by remember { mutableStateOf(false) }
    var showDecoderPicker by remember { mutableStateOf(false) }
    var showSeekSecPicker by remember { mutableStateOf(false) }
    var showHoldSpeedPicker by remember { mutableStateOf(false) }
    var showJellyfinModePicker by remember { mutableStateOf(false) }
    var showBitratePicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PxColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "SETELAN",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = PxColors.TextPrimary
        )
        Text(
            text = "Tema tampilan, dekoder pemutar, gestur sentuh, dan streaming",
            fontSize = 12.sp,
            color = PxColors.TextMuted
        )
        Spacer(modifier = Modifier.height(12.dp))

        // 1. TAMPILAN & PUSTAKA AWAL
        SectionLabel("Tampilan & Pustaka")
        Surface(
            color = PxColors.Surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, PxColors.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                val (themeLabel, themeDesc) = when (settings.themeMode.uppercase()) {
                    "LIGHT" -> "Terang" to "Light (#F8FAFC)"
                    "DARK" -> "Gelap" to "Dark (#0F1115)"
                    "SYSTEM" -> "Sistem" to "Mengikuti tema perangkat"
                    else -> "AMOLED" to "Hitam Pekat (#000000)"
                }
                SettingRowItem(
                    title = "Tema Tampilan",
                    subtitle = themeDesc,
                    badge = themeLabel,
                    badgeBg = PxColors.Primary,
                    badgeFg = PxColors.OnPrimary
                ) { showThemePicker = true }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = PxColors.Divider)

                val sourceBadge = when (settings.preferredSource) {
                    MediaSourceMode.LOCAL -> "Lokal"
                    MediaSourceMode.JELLYFIN -> "Jellyfin"
                    MediaSourceMode.UNSET -> "Tanya Awal"
                }
                SettingRowItem(
                    title = "Pustaka Saat Dibuka",
                    subtitle = "Sumber pustaka utama ketika aplikasi dibuka",
                    badge = sourceBadge,
                    badgeBg = PxColors.SurfaceElevated,
                    badgeFg = PxColors.TextPrimary
                ) { showStartupSourcePicker = true }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = PxColors.Divider)

                val localViewBadge = if (settings.defaultLocalView == "ALL_VIDEOS") "Semua Video" else "Folder"
                SettingRowItem(
                    title = "Tampilan Pustaka Lokal",
                    subtitle = "Kelompokkan per folder atau tampilkan semua video",
                    badge = localViewBadge,
                    badgeBg = PxColors.SurfaceElevated,
                    badgeFg = PxColors.TextPrimary
                ) { showLocalViewPicker = true }
            }
        }

        // 2. DEKODER & PEMUTAR
        SectionLabel("Dekoder & Pemutar")
        Surface(
            color = PxColors.Surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, PxColors.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                val decBadge = when (settings.decoderMode) {
                    DecoderMode.HW_PLUS -> "HW+"
                    DecoderMode.HW -> "HW"
                    DecoderMode.SW -> "SW"
                }
                val decSub = when (settings.decoderMode) {
                    DecoderMode.HW_PLUS -> "Akselerasi hardware + fallback ekstensi"
                    DecoderMode.HW -> "Murni decoder hardware sistem"
                    DecoderMode.SW -> "Prioritas decoder software"
                }
                SettingRowItem(
                    title = "Dekoder Default",
                    subtitle = decSub,
                    badge = decBadge,
                    badgeBg = PxColors.Primary,
                    badgeFg = PxColors.OnPrimary
                ) { showDecoderPicker = true }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = PxColors.Divider)

                SettingToggleRowItem(
                    title = "Lanjutkan Otomatis (Resume)",
                    subtitle = "Lanjutkan video dari menit terakhir ditonton",
                    checked = settings.autoResume,
                    onCheckedChange = { onUpdateSettings(settings.copy(autoResume = it)) },
                    onInfoClick = {
                        infoDialogContent = "Lanjutkan Otomatis" to
                            "Menyimpan posisi detik terakhir setiap video baik di Lokal maupun Jellyfin."
                    }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = PxColors.Divider)

                SettingToggleRowItem(
                    title = "Auto-Orientasi Pintar",
                    subtitle = "Video potret otomatis tegak, film landscape otomatis miring",
                    checked = settings.smartAutoOrientation,
                    onCheckedChange = { onUpdateSettings(settings.copy(smartAutoOrientation = it)) },
                    onInfoClick = {
                        infoDialogContent = "Auto-Orientasi Pintar" to
                            "Mendeteksi rasio video secara otomatis saat diputar: video potret (9:16) langsung tampil potret, film landscape (16:9) langsung landscape."
                    }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = PxColors.Divider)

                SettingToggleRowItem(
                    title = "Penguat Suara 200%",
                    subtitle = "Perkeras volume sisi kanan melebihi 100% hingga 200%",
                    checked = settings.volumeBoostEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(volumeBoostEnabled = it)) },
                    onInfoClick = {
                        infoDialogContent = "Penguat Suara 200%" to
                            "Menggunakan LoudnessEnhancer untuk meningkatkan volume audio film yang suaranya kecil hingga 200%."
                    }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = PxColors.Divider)

                SettingToggleRowItem(
                    title = "Putar Audio Latar Belakang",
                    subtitle = "Tetap putar suara saat berpindah aplikasi",
                    checked = settings.backgroundPlayDefault,
                    onCheckedChange = { onUpdateSettings(settings.copy(backgroundPlayDefault = it)) },
                    onInfoClick = {
                        infoDialogContent = "Putar Latar Belakang" to
                            "Tetap memutar audio video di latar belakang ketika aplikasi diminimalkan."
                    }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = PxColors.Divider)

                SettingToggleRowItem(
                    title = "Otomatis Picture-in-Picture (PiP)",
                    subtitle = "Kecilkan ke jendela melayang saat tekan tombol Home",
                    checked = settings.autoPip,
                    onCheckedChange = { onUpdateSettings(settings.copy(autoPip = it)) },
                    onInfoClick = {
                        infoDialogContent = "Otomatis PiP" to
                            "Memasuki mode layar melayang secara otomatis saat keluar ke layar utama ketika video sedang berputar."
                    }
                )
            }
        }

        // 3. GESTUR SENTUH PEMUTAR
        SectionLabel("Gestur Sentuh Pemutar")
        Surface(
            color = PxColors.Surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, PxColors.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                SettingRowItem(
                    title = "Lompatan Ketuk Ganda",
                    subtitle = "Ketuk 2x sisi kiri/kanan layar untuk mundur/maju",
                    badge = "${settings.doubleTapSeekSec} dtk",
                    badgeBg = PxColors.SurfaceElevated,
                    badgeFg = PxColors.TextPrimary
                ) { showSeekSecPicker = true }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = PxColors.Divider)

                SettingRowItem(
                    title = "Kecepatan Ketuk & Tahan",
                    subtitle = "Tahan jari di layar untuk mempercepat sementara",
                    badge = "${settings.longPressSpeed}x",
                    badgeBg = PxColors.SurfaceElevated,
                    badgeFg = PxColors.TextPrimary
                ) { showHoldSpeedPicker = true }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = PxColors.Divider)

                SettingToggleRowItem(
                    title = "Geser Horizontal untuk Seek",
                    subtitle = "Usap kiri/kanan di layar untuk menggeser waktu video",
                    checked = settings.swipeSeekEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(swipeSeekEnabled = it)) },
                    onInfoClick = {
                        infoDialogContent = "Geser Horizontal (Swipe Seek)" to
                            "Usap jari secara horizontal pada video untuk mencari adegan secara cepat dan presisi."
                    }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = PxColors.Divider)

                SettingToggleRowItem(
                    title = "Cubit 2 Jari untuk Zoom",
                    subtitle = "Perbesar atau perkecil video dari 50% hingga 250%",
                    checked = settings.pinchZoomEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(pinchZoomEnabled = it)) },
                    onInfoClick = {
                        infoDialogContent = "Cubit untuk Zoom" to
                            "Gunakan dua jari untuk memperbesar video dan satu jari untuk menggeser area yang diperbesar."
                    }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = PxColors.Divider)

                SettingToggleRowItem(
                    title = "Ingat Kecerahan Layar",
                    subtitle = "Simpan level brightness terakhir khusus jendela pemutar",
                    checked = settings.rememberBrightness,
                    onCheckedChange = { onUpdateSettings(settings.copy(rememberBrightness = it)) },
                    onInfoClick = {
                        infoDialogContent = "Ingat Kecerahan" to
                            "Menjaga tingkat kecerahan jendela pemutar tetap konsisten pada video berikutnya."
                    }
                )
            }
        }

        // 4. JELLYFIN STREAMING
        SectionLabel("Jellyfin Streaming")
        Surface(
            color = PxColors.Surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, PxColors.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                val jfBadge = when (settings.jellyfinStreamMode) {
                    JellyfinStreamMode.DIRECT_PLAY -> "Direct Play"
                    JellyfinStreamMode.SMART_AUTO -> "Auto"
                    JellyfinStreamMode.TRANSCODE -> "Transcode"
                }
                val jfBg = if (settings.jellyfinStreamMode == JellyfinStreamMode.TRANSCODE) {
                    PxColors.TranscodeAmber
                } else PxColors.DirectPlayGreen
                SettingRowItem(
                    title = "Mode Streaming Default",
                    subtitle = "Tetap bisa diganti per-film atau di dalam pemutar",
                    badge = jfBadge,
                    badgeBg = jfBg,
                    badgeFg = Color.Black
                ) { showJellyfinModePicker = true }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = PxColors.Divider)

                SettingRowItem(
                    title = "Kualitas Transcode Default",
                    subtitle = "Digunakan saat mode Transcode dipilih",
                    badge = "${settings.transcodeMaxBitrateMbps} Mbps",
                    badgeBg = PxColors.SurfaceElevated,
                    badgeFg = PxColors.TextPrimary
                ) { showBitratePicker = true }
            }
        }

        // 5. PEMELIHARAAN & PEMBARUAN
        SectionLabel("Informasi & Pemeliharaan")
        Surface(
            color = PxColors.Surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, PxColors.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                SettingRowItem(
                    title = "Periksa Pembaruan",
                    subtitle = updateStatusMessage ?: "v${BuildConfig.VERSION_NAME} (GitHub Releases)",
                    badge = if (isCheckingUpdate) "Mengecek..." else "Periksa",
                    badgeBg = PxColors.SurfaceElevated,
                    badgeFg = PxColors.TextPrimary
                ) {
                    if (!isCheckingUpdate) onCheckUpdate()
                }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = PxColors.Divider)

                SettingNavRowItem(
                    title = "Bersihkan Riwayat Lokal",
                    subtitle = "$historyCount riwayat posisi tontonan tersimpan",
                    onClick = onClearHistory
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = PxColors.Divider)

                SettingRowItem(
                    title = "Kembalikan Setelan Awal",
                    subtitle = "Reset preferensi pemutar tanpa menghapus akun server",
                    badge = "Reset",
                    badgeBg = PxColors.SurfaceElevated,
                    badgeFg = PxColors.Destructive
                ) { onResetSettings() }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = "PX-Player v${BuildConfig.VERSION_NAME} • MIT Open Source",
            fontSize = 11.sp,
            color = PxColors.TextMuted,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 24.dp)
        )
    }

    infoDialogContent?.let { (title, message) ->
        Dialog(onDismissRequest = { infoDialogContent = null }) {
            Surface(
                color = PxColors.Surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, PxColors.Border)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = PxColors.TextPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(message, style = MaterialTheme.typography.bodyMedium, color = PxColors.TextSecondary)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { infoDialogContent = null },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PxColors.Primary, contentColor = PxColors.OnPrimary)
                    ) { Text("Tutup", fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }

    if (showThemePicker) {
        OptionPickerDialog(
            title = "Pilih Tema Tampilan",
            options = listOf(
                PickerOption("AMOLED", "AMOLED", "#000000 • Hitam Pekat OLED", swatchColor = Color(0xFF000000)),
                PickerOption("DARK", "Gelap (Dark)", "#0F1115 • Abu Gelap Lembut", swatchColor = Color(0xFF181B22)),
                PickerOption("LIGHT", "Terang (Light)", "#F8FAFC • Bersih & Cerah", swatchColor = Color(0xFFF8FAFC)),
                PickerOption("SYSTEM", "Sistem (Auto)", "Ikuti mode gelap perangkat", badgeText = "A")
            ),
            selectedKey = settings.themeMode,
            onDismiss = { showThemePicker = false },
            onSelect = { key ->
                onUpdateSettings(settings.copy(themeMode = key))
                showThemePicker = false
            }
        )
    }

    if (showStartupSourcePicker) {
        OptionPickerDialog(
            title = "Pustaka Saat Dibuka",
            options = listOf(
                PickerOption("LOCAL", "Penyimpanan Lokal", "Langsung buka daftar folder video di HP", badgeText = "HP"),
                PickerOption("JELLYFIN", "Jellyfin Server", "Langsung buka pustaka server Jellyfin", badgeText = "JF"),
                PickerOption("UNSET", "Tampilkan Pilihan di Awal", "Tampilkan layar pilih Lokal atau Jellyfin", badgeText = "?")
            ),
            selectedKey = settings.preferredSource.name,
            onDismiss = { showStartupSourcePicker = false },
            onSelect = { key ->
                val mode = runCatching { MediaSourceMode.valueOf(key) }.getOrDefault(MediaSourceMode.LOCAL)
                onUpdateSettings(settings.copy(preferredSource = mode))
                showStartupSourcePicker = false
            }
        )
    }

    if (showLocalViewPicker) {
        OptionPickerDialog(
            title = "Tampilan Pustaka Lokal",
            options = listOf(
                PickerOption("FOLDERS", "Daftar Folder (MX Style)", "Kelompokkan video berdasarkan folder", badgeText = "FD"),
                PickerOption("ALL_VIDEOS", "Semua Video", "Tampilkan seluruh berkas video langsung", badgeText = "ALL")
            ),
            selectedKey = settings.defaultLocalView,
            onDismiss = { showLocalViewPicker = false },
            onSelect = { key ->
                onUpdateSettings(settings.copy(defaultLocalView = key))
                showLocalViewPicker = false
            }
        )
    }

    if (showDecoderPicker) {
        OptionPickerDialog(
            title = "Pilih Dekoder Default",
            options = listOf(
                PickerOption("HW_PLUS", "HW+ (Direkomendasikan)", "Hardware decoder + ekstensi fallback", badgeText = "HW+"),
                PickerOption("HW", "HW (Hardware)", "Murni decoder hardware bawaan HP", badgeText = "HW"),
                PickerOption("SW", "SW (Software)", "Prioritas software renderer", badgeText = "SW")
            ),
            selectedKey = settings.decoderMode.name,
            onDismiss = { showDecoderPicker = false },
            onSelect = { key ->
                val mode = runCatching { DecoderMode.valueOf(key) }.getOrDefault(DecoderMode.HW_PLUS)
                onUpdateSettings(settings.copy(decoderMode = mode))
                showDecoderPicker = false
            }
        )
    }

    if (showSeekSecPicker) {
        OptionPickerDialog(
            title = "Lompatan Ketuk Ganda",
            options = listOf(5, 10, 15, 30).map { sec ->
                PickerOption(sec.toString(), "$sec Detik", "Lompat $sec detik saat ketuk 2x", badgeText = "${sec}s")
            },
            selectedKey = settings.doubleTapSeekSec.toString(),
            onDismiss = { showSeekSecPicker = false },
            onSelect = { key ->
                onUpdateSettings(settings.copy(doubleTapSeekSec = key.toIntOrNull() ?: 10))
                showSeekSecPicker = false
            }
        )
    }

    if (showHoldSpeedPicker) {
        OptionPickerDialog(
            title = "Kecepatan Ketuk & Tahan",
            options = listOf(
                PickerOption("1.5", "1.5x Cepat", "Percepat 1.5x selama jari ditahan", badgeText = "1.5"),
                PickerOption("2.0", "2.0x Cepat", "Percepat 2.0x selama jari ditahan", badgeText = "2x"),
                PickerOption("3.0", "3.0x Ekstra Cepat", "Percepat 3.0x selama jari ditahan", badgeText = "3x")
            ),
            selectedKey = settings.longPressSpeed.toString(),
            onDismiss = { showHoldSpeedPicker = false },
            onSelect = { key ->
                onUpdateSettings(settings.copy(longPressSpeed = key.toFloatOrNull() ?: 2.0f))
                showHoldSpeedPicker = false
            }
        )
    }

    if (showJellyfinModePicker) {
        OptionPickerDialog(
            title = "Mode Streaming Jellyfin",
            options = listOf(
                PickerOption("DIRECT_PLAY", "Direct Play (Tanpa Transcode)", "Putar berkas asli server secara langsung", swatchColor = Color(0xFF22C55E)),
                PickerOption("SMART_AUTO", "Auto Pintar", "Direct Play bila didukung, fallback transcode otomatis", badgeText = "A"),
                PickerOption("TRANSCODE", "Transcode", "Encode ulang video sesuai kualitas bitrate", swatchColor = Color(0xFFF59E0B))
            ),
            selectedKey = settings.jellyfinStreamMode.name,
            onDismiss = { showJellyfinModePicker = false },
            onSelect = { key ->
                val mode = runCatching { JellyfinStreamMode.valueOf(key) }.getOrDefault(JellyfinStreamMode.DIRECT_PLAY)
                onUpdateSettings(settings.copy(jellyfinStreamMode = mode))
                showJellyfinModePicker = false
            }
        )
    }

    if (showBitratePicker) {
        OptionPickerDialog(
            title = "Kualitas Transcode Default",
            options = listOf(
                PickerOption("20", "1080p • 20 Mbps (Tinggi)", "Kualitas tinggi untuk Wi-Fi cepat", badgeText = "20M"),
                PickerOption("8", "1080p • 8 Mbps (Standar)", "Rekomendasi kualitas & kelancaran", badgeText = "8M"),
                PickerOption("4", "720p • 4 Mbps (Hemat)", "Seimbang untuk jaringan menengah", badgeText = "4M"),
                PickerOption("2", "480p • 2 Mbps (Seluler)", "Hemat data untuk sinyal lemah", badgeText = "2M")
            ),
            selectedKey = settings.transcodeMaxBitrateMbps.toString(),
            onDismiss = { showBitratePicker = false },
            onSelect = { key ->
                onUpdateSettings(settings.copy(transcodeMaxBitrateMbps = key.toIntOrNull() ?: 8))
                showBitratePicker = false
            }
        )
    }
}

@Composable
private fun SettingRowItem(
    title: String,
    subtitle: String,
    badge: String,
    badgeBg: Color,
    badgeFg: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = PxColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, fontSize = 11.sp, color = PxColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 82.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(badgeBg)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(badge, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = badgeFg, maxLines = 1)
        }
    }
}

@Composable
private fun SettingToggleRowItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onInfoClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = PxColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, fontSize = 11.sp, color = PxColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = onInfoClick, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Rounded.Info, contentDescription = "Info", tint = PxColors.TextMuted, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(4.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PxColors.OnPrimary,
                checkedTrackColor = PxColors.Primary,
                uncheckedThumbColor = PxColors.TextMuted,
                uncheckedTrackColor = PxColors.SurfaceElevated,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun SettingNavRowItem(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = PxColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, fontSize = 11.sp, color = PxColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = PxColors.TextMuted)
    }
}

private data class PickerOption(
    val key: String,
    val label: String,
    val desc: String,
    val swatchColor: Color? = null,
    val badgeText: String? = null
)

@Composable
private fun OptionPickerDialog(
    title: String,
    options: List<PickerOption>,
    selectedKey: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = PxColors.Surface,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, PxColors.Border)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = PxColors.TextPrimary)
                Spacer(modifier = Modifier.height(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.forEach { opt ->
                        val selected = opt.key.equals(selectedKey, ignoreCase = true)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelect(opt.key) },
                            color = if (selected) PxColors.SurfaceElevated else PxColors.Background,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) PxColors.Primary else PxColors.Border
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (opt.swatchColor != null) {
                                    Surface(
                                        modifier = Modifier.size(28.dp),
                                        color = opt.swatchColor,
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, PxColors.Border)
                                    ) {}
                                    Spacer(modifier = Modifier.width(12.dp))
                                } else if (opt.badgeText != null) {
                                    Surface(
                                        modifier = Modifier.size(32.dp),
                                        color = if (selected) PxColors.Primary else PxColors.SurfaceElevated,
                                        shape = RoundedCornerShape(9.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = opt.badgeText,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) PxColors.OnPrimary else PxColors.TextPrimary
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = opt.label,
                                        fontSize = 14.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = PxColors.TextPrimary
                                    )
                                    Text(opt.desc, fontSize = 11.sp, color = PxColors.TextMuted)
                                }

                                Surface(
                                    modifier = Modifier.size(22.dp),
                                    shape = CircleShape,
                                    color = if (selected) PxColors.Primary else Color.Transparent,
                                    border = BorderStroke(1.5.dp, if (selected) PxColors.Primary else PxColors.Border)
                                ) {
                                    if (selected) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text("✓", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PxColors.OnPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PxColors.SurfaceElevated,
                        contentColor = PxColors.TextPrimary
                    )
                ) { Text("Tutup", fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}
