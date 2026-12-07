# Riwayat Fase & Tonggak — PX-Player

Roadmap pengembangan bertahap **PX-Player** dari fondasi hingga `v1.0.0`. Detail tiap rilis dicatat di [CHANGELOG.md](../CHANGELOG.md).

## Fase 0 — Perancangan, Dokumentasi & Setup Repo
Status: **selesai**
- [x] Riset repo referensi (`findroid`, `nextplayer`, `nextlib`, `mpvKt`, `jellyfin-sdk-kotlin`, `Just-Player`, `Wholphin`)
- [x] Inisialisasi repo git `pratamax00/px-player`, `.gitignore`, dan `LICENSE` (MIT)
- [x] Paket dokumentasi lengkap standar PX (`README.md`, `AGENTS.md`, `CHANGELOG.md`, `docs/PRD.md`, `Architecture.md`, `Decisions.md`, `Domain-Rules.md`, `Data-Storage.md`, `Glossary.md`, `Tasks.md`)
- [x] Desain UI/UX awal di FigCraft (`design/px-player.figcraft` + `design/preview.png`)
- [x] Workflow CI/CD GitHub Actions (`.github/workflows/build.yml`) siap secret signing `KEYSTORE_BASE64`

## Fase 1 — Fondasi Dual-Engine Player Core (`v0.1.0`)
Status: **sedang berjalan**
- [x] Scaffold Gradle multi-modul (`app/`, `core-player/`, `core-jellyfin/`, `core-sources/`, `core-storage/`) dengan `minSdk = 26`, `targetSdk = 35`, Kotlin + Jetpack Compose + Material 3
- [x] Tema AMOLED `#000000` (`Theme.kt`), logo geometris `PX + PLAYER`, kunci refresh rate tertinggi 120Hz/144Hz, dan navigasi utama (Beranda, Lokal, Jellyfin, Setelan)
- [x] Kontrak `PxPlaybackEngine` + implementasi `Media3Engine` (LoudnessEnhancer Volume Boost 200%, A-B Loop, switch `HW/HW+/SW/MPV`)
- [x] `PlayerActivity` OSD bergaya MX Player: gesture Brightness/Volume Boost 200%, double-tap seek, quick-bar (`Rotate`, `Speed`, `BG Play`, `A-B Loop`, `Night`), Lock Screen, Aspect Ratio, dan PiP
- [x] Pemutaran berkas lokal (`MediaStore`), Direct URL (HTTP/HLS/DASH), Android Intent (*Open With*), `PxPlayerStore` (`schemaVersion = 1`), dan `GitHubUpdater` + banner notifikasi update in-app
- [ ] Integrasi permukaan render `MpvEngine` (`mpv-android-lib`) & `NextLib` FFmpeg extension serta uji build CI rilis `v0.1.0`

## Fase 2 — Native Jellyfin Client (`v0.2.0`)
Status: **rencana**
- [ ] Integrasi `jellyfin-sdk-kotlin` dengan Multi-Server, Multi-Account, dan Quick Connect
- [ ] Browser Jellyfin native: Home (Continue Watching, Next Up, Latest), Movies, Shows (Seasons/Episodes), Search, dan badge metadata teknis (4K, HDR, Codec, Audio)
- [ ] `JellyfinPlaybackPolicy` & `DeviceProfileBuilder`: mode `DIRECT_PLAY_ONLY`, `SMART_AUTO`, dan `FORCE_TRANSCODE`
- [ ] Pemilih mode & preset kualitas/bitrate langsung dari OSD player (`DIRECT PLAY` ↔ `TRANSCODE`)
- [ ] Sinkronisasi progress real-time (`Start`/`Progress`/`Stop`), Mark Watched, dan Skip Intro/Credits

## Fase 3 — Network NAS, Offline & Power User (`v0.3.0`)
Status: **rencana**
- [ ] Protokol jaringan NAS: **SMB/CIFS**, **WebDAV**, **SFTP/FTP** + bookmark server
- [ ] Offline Download Jellyfin (pilihan unduh file asli atau transcode hemat ruang + antrean sync progress offline)
- [ ] Editor `mpv.conf` kustom, impor font subtitle (`.ttf`/`.otf`), dan preset GLSL shaders (mis. Anime4K)
- [ ] Auto Frame-Rate Matching (`Display.Mode` switching) dan Audio Passthrough
- [ ] Ekspor & impor cadangan konfigurasi `.pxplayer` (`schemaVersion = 1`)

## Fase 4 — Stabilisasi, Testing & Menuju `v1.0.0`
Status: **rencana**
- [ ] Unit test otomatis di CI untuk `EngineSelectorPolicy`, `JellyfinPlaybackPolicy`, `PxPlayerStore`, dan `GitHubUpdater`
- [ ] Pengujian stabilitas lintas perangkat Android 8–16 (berbagai SoC Snapdragon/MediaTek/Exynos)
- [ ] Optimasi split ABI APK (`arm64-v8a` & `armeabi-v7a`) dan audit kebocoran memori `Surface`/`libmpv`
- [ ] Eksplorasi dukungan layar besar (Tablet & Android TV D-Pad navigation)
