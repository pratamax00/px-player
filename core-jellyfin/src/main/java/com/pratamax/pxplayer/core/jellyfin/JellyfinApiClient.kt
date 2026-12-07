package com.pratamax.pxplayer.core.jellyfin

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.LruCache
import com.pratamax.pxplayer.core.storage.JellyfinServerAccount
import com.pratamax.pxplayer.core.storage.JellyfinStreamMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

data class JellyfinLibraryView(
    val id: String,
    val name: String,
    val collectionType: String // movies, tvshows, homevideos, etc.
)

data class JellyfinStreamTrack(
    val index: Int,
    val type: String, // Video, Audio, Subtitle
    val codec: String,
    val language: String,
    val displayTitle: String,
    val isDefault: Boolean
)

data class JellyfinMediaItem(
    val id: String,
    val name: String,
    val type: String, // Movie, Series, Season, Episode, Video
    val overview: String,
    val productionYear: Int?,
    val communityRating: Double?,
    val durationMs: Long,
    val playbackPositionMs: Long,
    val isPlayed: Boolean,
    val seriesId: String,
    val seriesName: String,
    val seasonId: String,
    val seasonNumber: Int?,
    val episodeNumber: Int?,
    val mediaSourceId: String,
    val container: String,
    val videoResolutionLabel: String,
    val videoCodecLabel: String,
    val audioCodecLabel: String,
    val hasPrimaryImage: Boolean,
    val hasBackdropImage: Boolean,
    val streams: List<JellyfinStreamTrack> = emptyList()
) {
    val progressFraction: Float
        get() = if (durationMs > 0L && playbackPositionMs > 0L) {
            (playbackPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f

    val durationLabel: String
        get() {
            val totalMin = (durationMs / 60_000L).toInt()
            if (totalMin <= 0) return ""
            val h = totalMin / 60
            val m = totalMin % 60
            return if (h > 0) "${h}j ${m}m" else "${m}m"
        }

    val episodeCode: String
        get() {
            val s = seasonNumber
            val e = episodeNumber
            return when {
                s != null && e != null -> "S%02dE%02d".format(s, e)
                e != null -> "EP $e"
                else -> ""
            }
        }

    val techSummary: String
        get() = listOf(videoResolutionLabel, videoCodecLabel, audioCodecLabel)
            .filter { it.isNotBlank() }
            .joinToString(" • ")
}

data class JellyfinResolvedPlayback(
    val streamUrl: String,
    val playSessionId: String,
    val mediaSourceId: String,
    val isTranscoding: Boolean,
    val badgeLabel: String
)

object JellyfinImageCache {
    private val cache = object : LruCache<String, Bitmap>(24 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    fun get(url: String): Bitmap? = cache.get(url)

    suspend fun load(url: String): Bitmap? {
        if (url.isBlank()) return null
        cache.get(url)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8_000
                    readTimeout = 10_000
                    instanceFollowRedirects = true
                }
                val bmp = conn.inputStream.use { BitmapFactory.decodeStream(it) }
                conn.disconnect()
                if (bmp != null) cache.put(url, bmp)
                bmp
            }.getOrNull()
        }
    }
}

object JellyfinApiClient {

    data class BitratePreset(val label: String, val mbps: Int, val maxWidth: Int, val maxHeight: Int)

    val transcodePresets = listOf(
        BitratePreset("1080p • 20 Mbps (Tinggi)", 20, 1920, 1080),
        BitratePreset("1080p • 8 Mbps (Standar)", 8, 1920, 1080),
        BitratePreset("720p • 4 Mbps (Hemat)", 4, 1280, 720),
        BitratePreset("480p • 2 Mbps (Seluler)", 2, 854, 480)
    )

    fun normalizeBaseUrl(input: String): String {
        var clean = input.trim().trimEnd('/')
        if (clean.isNotBlank() && !clean.startsWith("http://", true) && !clean.startsWith("https://", true)) {
            clean = "http://$clean"
        }
        return clean
    }

    private fun buildAuthHeader(deviceId: String, token: String? = null): String {
        val model = Build.MODEL.replace("\"", "").take(32).ifBlank { "Android" }
        val base = "MediaBrowser Client=\"PX-Player\", Device=\"$model\", DeviceId=\"$deviceId\", Version=\"0.3.0\""
        return if (!token.isNullOrBlank()) "$base, Token=\"$token\"" else base
    }

    fun primaryImageUrl(account: JellyfinServerAccount, item: JellyfinMediaItem, maxWidth: Int = 420): String {
        val targetId = if (!item.hasPrimaryImage && item.seriesId.isNotBlank()) item.seriesId else item.id
        return "${account.baseUrl}/Items/$targetId/Images/Primary?maxWidth=$maxWidth&quality=85"
    }

    fun backdropImageUrl(account: JellyfinServerAccount, item: JellyfinMediaItem, maxWidth: Int = 780): String {
        return if (item.hasBackdropImage) {
            "${account.baseUrl}/Items/${item.id}/Images/Backdrop/0?maxWidth=$maxWidth&quality=82"
        } else if (item.type == "Episode" && item.hasPrimaryImage) {
            "${account.baseUrl}/Items/${item.id}/Images/Primary?maxWidth=$maxWidth&quality=85"
        } else if (item.seriesId.isNotBlank()) {
            "${account.baseUrl}/Items/${item.seriesId}/Images/Backdrop/0?maxWidth=$maxWidth&quality=82"
        } else {
            primaryImageUrl(account, item, maxWidth)
        }
    }

    suspend fun login(
        rawServerUrl: String,
        username: String,
        password: String,
        deviceId: String
    ): Result<JellyfinServerAccount> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = normalizeBaseUrl(rawServerUrl)
            require(baseUrl.isNotBlank()) { "Alamat server Jellyfin tidak boleh kosong." }
            require(username.isNotBlank()) { "Nama pengguna tidak boleh kosong." }

            // Ambil nama server publik jika tersedia
            val serverName = runCatching {
                val infoJson = requestJson("$baseUrl/System/Info/Public", "GET", deviceId, null, null)
                infoJson.optString("ServerName").ifBlank { baseUrl.substringAfter("://") }
            }.getOrDefault(baseUrl.substringAfter("://"))

            val payload = JSONObject().apply {
                put("Username", username.trim())
                put("Pw", password)
            }
            val authJson = requestJson(
                url = "$baseUrl/Users/AuthenticateByName",
                method = "POST",
                deviceId = deviceId,
                token = null,
                body = payload.toString()
            )
            val token = authJson.optString("AccessToken")
            val userObj = authJson.optJSONObject("User")
            val userId = userObj?.optString("Id").orEmpty()
            val actualUser = userObj?.optString("Name")?.ifBlank { username.trim() } ?: username.trim()

            if (token.isBlank() || userId.isBlank()) {
                error("Autentikasi gagal: token tidak diterima dari server.")
            }

            JellyfinServerAccount(
                id = UUID.randomUUID().toString(),
                serverName = serverName,
                baseUrl = baseUrl,
                userId = userId,
                username = actualUser,
                accessToken = token,
                deviceId = deviceId
            )
        }
    }

    suspend fun getLibraryViews(account: JellyfinServerAccount): Result<List<JellyfinLibraryView>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val json = requestJson(
                    url = "${account.baseUrl}/Users/${account.userId}/Views",
                    method = "GET",
                    deviceId = account.deviceId,
                    token = account.accessToken,
                    body = null
                )
                val items = json.optJSONArray("Items") ?: JSONArray()
                val views = mutableListOf<JellyfinLibraryView>()
                for (i in 0 until items.length()) {
                    val o = items.optJSONObject(i) ?: continue
                    val colType = o.optString("CollectionType", "").lowercase()
                    // Filter library yang relevan untuk video (skip music/books/photos murni)
                    if (colType in listOf("music", "books", "photos", "playlists")) continue
                    views.add(
                        JellyfinLibraryView(
                            id = o.optString("Id"),
                            name = o.optString("Name", "Pustaka"),
                            collectionType = colType
                        )
                    )
                }
                views
            }
        }

    suspend fun getResumeItems(account: JellyfinServerAccount): Result<List<JellyfinMediaItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fields = "Overview,MediaSources,MediaStreams,PrimaryImageAspectRatio"
                val json = requestJson(
                    url = "${account.baseUrl}/Users/${account.userId}/Items/Resume?Limit=16&MediaTypes=Video&Fields=$fields",
                    method = "GET",
                    deviceId = account.deviceId,
                    token = account.accessToken,
                    body = null
                )
                parseItemArray(json.optJSONArray("Items"))
            }
        }

    suspend fun getLibraryItems(
        account: JellyfinServerAccount,
        parentId: String?,
        collectionType: String?,
        searchQuery: String = ""
    ): Result<List<JellyfinMediaItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val fields = "Overview,MediaSources,MediaStreams"
            val params = mutableListOf(
                "Recursive=true",
                "Fields=$fields",
                "SortBy=${if (searchQuery.isNotBlank()) "SortName" else "DateCreated,SortName"}",
                "SortOrder=${if (searchQuery.isNotBlank()) "Ascending" else "Descending"}",
                "Limit=120"
            )
            val includeTypes = when {
                searchQuery.isNotBlank() -> "Movie,Series,Episode,Video"
                collectionType == "movies" -> "Movie"
                collectionType == "tvshows" -> "Series"
                parentId != null -> "Movie,Series,Video"
                else -> "Movie,Series"
            }
            params.add("IncludeItemTypes=$includeTypes")
            if (!parentId.isNullOrBlank()) {
                params.add("ParentId=${enc(parentId)}")
            }
            if (searchQuery.isNotBlank()) {
                params.add("SearchTerm=${enc(searchQuery.trim())}")
            }

            val url = "${account.baseUrl}/Users/${account.userId}/Items?${params.joinToString("&")}"
            val json = requestJson(url, "GET", account.deviceId, account.accessToken, null)
            parseItemArray(json.optJSONArray("Items"))
        }
    }

    suspend fun getItemDetail(account: JellyfinServerAccount, itemId: String): Result<JellyfinMediaItem> =
        withContext(Dispatchers.IO) {
            runCatching {
                val json = requestJson(
                    url = "${account.baseUrl}/Users/${account.userId}/Items/$itemId",
                    method = "GET",
                    deviceId = account.deviceId,
                    token = account.accessToken,
                    body = null
                )
                parseSingleItem(json)
            }
        }

    suspend fun getSeasons(account: JellyfinServerAccount, seriesId: String): Result<List<JellyfinMediaItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val json = requestJson(
                    url = "${account.baseUrl}/Shows/$seriesId/Seasons?UserId=${account.userId}&Fields=Overview",
                    method = "GET",
                    deviceId = account.deviceId,
                    token = account.accessToken,
                    body = null
                )
                parseItemArray(json.optJSONArray("Items"))
            }
        }

    suspend fun getEpisodes(
        account: JellyfinServerAccount,
        seriesId: String,
        seasonId: String?
    ): Result<List<JellyfinMediaItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val seasonParam = if (!seasonId.isNullOrBlank()) "&SeasonId=${enc(seasonId)}" else ""
            val json = requestJson(
                url = "${account.baseUrl}/Shows/$seriesId/Episodes?UserId=${account.userId}$seasonParam&Fields=Overview,MediaSources,MediaStreams",
                method = "GET",
                deviceId = account.deviceId,
                token = account.accessToken,
                body = null
            )
            parseItemArray(json.optJSONArray("Items"))
        }
    }

    /**
     * Menghasilkan URL stream Direct Play (file asli tanpa transcode) ATAU HLS Transcode sesuai pilihan user.
     */
    suspend fun resolvePlaybackStream(
        account: JellyfinServerAccount,
        itemId: String,
        mode: JellyfinStreamMode,
        maxBitrateMbps: Int,
        audioStreamIndex: Int? = null,
        subtitleStreamIndex: Int? = null
    ): Result<JellyfinResolvedPlayback> = withContext(Dispatchers.IO) {
        runCatching {
            val maxBps = (maxBitrateMbps.coerceAtLeast(1) * 1_000_000)
            val preset = transcodePresets.minByOrNull { kotlin.math.abs(it.mbps - maxBitrateMbps) }
                ?: BitratePreset("Custom", maxBitrateMbps, 1920, 1080)

            // 1. Jika user memilih DIRECT_PLAY murni: langsung arahkan ke static stream tanpa transcode
            if (mode == JellyfinStreamMode.DIRECT_PLAY) {
                val detail = getItemDetail(account, itemId).getOrNull()
                val msId = detail?.mediaSourceId?.ifBlank { itemId } ?: itemId
                val playSession = UUID.randomUUID().toString().replace("-", "")
                val directUrl = buildString {
                    append("${account.baseUrl}/Videos/$itemId/stream?static=true")
                    append("&mediaSourceId=${enc(msId)}")
                    append("&deviceId=${enc(account.deviceId)}")
                    append("&playSessionId=$playSession")
                    append("&api_key=${enc(account.accessToken)}")
                }
                return@runCatching JellyfinResolvedPlayback(
                    streamUrl = directUrl,
                    playSessionId = playSession,
                    mediaSourceId = msId,
                    isTranscoding = false,
                    badgeLabel = "DIRECT PLAY"
                )
            }

            // 2. Untuk SMART_AUTO atau TRANSCODE: panggil PlaybackInfo dengan DeviceProfile HLS
            val enableDirect = mode == JellyfinStreamMode.SMART_AUTO
            val profile = JSONObject().apply {
                put("MaxStreamingBitrate", maxBps)
                put("MaxStaticBitrate", maxBps)
                if (enableDirect) {
                    put("DirectPlayProfiles", JSONArray().apply {
                        put(JSONObject().apply {
                            put("Type", "Video")
                            put("Container", "mp4,m4v,mkv,webm")
                            put("VideoCodec", "h264,hevc,vp9,av1")
                            put("AudioCodec", "aac,mp3,ac3,eac3,flac,opus,vorbis")
                        })
                    })
                } else {
                    put("DirectPlayProfiles", JSONArray())
                }
                put("TranscodingProfiles", JSONArray().apply {
                    put(JSONObject().apply {
                        put("Container", "ts")
                        put("Type", "Video")
                        put("VideoCodec", "h264")
                        put("AudioCodec", "aac,mp3")
                        put("Protocol", "hls")
                        put("Context", "Streaming")
                        put("MaxAudioChannels", "2")
                        put("MinSegments", 1)
                        put("BreakOnNonKeyFrames", true)
                    })
                })
            }

            val reqBody = JSONObject().apply {
                put("UserId", account.userId)
                put("MaxStreamingBitrate", maxBps)
                put("EnableDirectPlay", enableDirect)
                put("EnableDirectStream", enableDirect)
                put("EnableTranscoding", true)
                put("AutoOpenLiveStream", true)
                audioStreamIndex?.let { put("AudioStreamIndex", it) }
                subtitleStreamIndex?.let { put("SubtitleStreamIndex", it) }
                put("DeviceProfile", profile)
            }

            val pbJson = requestJson(
                url = "${account.baseUrl}/Items/$itemId/PlaybackInfo?UserId=${account.userId}",
                method = "POST",
                deviceId = account.deviceId,
                token = account.accessToken,
                body = reqBody.toString()
            )

            val playSessionId = pbJson.optString("PlaySessionId").ifBlank {
                UUID.randomUUID().toString().replace("-", "")
            }
            val firstSource = pbJson.optJSONArray("MediaSources")?.optJSONObject(0)
            val msId = firstSource?.optString("Id")?.ifBlank { itemId } ?: itemId
            val supportsDirect = firstSource?.optBoolean("SupportsDirectPlay", false) == true
            val serverTranscodePath = firstSource?.optString("TranscodingUrl").orEmpty()

            if (enableDirect && supportsDirect) {
                val directUrl = "${account.baseUrl}/Videos/$itemId/stream?static=true&mediaSourceId=${enc(msId)}&deviceId=${enc(account.deviceId)}&playSessionId=$playSessionId&api_key=${enc(account.accessToken)}"
                JellyfinResolvedPlayback(
                    streamUrl = directUrl,
                    playSessionId = playSessionId,
                    mediaSourceId = msId,
                    isTranscoding = false,
                    badgeLabel = "DIRECT PLAY"
                )
            } else if (serverTranscodePath.isNotBlank()) {
                val fullUrl = if (serverTranscodePath.startsWith("http")) {
                    serverTranscodePath
                } else {
                    "${account.baseUrl}${if (serverTranscodePath.startsWith("/")) "" else "/"}$serverTranscodePath"
                }
                val withKey = if (fullUrl.contains("api_key=", true)) fullUrl else {
                    "$fullUrl${if (fullUrl.contains("?")) "&" else "?"}api_key=${enc(account.accessToken)}"
                }
                JellyfinResolvedPlayback(
                    streamUrl = withKey,
                    playSessionId = playSessionId,
                    mediaSourceId = msId,
                    isTranscoding = true,
                    badgeLabel = "TRANSCODE ${maxBitrateMbps}M"
                )
            } else {
                // Fallback eksplisit ke endpoint HLS master.m3u8 Jellyfin
                val hlsUrl = buildString {
                    append("${account.baseUrl}/Videos/$itemId/master.m3u8?")
                    append("MediaSourceId=${enc(msId)}")
                    append("&DeviceId=${enc(account.deviceId)}")
                    append("&PlaySessionId=$playSessionId")
                    append("&VideoCodec=h264&AudioCodec=aac")
                    append("&VideoBitrate=${(maxBps - 192_000).coerceAtLeast(500_000)}")
                    append("&AudioBitrate=192000&TranscodingMaxAudioChannels=2")
                    append("&MaxWidth=${preset.maxWidth}&MaxHeight=${preset.maxHeight}")
                    append("&SegmentContainer=ts&MinSegments=1&BreakOnNonKeyFrames=true")
                    audioStreamIndex?.let { append("&AudioStreamIndex=$it") }
                    subtitleStreamIndex?.let { append("&SubtitleStreamIndex=$it") }
                    append("&api_key=${enc(account.accessToken)}")
                }
                JellyfinResolvedPlayback(
                    streamUrl = hlsUrl,
                    playSessionId = playSessionId,
                    mediaSourceId = msId,
                    isTranscoding = true,
                    badgeLabel = "TRANSCODE ${maxBitrateMbps}M"
                )
            }
        }
    }

    suspend fun reportPlaybackProgress(
        account: JellyfinServerAccount,
        itemId: String,
        mediaSourceId: String,
        playSessionId: String,
        positionMs: Long,
        isPaused: Boolean,
        eventType: String // "start", "progress", "stop"
    ) = withContext(Dispatchers.IO) {
        runCatching {
            val ticks = positionMs.coerceAtLeast(0L) * 10_000L
            val endpoint = when (eventType) {
                "start" -> "/Sessions/Playing"
                "stop" -> "/Sessions/Playing/Stopped"
                else -> "/Sessions/Playing/Progress"
            }
            val body = JSONObject().apply {
                put("ItemId", itemId)
                if (mediaSourceId.isNotBlank()) put("MediaSourceId", mediaSourceId)
                if (playSessionId.isNotBlank()) put("PlaySessionId", playSessionId)
                put("PositionTicks", ticks)
                put("IsPaused", isPaused)
            }
            requestRaw(
                url = "${account.baseUrl}$endpoint",
                method = "POST",
                deviceId = account.deviceId,
                token = account.accessToken,
                body = body.toString()
            )
        }
    }

    private fun parseItemArray(arr: JSONArray?): List<JellyfinMediaItem> {
        if (arr == null) return emptyList()
        val list = mutableListOf<JellyfinMediaItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(parseSingleItem(o))
        }
        return list
    }

    private fun parseSingleItem(o: JSONObject): JellyfinMediaItem {
        val id = o.optString("Id")
        val ticks = o.optLong("RunTimeTicks", 0L)
        val userData = o.optJSONObject("UserData")
        val posTicks = userData?.optLong("PlaybackPositionTicks", 0L) ?: 0L
        val played = userData?.optBoolean("Played", false) ?: false

        val firstSource = o.optJSONArray("MediaSources")?.optJSONObject(0)
        val msId = firstSource?.optString("Id").orEmpty().ifBlank { id }
        val container = firstSource?.optString("Container", "").orEmpty().uppercase()

        val rawStreams = firstSource?.optJSONArray("MediaStreams") ?: o.optJSONArray("MediaStreams")
        val tracks = mutableListOf<JellyfinStreamTrack>()
        var resLabel = ""
        var vCodec = ""
        var aCodec = ""

        if (rawStreams != null) {
            for (sIdx in 0 until rawStreams.length()) {
                val st = rawStreams.optJSONObject(sIdx) ?: continue
                val sType = st.optString("Type")
                val codec = st.optString("Codec", "").uppercase()
                val lang = st.optString("Language", "")
                val disp = st.optString("DisplayTitle").ifBlank {
                    listOf(lang.uppercase(), codec).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "$sType #$sIdx" }
                }
                tracks.add(
                    JellyfinStreamTrack(
                        index = st.optInt("Index", sIdx),
                        type = sType,
                        codec = codec,
                        language = lang,
                        displayTitle = disp,
                        isDefault = st.optBoolean("IsDefault", false)
                    )
                )
                if (sType == "Video" && vCodec.isBlank()) {
                    vCodec = codec
                    val w = st.optInt("Width", 0)
                    val h = st.optInt("Height", 0)
                    resLabel = when {
                        w >= 3800 || h >= 2100 -> "4K"
                        h >= 1400 -> "1440p"
                        w >= 1900 || h >= 1000 -> "1080p"
                        w >= 1200 || h >= 700 -> "720p"
                        h > 0 -> "${h}p"
                        else -> ""
                    }
                } else if (sType == "Audio" && aCodec.isBlank()) {
                    aCodec = codec
                }
            }
        }

        val imageTags = o.optJSONObject("ImageTags")
        val hasPrimary = imageTags?.has("Primary") == true
        val backdropTags = o.optJSONArray("BackdropImageTags")
        val hasBackdrop = (backdropTags != null && backdropTags.length() > 0)

        return JellyfinMediaItem(
            id = id,
            name = o.optString("Name", "Tanpa Judul"),
            type = o.optString("Type", "Video"),
            overview = o.optString("Overview", ""),
            productionYear = if (o.has("ProductionYear")) o.optInt("ProductionYear") else null,
            communityRating = if (o.has("CommunityRating")) o.optDouble("CommunityRating") else null,
            durationMs = (ticks / 10_000L).coerceAtLeast(0L),
            playbackPositionMs = (posTicks / 10_000L).coerceAtLeast(0L),
            isPlayed = played,
            seriesId = o.optString("SeriesId", ""),
            seriesName = o.optString("SeriesName", ""),
            seasonId = o.optString("SeasonId", ""),
            seasonNumber = if (o.has("ParentIndexNumber")) o.optInt("ParentIndexNumber") else null,
            episodeNumber = if (o.has("IndexNumber")) o.optInt("IndexNumber") else null,
            mediaSourceId = msId,
            container = container,
            videoResolutionLabel = resLabel,
            videoCodecLabel = vCodec,
            audioCodecLabel = aCodec,
            hasPrimaryImage = hasPrimary,
            hasBackdropImage = hasBackdrop,
            streams = tracks
        )
    }

    private fun requestJson(
        url: String,
        method: String,
        deviceId: String,
        token: String?,
        body: String?
    ): JSONObject {
        val text = requestRaw(url, method, deviceId, token, body)
        return if (text.isBlank()) JSONObject() else JSONObject(text)
    }

    private fun requestRaw(
        url: String,
        method: String,
        deviceId: String,
        token: String?,
        body: String?
    ): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 10_000
            readTimeout = 15_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("X-Emby-Authorization", buildAuthHeader(deviceId, token))
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
        }
        if (body != null) {
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        }
        val code = conn.responseCode
        if (code == 401) {
            conn.disconnect()
            error("Nama pengguna atau kata sandi Jellyfin salah (HTTP 401).")
        }
        if (code !in 200..299) {
            val errBody = runCatching { conn.errorStream?.bufferedReader()?.use { it.readText() } }.getOrNull().orEmpty()
            conn.disconnect()
            error("Server Jellyfin mengembalikan HTTP $code ${errBody.take(120)}".trim())
        }
        val resp = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        conn.disconnect()
        return resp
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")
}
