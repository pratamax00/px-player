# AGENTS.md — Panduan Agent untuk PX-Player

File ini berisi aturan wajib bagi AI agent maupun kontributor yang bekerja di repo `pratamax00/px-player`. Standar lintas produk PX Suite berada di `D:\Data Adit\project\px-standards\`.

## 1. Lingkungan & Batas

| Komponen | Spesifikasi |
| :--- | :--- |
| Platform | Android (`minSdk = 26`, `compileSdk = 36`, `targetSdk = 35`) |
| Package Name | `com.pratamax.pxplayer` |
| Bahasa & UI | Kotlin, Jetpack Compose, Material 3 |
| Toolchain Build | JDK 21 (Temurin), Gradle `8.11.1+`, Android NDK (jika build native diperlukan) |
| ABI | `arm64-v8a`, `armeabi-v7a` |
| CI/CD | GitHub Actions tunggal di `.github/workflows/build.yml` |
| Branch utama | `main`; tag rilis memakai format `vX.Y.Z` (mis. `v0.1.0`) |

## 2. Batas Kode Proyek vs Library Pihak Ketiga

- **Kode milik proyek**: seluruh modul Kotlin/Compose di `app/`, `core-player/`, `core-jellyfin/`, `core-sources/`, dan `core-storage/`.
- **Ketergantungan pihak ketiga**: `androidx.media3`, `nextlib` (FFmpeg decoder), `mpv-android-lib` (`libmpv`), `jellyfin-sdk-kotlin`, dan library protokol jaringan (`smbj`, `sardine-android`, dll.) dikonsumsi sebagai dependensi Gradle — **jangan menyalin mentah source code repo referensi ke dalam proyek tanpa atribusi lisensi atau alasan kuat**.
- **Aturan abstraksi**: lapisan UI (`app/`) **tidak boleh** memanggil API mentah `ExoPlayer`, `MPVLib`, atau `ApiClient` Jellyfin secara langsung; seluruh pemutaran wajib melalui `PxPlaybackEngine` dan seluruh akses sumber wajib melalui `MediaSourceResolver` / repository.

## 3. Invarian Wajib

1. **Keystore rilis PERMANEN**: build rilis di CI memakai secret `KEYSTORE_BASE64`. Jangan pernah mengganti, menghapus, atau mem-commit berkas `.jks`/`.keystore` ke repo agar update in-place lewat `GitHubUpdater` tidak terputus.
2. **Tanpa Fitur Backup/Restore**: PX-Player tidak menyertakan fitur ekspor/impor berkas backup `.pxplayer`; seluruh setelan, sesi server Jellyfin, dan posisi resume disimpan lokal lewat `PxPlayerStore` (dan disinkronkan langsung ke server Jellyfin untuk pustaka Jellyfin).
3. **Tema AMOLED `#000000` sebagai default**: pertahankan palet dasar keluarga PX (latar `#000000`, permukaan `#141414`, border `#262626`, CTA `#FFFFFF`, hijau `#22C55E` untuk status Direct Play / aktif, amber `#F59E0B` untuk status Transcode). Opsi tema/aksen kustom bersifat opsional di Setelan.
4. **Kebijakan Jellyfin eksplisit**: jangan memaksa server melakukan transcode ketika pengguna memilih mode `Direct Play Only`. Jika media gagal diputar di Media3 pada mode `Direct Play Only`, tawarkan/alihkan ke `libmpv` — bukan diam-diam menurunkan ke transcode tanpa izin pengguna.
5. **Pustaka Terpisah (`Lokal` vs `Jellyfin`)**: pada pembukaan awal (atau lewat tab bawah simetris `Lokal | Jellyfin | Setelan`), pengguna bebas memilih sumber pustaka yang masing-masing memiliki daftar koleksinya sendiri.
6. **Sinkronisasi wajib UI ↔ FigCraft ↔ PX Standards**: setiap perubahan desain UI atau logo di kode Compose **wajib** mengikuti standar logo 1:1 keluarga PX di `D:\Data Adit\project\px-standards\BRAND-GUIDELINES.md` (`92dp × 92dp` Splash, `42dp × 42dp` Header, adaptive icon `108dp` dengan `PX` scale `0.86` `translateY="-7"` + wordmark monoline `y: 68..75` `#D4D4D8`), serta disinkronkan ke `design/px-player.figcraft` + `design/preview.png`.
7. **Kunci refresh rate & frame-rate matching**: antarmuka berjalan mulus di refresh rate tertinggi (120Hz/144Hz) secara senyap tanpa badge teks `120Hz`; saat pemutaran video dengan fitur *Auto Frame-Rate Matching* aktif, layar boleh menyesuaikan ke fps konten (24/25/30/60Hz) dan wajib kembali ke refresh rate tertinggi saat keluar dari player.

## 4. Peta Struktur Proyek (Target)

```text
px-player/
├── .github/workflows/build.yml   # Build & Release APK otomatis
├── app/                          # Entry UI Compose, navigasi, tema AMOLED, GitHubUpdater
├── core-player/                  # PxPlaybackEngine, Media3Engine, MpvEngine, Player OSD & Gestures
├── core-jellyfin/                # Jellyfin SDK client, PlaybackPolicy, DeviceProfileBuilder, Sync
├── core-sources/                 # Local MediaStore scanner, SMB/WebDAV/SFTP/URL resolver
├── core-storage/                 # PxPlayerStore (setelan, sesi server Jellyfin, riwayat resume)
├── design/                       # Aset FigCraft (px-player.figcraft, preview.png)
└── docs/                         # Dokumentasi PRD, Arsitektur, ADR, Aturan Domain, Storage, Tasks
```

## 5. Alur Build & Rilis

1. Naikkan `versionCode` dan `versionName` di `app/build.gradle.kts`.
2. Catat perubahan pada `CHANGELOG.md` di bagian paling atas.
3. Push ke branch `main` untuk memicu verifikasi build CI (`gradle :app:assembleRelease`).
4. Buat dan push tag `vX.Y.Z` untuk menerbitkan GitHub Release berisi `PX-Player-vX.Y.Z.apk` secara otomatis.

## 6. Aturan Commit & Changelog

- Gunakan format Conventional Commits ringkas: `feat(vX.Y.Z): ...`, `fix(vX.Y.Z): ...`, `docs: ...`, atau `design: ...`.
- Ikuti format `CHANGELOG.md`: heading `## [vX.Y.Z] — YYYY-MM-DD` diikuti daftar butir **tebal judul fitur:** penjelasan singkat berbahasa Indonesia.

## 7. Yang Tidak Boleh Dilakukan

- Jangan commit berkas `*.apk`, `*.aab`, `*.jks`, `*.keystore`, `keystore.properties`, atau folder `design/reff/`.
- Jangan decompile atau membongkar APK pihak ketiga untuk menyalin kode.
- Jangan menaruh logika bisnis playback atau HTTP call Jellyfin langsung di dalam Composable UI.
- Jangan merusak kompatibilitas `Direct Play Only` dengan fallback transcode diam-diam.
