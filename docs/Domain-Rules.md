# Aturan Domain (Domain Rules) — PX-Player

Aturan bisnis dan kebijakan teknis yang mengikat perilaku inti PX-Player.

## 1. Aturan Pemilihan Engine (`EngineSelectorPolicy`)

PX-Player mendukung 3 mode pilihan engine pada level global maupun override per-media:
- **`AUTO` (Rekomendasi Default)**:
  - Default memakai **Media3 + NextLib FFmpeg** karena lebih hemat baterai dan mendukung PiP/MediaSession paling stabil.
  - Otomatis memilih **libmpv** apabila terdeteksi salah satu kondisi berikut:
    1. Trek subtitle terpilih berformat `ASS` / `SSA` / `PGS` (dan opsi *Prefer MPV for ASS/PGS* aktif).
    2. Pengguna mengaktifkan GLSL shader kustom atau `mpv.conf` override.
    3. Media3 gagal menginisialisasi decoder (*MediaCodec / Extractor error*) → fallback otomatis ke **libmpv** pada posisi timestamp terakhir.
- **`FORCE_MEDIA3`**: selalu gunakan Media3 + NextLib kecuali pengguna mengganti manual dari OSD.
- **`FORCE_MPV`**: selalu gunakan `libmpv` untuk semua sumber media.

## 2. Aturan Kebijakan Playback Jellyfin (`JellyfinPlaybackPolicy`)

| Mode | Perilaku | Jika Gagal Direct Play |
| :--- | :--- | :--- |
| **`DIRECT_PLAY_ONLY`** | Mengirim `enableDirectPlay = true`, `enableDirectStream = false`, `enableTranscoding = false`. Memakai URL stream statis asli. | **DILARANG** diam-diam melakukan transcode. Jika gagal di Media3, tawarkan/alihkan ke `libmpv`; jika tetap gagal, tampilkan dialog error beserta tombol eksplisit *"Coba dengan Transcode"*. |
| **`SMART_AUTO`** | Mengirim `enableDirectPlay = true`, `enableDirectStream = true`, `enableTranscoding = true` dengan `DeviceProfile` sesuai engine aktif (`MPV` mendeklarasikan dukungan codec jauh lebih luas dibanding Media3 standar). | Mengikuti urutan prioritas: Direct Play → Direct Stream (Remux) → Transcode. |
| **`FORCE_TRANSCODE`** | Mengirim `enableDirectPlay = false`, `enableDirectStream = false`, `enableTranscoding = true` dengan batas `maxStreamingBitrate` & resolusi sesuai preset pilihan pengguna (mis. `1080p 8Mbps`, `720p 4Mbps`, `480p 1.5Mbps`, atau custom). | Menampilkan error server/jaringan jika server menolak atau kehabisan slot transcode. |

### Aturan Ganti Kualitas di Tengah Pemutaran (OSD)
- Mengubah mode (`Direct Play ↔ Transcode`) atau menurunkan/menaikkan bitrate di OSD akan memanggil ulang `getPostedPlaybackInfo`, memulai sesi stream baru pada `currentPositionMs`, dan memperbarui badge status di OSD (`DIRECT PLAY` hijau `#22C55E` / `DIRECT STREAM` biru / `TRANSCODE` amber `#F59E0B`).

## 3. Aturan Riwayat, Auto-Resume & Sinkronisasi Jellyfin

- **Ambang Batas Resume**:
  - Posisi tontonan disimpan bila pemutaran melewati **10 detik** pertama.
  - Video dianggap **Selesai (Watched)** apabila progres mencapai **≥ 90%** (atau sisa durasi `< 60 detik` pada film panjang); posisi resume direset ke `0`.
- **Sinkronisasi Jellyfin**:
  - Mengirim `reportPlaybackStart` saat media mulai diputar.
  - Mengirim `reportPlaybackProgress` berkala setiap **10 detik** dan segera pada event `pause`, `resume`, `seek`, atau ganti trek audio/subtitle.
  - Mengirim `reportPlaybackStopped` saat keluar player atau pindah episode.
  - Jika koneksi terputus saat menonton hasil *Offline Download*, progres disimpan di antrean lokal Room DB dan disinkronkan saat koneksi ke server kembali tersedia.

## 4. Aturan Subtitle & Audio

- Urutan prioritas pemilihan trek otomatis mengikuti preferensi bahasa pengguna (mis. `id` → `en` → default track).
- Perubahan delay audio (`±ms`) dan delay subtitle (`±ms`) berlaku real-time tanpa me-reload video.
- Pada `libmpv`, toggle **Override ASS Styling** default `false` (mempertahankan gaya asli fansub/studio); pengguna dapat mengaktifkannya secara opsional jika ingin memaksakan font & ukuran sendiri.

## 5. Aturan Refresh Rate & Auto Frame-Rate Matching

- Di luar pemutaran video (Beranda, Browser Lokal, Jellyfin, Setelan), aplikasi mengunci refresh rate layar tertinggi (120Hz/144Hz) secara senyap tanpa menampilkan teks `120Hz` di UI.
- Di dalam `PlayerActivity`, jika fitur **Auto Frame-Rate Matching** diaktifkan pengguna, aplikasi mencocokkan `Display.Mode` dengan kelipatan fps video (mis. 24fps → 24/48/120Hz) dan mengembalikan ke refresh rate tertinggi saat keluar dari player.

## 6. Aturan Backup `.pxplayer`

- Berkas JSON UTF-8 dengan `schemaVersion = 1` (`px-player-backup.pxplayer`).
- Menyimpan preferensi engine, preset transcode Jellyfin, setelan gesture, styling subtitle, `mpv.conf`, dan daftar URL server Jellyfin/NAS (tanpa token/password sensitif secara default).
- Impor yang gagal parse mengembalikan error aman tanpa menimpa pengaturan lokal yang sedang aktif.
