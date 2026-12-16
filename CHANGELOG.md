# Changelog — PX-Player

Semua perubahan penting pada proyek ini dicatat dalam berkas ini.

## [v0.9.1] — 2026-12-16

- **Perbaikan Koneksi PX-Stream "Muter Doang":** Mengubah pemuatan pustaka server menjadi *fail-fast* (`connectTimeout = 5 dtk`, probe `3.5 dtk`) dan paralel (`async`) agar tidak lagi berputar 40–60 detik saat server lama mati/berhenti, membersihkan state saat ganti akun, serta menambahkan tombol **Ganti Server** langsung di layar error.
- **Penyelarasan Logo Header Lokal 1:1 dengan Ikon Aplikasi:** `PxPlayerLogoBox` kini merender langsung drawable resmi `ic_launcher_foreground` sehingga logo di header Lokal, Splash Screen, dan Onboarding 100% identik dengan ikon aplikasi.
- **Notifikasi Update Langsung Muncul Saat Aplikasi Dibuka:** Pengecekan pembaruan GitHub kini berjalan paralel sejak awal splash screen dan langsung menampilkan banner & notifikasi *"Pembaruan PX-Player vX.Y.Z tersedia!"* begitu aplikasi terbuka.

## [v0.9.0] — 2026-12-16

- **Integrasi Native PX-Stream `v0.3.0` (Tetap Kompatibel Jellyfin):**
  - **Auto-Probe Port `:7805` & Branding Server:** Cukup ketik IP Tailscale/LAN (`100.99.15.68`) untuk otomatis mendeteksi PX-Stream di port `:7805` (sebelum `:8096`), tab diselaraskan menjadi **Server**, dan otomatis mengenali mode **PX-Stream • Direct Play Native (0% CPU transcoding)**.
  - **Auto-Load Subtitle Sidecar dari Server (`.srt`/`.ass`/`.ssa`/`.vtt`):** Menghubungkan `DeliveryUrl` (`/Videos/{id}/{sourceId}/Subtitles/{index}/Stream.{ext}`) dari PX-Stream langsung ke `Media3Engine` agar semua subtitle eksternal di server otomatis tampil di menu `CC` (termasuk saat auto-next episode).
  - **Rak *"Berikutnya (Next Up)"* (`/Shows/NextUp`):** Menampilkan episode selanjutnya dari anime/serial yang sedang diikuti tepat di beranda Server.
  - **Tombol 1-Ketuk `Favorit Server (★)` & `Sudah Ditonton (✓)`:** Terhubung langsung ke `/Users/{uid}/FavoriteItems/{id}` & `/PlayedItems/{id}`, plus chip filter **`★ Favorit`** di pustaka Server.
  - **Login Quick Connect (Kode 6 Digit):** Masuk ke PX-Stream cukup dengan menyetujui kode 6 digit di dashboard server (`/QuickConnect/*`) tanpa ketik sandi.
  - **Tampilan Genre & Studio (AniList / `.nfo`):** Menampilkan chip Genre & Studio di halaman detail Anime/Film.

## [v0.8.1] — 2026-12-09

- **Tombol Rotasi Manual Selalu Tersedia (Bersama Auto-Orientasi Pintar):** Menambahkan tombol **Putar Layar Manual** tepat di bilah bawah (sebelah Kunci Layar) sekaligus mengembalikan ikon **Rotasi Layar** ke default 5 ikon Quick-Bar ringkas ala MX Player. Rotasi manual kini membaca orientasi aktual perangkat (`Configuration.ORIENTATION_LANDSCAPE`) sehingga 1 ketukan selalu langsung memutar Potret ↔ Landscape tanpa bertabrakan dengan Auto-Orientasi.

## [v0.8.0] — 2026-12-09

- **In-App Floating Window (Jendela Video Mengambang di Dalam Aplikasi):** Bisa mengecilkan pemutar video menjadi jendela melayang yang bisa digeser bebas di atas tab Lokal, Jellyfin, maupun Setelan (lewat Quick-Bar **Jendela In-App** atau menu `⋮` → **Putar di Jendela Mengambang**), lengkap dengan kontrol Play/Pause, Expand kembali ke layar penuh di detik yang sama, dan Tutup.
- **#1 — Multi-Select & Aksi Massal di Pustaka Lokal:** Tekan tahan video mana saja untuk memilih banyak video sekaligus, lalu **Sembunyikan ke Folder Privat sekaligus** atau **Tambahkan ke Playlist** secara massal.
- **#2 — Playlist Kustom & Video Favorit (`★`):** Menambahkan tab **`Playlist`** di Pustaka Lokal untuk mengelola daftar **Video Favorit** dan membuat **Playlist Kustom** lintas folder.
- **#6 — Kartu *"Berikutnya dalam X dtk"* (Countdown ala Netflix/Jellyfin):** Di 10 detik terakhir episode/video berikutnya, muncul kartu melayang di pojok kanan bawah dengan hitung mundur serta tombol **Putar Sekarang** atau **Batal**.

## [v0.7.0] — 2026-12-09

- **Auto-Orientasi Pintar (Smart Auto-Rotation):** Mendeteksi dimensi video + rotasi otomatis saat dibuka — video potret (`9:16` HP/Reels) otomatis tampil potret dan film landscape (`16:9`) otomatis masuk landscape. Dapat dinyalakan/matikan di **Setelan → Auto-Orientasi Pintar**, dan tombol rotasi manual tetap bebas digunakan kapan saja.
- **Thumbnail Preview Saat Geser Seekbar (Scrub Preview):** Menampilkan kartu pratinjau frame video secara instan (`LruCache` + `MediaMetadataRetriever` keyframe) beserta stempel waktu tepat di atas jari saat menggeser seekbar pada video lokal, serta stempel waktu melayang yang mulus untuk stream Jellyfin/jaringan.

## [v0.6.1] — 2026-12-09

- **Perbaikan Video Potret & HandBrake "Pas ke Layar" (Sesuai MX Player):** Menghapus penimpaan `AspectRatioFrameLayout.setAspectRatio()` di mode `Otomatis` yang sebelumnya menimpa rotasi potret `90°/270°` menjadi kotak, menambahkan opsi rasio potret **`9:16`** & **`3:4`**, serta memperbaiki teks lencana `HW+` di bilah atas.
- **Biometrik Native (Sidik Jari / Wajah) untuk Folder Privat:** Menggunakan `androidx.biometric:biometric:1.1.0` (`BiometricPrompt`) sehingga prompt Sidik Jari / Face Unlock sistem muncul otomatis saat membuka Folder Privat (tetap dengan fallback PIN 4 digit).

## [v0.6.0] — 2026-12-09

- **Perbaikan Bug Hold `2.0x` Seek Mundur ~2 Detik:** Mengisolasi gesture hold kecepatan `2.0x` agar geseran mikro jari selama layar ditahan tidak lagi memicu `HORIZONTAL_SEEK` saat jari dilepas.
- **Perbaikan Perbesaran Video & Rasio Aspek (Video HandBrake Kotak):** Memperbaiki mode `100%` dan menambahkan pilihan **Rasio Aspek (`Otomatis`, `16:9`, `18:9`, `21:9`, `4:3`)** + dukungan SAR (`pixelWidthHeightRatio`) di dialog Perbesaran Video agar video hasil kompresi HandBrake yang anamorphic/kotak langsung pas di layar.
- **#1 — Folder Privat (Kunci PIN 4 Digit & Sidik Jari / Kunci Layar):** Sembunyikan video sensitif dari daftar Lokal dan riwayat melalui menu `⋮` → **Sembunyikan ke Folder Privat**, lalu buka lewat ikon gembok di header Lokal dengan PIN atau biometrik perangkat.
- **#2 — Browser Jaringan Lokal (SMB Windows Share / NAS / WebDAV / HTTP Folder):** Tambah server jaringan Wi-Fi lokal (mendukung `smb://` native via `jcifs-ng` + `SmbDataSource`, WebDAV `PROPFIND`, dan HTTP Autoindex) untuk streaming langsung dari PC/NAS/Router tanpa copy file ke HP.
- **#3 — Sinkronisasi Audio Delay Real-Time (`±50ms` / `±100ms`):** Menambahkan `AudioDelayProcessor` berbasis PCM pada `Media3Engine` yang dapat diatur langsung di dialog **Audio & Sinkronisasi** untuk mengatasi delay suara Bluetooth/TWS.
- **#4 — Kustomisasi Urutan & Item Quick-Bar:** Pilih dan urutkan sendiri 5 ikon favorit yang tampil pada Quick-Bar ringkas langsung melalui menu **Atur Quick-Bar**.

## [v0.5.0] — 2026-12-09

- **HUD Volume & Kecerahan Langsung Hilang Saat Jari Dilepas:** Menyamakan perilaku overlay Volume dan Kecerahan dengan Seek & Percepatan `2.0x` — begitu jari diangkat, HUD langsung menghilang tanpa jeda menggantung.
- **Floating Play Button (Lanjut Terakhir Diputar ala MX Player):** Menambahkan tombol Play bulat melayang (`56dp`) di sudut kanan bawah tab **Lokal** untuk langsung melanjutkan video terakhir beserta posisi menit terakhirnya dalam 1 ketukan.
- **Subtitle Eksternal (`.srt` / `.vtt` / `.ass`) & Sinkronisasi Delay (`±0.1s` / `±0.5s`):** Kini bisa memilih berkas subtitle eksternal langsung dari dialog Subtitle di dalam Player serta menggeser timing subtitle (`-0.5s`, `-0.1s`, `0s`, `+0.1s`, `+0.5s`) secara instan.
- **Auto Skip Intro / Outro Jellyfin + Tombol Cepat `+85 dtk` Anime:** Mendukung endpoint `/MediaSegments/{itemId}` (Jellyfin 10.10+) dan fallback plugin Intro Skipper dengan tombol melayang `"Lewati Intro"` / `"Lewati Outro"` / `"Lewati Recap"`, plus tombol cepat `+85 dtk` di Quick-Bar.
- **Unduh Offline Jellyfin (`Movies/PX-Player`):** Menambahkan tombol **Unduh Offline** dengan indikator progres langsung di halaman detail Film maupun daftar Episode Serial Jellyfin; berkas tersimpan otomatis ke `Movies/PX-Player` dan langsung muncul di tab **Lokal**.
- **Optimasi Ukuran APK dengan R8 Shrinking:** Mengaktifkan `isMinifyEnabled = true` & `isShrinkResources = true` beserta aturan ProGuard aman untuk Media3 & decoder FFmpeg sesuai standar `px-standards`.

## [v0.4.1] — 2026-12-08

- **5 Mode Perbesaran Video + Hold Dialog (Persis MX Player):** Melengkapi mode `Pas ke Layar`, `Rentangkan`, `Potong`, `100%`, dan `Kustom` (slider `50%–250%`). Ketuk singkat tombol Perbesaran untuk ganti cepat, **tekan tahan (hold)** untuk membuka dialog pilihan radio.
- **Aksi Hold pada Tombol OSD:** Tekan tahan tombol `1X` membuka dialog kecepatan (`0.25x–4.0x` + atur kecepatan *Long-Press FF*), dan tekan tahan tombol `CC` langsung membuka pengaturan teks subtitle.
- **Quick-Bar Ringkas vs Diperluas (`>` / `<`) & Seekbar Tipis ala MX Player:** Saat dilipat hanya tampil 5 ikon bersih tanpa teks; saat diperluas (`>`) tampil semua ikon lengkap dengan label teks di bawahnya. Seekbar diganti `MxSlimSeekBar` tipis (`3dp` track + thumb `12dp`).

## [v0.4.0] — 2026-12-08

- **Perbaikan Total Bug HUD Volume/Kecerahan/Seek Nyangkut:** Menambahkan blok `try/finally` pada `awaitEachGesture`, flag `isGestureActive`, `hudNonce`, dan safety watchdog sehingga overlay Volume, Kecerahan, serta Seek dijamin langsung menghilang rapi begitu jari dilepas atau gesture terinterupsi sistem.
- **OSD Semi-Transparan + Baterai, Jam & Titik Merah Indikator:** Bilah atas, quick-tools, bilah bawah, dan panel kanan sekarang berlatar semi-transparan agar video tetap terlihat jelas; menampilkan persentase baterai live (termasuk status pengisian), jam `HH.mm`, dan titik merah indikator saat fitur aktif (Pewaktu Tidur / Ekualiser).
- **Panel Alat MX Player Lengkap (Semi-Transparan di Kanan):**
  - **Ekualiser Audio 5-Band** nyata (`Normal`, `Bass Boost`, `Vokal`, `Sinema`, `Rock`, `Pop`).
  - **Pengaturan Tampilan 4 Tab (`Layar | Kendali | Navigasi | Teks`):** Atur baterai/jam, waktu berlalu sudut kiri, posisi bilah kemajuan di bawah tombol, toggle per-gesture, durasi auto-hide OSD, interval FF/RW, serta kustomisasi subtitle live (ukuran `60%–180%`, tebal, warna, latar transparan/kotak, outline, batas bawah).
  - **Pewaktu Tidur (Sleep Timer)** (`15–90 mnt` & *Berhenti di Akhir Video*), **Bookmark Video**, **Daftar Putar (Playlist)**, **Screenshot Frame (`Pictures/PX-Player`)**, dan **Repeat Mode (`Mati / Ulangi 1 / Ulangi Semua`)**.

## [v0.3.7] — 2026-12-08

- **Subtitle Bersih Tanpa Background Hitam:** Mengatur `SubtitleView` pada `PlayerActivity` dengan latar belakang transparan (`Color.TRANSPARENT`), teks putih tegas, dan outline hitam tipis ala MX Player / Findroid.
- **Manajemen Berkas Video Lokal (`⋮` Menu):** Menambahkan aksi **Ganti Nama (Rename)** (ekstensi otomatis terjaga), **Hapus Video Permanen** (mendukung Scoped Storage Android 11+ lewat `MediaStore.createWriteRequest` & `createDeleteRequest`), **Bagikan Video (Share)**, serta **Buka di Aplikasi Lain**.

## [v0.3.6] — 2026-12-08

- **Auto-Fallback Decoder Hardware → Software Native (Perbaikan Chipset Unisoc/MediaTek):** Menambahkan `MediaCodecSelector` kustom pada `Media3Engine`. Saat decoder hardware (seperti `c2.unisoc.avc.decoder`) gagal mengonfigurasi/mendekode video Direct Play, player otomatis mem-blacklist decoder bermasalah tersebut dan langsung melanjutkan pemutaran **Direct Play (Native)** memakai decoder software Android (`c2.android.*` / `OMX.google.*`) tanpa perlu transcode server. Mode `SW` manual kini juga benar-benar memprioritaskan decoder software.
- **Fallback Anti-HTTP 403 di `GitHubUpdater`:** Jika `api.github.com` terkena batas 60 request/jam per IP (HTTP 403/429), pengecekan pembaruan otomatis beralih ke redirect web `github.com/.../releases/latest` yang bebas rate-limit.

## [v0.3.5] — 2026-12-08

- **Decoder FFmpeg Native Resmi Jellyfin (`media3-ffmpeg-decoder:1.5.0+1`):** Menambahkan ekstensi decoder FFmpeg resmi yang dipakai Findroid ke `core-player` sehingga **Direct Play (Native tanpa transcode server)** kini mendukung audio **AC-3, E-AC-3, DTS, DTS-HD, TrueHD, FLAC, ALAC, Opus, dan Vorbis** langsung di perangkat melalui mode `HW+` maupun `SW`.
- **Optimasi `Media3Engine` untuk Direct Play MKV/MP4:** Menambahkan `DefaultExtractorsFactory` (`constantBitrateSeekingEnabled`), `AudioAttributes` film/media, dan `handleAudioBecomingNoisy`.

## [v0.3.4] — 2026-12-08

- **Perbaikan Pemutaran Video Jellyfin (`PlaybackInfo` + `/stream.{container}` + MIME HLS):** Mode `Direct Play` kini memanggil `/Items/{id}/PlaybackInfo` untuk memperoleh `mediaSourceId`, `playSessionId`, dan ekstensi kontainer asli (`/Videos/{id}/stream.mkv` atau `.mp4`) ala Findroid, serta menetapkan MIME `application/x-mpegURL` secara eksplisit di `Media3Engine` untuk stream HLS.
- **Overlay Error Diagnostik + Tombol 1-Ketuk Transcode di Player:** Menampilkan kode & pesan error asli jika media gagal diputar (tidak lagi layar hitam bisu) lengkap dengan tombol **Coba Lagi** dan **Putar dengan Transcode (H.264)**, serta menghapus `launchMode="singleTask"` pada `PlayerActivity`.
- **Kepatuhan `px-standards`:** Menambahkan pembersihan otomatis berkas `*.apk` di `cacheDir/updates/` pada background thread saat `MainActivity.onCreate()` dan sinkronisasi aset ke `px-standards/px-player/`.

## [v0.3.3] — 2026-12-08

- **Perbaikan Ring `FloatingUpdateBanner`:** Menghapus lengkungan progress bar putih `72%` sebelum unduhan dimulai; lingkaran luar kini bersih (hanya border netral) dan progress hijau baru mulai terisi setelah tombol **Perbarui** diketuk.

## [v0.3.2] — 2026-12-08

- **Mekanisme Notifikasi & Posisi Update Banner Identik PX-Clone:** Mengganti seluruh `Toast` sistem Android menjadi in-app `Scaffold` + `SnackbarHost` bergaya PX-Clone, serta menempatkan `FloatingUpdateBanner` tepat di bawah header pada tab **Lokal** maupun **Jellyfin**.
- **Animasi Klik Tombol & Transisi Layar Identik PX-Clone:** Menambahkan `pxPressClickable` (*spring press-scale* `0.95f` ala PX-Clone) pada tombol bulat, pill tag, segmented bar, bottom bar, kartu folder/video, dan tombol aksi, plus transisi antar-tab `AnimatedContent` berbasis spring 120Hz.
- **Tampilan Tombol & Bottom Bar `68dp` Identik PX-Clone:** Menyelaraskan docked bottom bar (`68dp`, ikon `22dp` di atas teks `11sp SemiBold` + indikator hijau `8dp`), `SmallPillTag` (`32dp`, radius `10dp`), dan `SegmentedTabItem` (`32dp`) agar seragam dengan PX-Clone.

## [v0.3.1] — 2026-12-08

- **Perbaikan Koneksi & Pemutaran Server Jellyfin (Setara Findroid):** Menambahkan auto-probe URL cerdas (`https://`, `:8096`, `:8920`, pembersihan `/web/index.html` & fragment `#`), penanganan manual redirect lintas protokol `HTTP ↔ HTTPS` tanpa menghilangkan body `POST`, header standar `Authorization: MediaBrowser ...` + `X-Emby-Token` + `User-Agent` ramah reverse proxy (Cloudflare/Nginx/Caddy), serta dukungan header & cross-protocol redirect langsung di `Media3Engine`.
- **Auto-Discovery Server Jellyfin di Wi-Fi/LAN (UDP 7359):** Form login Jellyfin kini otomatis memindai server Jellyfin di jaringan lokal dan menampilkannya sebagai daftar siap ketuk (sama seperti Findroid).
- **Dukungan Sertifikat CA Lokal (`network_security_config.xml`) & Pesan Error Jelas:** Menambahkan kepercayaan sertifikat `user` CA untuk homelab/reverse-proxy lokal serta menampilkan notifikasi pesan error jika resolusi stream gagal.

## [v0.3.0] — 2026-12-07

- **Pemilih Sumber Pustaka Awal & Navigasi 3 Tab Simetris (`Lokal | Jellyfin | Setelan`):** Saat pertama kali dibuka (atau ketika mode *Tanya Awal* dipilih di Setelan), pengguna dapat langsung memilih antara **Penyimpanan Lokal** atau **Server Jellyfin**. Masing-masing sumber memiliki halaman dan daftar pustakanya sendiri yang terpisah rapi tanpa dicampur.
- **Pustaka Server Jellyfin Native Lengkap (`JellyfinApiClient` + `JellyfinLibraryScreen`):** Mendukung login akun asli (`/Users/AuthenticateByName`), multi-server switcher, kategori pustaka asli server (`/Users/{id}/Views`), baris *Lanjutkan Menonton* (`/Items/Resume`), grid poster 3 kolom, halaman detail Film (pilih trek Audio/Subtitle & mode **Direct Play** tanpa beban transcode vs **Transcode HLS 20M/8M/4M/2M**), halaman Serial TV/Anime (*Seasons → Episodes* + playlist episode beruntun), penggantian mode `DIRECT PLAY ↔ TRANSCODE` langsung dari OSD Player, serta sinkronisasi progress tontonan balik ke server Jellyfin.
- **Perbaikan Total Gesture Swipe di Video Player (`awaitEachGesture` Terpadu):** Memperbaiki bug gesture swipe yang sebelumnya tertahan oleh detector pinch-zoom 2 jari. Kini 1 jari terkunci presisi berdasarkan sumbu gerak (**geser horizontal untuk seek**, **geser vertikal kiri untuk kecerahan**, **geser vertikal kanan untuk volume hingga Boost 200%**), sementara **cubit 2 jari untuk zoom**, **ketuk ganda seek**, dan **ketuk tahan `2.0x`** tetap berjalan mulus bersamaan.
- **Pembersihan UI Menyeluruh & Penghapusan Fitur Backup/Restore:** Menghapus seluruh fitur ekspor/impor cadangan `.pxplayer` dari aplikasi dan Setelan, mengganti tombol resume melayang yang menumpuk di kanan bawah menjadi kartu *Lanjutkan Menonton* in-flow yang rapi di bagian atas daftar lokal, serta mempertahankan tema `AMOLED #000000` dan `FloatingUpdateBanner` identik ekosistem PX.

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
