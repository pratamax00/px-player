package com.pratamax.pxplayer.core.storage

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class PlaybackEngineMode { AUTO, MEDIA3, MPV }
enum class DecoderMode { HW_PLUS, HW, SW }
enum class JellyfinPolicyMode { DIRECT_PLAY_ONLY, SMART_AUTO, FORCE_TRANSCODE }
enum class AspectRatioMode { FIT, CROP, STRETCH, ORIGINAL_100 }
enum class SortOrderMode { DATE_DESC, NAME_ASC, SIZE_DESC, DURATION_DESC }

data class WatchHistoryEntry(
    val mediaKey: String,
    val title: String,
    val uri: String,
    val sourceType: String, // LOCAL, JELLYFIN, URL
    val positionMs: Long,
    val durationMs: Long,
    val lastEngine: String = "HW+",
    val lastUpdatedAt: Long = System.currentTimeMillis()
)

data class PxPlayerSettings(
    val themeMode: String = "AMOLED", // AMOLED, DARK, LIGHT, SYSTEM
    val defaultHomeView: String = "FOLDERS", // FOLDERS, ALL_VIDEOS
    val sortOrder: SortOrderMode = SortOrderMode.DATE_DESC,
    val engineMode: PlaybackEngineMode = PlaybackEngineMode.AUTO,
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
    val jellyfinServerUrl: String = "",
    val jellyfinPolicy: JellyfinPolicyMode = JellyfinPolicyMode.DIRECT_PLAY_ONLY,
    val transcodeMaxBitrateMbps: Int = 8
)

data class PxPlayerSnapshot(
    val schemaVersion: Int = PxPlayerStore.CURRENT_SCHEMA_VERSION,
    val settings: PxPlayerSettings = PxPlayerSettings(),
    val history: List<WatchHistoryEntry> = emptyList(),
    val recentStreams: List<String> = emptyList()
)

class PxPlayerStore(context: Context) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
        private const val PREF_NAME = "px_player_store"
        private const val KEY_SNAPSHOT = "px_player_snapshot_v1"
    }

    private val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun load(): PxPlayerSnapshot {
        val raw = prefs.getString(KEY_SNAPSHOT, null) ?: return PxPlayerSnapshot()
        return parseJson(raw) ?: PxPlayerSnapshot()
    }

    fun save(snapshot: PxPlayerSnapshot) {
        prefs.edit().putString(KEY_SNAPSHOT, toJson(snapshot)).apply()
    }

    fun resetSettings(): PxPlayerSnapshot {
        val current = load()
        val updated = current.copy(settings = PxPlayerSettings())
        save(updated)
        return updated
    }

    fun clearHistory(): PxPlayerSnapshot {
        val current = load()
        val updated = current.copy(history = emptyList(), recentStreams = emptyList())
        save(updated)
        return updated
    }

    fun updateSettings(transform: (PxPlayerSettings) -> PxPlayerSettings): PxPlayerSnapshot {
        val current = load()
        val updated = current.copy(settings = transform(current.settings))
        save(updated)
        return updated
    }

    fun addRecentStream(url: String): PxPlayerSnapshot {
        val current = load()
        val clean = url.trim()
        if (clean.isBlank()) return current
        val updatedStreams = (listOf(clean) + current.recentStreams.filterNot { it == clean }).take(20)
        val updated = current.copy(recentStreams = updatedStreams)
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

    fun importBackupJson(rawJson: String): PxPlayerSnapshot? {
        val parsed = parseJson(rawJson) ?: return null
        save(parsed)
        return parsed
    }

    fun toJson(snapshot: PxPlayerSnapshot): String {
        val root = JSONObject()
        root.put("schemaVersion", CURRENT_SCHEMA_VERSION)

        val s = snapshot.settings
        val settingsObj = JSONObject().apply {
            put("themeMode", s.themeMode)
            put("defaultHomeView", s.defaultHomeView)
            put("sortOrder", s.sortOrder.name)
            put("engineMode", s.engineMode.name)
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
            put("jellyfinServerUrl", s.jellyfinServerUrl)
            put("jellyfinPolicy", s.jellyfinPolicy.name)
            put("transcodeMaxBitrateMbps", s.transcodeMaxBitrateMbps)
        }
        root.put("settings", settingsObj)

        val histArr = JSONArray()
        snapshot.history.forEach { item ->
            histArr.put(JSONObject().apply {
                put("mediaKey", item.mediaKey)
                put("title", item.title)
                put("uri", item.uri)
                put("sourceType", item.sourceType)
                put("positionMs", item.positionMs)
                put("durationMs", item.durationMs)
                put("lastEngine", item.lastEngine)
                put("lastUpdatedAt", item.lastUpdatedAt)
            })
        }
        root.put("history", histArr)

        val streamArr = JSONArray()
        snapshot.recentStreams.forEach { streamArr.put(it) }
        root.put("recentStreams", streamArr)

        return root.toString(2)
    }

    fun parseJson(json: String): PxPlayerSnapshot? {
        return try {
            val root = JSONObject(json)
            val version = root.optInt("schemaVersion", 1)
            val sObj = root.optJSONObject("settings") ?: JSONObject()
            val settings = PxPlayerSettings(
                themeMode = sObj.optString("themeMode", "AMOLED"),
                defaultHomeView = sObj.optString("defaultHomeView", "FOLDERS"),
                sortOrder = runCatching { SortOrderMode.valueOf(sObj.optString("sortOrder", "DATE_DESC")) }.getOrDefault(SortOrderMode.DATE_DESC),
                engineMode = runCatching { PlaybackEngineMode.valueOf(sObj.optString("engineMode", "AUTO")) }.getOrDefault(PlaybackEngineMode.AUTO),
                decoderMode = runCatching {
                    val rawMode = sObj.optString("decoderMode", "HW_PLUS")
                    if (rawMode == "MPV") DecoderMode.HW_PLUS else DecoderMode.valueOf(rawMode)
                }.getOrDefault(DecoderMode.HW_PLUS),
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
                jellyfinServerUrl = sObj.optString("jellyfinServerUrl", ""),
                jellyfinPolicy = runCatching { JellyfinPolicyMode.valueOf(sObj.optString("jellyfinPolicy", "DIRECT_PLAY_ONLY")) }.getOrDefault(JellyfinPolicyMode.DIRECT_PLAY_ONLY),
                transcodeMaxBitrateMbps = sObj.optInt("transcodeMaxBitrateMbps", 8)
            )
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
                            lastEngine = o.optString("lastEngine", "HW+"),
                            lastUpdatedAt = o.optLong("lastUpdatedAt", 0L)
                        )
                    )
                }
            }
            val streams = mutableListOf<String>()
            val streamArr = root.optJSONArray("recentStreams")
            if (streamArr != null) {
                for (i in 0 until streamArr.length()) {
                    val u = streamArr.optString(i)
                    if (u.isNotBlank()) streams.add(u)
                }
            }
            PxPlayerSnapshot(schemaVersion = version, settings = settings, history = histList, recentStreams = streams)
        } catch (_: Exception) {
            null
        }
    }
}
