# PX-Player

Aplikasi **Android All-in-One Media Player & Native Jellyfin Client** open-source yang ringan, bertema **AMOLED Hitam Pekat (`#000000`)**, dan berjalan mulus di layar **120Hz/144Hz**. Dibangun dengan **Kotlin** + **Jetpack Compose** di atas arsitektur **Dual Playback Engine (`AndroidX Media3 + NextLib FFmpeg` & `libmpv`)** — mampu memutar berkas lokal, stream jaringan (SMB/WebDAV/URL), hingga server **Jellyfin** secara native dengan kontrol penuh atas **Direct Play, Direct Stream, maupun Transcode opsional**.

![PX-Player UI Preview](./design/preview.png)

## Dokumentasi

| Dokumen | Isi |
| :--- | :--- |
| [docs/PRD.md](./docs/PRD.md) | Latar belakang, target pengguna, ruang lingkup MVP, dan batasan teknis |
| [docs/Tasks.md](./docs/Tasks.md) | Riwayat fase pengerjaan, tonggak rilis, dan rencana berikutnya |
| [docs/Architecture.md](./docs/Architecture.md) | Lapisan arsitektur, abstraksi Dual Engine, alur Jellyfin, dan peta modul |
| [docs/Decisions.md](./docs/Decisions.md) | Architecture Decision Records (ADR-001 s.d. ADR-006) |
| [docs/Domain-Rules.md](./docs/Domain-Rules.md) | Aturan pemilihan engine, kebijakan Direct Play vs Transcode, dan sync progress |
| [docs/Data-Storage.md](./docs/Data-Storage.md) | Lokasi penyimpanan, skema Room DB, `PxPlayerStore` (`schemaVersion = 1`), dan `.pxplayer` |
| [docs/Glossary.md](./docs/Glossary.md) | Daftar istilah teknis dan domain PX-Player |
| [AGENTS.md](./AGENTS.md) | Aturan kerja, invarian wajib, sinkronisasi FigCraft, dan alur rilis |

---

## Fitur Utama (Dirancang Full Opsional & Custom)

- **Dual Playback Engine (`Media3 + NextLib FFmpeg` & `libmpv`)**
  - Pilih mesin pemutar secara **Auto**, **Paksa Media3**, atau **Paksa MPV** (global maupun ganti instan per-video dari dalam OSD player).
  - **Media3 + NextLib**: hemat baterai, hardware acceleration stabil, dukungan PiP native, dan decoder software FFmpeg untuk audio DTS, DTS-HD, TrueHD, AC-3, E-AC-3, FLAC, ALAC.
  - **libmpv (`mpv-android-lib`)**: memutar hampir semua kontainer/codec kompleks, rendering subtitle **ASS/SSA/PGS** presisi tinggi, tone-mapping HDR→SDR, GLSL shaders (mis. Anime4K), serta dukungan `mpv.conf` kustom.
- **Native Jellyfin Client (Direct Play ↔ Transcode Fleksibel)**
  - Mode pemutaran bisa dipilih bebas: **Direct Play Only** (tanpa membebani CPU server), **Smart Auto**, atau **Force Transcode** dengan preset resolusi/bitrate (1080p, 720p, 480p, atau custom Mbps).
  - Multi-server, multi-account, Quick Connect, sinkronisasi progress tontonan, Skip Intro/Credits, dan unduhan offline (opsional transcode saat download).
- **Serba Bisa untuk Semua Sumber Media**
  - **Lokal**: penjelajah folder & daftar video cepat dengan resume otomatis dan dukungan Android Intent (*Open With / External Player*).
  - **Jaringan**: Direct URL (HTTP/HTTPS, HLS `.m3u8`, DASH `.mpd`, RTSP) serta NAS (**SMB, WebDAV, SFTP/FTP**).
- **Kontrol & Kustomisasi Penuh**
  - Gesture lengkap (brightness, volume, seek, double-tap detik bebas, long-press speed, pinch-to-zoom, lock screen).
  - Subtitle & audio canggih: font kustom (`.ttf`/`.otf`), warna/outline/posisi, override ASS, sinkronisasi delay (`±ms`), volume boost, dan Auto Frame-Rate Matching.
- **Cadangan `.pxplayer` Berversi & In-App Updater**
  - Ekspor/pulihkan seluruh preferensi, profil engine, `mpv.conf`, dan daftar server lewat berkas JSON `.pxplayer` (`schemaVersion = 1`).
  - Pembaruan otomatis langsung dari **GitHub Releases**.

---

## Arsitektur Modul (Rencana)

| Modul | Lokasi | Fungsi |
| :--- | :--- | :--- |
| **App Shell & UI** | `app/` | Entry UI Compose, navigasi, tema AMOLED `#000000`, `GitHubUpdater` |
| **Playback Core** | `core-player/` | Abstraksi `PxPlaybackEngine`, implementasi `Media3Engine` & `MpvEngine`, OSD & Gesture |
| **Jellyfin Client** | `core-jellyfin/` | Wrapper `jellyfin-sdk-kotlin`, `JellyfinPlaybackPolicy`, `DeviceProfileBuilder`, sync |
| **Local & Network** | `core-sources/` | MediaStore scanner lokal, SMB/WebDAV/SFTP/URL data source resolver |
| **Storage & Backup** | `core-storage/` | Room DB (riwayat, resume, offline download), `PxPlayerStore` (`.pxplayer` JSON) |

---

## Inspirasi & Referensi Open-Source

- [Findroid](https://github.com/jarnedemeulemeester/findroid) — pola client Jellyfin native & dual-engine.
- [Next Player](https://github.com/anilbeesetti/nextplayer) & [NextLib](https://github.com/anilbeesetti/nextlib) — pola Media3 Compose, gesture player, dan FFmpeg extension.
- [mpvKt](https://github.com/abdallahmehiz/mpvKt) — wrapper reaktif `libmpv` berbasis Kotlin `StateFlow`.
- [jellyfin-sdk-kotlin](https://github.com/jellyfin/jellyfin-sdk-kotlin) — SDK resmi API Jellyfin untuk Kotlin/Android.
- [Just Player](https://github.com/brouken/Just-Player) & [Wholphin](https://github.com/damontecres/Wholphin) — referensi frame-rate matching, passthrough, dan badge teknis media.

---

## Dokumentasi Terkait
- [CHANGELOG.md](./CHANGELOG.md) — Riwayat perubahan tiap versi.
- [docs/Tasks.md](./docs/Tasks.md) — Roadmap dan fase pengembangan bertahap.
- [LICENSE](./LICENSE) — Lisensi MIT Open Source.
