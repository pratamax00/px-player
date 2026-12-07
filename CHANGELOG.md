# Changelog — PX-Player

Semua perubahan penting pada proyek ini dicatat dalam berkas ini.

## [v0.2.0] — 2026-12-07

- **Rombak Total Browser Pustaka ala MX Player (Folder-First):** Navigasi berbasis daftar folder dengan preview thumbnail, badge video `BARU`, masuk ke isi folder dengan `BackHandler`, pengurutan (*Terbaru / Nama / Ukuran / Durasi*), mode List & Grid, menu opsi `⋮` (*Putar dari Awal, Pilih Dekoder HW+/SW, Putar Latar Belakang, Properti Media*), serta tombol melayang **▶ Lanjutkan** di kanan bawah.
- **Pengaturan Sistem, 4 Mode Tema & Floating Update Identik PX-Clone:** Halaman `SettingsScreen` baru yang kembar tema & struktur dengan `PX-Clone` (4 tema: `AMOLED #000000`, `Dark`, `Light`, `System`; dialog picker ber-swatch; tombol `?` penjelasan teknis; ekspor/pulihkan cadangan `.pxplayer`), ditambah `FloatingUpdateBanner` identik `PX-Clone` (ring `44dp` ikon `PX`, live MB progress, dan dialog changelog).
- **Jendela Pemutar Video MX Player Sejati:** Playlist otomatis `⏮ Prev / ⏭ Next` satu folder, **geser horizontal untuk seek** dengan angka waktu besar di tengah (`01:14:22 [+00:45]`), **tekan & tahan jari `2.0x` cepat**, **cubit 2 jari untuk zoom `50%–250%`**, auto-PiP saat tekan Home, quick-bar yang bisa dilipat (`<`/`>`), dan HUD Brightness/Volume Boost 200% yang hanya muncul saat jari benar-benar menggeser.
- **Sinkronisasi Desain FigCraft & Master Assets:** Memperbarui `design/px-player.figcraft`, `design/preview.png`, serta `px-master-assets/px-player/`.

## [v0.1.3] — 2026-12-07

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
