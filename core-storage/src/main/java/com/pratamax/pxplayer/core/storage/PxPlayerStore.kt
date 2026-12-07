package com.pratamax.pxplayer.core.storage

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class PlaybackEngineMode { AUTO, MEDIA3, MPV }
enum class DecoderMode { HW, HW_PLUS, SW, MPV }
enum class JellyfinPolicyMode { DIRECT_PLAY_ONLY, SMART_AUTO, FORCE_TRANSCODE }
enum class AspectRatioMode { FIT, STRETCH, CROP, ORIGINAL_100 }

data class WatchHistoryEntry(
    val mediaKey: String,
    val title: String,
    val uri: String,
    val sourceType: String, // LOCAL, JELLYFIN, URL
    val positionMs: Long,
    val durationMs: Long,
    val lastEngine: String = "MEDIA3",
    val lastUpdatedAt: Long = System.currentTimeMillis()
)

data class PxPlayerSettings(
    val themeMode: String = "AMOLED",
    val engineMode: PlaybackEngineMode = PlaybackEngineMode.AUTO,
    val decoderMode: DecoderMode = DecoderMode.HW_PLUS,
    val preferMpvForAss: Boolean = true,
    val jellyfinPolicy: JellyfinPolicyMode = JellyfinPolicyMode.DIRECT_PLAY_ONLY,
    val transcodeMaxBitrateMbps: Int = 8,
    val doubleTapSeekSec: Int = 10,
    val longPressSpeed: Float = 2.0f,
    val volumeBoostEnabled: Boolean = true,
    val autoFrameRateMatch: Boolean = false,
    val autoPip: Boolean = true,
    val mpvCustomConf: String = ""
)

data class PxPlayerSnapshot(
    val schemaVersion: Int = PxPlayerStore.CURRENT_SCHEMA_VERSION,
    val settings: PxPlayerSettings = PxPlayerSettings(),
    val history: List<WatchHistoryEntry> = emptyList()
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

    fun updateSettings(transform: (PxPlayerSettings) -> PxPlayerSettings): PxPlayerSnapshot {
        val current = load()
        val updated = current.copy(settings = transform(current.settings))
        save(updated)
        return updated
    }

    fun upsertHistory(entry: WatchHistoryEntry): PxPlayerSnapshot {
        val current = load()
        val filtered = current.history.filterNot { it.mediaKey == entry.mediaKey }
        val updatedList = (listOf(entry) + filtered).take(100)
        val updated = current.copy(history = updatedList)
        save(updated)
        return updated
    }

    fun toJson(snapshot: PxPlayerSnapshot): String {
        val root = JSONObject()
        root.put("schemaVersion", CURRENT_SCHEMA_VERSION)

        val s = snapshot.settings
        val settingsObj = JSONObject().apply {
            put("themeMode", s.themeMode)
            put("engineMode", s.engineMode.name)
            put("decoderMode", s.decoderMode.name)
            put("preferMpvForAss", s.preferMpvForAss)
            put("jellyfinPolicy", s.jellyfinPolicy.name)
            put("transcodeMaxBitrateMbps", s.transcodeMaxBitrateMbps)
            put("doubleTapSeekSec", s.doubleTapSeekSec)
            put("longPressSpeed", s.longPressSpeed.toDouble())
            put("volumeBoostEnabled", s.volumeBoostEnabled)
            put("autoFrameRateMatch", s.autoFrameRateMatch)
            put("autoPip", s.autoPip)
            put("mpvCustomConf", s.mpvCustomConf)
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
        return root.toString(2)
    }

    fun parseJson(json: String): PxPlayerSnapshot? {
        return try {
            val root = JSONObject(json)
            val version = root.optInt("schemaVersion", 1)
            val sObj = root.optJSONObject("settings") ?: JSONObject()
            val settings = PxPlayerSettings(
                themeMode = sObj.optString("themeMode", "AMOLED"),
                engineMode = runCatching { PlaybackEngineMode.valueOf(sObj.optString("engineMode", "AUTO")) }.getOrDefault(PlaybackEngineMode.AUTO),
                decoderMode = runCatching { DecoderMode.valueOf(sObj.optString("decoderMode", "HW_PLUS")) }.getOrDefault(DecoderMode.HW_PLUS),
                preferMpvForAss = sObj.optBoolean("preferMpvForAss", true),
                jellyfinPolicy = runCatching { JellyfinPolicyMode.valueOf(sObj.optString("jellyfinPolicy", "DIRECT_PLAY_ONLY")) }.getOrDefault(JellyfinPolicyMode.DIRECT_PLAY_ONLY),
                transcodeMaxBitrateMbps = sObj.optInt("transcodeMaxBitrateMbps", 8),
                doubleTapSeekSec = sObj.optInt("doubleTapSeekSec", 10),
                longPressSpeed = sObj.optDouble("longPressSpeed", 2.0).toFloat(),
                volumeBoostEnabled = sObj.optBoolean("volumeBoostEnabled", true),
                autoFrameRateMatch = sObj.optBoolean("autoFrameRateMatch", false),
                autoPip = sObj.optBoolean("autoPip", true),
                mpvCustomConf = sObj.optString("mpvCustomConf", "")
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
                            lastEngine = o.optString("lastEngine", "MEDIA3"),
                            lastUpdatedAt = o.optLong("lastUpdatedAt", 0L)
                        )
                    )
                }
            }
            PxPlayerSnapshot(schemaVersion = version, settings = settings, history = histList)
        } catch (_: Exception) {
            null
        }
    }
}
