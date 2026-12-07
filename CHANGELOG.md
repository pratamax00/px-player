# Changelog — PX-Player

Semua perubahan penting pada proyek ini dicatat dalam berkas ini.

## [v0.1.2] — 2026-12-07

- **Presisi Centering Logo 1:1 `PX PLAYER`:** Menyelaraskan posisi monogram `PX` dan wordmark monoline `PLAYER` secara presisi (titik tengah tepat `x = 54.0` pada `ic_launcher_foreground.xml`, serta center horizontal/vertikal pada kotak 1:1 `92×92` & `42×42` di `design/px-player.figcraft`), sekaligus disinkronkan ke `px-master-assets`.

## [v0.1.1] — 2026-12-07

- **Ikon APK Identik Desain (`PX + PLAYER`):** Memperbarui `ic_launcher_foreground.xml` agar menampilkan logo geometris `PX` lengkap dengan teks vector `PLAYER` di bawahnya.
- **Thumbnail Video Asli + Cache (`VideoThumbnailCache`):** Menampilkan thumbnail video asli secara asinkron dengan `LruCache` pada Hero Card *Lanjutkan Menonton*, daftar *Video Terbaru*, dan browser *Video Lokal* lengkap dengan badge durasi, resolusi (`4K`/`1080p`), ukuran file, serta progress bar resume.
- **Revisi Total UI/UX Beranda, Lokal & Navbar:** Menghapus kotak URL mentah dari Beranda (pindah ke dialog tombol `URL` rapi di header), menambahkan Search Bar AMOLED, filter chip per-folder, toggle tampilan List / Grid 2 kolom, auto-refresh saat izin video diberikan/`ON_RESUME`, dan Bottom Navigation Bar dengan Material Icons asli.
- **Player OSD MX-Style Pro:** Memperbarui seluruh kontrol OSD dengan Material Icons asli, auto-hide OSD 4 detik, serta dialog pemilih trek Audio & Subtitle nyata.

## [v0.1.0] — 2026-12-07

- **Fondasi Proyek & CI/CD Rilis Otomatis:** Menyiapkan struktur Gradle multi-modul (`app`, `core-player`, `core-jellyfin`, `core-sources`, `core-storage`), dokumentasi lengkap standar PX (`docs/` + `AGENTS.md`), dan `.github/workflows/build.yml` dengan signing `KEYSTORE_BASE64` untuk rilis GitHub otomatis.
- **Identitas AMOLED & Logo `PX + PLAYER`:** Desain UI Kit di `design/px-player.figcraft` + `design/preview.png`, `PxSplashScreen`, logo geometris `PX + PLAYER` identik PX-Clone, serta dukungan layar 120Hz/144Hz.
- **Player Core & OSD Bergaya MX Player:** Implementasi `PxPlaybackEngine` + `Media3Engine` (Volume Boost hingga 200%, A-B Loop, switch `HW/HW+/SW/MPV`), gesture vertikal Brightness & Volume, double-tap seek, quick-bar (`Rotate`, `Speed`, `BG Play`, `A-B Loop`, `Night`), Lock Screen, Aspect Ratio (`Fit/Stretch/Crop/100%`), dan PiP.
- **Sumber Lokal, Direct URL & In-App Updater:** Pemindai `MediaStore` lokal, pemutaran Direct URL & Intent `video/*`, `PxPlayerStore` (`schemaVersion = 1`), serta `GitHubUpdater` lengkap dengan banner notifikasi pembaruan dan pasang timpa in-app.
