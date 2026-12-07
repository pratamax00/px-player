# Changelog — PX-Player

Semua perubahan penting pada proyek ini dicatat dalam berkas ini.

## [v0.1.0] — 2026-12-07

- **Fondasi Proyek & CI/CD Rilis Otomatis:** Menyiapkan struktur Gradle multi-modul (`app`, `core-player`, `core-jellyfin`, `core-sources`, `core-storage`), dokumentasi lengkap standar PX (`docs/` + `AGENTS.md`), dan `.github/workflows/build.yml` dengan signing `KEYSTORE_BASE64` untuk rilis GitHub otomatis.
- **Identitas AMOLED & Logo `PX + PLAYER`:** Desain UI Kit di `design/px-player.figcraft` + `design/preview.png`, `PxSplashScreen`, logo geometris `PX + PLAYER` identik PX-Clone, serta dukungan layar 120Hz/144Hz.
- **Player Core & OSD Bergaya MX Player:** Implementasi `PxPlaybackEngine` + `Media3Engine` (Volume Boost hingga 200%, A-B Loop, switch `HW/HW+/SW/MPV`), gesture vertikal Brightness & Volume, double-tap seek, quick-bar (`Rotate`, `Speed`, `BG Play`, `A-B Loop`, `Night`), Lock Screen, Aspect Ratio (`Fit/Stretch/Crop/100%`), dan PiP.
- **Sumber Lokal, Direct URL & In-App Updater:** Pemindai `MediaStore` lokal, pemutaran Direct URL & Intent `video/*`, `PxPlayerStore` (`schemaVersion = 1`), serta `GitHubUpdater` lengkap dengan banner notifikasi pembaruan dan pasang timpa in-app.
