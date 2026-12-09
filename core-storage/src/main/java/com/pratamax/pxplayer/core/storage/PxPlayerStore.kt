package com.pratamax.pxplayer.core.storage

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class MediaSourceMode { UNSET, LOCAL, JELLYFIN }
enum class DecoderMode { HW_PLUS, HW, SW }
enum class JellyfinStreamMode { DIRECT_PLAY, SMART_AUTO, TRANSCODE }
enum class AspectRatioMode { FIT, STRETCH, CROP, ORIGINAL_100, CUSTOM }
enum class ForcedAspectRatio(val label: String, val ratio: Float?) {
    AUTO("Otomatis", null),
    R_16_9("16:9", 16f / 9f),
    R_9_16("9:16", 9f / 16f),
    R_18_9("18:9", 18f / 9f),
    R_21_9("21:9", 21f / 9f),
    R_4_3("4:3", 4f / 3f),
    R_3_4("3:4", 3f / 4f)
}
enum class SortOrderMode { DATE_DESC, NAME_ASC, SIZE_DESC, DURATION_DESC }
enum class NetworkProtocol { SMB, WEBDAV, HTTP_INDEX }

data class NetworkServerConfig(
    val id: String,
    val name: String,
    val protocol: NetworkProtocol,
    val hostOrUrl: String,
    val sharePath: String = "",
    val username: String = "",
    val password: String = ""
)

data class CustomPlaylist(
    val id: String,
    val name: String,
    val videoUris: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)

val DEFAULT_QUICK_BAR_ITEMS = listOf("EQ", "SPEED", "SCREENSHOT", "BG_PLAY", "ROTATE")

data class JellyfinServerAccount(
    val id: String,
    val serverName: String,
    val baseUrl: String,
    val userId: String,
    val username: String,
    val accessToken: String,
    val deviceId: String
)

data class WatchHistoryEntry(
    val mediaKey: String,
    val title: String,
    val uri: String,
    val sourceType: String, // LOCAL, JELLYFIN, STREAM
    val positionMs: Long,
    val durationMs: Long,
    val jellyfinItemId: String = "",
    val lastEngine: String = "HW+",
    val lastUpdatedAt: Long = System.currentTimeMillis()
)

data class PxPlayerSettings(
    val themeMode: String = "AMOLED", // AMOLED, DARK, LIGHT, SYSTEM
    val preferredSource: MediaSourceMode = MediaSourceMode.UNSET,
    val defaultLocalView: String = "FOLDERS", // FOLDERS, ALL_VIDEOS
    val sortOrder: SortOrderMode = SortOrderMode.DATE_DESC,
    val decoderMode: DecoderMode = DecoderMode.HW_PLUS,
    val autoResume: Boolean = true,
    val backgroundPlayDefault: Boolean = false,
    val autoPip: Boolean = true,
    val doubleTapSeekSec: Int = 10,
    val longPressSpeed: Float = 2.0f,
    val swipeSeekEnabled: Boolean = true,
    val pinchZoomEnabled: Boolean = true,
    val rememberBrightness: Boolean = true,
    val savedBrightness: Float = -1f,
    val volumeBoostEnabled: Boolean = true,
    val jellyfinStreamMode: JellyfinStreamMode = JellyfinStreamMode.DIRECT_PLAY,
    val transcodeMaxBitrateMbps: Int = 8,
    val activeJellyfinServerId: String = "",
    // MX Player OSD & Subtitle Customization (v0.4.0)
    val showBatteryClock: Boolean = true,
    val showElapsedCorner: Boolean = false,
    val osdAutoHideSec: Int = 3,
    val seekbarBelowControls: Boolean = false,
    val showPrevNextButtons: Boolean = true,
    val volumeSwipeEnabled: Boolean = true,
    val brightnessSwipeEnabled: Boolean = true,
    val subtitleScalePercent: Int = 105,
    val subtitleBold: Boolean = true,
    val subtitleColorHex: String = "#FFFFFF",
    val subtitleBgEnabled: Boolean = false,
    val subtitleOutlineEnabled: Boolean = true,
    val subtitleBottomPaddingPercent: Int = 8,
    // v0.6.0: Quick-Bar customization & Private Folder PIN
    val quickBarItems: List<String> = DEFAULT_QUICK_BAR_ITEMS,
    val privatePinHash: String = "",
    val privateBiometricEnabled: Boolean = true,
    // v0.7.0: Smart Auto-Orientation
    val smartAutoOrientation: Boolean = true
)

data class PxPlayerSnapshot(
    val settings: PxPlayerSettings = PxPlayerSettings(),
    val jellyfinAccounts: List<JellyfinServerAccount> = emptyList(),
    val history: List<WatchHistoryEntry> = emptyList(),
    val privateVideoUris: List<String> = emptyList(),
    val networkServers: List<NetworkServerConfig> = emptyList(),
    val favoriteVideoUris: List<String> = emptyList(),
    val customPlaylists: List<CustomPlaylist> = emptyList(),
    val deviceId: String = UUID.randomUUID().toString()
) {
    val activeJellyfinAccount: JellyfinServerAccount?
        get() = jellyfinAccounts.firstOrNull { it.id == settings.activeJellyfinServerId }
            ?: jellyfinAccounts.firstOrNull()
}

class PxPlayerStore(context: Context) {
    companion object {
        private const val PREF_NAME = "px_player_store"
        private const val KEY_SNAPSHOT = "px_player_snapshot_v2"
    }

    private val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun load(): PxPlayerSnapshot {
        val raw = prefs.getString(KEY_SNAPSHOT, null) ?: return createInitialSnapshot()
        return parseJson(raw) ?: createInitialSnapshot()
    }

    private fun createInitialSnapshot(): PxPlayerSnapshot {
        val initial = PxPlayerSnapshot(deviceId = UUID.randomUUID().toString())
        save(initial)
        return initial
    }

    fun save(snapshot: PxPlayerSnapshot) {
        prefs.edit().putString(KEY_SNAPSHOT, toJson(snapshot)).apply()
    }

    fun updateSettings(transform: (PxPlayerSettings) -> PxPlayerSettings): PxPlayerSnapshot {
        val current = load()
        val updated = current.copy(settings = transform(current.settings))
        save(updated)
        return updated
    }

    fun resetSettings(): PxPlayerSnapshot {
        val current = load()
        val keptSource = current.settings.preferredSource
        val keptServerId = current.settings.activeJellyfinServerId
        val updated = current.copy(
            settings = PxPlayerSettings(
                preferredSource = keptSource,
                activeJellyfinServerId = keptServerId
            )
        )
        save(updated)
        return updated
    }

    fun upsertJellyfinAccount(account: JellyfinServerAccount): PxPlayerSnapshot {
        val current = load()
        val filtered = current.jellyfinAccounts.filterNot {
            it.id == account.id || (it.baseUrl.equals(account.baseUrl, ignoreCase = true) && it.userId == account.userId)
        }
        val accounts = listOf(account) + filtered
        val updated = current.copy(
            jellyfinAccounts = accounts,
            settings = current.settings.copy(
                activeJellyfinServerId = account.id,
                preferredSource = MediaSourceMode.JELLYFIN
            )
        )
        save(updated)
        return updated
    }

    fun removeJellyfinAccount(accountId: String): PxPlayerSnapshot {
        val current = load()
        val remaining = current.jellyfinAccounts.filterNot { it.id == accountId }
        val nextActive = remaining.firstOrNull()?.id.orEmpty()
        val updated = current.copy(
            jellyfinAccounts = remaining,
            settings = current.settings.copy(activeJellyfinServerId = nextActive)
        )
        save(updated)
        return updated
    }

    fun selectJellyfinAccount(accountId: String): PxPlayerSnapshot {
        return updateSettings { it.copy(activeJellyfinServerId = accountId) }
    }

    fun clearHistory(): PxPlayerSnapshot {
        val current = load()
        val updated = current.copy(history = emptyList())
        save(updated)
        return updated
    }

    fun removeHistoryItem(mediaKey: String): PxPlayerSnapshot {
        val current = load()
        val updated = current.copy(history = current.history.filterNot { it.mediaKey == mediaKey })
        save(updated)
        return updated
    }

    fun upsertHistory(entry: WatchHistoryEntry): PxPlayerSnapshot {
        val current = load()
        val filtered = current.history.filterNot { it.mediaKey == entry.mediaKey }
        val updatedList = (listOf(entry) + filtered).take(150)
        val updated = current.copy(history = updatedList)
        save(updated)
        return updated
    }

    fun hashPin(pin: String): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest("px_vault_$pin".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun setPrivatePin(pin: String): PxPlayerSnapshot {
        return updateSettings { it.copy(privatePinHash = hashPin(pin)) }
    }

    fun verifyPrivatePin(pin: String): Boolean {
        val saved = load().settings.privatePinHash
        return saved.isNotBlank() && saved == hashPin(pin)
    }

    fun setVideoPrivate(uriStr: String, makePrivate: Boolean): PxPlayerSnapshot {
        val current = load()
        val set = current.privateVideoUris.toMutableSet()
        if (makePrivate) set.add(uriStr) else set.remove(uriStr)
        val updated = current.copy(privateVideoUris = set.toList())
        save(updated)
        return updated
    }

    fun upsertNetworkServer(server: NetworkServerConfig): PxPlayerSnapshot {
        val current = load()
        val filtered = current.networkServers.filterNot { it.id == server.id }
        val updated = current.copy(networkServers = listOf(server) + filtered)
        save(updated)
        return updated
    }

    fun removeNetworkServer(serverId: String): PxPlayerSnapshot {
        val current = load()
        val updated = current.copy(networkServers = current.networkServers.filterNot { it.id == serverId })
        save(updated)
        return updated
    }

    fun setVideosPrivateBatch(uriStrs: Collection<String>, makePrivate: Boolean): PxPlayerSnapshot {
        val current = load()
        val set = current.privateVideoUris.toMutableSet()
        if (makePrivate) set.addAll(uriStrs) else set.removeAll(uriStrs.toSet())
        val updated = current.copy(privateVideoUris = set.toList())
        save(updated)
        return updated
    }

    fun toggleFavoriteVideo(uriStr: String): PxPlayerSnapshot {
        val current = load()
        val set = current.favoriteVideoUris.toMutableSet()
        if (uriStr in set) set.remove(uriStr) else set.add(uriStr)
        val updated = current.copy(favoriteVideoUris = set.toList())
        save(updated)
        return updated
    }

    fun createPlaylist(name: String, initialUris: List<String> = emptyList()): PxPlayerSnapshot {
        val current = load()
        val pl = CustomPlaylist(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "Playlist Baru" },
            videoUris = initialUris.distinct()
        )
        val updated = current.copy(customPlaylists = listOf(pl) + current.customPlaylists)
        save(updated)
        return updated
    }

    fun addVideosToPlaylist(playlistId: String, uriStrs: Collection<String>): PxPlayerSnapshot {
        val current = load()
        val updatedList = current.customPlaylists.map { pl ->
            if (pl.id == playlistId) pl.copy(videoUris = (pl.videoUris + uriStrs).distinct()) else pl
        }
        val updated = current.copy(customPlaylists = updatedList)
        save(updated)
        return updated
    }

    fun removeVideoFromPlaylist(playlistId: String, uriStr: String): PxPlayerSnapshot {
        val current = load()
        val updatedList = current.customPlaylists.map { pl ->
            if (pl.id == playlistId) pl.copy(videoUris = pl.videoUris.filterNot { it == uriStr }) else pl
        }
        val updated = current.copy(customPlaylists = updatedList)
        save(updated)
        return updated
    }

    fun deletePlaylist(playlistId: String): PxPlayerSnapshot {
        val current = load()
        val updated = current.copy(customPlaylists = current.customPlaylists.filterNot { it.id == playlistId })
        save(updated)
        return updated
    }

    private fun toJson(snapshot: PxPlayerSnapshot): String {
        val root = JSONObject()
        root.put("deviceId", snapshot.deviceId)

        val s = snapshot.settings
        root.put("settings", JSONObject().apply {
            put("themeMode", s.themeMode)
            put("preferredSource", s.preferredSource.name)
            put("defaultLocalView", s.defaultLocalView)
            put("sortOrder", s.sortOrder.name)
            put("decoderMode", s.decoderMode.name)
            put("autoResume", s.autoResume)
            put("backgroundPlayDefault", s.backgroundPlayDefault)
            put("autoPip", s.autoPip)
            put("doubleTapSeekSec", s.doubleTapSeekSec)
            put("longPressSpeed", s.longPressSpeed.toDouble())
            put("swipeSeekEnabled", s.swipeSeekEnabled)
            put("pinchZoomEnabled", s.pinchZoomEnabled)
            put("rememberBrightness", s.rememberBrightness)
            put("savedBrightness", s.savedBrightness.toDouble())
            put("volumeBoostEnabled", s.volumeBoostEnabled)
            put("jellyfinStreamMode", s.jellyfinStreamMode.name)
            put("transcodeMaxBitrateMbps", s.transcodeMaxBitrateMbps)
            put("activeJellyfinServerId", s.activeJellyfinServerId)
            put("showBatteryClock", s.showBatteryClock)
            put("showElapsedCorner", s.showElapsedCorner)
            put("osdAutoHideSec", s.osdAutoHideSec)
            put("seekbarBelowControls", s.seekbarBelowControls)
            put("showPrevNextButtons", s.showPrevNextButtons)
            put("volumeSwipeEnabled", s.volumeSwipeEnabled)
            put("brightnessSwipeEnabled", s.brightnessSwipeEnabled)
            put("subtitleScalePercent", s.subtitleScalePercent)
            put("subtitleBold", s.subtitleBold)
            put("subtitleColorHex", s.subtitleColorHex)
            put("subtitleBgEnabled", s.subtitleBgEnabled)
            put("subtitleOutlineEnabled", s.subtitleOutlineEnabled)
            put("subtitleBottomPaddingPercent", s.subtitleBottomPaddingPercent)
            put("quickBarItems", JSONArray(s.quickBarItems))
            put("privatePinHash", s.privatePinHash)
            put("privateBiometricEnabled", s.privateBiometricEnabled)
            put("smartAutoOrientation", s.smartAutoOrientation)
        })

        val accArr = JSONArray()
        snapshot.jellyfinAccounts.forEach { acc ->
            accArr.put(JSONObject().apply {
                put("id", acc.id)
                put("serverName", acc.serverName)
                put("baseUrl", acc.baseUrl)
                put("userId", acc.userId)
                put("username", acc.username)
                put("accessToken", acc.accessToken)
                put("deviceId", acc.deviceId)
            })
        }
        root.put("jellyfinAccounts", accArr)

        val histArr = JSONArray()
        snapshot.history.forEach { item ->
            histArr.put(JSONObject().apply {
                put("mediaKey", item.mediaKey)
                put("title", item.title)
                put("uri", item.uri)
                put("sourceType", item.sourceType)
                put("positionMs", item.positionMs)
                put("durationMs", item.durationMs)
                put("jellyfinItemId", item.jellyfinItemId)
                put("lastEngine", item.lastEngine)
                put("lastUpdatedAt", item.lastUpdatedAt)
            })
        }
        root.put("history", histArr)
        root.put("privateVideoUris", JSONArray(snapshot.privateVideoUris))
        val netArr = JSONArray()
        snapshot.networkServers.forEach { srv ->
            netArr.put(JSONObject().apply {
                put("id", srv.id)
                put("name", srv.name)
                put("protocol", srv.protocol.name)
                put("hostOrUrl", srv.hostOrUrl)
                put("sharePath", srv.sharePath)
                put("username", srv.username)
                put("password", srv.password)
            })
        }
        root.put("networkServers", netArr)
        root.put("favoriteVideoUris", JSONArray(snapshot.favoriteVideoUris))
        val plArr = JSONArray()
        snapshot.customPlaylists.forEach { pl ->
            plArr.put(JSONObject().apply {
                put("id", pl.id)
                put("name", pl.name)
                put("videoUris", JSONArray(pl.videoUris))
                put("createdAt", pl.createdAt)
            })
        }
        root.put("customPlaylists", plArr)
        return root.toString()
    }

    private fun parseJson(json: String): PxPlayerSnapshot? {
        return try {
            val root = JSONObject(json)
            val devId = root.optString("deviceId").ifBlank { UUID.randomUUID().toString() }
            val sObj = root.optJSONObject("settings") ?: JSONObject()
            val settings = PxPlayerSettings(
                themeMode = sObj.optString("themeMode", "AMOLED"),
                preferredSource = runCatching { MediaSourceMode.valueOf(sObj.optString("preferredSource", "UNSET")) }.getOrDefault(MediaSourceMode.UNSET),
                defaultLocalView = sObj.optString("defaultLocalView", "FOLDERS"),
                sortOrder = runCatching { SortOrderMode.valueOf(sObj.optString("sortOrder", "DATE_DESC")) }.getOrDefault(SortOrderMode.DATE_DESC),
                decoderMode = runCatching { DecoderMode.valueOf(sObj.optString("decoderMode", "HW_PLUS")) }.getOrDefault(DecoderMode.HW_PLUS),
                autoResume = sObj.optBoolean("autoResume", true),
                backgroundPlayDefault = sObj.optBoolean("backgroundPlayDefault", false),
                autoPip = sObj.optBoolean("autoPip", true),
                doubleTapSeekSec = sObj.optInt("doubleTapSeekSec", 10),
                longPressSpeed = sObj.optDouble("longPressSpeed", 2.0).toFloat(),
                swipeSeekEnabled = sObj.optBoolean("swipeSeekEnabled", true),
                pinchZoomEnabled = sObj.optBoolean("pinchZoomEnabled", true),
                rememberBrightness = sObj.optBoolean("rememberBrightness", true),
                savedBrightness = sObj.optDouble("savedBrightness", -1.0).toFloat(),
                volumeBoostEnabled = sObj.optBoolean("volumeBoostEnabled", true),
                jellyfinStreamMode = runCatching { JellyfinStreamMode.valueOf(sObj.optString("jellyfinStreamMode", "DIRECT_PLAY")) }.getOrDefault(JellyfinStreamMode.DIRECT_PLAY),
                transcodeMaxBitrateMbps = sObj.optInt("transcodeMaxBitrateMbps", 8),
                activeJellyfinServerId = sObj.optString("activeJellyfinServerId", ""),
                showBatteryClock = sObj.optBoolean("showBatteryClock", true),
                showElapsedCorner = sObj.optBoolean("showElapsedCorner", false),
                osdAutoHideSec = sObj.optInt("osdAutoHideSec", 3),
                seekbarBelowControls = sObj.optBoolean("seekbarBelowControls", false),
                showPrevNextButtons = sObj.optBoolean("showPrevNextButtons", true),
                volumeSwipeEnabled = sObj.optBoolean("volumeSwipeEnabled", true),
                brightnessSwipeEnabled = sObj.optBoolean("brightnessSwipeEnabled", true),
                subtitleScalePercent = sObj.optInt("subtitleScalePercent", 105),
                subtitleBold = sObj.optBoolean("subtitleBold", true),
                subtitleColorHex = sObj.optString("subtitleColorHex", "#FFFFFF"),
                subtitleBgEnabled = sObj.optBoolean("subtitleBgEnabled", false),
                subtitleOutlineEnabled = sObj.optBoolean("subtitleOutlineEnabled", true),
                subtitleBottomPaddingPercent = sObj.optInt("subtitleBottomPaddingPercent", 8),
                quickBarItems = buildList {
                    val qArr = sObj.optJSONArray("quickBarItems")
                    if (qArr != null && qArr.length() > 0) {
                        for (i in 0 until qArr.length()) {
                            val id = qArr.optString(i)
                            if (id.isNotBlank()) add(id)
                        }
                    } else {
                        addAll(DEFAULT_QUICK_BAR_ITEMS)
                    }
                },
                privatePinHash = sObj.optString("privatePinHash", ""),
                privateBiometricEnabled = sObj.optBoolean("privateBiometricEnabled", true),
                smartAutoOrientation = sObj.optBoolean("smartAutoOrientation", true)
            )

            val accounts = mutableListOf<JellyfinServerAccount>()
            val accArr = root.optJSONArray("jellyfinAccounts")
            if (accArr != null) {
                for (i in 0 until accArr.length()) {
                    val o = accArr.optJSONObject(i) ?: continue
                    accounts.add(
                        JellyfinServerAccount(
                            id = o.optString("id"),
                            serverName = o.optString("serverName", "Jellyfin"),
                            baseUrl = o.optString("baseUrl"),
                            userId = o.optString("userId"),
                            username = o.optString("username"),
                            accessToken = o.optString("accessToken"),
                            deviceId = o.optString("deviceId", devId)
                        )
                    )
                }
            }

            val histList = mutableListOf<WatchHistoryEntry>()
            val histArr = root.optJSONArray("history")
            if (histArr != null) {
                for (i in 0 until histArr.length()) {
                    val o = histArr.optJSONObject(i) ?: continue
                    histList.add(
                        WatchHistoryEntry(
                            mediaKey = o.optString("mediaKey"),
                            title = o.optString("title"),
                            uri = o.optString("uri"),
                            sourceType = o.optString("sourceType", "LOCAL"),
                            positionMs = o.optLong("positionMs", 0L),
                            durationMs = o.optLong("durationMs", 0L),
                            jellyfinItemId = o.optString("jellyfinItemId", ""),
                            lastEngine = o.optString("lastEngine", "HW+"),
                            lastUpdatedAt = o.optLong("lastUpdatedAt", 0L)
                        )
                    )
                }
            }

            val privateUris = mutableListOf<String>()
            val privArr = root.optJSONArray("privateVideoUris")
            if (privArr != null) {
                for (i in 0 until privArr.length()) {
                    val u = privArr.optString(i)
                    if (u.isNotBlank()) privateUris.add(u)
                }
            }

            val netServers = mutableListOf<NetworkServerConfig>()
            val netArr = root.optJSONArray("networkServers")
            if (netArr != null) {
                for (i in 0 until netArr.length()) {
                    val o = netArr.optJSONObject(i) ?: continue
                    netServers.add(
                        NetworkServerConfig(
                            id = o.optString("id"),
                            name = o.optString("name", "Server Jaringan"),
                            protocol = runCatching { NetworkProtocol.valueOf(o.optString("protocol", "WEBDAV")) }
                                .getOrDefault(NetworkProtocol.WEBDAV),
                            hostOrUrl = o.optString("hostOrUrl"),
                            sharePath = o.optString("sharePath"),
                            username = o.optString("username"),
                            password = o.optString("password")
                        )
                    )
                }
            }

            val favUris = mutableListOf<String>()
            val favArr = root.optJSONArray("favoriteVideoUris")
            if (favArr != null) {
                for (i in 0 until favArr.length()) {
                    val u = favArr.optString(i)
                    if (u.isNotBlank()) favUris.add(u)
                }
            }

            val playlists = mutableListOf<CustomPlaylist>()
            val plArr = root.optJSONArray("customPlaylists")
            if (plArr != null) {
                for (i in 0 until plArr.length()) {
                    val o = plArr.optJSONObject(i) ?: continue
                    val uris = mutableListOf<String>()
                    val uArr = o.optJSONArray("videoUris")
                    if (uArr != null) {
                        for (j in 0 until uArr.length()) {
                            val u = uArr.optString(j)
                            if (u.isNotBlank()) uris.add(u)
                        }
                    }
                    playlists.add(
                        CustomPlaylist(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            name = o.optString("name", "Playlist"),
                            videoUris = uris,
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            PxPlayerSnapshot(
                settings = settings,
                jellyfinAccounts = accounts,
                history = histList,
                privateVideoUris = privateUris,
                networkServers = netServers,
                favoriteVideoUris = favUris,
                customPlaylists = playlists,
                deviceId = devId
            )
        } catch (_: Exception) {
            null
        }
    }
}
