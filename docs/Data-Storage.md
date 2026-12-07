# Penyimpanan Data (Data Storage) — PX-Player

PX-Player memakai arsitektur penyimpanan hybrid: **Room Database** untuk data operasional bervolume besar dan **`PxPlayerStore` (JSON berversi `schemaVersion = 1`)** untuk preferensi serta ekspor/impor cadangan `.pxplayer`.

## 1. Lokasi Penyimpanan

| Jenis Data | Lokasi | Pengelola |
| :--- | :--- | :--- |
| Preferensi global, profil engine, `mpv.conf` | DataStore / `SharedPreferences` (`px_player_store`, key `px_player_snapshot_v1`) | `PxPlayerStore` (`core-storage/`) |
| Riwayat tontonan, posisi resume, daftar server, antrean offline | SQLite Room DB (`px_player.db`) | `PxDatabase` (`core-storage/`) |
| Access token Jellyfin & kredensial NAS | `EncryptedSharedPreferences` / Android Keystore | `SecureCredentialStore` (`core-storage/`) |
| Berkas unduhan offline Jellyfin | `<externalFilesDir>/downloads/<serverId>/<itemId>/` | `OfflineDownloadManager` |
| Font subtitle kustom & GLSL shaders | `<filesDir>/fonts/` & `<filesDir>/shaders/` | `AssetResourceStore` |
| Cache unduhan update APK | `<cacheDir>/updates/px-player-update.apk` | `GitHubUpdater` |
| Log diagnostik runtime | Memori in-process (`ArrayDeque`, maks 100 baris) | `DiagnosticLogger` |

## 2. Skema Room Database (`px_player.db`, `version = 1`)

### Tabel `watch_history`
| Kolom | Tipe | Keterangan |
| :--- | :--- | :--- |
| `mediaKey` | `TEXT PK` | ID unik (`local:<contentUriHash>`, `jellyfin:<serverId>:<itemId>`, `net:<urlHash>`). |
| `sourceType` | `TEXT` | `LOCAL`, `JELLYFIN`, `SMB`, `WEBDAV`, `SFTP`, `URL`. |
| `title` | `TEXT` | Judul tampilan media. |
| `uriOrItemId` | `TEXT` | URI lokal/URL atau `itemId` Jellyfin. |
| `positionMs` | `INTEGER` | Posisi terakhir dalam milidetik. |
| `durationMs` | `INTEGER` | Total durasi media. |
| `selectedAudioId` | `TEXT?` | ID trek audio terakhir dipilih. |
| `selectedSubtitleId` | `TEXT?` | ID trek subtitle terakhir dipilih. |
| `preferredEngine` | `TEXT?` | Override engine per-media (`AUTO`, `MEDIA3`, `MPV`). |
| `lastPlayedAt` | `INTEGER` | Epoch ms terakhir diputar. |

### Tabel `jellyfin_servers`
| Kolom | Tipe | Keterangan |
| :--- | :--- | :--- |
| `serverId` | `TEXT PK` | UUID server dari Jellyfin. |
| `name` | `TEXT` | Nama server. |
| `baseUrl` | `TEXT` | URL dasar server (`https://...` atau LAN `http://...`). |
| `userId` | `TEXT` | UUID akun pengguna aktif di server ini. |
| `username` | `TEXT` | Nama pengguna untuk tampilan. |
| `isActive` | `INTEGER` | Penanda server aktif saat ini (`0`/`1`). |

*(Access token disimpan terpisah di `SecureCredentialStore`, bukan di tabel SQLite polos).*

### Tabel `network_bookmarks` & `offline_downloads`
- `network_bookmarks`: menyimpan bookmark SMB/WebDAV/SFTP (`id`, `label`, `protocol`, `host`, `port`, `sharePath`, `username`).
- `offline_downloads`: menyimpan status unduhan offline Jellyfin (`downloadId`, `serverId`, `itemId`, `localFilePath`, `isTranscoded`, `progressPercent`, `status`, `pendingSyncPositionMs`).

## 3. Skema `PxPlayerStore` (`schemaVersion = 1`)

### Root (`PxPlayerSnapshot`)
| Field | Tipe | Default | Keterangan |
| :--- | :--- | :--- | :--- |
| `schemaVersion` | `Int` | `1` | `CURRENT_SCHEMA_VERSION = 1`. |
| `appearance` | `AppearanceSettings` | AMOLED `#000000` | Mode tema (`AMOLED`, `DARK`, `SYSTEM`), aksen warna opsional, bahasa (`id`/`en`). |
| `engine` | `EngineSettings` | `AUTO` | Engine default (`AUTO`, `MEDIA3`, `MPV`), `preferMpvForAss`, `media3DecoderPriority`, `mpvHwdec`, `mpvToneMapping`, `mpvCustomConf`. |
| `jellyfin` | `JellyfinSettings` | `SMART_AUTO` | `playbackMode` (`DIRECT_PLAY_ONLY`, `SMART_AUTO`, `FORCE_TRANSCODE`), `wifiMaxBitrateBps`, `cellularMaxBitrateBps`, `autoSkipIntro`, `autoSkipCredits`. |
| `playerUx` | `PlayerUxSettings` | default | Gesture brightness/volume/seek, `doubleTapSeekSec` (`10`), `longPressSpeed` (`2.0f`), `autoFrameRateMatch`, `autoPip`, `rememberBrightness`. |
| `subtitle` | `SubtitleSettings` | default | Bahasa default, ukuran font, warna, outline, posisi bawah, `overrideAssStyle` (`false`). |
| `exportedServers` | `List<ServerProfileStub>` | `[]` | Daftar `name` + `baseUrl` server (tanpa token sensitif). |

## 4. Format Backup `.pxplayer` & Migrasi Skema

- Format: JSON UTF-8 (`px-player-backup.pxplayer`) melalui Android Storage Access Framework (`CreateDocument` / `OpenDocument`).
- Field `schemaVersion` wajib selalu ada di root JSON.
- Field opsional baru boleh ditambahkan dengan nilai default aman tanpa memecah kompatibilitas; perubahan struktural wajib menaikkan `CURRENT_SCHEMA_VERSION` dan menambahkan migrasi dari `schemaVersion = 1`.

## 5. Yang TIDAK Disimpan / Tidak Diekspor

- Keystore rilis (`*.jks`, `*.keystore`, `keystore.properties`) — hanya di secret CI `KEYSTORE_BASE64`.
- Access token Jellyfin dan password NAS — tidak pernah ditulis ke berkas backup `.pxplayer` standar.
- Berkas video/media asli milik pengguna tidak pernah diunggah ke mana pun.
