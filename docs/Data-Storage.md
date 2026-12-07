# Penyimpanan Data (Data Storage) — PX-Player

PX-Player menyimpan seluruh preferensi lokal, sesi server Jellyfin, dan posisi lanjutkan menonton (*resume*) secara ringan melalui **`PxPlayerStore`** (`core-storage/`) tanpa fitur ekspor/impor berkas backup eksternal.

## 1. Lokasi Penyimpanan

| Jenis Data | Lokasi | Pengelola |
| :--- | :--- | :--- |
| Preferensi tema, pemilih sumber awal, dekoder, gesture & kebijakan Jellyfin | `SharedPreferences` (`px_player_store`, key `px_player_snapshot_v2`) | `PxPlayerStore` (`core-storage/`) |
| Sesi multi-server Jellyfin (`baseUrl`, `userId`, `accessToken`, `deviceId`) | `SharedPreferences` privat aplikasi (`MODE_PRIVATE`) | `PxPlayerStore` (`core-storage/`) |
| Riwayat tontonan & posisi resume (`WatchHistoryEntry`, maks 150 item terbaru) | `PxPlayerStore` + sinkronisasi `/Sessions/Playing/Progress` ke server Jellyfin | `PxPlayerStore` & `JellyfinApiClient` |
| Cache thumbnail video lokal & poster/backdrop Jellyfin | Memori in-process `LruCache<String, Bitmap>` | `VideoThumbnailCache` & `JellyfinImageCache` |
| Cache unduhan update APK | `<cacheDir>/updates/px-player-update.apk` | `GitHubUpdater` |

## 2. Struktur `PxPlayerSnapshot` (`px_player_snapshot_v2`)

| Field | Tipe | Default | Keterangan |
| :--- | :--- | :--- | :--- |
| `deviceId` | `String` | UUID acak | Identitas klien unik untuk header `X-Emby-Authorization` Jellyfin. |
| `settings.themeMode` | `String` | `"AMOLED"` | Mode tema (`AMOLED`, `DARK`, `LIGHT`, `SYSTEM`). |
| `settings.preferredSource` | `MediaSourceMode` | `UNSET` | Sumber pustaka saat aplikasi dibuka (`UNSET` = tanya awal, `LOCAL`, `JELLYFIN`). |
| `settings.defaultLocalView` | `String` | `"FOLDERS"` | Tampilan awal Pustaka Lokal (`FOLDERS` atau `ALL_VIDEOS`). |
| `settings.decoderMode` | `DecoderMode` | `HW_PLUS` | Mode dekoder video (`HW_PLUS`, `HW`, `SW`). |
| `settings.jellyfinStreamMode` | `JellyfinStreamMode` | `DIRECT_PLAY` | Mode streaming Jellyfin (`DIRECT_PLAY`, `SMART_AUTO`, `TRANSCODE`). |
| `settings.transcodeMaxBitrateMbps` | `Int` | `8` | Batas bitrate HLS transcode (`20`, `8`, `4`, `2` Mbps). |
| `jellyfinAccounts` | `List<JellyfinServerAccount>` | `[]` | Daftar server & akun Jellyfin yang pernah login. |
| `history` | `List<WatchHistoryEntry>` | `[]` | Riwayat posisi menit terakhir untuk pustaka Lokal & Stream URL. |

## 3. Yang TIDAK Disimpan di Repo

- Keystore rilis (`*.jks`, `*.keystore`, `keystore.properties`) — hanya disimpan aman di secret CI `KEYSTORE_BASE64`.
- Berkas video/media asli milik pengguna tidak pernah diunggah ke mana pun.
