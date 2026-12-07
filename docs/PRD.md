# Product Requirements Document (PRD) — PX-Player

Dokumen ini mendefinisikan tujuan produk, cakupan fitur, batasan teknis, dan kriteria selesai untuk **PX-Player** (tahap saat ini: **Fase 0 — Perancangan & Dokumentasi**, menuju `v0.1.0`).

## 1. Latar Belakang & Masalah

Pengguna Android yang menonton koleksi video lokal, file dari NAS/jaringan lokal, sekaligus pustaka media di server **Jellyfin** saat ini sering harus berpindah-pindah antar beberapa aplikasi:
- Pemutar lokal biasa (seperti pemutar bawaan HP) tidak bisa terhubung ke Jellyfin, gagal memutar audio DTS/TrueHD, atau merusak styling subtitle **ASS/SSA**.
- Client Jellyfin resmi sering bergantung pada WebView/ExoPlayer standar sehingga memaksa server melakukan **transcode** berat hanya karena codec audio atau subtitle tertentu, padahal perangkat Android sebenarnya sanggup melakukan **Direct Play** jika memakai `libmpv` atau FFmpeg decoder.
- Sebaliknya, pada kondisi jaringan seluler/lambat, beberapa client tidak memberi kontrol cepat dan transparan untuk memilih **Force Transcode** dengan bitrate yang diinginkan.
- Banyak pemutar pihak ketiga bersifat closed-source, beriklan, atau antarmukanya tidak konsisten dengan layar OLED modern 120Hz.

**PX-Player** hadir sebagai pemutar media Android open-source (MIT) serba bisa yang ringan, bebas iklan, bertema **AMOLED `#000000`**, menggabungkan kekuatan **Dual Engine (`Media3 + NextLib` & `libmpv`)** dengan **Native Jellyfin Client** yang 100% opsional dan dapat dikustomisasi.

## 2. Target Pengguna

| Segmen | Kebutuhan Utama |
| :--- | :--- |
| Pengguna Jellyfin rumahan | Memutar film/anime dari server Jellyfin secara **Direct Play** tanpa membebani CPU server, namun bisa berpindah ke **Transcode** saat di luar rumah/jaringan lambat. |
| Penonton anime & cinephile | Rendering subtitle **ASS/SSA/PGS** yang akurat, audio lossless/surround (DTS, TrueHD, EAC3), HDR tone-mapping, dan frame-rate matching. |
| Pengguna harian video lokal & NAS | Pemutar video utama pengganti galeri dengan gesture halus, folder view, resume otomatis, serta akses SMB/WebDAV/URL. |
| Power user Android | Kendali penuh atas pemilihan engine (Media3/MPV), `hwdec`, `mpv.conf`, GLSL shaders, delay audio/subtitle, dan backup konfigurasi `.pxplayer`. |

## 3. Ruang Lingkup Bertahap

### Fase MVP (`v0.1.0` — Dual-Engine Local & URL Player)
- Abstraksi `PxPlaybackEngine` dengan dua mesin nyata: **Media3 (ExoPlayer + NextLib FFmpeg)** dan **libmpv (`mpv-android-lib`)**.
- Pemutaran berkas lokal (MediaStore folder & list/grid view), Direct URL (HTTP/HLS/DASH), serta Android Intent (*Open With / External Player*).
- OSD Player AMOLED bergaya **MX Player** dengan kontrol super lengkap: tombol cepat decoder (`HW / HW+ / SW / MPV`), quick-bar (`Rotate`, `Speed`, `Background Play`, `A-B Loop`, `Capture/Screenshot`, `Night Mode`), gesture vertikal kiri/kanan (**Brightness** & **Volume Boost hingga 200%**), double-tap seek, long-press speed, pinch-to-zoom & pan, tombol bawah (`Lock Screen`, `Prev/Play/Next`, `Aspect Ratio Fit/Stretch/Crop/100%`, `PiP`).
- Pemilih trek audio & subtitle (internal + eksternal `.srt`/`.ass`/`.vtt`), delay sync, kustomisasi tampilan subtitle, dan tombol **Switch Engine instan** dari dalam OSD.
- Riwayat tontonan & auto-resume via Room DB, pengaturan via `PxPlayerStore` (`schemaVersion = 1`), dan `GitHubUpdater`.

### Fase 2 (`v0.2.0` — Native Jellyfin Client)
- Autentikasi Multi-Server & Multi-Account (password & Quick Connect) via `jellyfin-sdk-kotlin`.
- Browser Jellyfin native: Home (Continue Watching, Next Up, Latest), Movies, Shows (Season/Episode), Search, dan badge metadata teknis (4K, HDR, Codec, Audio).
- **Jellyfin Playback Policy** yang 100% opsional: `Direct Play Only`, `Smart Auto`, dan `Force Transcode` dengan pemilih kualitas/bitrate langsung di OSD player.
- Sinkronisasi status tontonan (start, progress berkala, stop, mark watched) dan tombol Skip Intro/Credits.

### Fase 3 (`v0.3.0` — Network NAS, Offline & Power User)
- Dukungan protokol jaringan lokal: **SMB/CIFS, WebDAV, SFTP/FTP**.
- Offline Download untuk item Jellyfin (opsi unduh file asli atau transcode hemat ruang).
- Editor `mpv.conf` kustom, preset GLSL shaders (mis. Anime4K), Auto Frame-Rate Matching, dan ekspor/impor backup `.pxplayer`.

## 4. Di Luar Cakupan

- Monetisasi, iklan, pelacakan analitik, atau akun cloud milik PX-Player.
- Scraper streaming ilegal / penyedia konten bajakan built-in (PX-Player hanya memutar media milik pengguna sendiri atau URL/server yang dikonfigurasi pengguna).
- Platform iOS atau Desktop (fokus khusus Android Phone & Tablet; dukungan Android TV disiapkan arsitekturnya untuk fase pasca-v1.0).
- Menulis ulang decoder video/audio C/C++ dari nol (menggunakan `Media3`, `NextLib`, dan `libmpv`).

## 5. Kriteria Selesai (Menuju v1.0)

- Kedua engine (**Media3 + NextLib** dan **libmpv**) berjalan stabil tanpa memory leak pada Android 8–16 (`minSdk = 26`, `targetSdk = 35`).
- Pemutaran Jellyfin mendukung perpindahan mulus antara **Direct Play**, **Direct Stream**, dan **Force Transcode** (dengan preset bitrate) tanpa crash.
- Subtitle ASS/SSA kompleks dan audio DTS/TrueHD/EAC3 dapat diputar lokal maupun dari Jellyfin secara Direct Play.
- Backup/restore `.pxplayer` dan unit test untuk `JellyfinPlaybackPolicy`, `PxPlayerStore`, serta `GitHubUpdater` berjalan otomatis di CI.

## 6. Batasan Teknis

- `minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`.
- ABI didukung: `arm64-v8a` dan `armeabi-v7a` (split ABI opsional di rilis agar ukuran APK tetap ringkas karena membawa native `libmpv` dan FFmpeg).
- Pemutaran HDR10+/Dolby Vision bergantung pada kapabilitas panel dan decoder perangkat Android masing-masing.
