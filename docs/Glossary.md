# Glosarium — PX-Player

Daftar istilah teknis dan domain yang digunakan di dalam kode dan dokumentasi PX-Player.

| Istilah | Arti | Muncul di mana |
| :--- | :--- | :--- |
| Dual Engine | Kemampuan PX-Player menjalankan dua mesin pemutar (`Media3` dan `libmpv`) di balik satu antarmuka `PxPlaybackEngine`. | `core-player/`, `docs/Architecture.md`, `README.md` |
| Media3 (ExoPlayer) | Pustaka pemutar media resmi AndroidX yang ringan, hemat baterai, dan terintegrasi erat dengan PiP/MediaSession. | `core-player/Media3Engine.kt`, `docs/Decisions.md` |
| NextLib | Pustaka pendamping berbasis FFmpeg untuk Media3 yang menambah dukungan decoder software audio/video (DTS, TrueHD, EAC3, dll.). | `core-player/`, `docs/PRD.md` |
| `libmpv` (`mpvKt`) | Mesin pemutar media lintas-platform berkemampuan sangat luas (ASS/SSA/PGS, tone-mapping HDR, shader GLSL, `mpv.conf`). | `core-player/MpvEngine.kt`, `docs/Decisions.md` |
| Direct Play | Streaming berkas media asli dari server Jellyfin langsung ke perangkat tanpa pemrosesan ulang (0% beban transcode CPU server). | `core-jellyfin/`, `docs/Domain-Rules.md` |
| Direct Stream (Remux) | Server hanya mengganti bungkus kontainer (mis. MKV → MP4/TS) tanpa meng-encode ulang stream video/audio. | `core-jellyfin/`, `docs/Domain-Rules.md` |
| Transcode | Server Jellyfin meng-encode ulang video/audio ke resolusi atau bitrate lebih rendah (mis. 720p 4Mbps) agar lancar di jaringan lambat atau perangkat terbatas. | `core-jellyfin/`, `PlayerScreen.kt` |
| `DeviceProfile` | Spesifikasi JSON yang dikirim client ke Jellyfin untuk memberi tahu kontainer, codec, dan subtitle apa saja yang sanggup diputar secara native. | `core-jellyfin/DeviceProfileBuilder.kt` |
| `ASS` / `SSA` | Format subtitle canggih (umum pada anime) yang mendukung posisi koordinat, animasi, font kustom, dan styling berlapis. | `core-player/`, `docs/Domain-Rules.md` |
| `hwdec` | Mode Hardware Decoding pada `libmpv` (`auto`, `mediacodec`, `mediacodec-copy`, `no`/software). | `core-player/MpvEngine.kt`, `SettingsScreen.kt` |
| Hot-Switch Engine | Perpindahan mesin pemutar (`Media3 ↔ MPV`) secara langsung di tengah pemutaran sambil mempertahankan posisi timestamp. | `core-player/`, `PlayerScreen.kt` |
| OSD | *On-Screen Display* — lapisan kontrol antarmuka di atas video (seekbar, tombol engine, kualitas, audio/sub, gesture). | `PlayerScreen.kt`, `design/px-player.figcraft` |
| Frame-Rate Matching | Penyesuaian refresh rate layar (mis. 24Hz/48Hz/120Hz) agar sinkron dengan fps video sehingga bebas *judder*. | `PlayerActivity.kt`, `docs/Domain-Rules.md` |
| `.pxplayer` | Ekstensi berkas cadangan JSON UTF-8 hasil ekspor `PxPlayerStore` (`schemaVersion = 1`). | `core-storage/PxPlayerStore.kt`, `SettingsScreen.kt` |
| AMOLED | Skema warna hitam pekat `#000000` dengan kontras tinggi khas ekosistem aplikasi PX. | `Theme.kt`, `design/px-player.figcraft` |
