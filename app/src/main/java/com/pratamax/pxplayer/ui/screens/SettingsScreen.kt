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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import com.pratamax.pxplayer.core.storage.JellyfinPolicyMode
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
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onCheckUpdate: () -> Unit,
    onBack: () -> Unit
) {
    var infoDialogContent by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showThemePicker by remember { mutableStateOf(false) }
    var showHomeViewPicker by remember { mutableStateOf(false) }
    var showDecoderPicker by remember { mutableStateOf(false) }
    var showSeekSecPicker by remember { mutableStateOf(false) }
    var showHoldSpeedPicker by remember { mutableStateOf(false) }
    var showJellyfinPolicyPicker by remember { mutableStateOf(false) }
    var showBitratePicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PxColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        // Header identik PX-Clone SettingsScreen
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    tint = PxColors.TextPrimary
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column {
                Text(
                    "Pengaturan Sistem",
                    style = MaterialTheme.typography.headlineSmall,
                    color = PxColors.TextPrimary
                )
                Text(
                    "Dekoder MX, gestur pemutar, tema, dan cadangan",
                    style = MaterialTheme.typography.labelMedium,
                    color = PxColors.TextMuted
                )
            }
        }

        // Info Hint Card identik PX-Clone
        Surface(
            color = PxColors.Surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, PxColors.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = PxColors.TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Ketuk ikon (?) pada tiap fitur untuk melihat penjelasan teknis pemutar.",
                    fontSize = 11.sp,
                    color = PxColors.TextSecondary
                )
            }
        }

        // 1. TAMPILAN & ANTARMUKA
        SectionLabel("Tampilan & Antarmuka")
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
                    "SYSTEM" -> "Sistem" to "Otomatis mengikuti tema HP"
                    else -> "AMOLED" to "Hitam Pekat (#000000) hemat baterai"
                }
                SettingRowItem(
                    title = "Tema Tampilan",
                    subtitle = themeDesc,
                    badge = themeLabel,
                    badgeBg = PxColors.Primary,
                    badgeFg = PxColors.OnPrimary
                ) { showThemePicker = true }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = PxColors.Divider)

                val homeLabel = if (settings.defaultHomeView == "ALL_VIDEOS") "Semua Video" else "Daftar Folder"
                SettingRowItem(
                    title = "Tampilan Awal Pustaka",
                    subtitle = "Layar default saat membuka aplikasi (gaya MX Player)",
                    badge = homeLabel,
                    badgeBg = PxColors.SurfaceElevated,
                    badgeFg = PxColors.TextPrimary
                ) { showHomeViewPicker = true }
            }
        }

        // 2. DEKODER & PEMUTAR (MX ENGINE)
        SectionLabel("Dekoder & Pemutar")
        Surface(
            color = PxColors.Surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, PxColors.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                val decBadge = settings.decoderMode.name.replace("_", "+")
                val decSub = when (settings.decoderMode) {
                    DecoderMode.HW_PLUS -> "Akselerasi hardware + fallback ekstensi audio/video"
                    DecoderMode.HW -> "Murni decoder hardware bawaan chipset HP"
                    DecoderMode.SW -> "Prioritas decoder software untuk kompatibilitas"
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
                    subtitle = "Lanjutkan pemutaran video dari posisi terakhir ditonton",
                    checked = settings.autoResume,
                    onCheckedChange = { onUpdateSettings(settings.copy(autoResume = it)) },
                    onInfoClick = {
                        infoDialogContent = "Lanjutkan Otomatis" to
                            "Menyimpan timestamp terakhir setiap video secara otomatis sehingga saat dibuka kembali langsung melompat ke detik terakhir."
                    }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = PxColors.Divider)

                SettingToggleRowItem(
                    title = "Penguat Suara 200% (Volume Boost)",
                    subtitle = "Izinkan geser volume kanan melebihi 100% hingga 200%",
                    checked = settings.volumeBoostEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(volumeBoostEnabled = it)) },
                    onInfoClick = {
                        infoDialogContent = "Penguat Suara 200%" to
                            "Mengaktifkan DSP LoudnessEnhancer seperti MX Player untuk memperkeras suara film yang audionya pelan hingga 200%."
                    }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = PxColors.Divider)

                SettingToggleRowItem(
                    title = "Putar Latar Belakang Default",
                    subtitle = "Tetap putar audio saat berpindah aplikasi atau layar mati",
                    checked = settings.backgroundPlayDefault,
                    onCheckedChange = { onUpdateSettings(settings.copy(backgroundPlayDefault = it)) },
                    onInfoClick = {
                        infoDialogContent = "Putar Latar Belakang" to
                            "Jika aktif, suara video tetap berjalan di latar belakang saat keluar dari aplikasi. Tetap bisa di-toggle cepat lewat ikon headphone di dalam player."
                    }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = PxColors.Divider)

                SettingToggleRowItem(
                    title = "Otomatis Picture-in-Picture (PiP)",
                    subtitle = "Masuk jendela kecil melayang saat menekan tombol Home",
                    checked = settings.autoPip,
                    onCheckedChange = { onUpdateSettings(settings.copy(autoPip = it)) },
                    onInfoClick = {
                        infoDialogContent = "Otomatis PiP" to
                            "Saat video sedang berputar dan kamu menekan tombol Home, video otomatis mengecil menjadi jendela melayang di atas layar HP."
                    }
                )
            }
        }

        // 3. GESTUR & KONTROL SENTUH (MX STYLE)
        SectionLabel("Gestur & Kontrol Sentuh")
        Surface(
            color = PxColors.Surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, PxColors.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                SettingRowItem(
                    title = "Durasi Lompatan Ketuk Ganda",
                    subtitle = "Ketuk 2x sisi kiri/kanan layar untuk mundur/maju",
                    badge = "${settings.doubleTapSeekSec} dtk",
                    badgeBg = PxColors.SurfaceElevated,
                    badgeFg = PxColors.TextPrimary
                ) { showSeekSecPicker = true }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = PxColors.Divider)

                SettingRowItem(
                    title = "Kecepatan Tekan & Tahan",
                    subtitle = "Tahan jari di layar untuk mempercepat pemutaran sementara",
                    badge = "${settings.longPressSpeed}x",
                    badgeBg = PxColors.SurfaceElevated,
                    badgeFg = PxColors.TextPrimary
                ) { showHoldSpeedPicker = true }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = PxColors.Divider)

                SettingToggleRowItem(
                    title = "Geser Horizontal untuk Seek",
                    subtitle = "Usap kiri/kanan di video untuk menggeser posisi waktu",
                    checked = settings.swipeSeekEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(swipeSeekEnabled = it)) },
                    onInfoClick = {
                        infoDialogContent = "Geser Horizontal (Swipe Seek)" to
                            "Gestur khas MX Player: usap jari ke kiri atau kanan di area video untuk mencari adegan secara presisi lengkap dengan indikator waktu besar di tengah layar."
                    }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = PxColors.Divider)

                SettingToggleRowItem(
                    title = "Cubit untuk Zoom & Geser (Pinch Zoom)",
                    subtitle = "Cubit 2 jari di layar pemutar untuk zoom 50% – 250%",
                    checked = settings.pinchZoomEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(pinchZoomEnabled = it)) },
                    onInfoClick = {
                        infoDialogContent = "Cubit untuk Zoom" to
                            "Gunakan dua jari untuk memperbesar atau memperkecil tampilan video secara bebas dari 50% hingga 250%."
                    }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = PxColors.Divider)

                SettingToggleRowItem(
                    title = "Ingat Kecerahan Layar Pemutar",
                    subtitle = "Simpan level brightness terakhir khusus untuk jendela video",
                    checked = settings.rememberBrightness,
                    onCheckedChange = { onUpdateSettings(settings.copy(rememberBrightness = it)) },
                    onInfoClick = {
                        infoDialogContent = "Ingat Kecerahan" to
                            "Menyimpan kecerahan layar yang diatur lewat usapan sisi kiri agar tetap sama saat memutar video berikutnya."
                    }
                )
            }
        }

        // 4. JELLYFIN & JARINGAN
        SectionLabel("Jellyfin & Streaming")
        Surface(
            color = PxColors.Surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, PxColors.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                val jfLabel = when (settings.jellyfinPolicy) {
                    JellyfinPolicyMode.DIRECT_PLAY_ONLY -> "Direct Play"
                    JellyfinPolicyMode.SMART_AUTO -> "Smart Auto"
                    JellyfinPolicyMode.FORCE_TRANSCODE -> "Transcode"
                }
                val jfBadgeBg = if (settings.jellyfinPolicy == JellyfinPolicyMode.FORCE_TRANSCODE) {
                    PxColors.TranscodeAmber
                } else {
                    PxColors.DirectPlayGreen
                }
                SettingRowItem(
                    title = "Kebijakan Pemutaran Jellyfin",
                    subtitle = "Kontrol Direct Play tanpa transcode vs Force Transcode",
                    badge = jfLabel,
                    badgeBg = jfBadgeBg,
                    badgeFg = Color.Black
                ) { showJellyfinPolicyPicker = true }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = PxColors.Divider)

                SettingRowItem(
                    title = "Batas Bitrate Transcode",
                    subtitle = "Batas kualitas maksimum saat mode Transcode aktif",
                    badge = "${settings.transcodeMaxBitrateMbps} Mbps",
                    badgeBg = PxColors.SurfaceElevated,
                    badgeFg = PxColors.TextPrimary
                ) { showBitratePicker = true }
            }
        }

        // 5. CADANGAN & DATA (.pxplayer)
        SectionLabel("Cadangan & Data")
        Surface(
            color = PxColors.Surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, PxColors.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                SettingRowItem(
                    title = "Ekspor Cadangan Setelan",
                    subtitle = "Simpan preferensi & riwayat ke berkas .pxplayer",
                    badge = "Cadangkan",
                    badgeBg = PxColors.SurfaceElevated,
                    badgeFg = PxColors.TextPrimary
                ) { onExportBackup() }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = PxColors.Divider)

                SettingRowItem(
                    title = "Pulihkan dari Cadangan",
                    subtitle = "Impor berkas .pxplayer yang pernah disimpan",
                    badge = "Pulihkan",
                    badgeBg = PxColors.SurfaceElevated,
                    badgeFg = PxColors.TextPrimary
                ) { onImportBackup() }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = PxColors.Divider)

                SettingNavRowItem(
                    title = "Bersihkan Riwayat Tontonan",
                    subtitle = "$historyCount item riwayat resume & URL tersimpan",
                    onClick = onClearHistory
                )
            }
        }

        // 6. INFORMASI & PEMELIHARAAN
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

                SettingRowItem(
                    title = "Kembalikan ke Default",
                    subtitle = "Reset seluruh preferensi pemutar ke bawaan awal",
                    badge = "Reset",
                    badgeBg = PxColors.SurfaceElevated,
                    badgeFg = PxColors.Destructive
                ) { onResetSettings() }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = "PX-Player v${BuildConfig.VERSION_NAME} • MIT Open Source • pratamax00/px-player",
            fontSize = 11.sp,
            color = PxColors.TextMuted,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 24.dp)
        )
    }

    // Dialog Info (?)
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
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PxColors.Primary,
                            contentColor = PxColors.OnPrimary
                        )
                    ) { Text("Mengerti", fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }

    // Picker Tema Tampilan (identik PX-Clone)
    if (showThemePicker) {
        OptionPickerDialog(
            title = "Pilih Tema Tampilan",
            options = listOf(
                PickerOption("AMOLED", "AMOLED", "#000000 • Hitam Pekat OLED", swatchColor = Color(0xFF000000)),
                PickerOption("DARK", "Gelap (Dark)", "#0F1115 • Abu Gelap Lembut", swatchColor = Color(0xFF181B22)),
                PickerOption("LIGHT", "Terang (Light)", "#F8FAFC • Bersih & Cerah", swatchColor = Color(0xFFF8FAFC)),
                PickerOption("SYSTEM", "Sistem (Auto)", "Ikuti pengaturan mode gelap HP", badgeText = "A")
            ),
            selectedKey = settings.themeMode,
            onDismiss = { showThemePicker = false },
            onSelect = { key ->
                onUpdateSettings(settings.copy(themeMode = key))
                showThemePicker = false
            }
        )
    }

    if (showHomeViewPicker) {
        OptionPickerDialog(
            title = "Tampilan Awal Pustaka",
            options = listOf(
                PickerOption("FOLDERS", "Daftar Folder (Gaya MX Player)", "Kelompokkan video berdasarkan folder penyimpanan", badgeText = "FD"),
                PickerOption("ALL_VIDEOS", "Semua Video", "Tampilkan seluruh berkas video secara langsung", badgeText = "ALL")
            ),
            selectedKey = settings.defaultHomeView,
            onDismiss = { showHomeViewPicker = false },
            onSelect = { key ->
                onUpdateSettings(settings.copy(defaultHomeView = key))
                showHomeViewPicker = false
            }
        )
    }

    if (showDecoderPicker) {
        OptionPickerDialog(
            title = "Pilih Dekoder Default",
            options = listOf(
                PickerOption("HW_PLUS", "HW+ (Direkomendasikan)", "Hardware decoder + ekstensi fallback codec tambahan", badgeText = "HW+"),
                PickerOption("HW", "HW (Hardware)", "Hanya gunakan MediaCodec hardware bawaan perangkat", badgeText = "HW"),
                PickerOption("SW", "SW (Software)", "Prioritaskan software renderer untuk kompatibilitas", badgeText = "SW")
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
                PickerOption(sec.toString(), "$sec Detik", "Maju/mundur $sec detik saat ketuk 2x", badgeText = "${sec}s")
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
            title = "Kecepatan Tekan & Tahan",
            options = listOf(
                PickerOption("1.5", "1.5x Cepat", "Percepat 1.5x selama jari menahan layar", badgeText = "1.5"),
                PickerOption("2.0", "2.0x Cepat (Standar)", "Percepat 2.0x selama jari menahan layar", badgeText = "2x"),
                PickerOption("3.0", "3.0x Ekstra Cepat", "Percepat 3.0x selama jari menahan layar", badgeText = "3x")
            ),
            selectedKey = settings.longPressSpeed.toString(),
            onDismiss = { showHoldSpeedPicker = false },
            onSelect = { key ->
                onUpdateSettings(settings.copy(longPressSpeed = key.toFloatOrNull() ?: 2.0f))
                showHoldSpeedPicker = false
            }
        )
    }

    if (showJellyfinPolicyPicker) {
        OptionPickerDialog(
            title = "Kebijakan Pemutaran Jellyfin",
            options = listOf(
                PickerOption("DIRECT_PLAY_ONLY", "Direct Play Only", "Tanpa transcode sama sekali (0% beban CPU server)", swatchColor = Color(0xFF22C55E)),
                PickerOption("SMART_AUTO", "Smart Auto", "Direct Play jika didukung, otomatis remux/transcode bila perlu", badgeText = "A"),
                PickerOption("FORCE_TRANSCODE", "Force Transcode", "Paksa server encode ulang sesuai batas bitrate", swatchColor = Color(0xFFF59E0B))
            ),
            selectedKey = settings.jellyfinPolicy.name,
            onDismiss = { showJellyfinPolicyPicker = false },
            onSelect = { key ->
                val mode = runCatching { JellyfinPolicyMode.valueOf(key) }.getOrDefault(JellyfinPolicyMode.DIRECT_PLAY_ONLY)
                onUpdateSettings(settings.copy(jellyfinPolicy = mode))
                showJellyfinPolicyPicker = false
            }
        )
    }

    if (showBitratePicker) {
        OptionPickerDialog(
            title = "Batas Bitrate Transcode",
            options = listOf(
                PickerOption("2", "2 Mbps (480p / Hemat Data)", "Cocok untuk sinyal seluler lemah", badgeText = "2M"),
                PickerOption("4", "4 Mbps (720p HD)", "Seimbang antara kualitas dan kuota", badgeText = "4M"),
                PickerOption("8", "8 Mbps (1080p Full HD)", "Rekomendasi kualitas tinggi", badgeText = "8M"),
                PickerOption("20", "20 Mbps (1080p High / 4K)", "Untuk jaringan Wi-Fi cepat", badgeText = "20M"),
                PickerOption("60", "60 Mbps (Mendekati Asli)", "Kualitas maksimum jaringan LAN", badgeText = "60M")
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
                .defaultMinSize(minWidth = 84.dp)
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
                                            Text(
                                                text = "✓",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = PxColors.OnPrimary
                                            )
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
