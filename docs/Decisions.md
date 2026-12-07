# Architecture Decision Records (ADR) — PX-Player

Catatan keputusan arsitektur utama PX-Player beserta konteks dan konsekuensinya.

## ADR-001: Dual Playback Engine (`Media3 + NextLib FFmpeg` dan `libmpv`)
- **Konteks**: Tidak ada satu mesin pemutar tunggal di Android yang sempurna untuk segala skenario. **AndroidX Media3 (ExoPlayer)** sangat hemat baterai, stabil dengan PiP/MediaSession, dan cepat untuk HLS/DASH, tetapi kurang kuat pada subtitle ASS/SSA bergaya kompleks dan beberapa kontainer MKV eksotis. Sebaliknya, **libmpv** mampu memutar nyaris semua format beserta subtitle ASS/SSA/PGS, tone-mapping HDR, dan shader GLSL, tetapi lebih berat di baterai dan butuh manajemen surface khusus.
- **Keputusan**: Mengimplementasikan keduanya di balik satu kontrak abstraksi `PxPlaybackEngine` di modul `core-player/` (`Media3Engine` + `NextLib` FFmpeg extension, dan `MpvEngine` via `mpv-android-lib`), dengan dukungan *Hot-Switch* langsung dari OSD player.
- **Konsekuensi**: Pengguna mendapat fleksibilitas penuh (Auto, Paksa Media3, Paksa MPV). Konsekuensinya, ukuran APK lebih besar karena menyertakan pustaka native `libmpv` dan `FFmpeg` (dimitigasi dengan opsi split ABI `arm64-v8a` / `armeabi-v7a` saat rilis).

## ADR-002: Native Jellyfin Client dengan Kebijakan Direct Play vs Transcode Eksplisit
- **Konteks**: Banyak client Jellyfin menyembunyikan keputusan transcode di balik logika otomatis sehingga server sering terkena beban transcode CPU tinggi tanpa disadari pengguna, atau sebaliknya gagal memutar saat jaringan lambat.
- **Keputusan**: Menggunakan `jellyfin-sdk-kotlin` dan membangun `JellyfinPlaybackPolicy` + `DeviceProfileBuilder` yang menyediakan 3 mode eksplisit: `DIRECT_PLAY_ONLY`, `SMART_AUTO`, dan `FORCE_TRANSCODE` (dengan preset bitrate/resolusi yang dapat diganti langsung dari OSD player).
- **Konsekuensi**: Pengguna punya kendali total atas beban server maupun penggunaan kuota data. Konsekuensinya, perlu pengujian berkala terhadap kompatibilitas API Jellyfin `10.9+` / `10.10+`.

## ADR-003: Urutan Pengembangan Bertahap (Player Core Dulu → Jellyfin → NAS/Power User)
- **Konteks**: Membangun pemutar dual-engine sekaligus client Jellyfin penuh dan klien NAS sekaligus di rilis pertama berisiko menghasilkan fondasi player yang tidak stabil.
- **Keputusan**: Memfokuskan `v0.1.0` pada pematangan `core-player/` (Dual Engine Media3 + MPV, OSD, gesture, subtitle, lokal & URL), lalu `v0.2.0` menambahkan Native Jellyfin Client, dan `v0.3.0` menambahkan NAS (SMB/WebDAV/SFTP), Offline Download, serta fitur power user (`mpv.conf`, shaders).
- **Konsekuensi**: Setiap rilis dapat langsung dipakai harian dengan stabil, sementara kontrak arsitektur `core-jellyfin/` dan `core-sources/` sudah dirancang sejak awal agar tidak perlu refaktor besar.

## ADR-004: Kotlin + Jetpack Compose + Material 3 dengan Tema AMOLED `#000000`
- **Konteks**: Sebagai bagian dari ekosistem aplikasi PX (seperti PX-Clone), antarmuka harus terasa konsisten, hemat daya pada layar OLED, kontras tinggi untuk ruangan gelap saat menonton film, dan mulus di layar 120Hz/144Hz.
- **Keputusan**: Membangun seluruh UI dengan Kotlin, Jetpack Compose, dan Material 3 menggunakan palet AMOLED `#000000` (permukaan `#141414`, border `#262626`, CTA `#FFFFFF`, hijau `#22C55E` untuk Direct Play / aktif, amber `#F59E0B` untuk Transcode) sebagai default, sambil menyediakan opsi warna aksen kustom di Setelan.
- **Konsekuensi**: Pengalaman menonton dan navigasi gelap sangat nyaman di mata. Konsekuensinya, mode terang (Light Mode) menjadi prioritas sekunder (opsional di Setelan).

## ADR-005: Penyimpanan Hybrid (Room DB + `PxPlayerStore` JSON `.pxplayer`)
- **Konteks**: Berbeda dengan PX-Clone yang hanya menyimpan metadata ringan, PX-Player menyimpan riwayat tontonan, posisi resume ribuan file lokal, cache metadata Jellyfin, dan antrean unduhan offline, sekaligus tetap butuh backup preferensi yang mudah dipindah antar HP.
- **Keputusan**: Memakai **Room Database** untuk data relasional/besar (riwayat, posisi resume, daftar server, unduhan offline) dan **`PxPlayerStore` JSON berversi (`schemaVersion = 1`)** untuk preferensi global, profil engine, preset transcode, dan `mpv.conf` yang dapat diekspor/impor ke berkas `.pxplayer`.
- **Konsekuensi**: Query cepat untuk pustaka besar tanpa membebani `SharedPreferences`, sementara backup pengaturan tetap ringan dan portabel.

## ADR-006: Keystore Rilis Permanen di GitHub Secret `KEYSTORE_BASE64`
- **Konteks**: Pembaruan langsung dari dalam aplikasi (`GitHubUpdater`) membutuhkan tanda tangan APK yang konsisten antar versi agar Android mengizinkan update timpa (*in-place*) tanpa menghapus database riwayat dan login Jellyfin.
- **Keputusan**: Menggunakan satu keystore permanen yang disimpan di GitHub Actions Secret `KEYSTORE_BASE64` untuk seluruh rilis resmi `pratamax00/px-player`.
- **Konsekuensi**: Pengguna selalu dapat memperbarui aplikasi tanpa kehilangan data. **Risiko kritis**: mengganti atau kehilangan keystore memutus jalur update in-place bagi semua pengguna eksisting.
