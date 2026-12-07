# Arsitektur — PX-Player

Gambaran lapisan sistem, pemisahan modul, abstraksi Dual Playback Engine, alur pemutaran Jellyfin (Direct Play vs Transcode), dan struktur kode proyek.

## 1. Gambaran Lapisan

```text
+-----------------------------------------------------------------------+
| UI Layer (Jetpack Compose + Material 3 + AMOLED #000000)              |
| Hub/Home | Local Browser | Jellyfin Browser | Network | Player OSD    |
+-----------------------------------------------------------------------+
                  |                                    |
                  v                                    v
+-----------------------------------+  +--------------------------------+
| Source & Domain Layer             |  | Playback Abstraction Layer     |
| - MediaSourceResolver             |  | - PxPlaybackEngine (Interface) |
| - LocalMediaRepository            |  | - EngineSelectorPolicy         |
| - JellyfinRepository              |  | - Subtitle & Audio Controller  |
| - JellyfinPlaybackPolicy          |  |                                |
| - NetworkClient (SMB/WebDAV/SFTP) |  |                                |
+-----------------------------------+  +--------------------------------+
                  |                       |                         |
                  v                       v                         v
+-----------------------------------+  +----------------+  +------------+
| Data & Platform Layer             |  | Media3Engine   |  | MpvEngine  |
| - Room DB (History/Resume/Cache)  |  | ExoPlayer +    |  | libmpv +   |
| - PxPlayerStore (.pxplayer JSON)  |  | NextLib FFmpeg |  | mpv.conf   |
| - jellyfin-sdk-kotlin             |  +----------------+  +------------+
| - GitHubUpdater                   |           |                 |
+-----------------------------------+           v                 v
                                         Android OS MediaCodec / Surface
```

## 2. Pemisahan Modul

| Modul | Tanggung Jawab | Ketergantungan Utama |
| :--- | :--- | :--- |
| `app/` | Entry UI (`MainActivity`), navigasi, tema AMOLED, pengaturan, `GitHubUpdater` | Compose, Material 3, semua modul `core-*` |
| `core-player/` | Kontrak `PxPlaybackEngine`, `Media3Engine`, `MpvEngine`, permukaan render, OSD & gesture | `androidx.media3`, `nextlib`, `mpv-android-lib` |
| `core-jellyfin/` | Login, Quick Connect, browsing library, `JellyfinPlaybackPolicy`, `DeviceProfileBuilder`, sync progress | `jellyfin-sdk-kotlin`, OkHttp |
| `core-sources/` | Scanner `MediaStore` lokal, resolver Intent URI, klien SMB/WebDAV/SFTP/HTTP | `smbj`, WebDAV client, Android ContentResolver |
| `core-storage/` | Room Database (riwayat, resume, offline downloads) & `PxPlayerStore` (JSON `.pxplayer`) | Room, Kotlinx Serialization / `org.json` |

## 3. Kontrak Dual Playback Engine (`PxPlaybackEngine`)

Agar UI Player OSD, gesture, dan controller tidak perlu tahu mesin mana yang sedang aktif, kedua mesin dibungkus di balik satu interface reaktif:

- **State terpadu (`StateFlow<PlayerUiState>`)**: `isPlaying`, `isBuffering`, `positionMs`, `durationMs`, `bufferedMs`, `playbackSpeed`, `videoSize`, `audioTracks`, `subtitleTracks`, `activeEngine` (`MEDIA3` / `MPV`), `playbackMethod` (`LOCAL`, `DIRECT_PLAY`, `DIRECT_STREAM`, `TRANSCODE`), dan `mediaStats` (codec, resolusi, bitrate, fps, hwdec).
- **Perintah terpadu**: `load(PlayableMedia)`, `play()`, `pause()`, `seekTo(ms)`, `setSpeed(float)`, `selectAudioTrack(id)`, `selectSubtitleTrack(id)`, `addExternalSubtitle(uri)`, `setAudioDelay(ms)`, `setSubtitleDelay(ms)`, `setAspectMode(mode)`, `release()`.
- **Hot-Switch Engine**: Saat pengguna menekan tombol ganti engine (`Media3 ↔ MPV`) di OSD, `PlayerSessionCoordinator` menyimpan `currentPositionMs`, `selectedTracks`, dan `playbackSpeed`, melepas engine lama, menginisialisasi engine baru, lalu langsung `seekTo(currentPositionMs)` secara mulus.

## 4. Alur Pemutaran Jellyfin (Direct Play vs Direct Stream vs Transcode)

1. Pengguna memilih film/episode di `JellyfinDetailScreen` (atau mengganti kualitas dari OSD).
2. `JellyfinPlaybackPolicy` membaca preferensi pengguna (`DIRECT_PLAY_ONLY`, `SMART_AUTO`, atau `FORCE_TRANSCODE` + `maxBitrateBps`).
3. `DeviceProfileBuilder` menyusun `DeviceProfile` sesuai engine aktif (`MPV` mendeklarasikan dukungan hampir semua kontainer/codec + ASS/PGS; `Media3 + NextLib` mendeklarasikan codec HW perangkat + audio FFmpeg).
4. `JellyfinRepository` memanggil `mediaInfoApi.getPostedPlaybackInfo(...)` ke server Jellyfin.
5. Berdasarkan respons `MediaSourceInfo` dan kebijakan pengguna:
   - **Direct Play**: stream langsung ke `/Videos/{itemId}/stream?static=true&mediaSourceId=...` (nol beban CPU transcode di server).
   - **Direct Stream**: remux kontainer tanpa re-encode video/audio.
   - **Transcode**: memakai `transcodingUrl` (HLS `.m3u8`) sesuai resolusi/bitrate pilihan pengguna.
6. Selama pemutaran, `JellyfinSyncManager` mengirim `reportPlaybackStart`, `reportPlaybackProgress` berkala (tiap ~10 detik & saat pause/seek), dan `reportPlaybackStopped` saat keluar.

## 5. Alur Pemutaran Lokal & Jaringan

1. `LocalMediaRepository` memindai video lewat `MediaStore.Video.Media` dikelompokkan berdasarkan `BUCKET_DISPLAY_NAME` (folder) dan digabung dengan posisi terakhir dari Room DB.
2. Untuk protokol NAS (SMB/WebDAV/SFTP), `NetworkStreamBridge` menyediakan `DataSource.Factory` kustom untuk Media3 atau local HTTP proxy loopback `127.0.0.1` untuk `libmpv` agar seeking tetap instan.
3. Intent eksternal (`ACTION_VIEW` dengan `video/*`) langsung membuka `PlayerActivity` tanpa perlu memuat dashboard utama terlebih dahulu.

## 6. Peta File Awal (Rencana Implementasi)

```text
app/src/main/java/com/pratamax/pxplayer/
├── MainActivity.kt                  # Entry UI, edge-to-edge, 120Hz lock
├── PlayerActivity.kt                # Activity khusus fullscreen, PiP, frame-rate matching
├── PxPlayerApplication.kt           # Inisialisasi DI, store, dan cache
├── core/updater/GitHubUpdater.kt    # Cek GitHub Releases API, unduh & pasang APK
└── ui/
    ├── PxPlayerApp.kt               # Root composable & navigasi tab (Beranda, Lokal, Jellyfin, Jaringan)
    ├── theme/Theme.kt               # Palet AMOLED PxColors, typography, opsi aksen
    ├── components/PxCommonUi.kt     # Logo PX, badge codec/Direct Play/Transcode, skeleton
    └── screens/
        ├── HomeScreen.kt            # Lanjutkan Menonton (gabungan Lokal + Jellyfin)
        ├── LocalBrowserScreen.kt    # Folder & daftar video lokal
        ├── JellyfinScreen.kt        # Server switcher, library, detail film/series
        ├── NetworkScreen.kt         # Direct URL, SMB, WebDAV, SFTP
        ├── PlayerScreen.kt          # OSD Player, gesture, sheet Track/Engine/Quality
        └── SettingsScreen.kt        # Engine, Jellyfin policy, Subtitle, Gestures, Backup, Updater
```
