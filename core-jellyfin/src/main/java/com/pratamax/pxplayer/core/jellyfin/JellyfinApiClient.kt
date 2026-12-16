package com.pratamax.pxplayer.core.jellyfin

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.LruCache
import com.pratamax.pxplayer.core.storage.JellyfinServerAccount
import com.pratamax.pxplayer.core.storage.JellyfinStreamMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

data class DiscoveredJellyfinServer(
    val id: String,
    val name: String,
    val address: String
)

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
    val isDefault: Boolean,
    val isExternal: Boolean = false,
    val deliveryUrl: String = ""
)

data class JellyfinExternalSubtitle(
    val url: String,
    val mimeType: String,
    val label: String,
    val language: String,
    val isDefault: Boolean
)

data class QuickConnectInit(
    val baseUrl: String,
    val serverName: String,
    val secret: String,
    val code: String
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
    val isFavorite: Boolean = false,
    val supportsTranscoding: Boolean = true,
    val genres: List<String> = emptyList(),
    val studios: List<String> = emptyList(),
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

data class JellyfinMediaSegment(
    val type: String, // "Intro", "Outro", "Recap"
    val startMs: Long,
    val endMs: Long
)

data class JellyfinResolvedPlayback(
    val streamUrl: String,
    val playSessionId: String,
    val mediaSourceId: String,
    val isTranscoding: Boolean,
    val badgeLabel: String,
    val externalSubtitles: List<JellyfinExternalSubtitle> = emptyList()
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
                var currentUrl = url
                var bmp: Bitmap? = null
                for (hop in 0 until 5) {
                    val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 8_000
                        readTimeout = 10_000
                        instanceFollowRedirects = false
                        setRequestProperty("User-Agent", JellyfinApiClient.USER_AGENT)
                    }
                    val code = conn.responseCode
                    if (code in listOf(301, 302, 303, 307, 308)) {
                        val loc = conn.getHeaderField("Location")
                        conn.disconnect()
                        if (loc.isNullOrBlank()) break
                        currentUrl = URL(URL(currentUrl), loc).toString()
                        continue
                    }
                    if (code in 200..299) {
                        bmp = conn.inputStream.use { BitmapFactory.decodeStream(it) }
                    }
                    conn.disconnect()
                    break
                }
                if (bmp != null) cache.put(url, bmp)
                bmp
            }.getOrNull()
        }
    }
}

object JellyfinApiClient {

    const val USER_AGENT = "PX-Player/0.3.1 (Android)"

    data class BitratePreset(val label: String, val mbps: Int, val maxWidth: Int, val maxHeight: Int)

    val transcodePresets = listOf(
        BitratePreset("1080p • 20 Mbps (Tinggi)", 20, 1920, 1080),
        BitratePreset("1080p • 8 Mbps (Standar)", 8, 1920, 1080),
        BitratePreset("720p • 4 Mbps (Hemat)", 4, 1280, 720),
        BitratePreset("480p • 2 Mbps (Seluler)", 2, 854, 480)
    )

    fun buildPlaybackHeaders(account: JellyfinServerAccount): Map<String, String> = mapOf(
        "User-Agent" to USER_AGENT,
        "Authorization" to buildAuthHeader(account.deviceId, account.accessToken),
        "X-Emby-Authorization" to buildAuthHeader(account.deviceId, account.accessToken),
        "X-Emby-Token" to account.accessToken
    )

    /**
     * Membersihkan input URL dari fragment (#), query (?), /web/index.html, atau /web.
     */
    fun cleanRawServerInput(input: String): String {
        var clean = input.trim()
        clean = clean.substringBefore("#").substringBefore("?").trim()
        clean = clean.replace(Regex("/web/index\\.html$", RegexOption.IGNORE_CASE), "")
        clean = clean.replace(Regex("/web/?$", RegexOption.IGNORE_CASE), "")
        return clean.trimEnd('/')
    }

    /**
     * Membuat daftar kandidat URL ala Findroid/jellyfin-sdk-kotlin sehingga input seperti
     * "jellyfin.domain.com", "192.168.1.10", "http://192.168.1.10:8096/web/" semuanya terhubung otomatis.
     */
    fun buildCandidateUrls(rawInput: String): List<String> {
        val clean = cleanRawServerInput(rawInput)
        if (clean.isBlank()) return emptyList()

        val candidates = linkedSetOf<String>()
        val hasScheme = clean.startsWith("http://", true) || clean.startsWith("https://", true)

        if (hasScheme) {
            candidates.add(clean)
            val parsed = runCatching { URL(clean) }.getOrNull()
            if (parsed != null) {
                val hostPort = if (parsed.port > 0) "${parsed.host}:${parsed.port}" else parsed.host
                val path = parsed.path.trimEnd('/')
                if (clean.startsWith("http://", true)) {
                    if (parsed.port == -1) {
                        candidates.add("http://${parsed.host}:7805$path")
                        candidates.add("http://${parsed.host}:8096$path")
                    }
                    candidates.add("https://$hostPort$path")
                } else {
                    if (parsed.port == -1) {
                        candidates.add("http://${parsed.host}:7805$path")
                        candidates.add("https://${parsed.host}:8920$path")
                        candidates.add("http://${parsed.host}:8096$path")
                    }
                }
            }
        } else {
            val hostPart = clean.substringBefore("/")
            val pathPart = if (clean.contains("/")) "/" + clean.substringAfter("/").trimEnd('/') else ""
            val hasExplicitPort = hostPart.contains(":") && !hostPart.endsWith("]")
            val hostOnly = hostPart.substringBefore(":")
            val isIpOrLocal = hostOnly.equals("localhost", true) ||
                hostOnly.matches(Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")) ||
                hostOnly.endsWith(".local", true) ||
                hostOnly.endsWith(".lan", true)

            if (hasExplicitPort) {
                val port = hostPart.substringAfter(":").toIntOrNull() ?: 7805
                if (port == 443 || port == 8920) {
                    candidates.add("https://$hostPart$pathPart")
                    candidates.add("http://$hostPart$pathPart")
                } else {
                    candidates.add("http://$hostPart$pathPart")
                    candidates.add("https://$hostPart$pathPart")
                }
            } else if (isIpOrLocal) {
                candidates.add("http://$hostPart:7805$pathPart")
                candidates.add("http://$hostPart:8096$pathPart")
                candidates.add("https://$hostPart:8920$pathPart")
                candidates.add("https://$hostPart$pathPart")
                candidates.add("http://$hostPart$pathPart")
            } else {
                // Domain publik / reverse proxy (Cloudflare, Nginx, Caddy, Tailscale)
                candidates.add("https://$hostPart$pathPart")
                candidates.add("http://$hostPart:7805$pathPart")
                candidates.add("http://$hostPart:8096$pathPart")
                candidates.add("https://$hostPart:8920$pathPart")
                candidates.add("http://$hostPart$pathPart")
            }
        }

        return candidates.toList()
    }

    /**
     * Memindai server Jellyfin di jaringan lokal Wi-Fi/LAN melalui UDP port 7359 (sama seperti Findroid).
     */
    suspend fun discoverLocalServers(timeoutMs: Int = 2_000): List<DiscoveredJellyfinServer> =
        withContext(Dispatchers.IO) {
            val found = linkedMapOf<String, DiscoveredJellyfinServer>()
            runCatching {
                DatagramSocket().use { socket ->
                    socket.broadcast = true
                    socket.soTimeout = 500
                    val msg = "who is JellyfinServer?".toByteArray(Charsets.UTF_8)
                    val packet = DatagramPacket(msg, msg.size, InetAddress.getByName("255.255.255.255"), 7359)
                    socket.send(packet)

                    val deadline = System.currentTimeMillis() + timeoutMs
                    val buf = ByteArray(2048)
                    while (System.currentTimeMillis() < deadline) {
                        val resp = DatagramPacket(buf, buf.size)
                        try {
                            socket.receive(resp)
                            val raw = String(resp.data, 0, resp.length, Charsets.UTF_8)
                            val json = JSONObject(raw)
                            val addr = cleanRawServerInput(json.optString("Address"))
                            val id = json.optString("Id").ifBlank { addr }
                            val name = json.optString("Name").ifBlank { addr.substringAfter("://") }
                            if (addr.isNotBlank()) {
                                found[id] = DiscoveredJellyfinServer(id = id, name = name, address = addr)
                            }
                        } catch (_: SocketTimeoutException) {
                            // lanjutkan hingga deadline
                        } catch (_: Exception) {
                            // abaikan paket non-JSON
                        }
                    }
                }
            }
            found.values.toList()
        }

    private fun buildAuthHeader(deviceId: String, token: String? = null): String {
        val model = Build.MODEL.replace("\"", "").take(32).ifBlank { "Android" }
        val base = "MediaBrowser Client=\"PX-Player\", Device=\"$model\", DeviceId=\"$deviceId\", Version=\"0.3.1\""
        return if (!token.isNullOrBlank()) "$base, Token=\"$token\"" else base
    }

    fun primaryImageUrl(account: JellyfinServerAccount, item: JellyfinMediaItem, maxWidth: Int = 420): String {
        val targetId = if (!item.hasPrimaryImage && item.seriesId.isNotBlank()) item.seriesId else item.id
        return "${account.baseUrl}/Items/$targetId/Images/Primary?maxWidth=$maxWidth&quality=85&api_key=${enc(account.accessToken)}"
    }

    fun backdropImageUrl(account: JellyfinServerAccount, item: JellyfinMediaItem, maxWidth: Int = 780): String {
        val keyParam = "&api_key=${enc(account.accessToken)}"
        return if (item.hasBackdropImage) {
            "${account.baseUrl}/Items/${item.id}/Images/Backdrop/0?maxWidth=$maxWidth&quality=82$keyParam"
        } else if (item.type == "Episode" && item.hasPrimaryImage) {
            "${account.baseUrl}/Items/${item.id}/Images/Primary?maxWidth=$maxWidth&quality=85$keyParam"
        } else if (item.seriesId.isNotBlank()) {
            "${account.baseUrl}/Items/${item.seriesId}/Images/Backdrop/0?maxWidth=$maxWidth&quality=82$keyParam"
        } else {
            primaryImageUrl(account, item, maxWidth)
        }
    }

    private data class ProbedServer(val resolvedBaseUrl: String, val serverName: String)

    private fun probeServerCandidate(candidateBase: String, deviceId: String): ProbedServer? {
        return runCatching {
            val res = requestRawWithFinalUrl(
                url = "$candidateBase/System/Info/Public",
                method = "GET",
                deviceId = deviceId,
                token = null,
                body = null,
                connectTimeoutMs = 6_000,
                readTimeoutMs = 6_000
            )
            val json = JSONObject(res.body)
            val name = json.optString("ServerName").ifBlank { candidateBase.substringAfter("://") }
            val finalBase = res.finalUrl
                .replace(Regex("/System/Info/Public.*$", RegexOption.IGNORE_CASE), "")
                .trimEnd('/')
                .ifBlank { candidateBase }
            ProbedServer(resolvedBaseUrl = finalBase, serverName = name)
        }.getOrNull()
    }

    suspend fun login(
        rawServerUrl: String,
        username: String,
        password: String,
        deviceId: String
    ): Result<JellyfinServerAccount> = withContext(Dispatchers.IO) {
        runCatching {
            val candidates = buildCandidateUrls(rawServerUrl)
            require(candidates.isNotEmpty()) { "Alamat server Jellyfin tidak boleh kosong." }
            require(username.isNotBlank()) { "Nama pengguna tidak boleh kosong." }

            // 1. Auto-probe kandidat URL (https, :8096, :8920, redirect http->https) persis Findroid
            var probed: ProbedServer? = null
            for (cand in candidates) {
                probed = probeServerCandidate(cand, deviceId)
                if (probed != null) break
            }

            val targetBaseUrl = probed?.resolvedBaseUrl ?: candidates.first()
            val serverName = probed?.serverName ?: targetBaseUrl.substringAfter("://")

            val payload = JSONObject().apply {
                put("Username", username.trim())
                put("Pw", password)
            }
            val authRes = requestRawWithFinalUrl(
                url = "$targetBaseUrl/Users/AuthenticateByName",
                method = "POST",
                deviceId = deviceId,
                token = null,
                body = payload.toString()
            )
            val authJson = if (authRes.body.isBlank()) JSONObject() else JSONObject(authRes.body)
            val token = authJson.optString("AccessToken")
            val userObj = authJson.optJSONObject("User")
            val userId = userObj?.optString("Id").orEmpty()
            val actualUser = userObj?.optString("Name")?.ifBlank { username.trim() } ?: username.trim()

            if (token.isBlank() || userId.isBlank()) {
                error("Autentikasi gagal: token tidak diterima dari server ($targetBaseUrl).")
            }

            val finalBaseUrl = authRes.finalUrl
                .replace(Regex("/Users/AuthenticateByName.*$", RegexOption.IGNORE_CASE), "")
                .trimEnd('/')
                .ifBlank { targetBaseUrl }

            JellyfinServerAccount(
                id = UUID.randomUUID().toString(),
                serverName = serverName,
                baseUrl = finalBaseUrl,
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
                else -> "Movie,Series,Video"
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
     * Memulai sesi Quick Connect (Kode 6 Digit) pada PX-Stream v0.3.0 / Jellyfin.
     */
    suspend fun initiateQuickConnect(
        rawServerUrl: String,
        deviceId: String
    ): Result<QuickConnectInit> = withContext(Dispatchers.IO) {
        runCatching {
            val candidates = buildCandidateUrls(rawServerUrl)
            require(candidates.isNotEmpty()) { "Alamat server tidak boleh kosong." }
            var probed: ProbedServer? = null
            for (cand in candidates) {
                probed = probeServerCandidate(cand, deviceId)
                if (probed != null) break
            }
            val baseUrl = probed?.resolvedBaseUrl ?: candidates.first()
            val serverName = probed?.serverName ?: baseUrl.substringAfter("://")

            val json = requestJson(
                url = "$baseUrl/QuickConnect/Initiate",
                method = "POST",
                deviceId = deviceId,
                token = null,
                body = "{}"
            )
            val secret = json.optString("Secret")
            val code = json.optString("Code")
            if (secret.isBlank() || code.isBlank()) {
                error("Server tidak mendukung Quick Connect.")
            }
            QuickConnectInit(baseUrl = baseUrl, serverName = serverName, secret = secret, code = code)
        }
    }

    suspend fun pollQuickConnect(
        baseUrl: String,
        secret: String,
        deviceId: String
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val json = requestJson(
                url = "$baseUrl/QuickConnect/Connect?secret=${enc(secret)}",
                method = "GET",
                deviceId = deviceId,
                token = null,
                body = null
            )
            json.optBoolean("Authenticated", false)
        }
    }

    suspend fun authenticateQuickConnect(
        init: QuickConnectInit,
        deviceId: String
    ): Result<JellyfinServerAccount> = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject().apply { put("Secret", init.secret) }.toString()
            val json = requestJson(
                url = "${init.baseUrl}/Users/AuthenticateWithQuickConnect",
                method = "POST",
                deviceId = deviceId,
                token = null,
                body = body
            )
            val token = json.optString("AccessToken")
            val userObj = json.optJSONObject("User")
            val userId = userObj?.optString("Id").orEmpty()
            val username = userObj?.optString("Name").orEmpty().ifBlank { "user" }
            if (token.isBlank() || userId.isBlank()) {
                error("Autentikasi Quick Connect belum disetujui di dashboard server.")
            }
            JellyfinServerAccount(
                id = UUID.randomUUID().toString(),
                serverName = init.serverName,
                baseUrl = init.baseUrl,
                userId = userId,
                username = username,
                accessToken = token,
                deviceId = deviceId
            )
        }
    }

    /**
     * Mengambil rak "Next Up" (Episode Berikutnya dari serial/anime yang sedang diikuti).
     */
    suspend fun getNextUpItems(account: JellyfinServerAccount): Result<List<JellyfinMediaItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val json = requestJson(
                url = "${account.baseUrl}/Shows/NextUp?UserId=${account.userId}&Limit=16&Fields=Overview,MediaSources,MediaStreams",
                method = "GET",
                deviceId = account.deviceId,
                token = account.accessToken,
                body = null
            )
            parseItemArray(json.optJSONArray("Items"))
        }
    }

    /**
     * Tandai item sudah ditonton / belum ditonton di PX-Stream / Jellyfin.
     */
    suspend fun setPlayed(account: JellyfinServerAccount, itemId: String, played: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requestRawWithFinalUrl(
                url = "${account.baseUrl}/Users/${account.userId}/PlayedItems/$itemId",
                method = if (played) "POST" else "DELETE",
                deviceId = account.deviceId,
                token = account.accessToken,
                body = if (played) "{}" else null
            )
            Unit
        }
    }

    /**
     * Tandai / hapus Favorit item di PX-Stream / Jellyfin.
     */
    suspend fun setFavorite(account: JellyfinServerAccount, itemId: String, favorite: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requestRawWithFinalUrl(
                url = "${account.baseUrl}/Users/${account.userId}/FavoriteItems/$itemId",
                method = if (favorite) "POST" else "DELETE",
                deviceId = account.deviceId,
                token = account.accessToken,
                body = if (favorite) "{}" else null
            )
            Unit
        }
    }

    private fun extractExternalSubtitles(
        account: JellyfinServerAccount,
        mediaSourceObj: JSONObject?,
        fallbackDetail: JellyfinMediaItem?
    ): List<JellyfinExternalSubtitle> {
        val result = mutableListOf<JellyfinExternalSubtitle>()
        val rawStreams = mediaSourceObj?.optJSONArray("MediaStreams")
        if (rawStreams != null) {
            for (i in 0 until rawStreams.length()) {
                val st = rawStreams.optJSONObject(i) ?: continue
                if (!st.optString("Type").equals("Subtitle", true)) continue
                if (!st.optBoolean("IsExternal", false)) continue
                val delivery = st.optString("DeliveryUrl")
                if (delivery.isBlank()) continue
                val fullBase = if (delivery.startsWith("http", true)) delivery else "${account.baseUrl}${if (delivery.startsWith("/")) "" else "/"}$delivery"
                val finalUrl = if (fullBase.contains("api_key=", true)) fullBase else {
                    "$fullBase${if (fullBase.contains("?")) "&" else "?"}api_key=${enc(account.accessToken)}"
                }
                val codec = st.optString("Codec", "srt").lowercase()
                val mime = when (codec) {
                    "vtt", "webvtt" -> "text/vtt"
                    "ass", "ssa" -> "text/x-ssa"
                    else -> "application/x-subrip"
                }
                val lang = st.optString("Language", "und")
                val label = st.optString("DisplayTitle").ifBlank { "${lang.uppercase()} (${codec.uppercase()})" }
                result.add(
                    JellyfinExternalSubtitle(
                        url = finalUrl,
                        mimeType = mime,
                        label = label,
                        language = lang,
                        isDefault = st.optBoolean("IsDefault", false)
                    )
                )
            }
        } else if (fallbackDetail != null) {
            fallbackDetail.streams.filter { it.type.equals("Subtitle", true) && it.isExternal && it.deliveryUrl.isNotBlank() }.forEach { st ->
                val fullBase = if (st.deliveryUrl.startsWith("http", true)) st.deliveryUrl else "${account.baseUrl}${if (st.deliveryUrl.startsWith("/")) "" else "/"}${st.deliveryUrl}"
                val finalUrl = if (fullBase.contains("api_key=", true)) fullBase else {
                    "$fullBase${if (fullBase.contains("?")) "&" else "?"}api_key=${enc(account.accessToken)}"
                }
                val codec = st.codec.lowercase()
                val mime = when (codec) {
                    "vtt", "webvtt" -> "text/vtt"
                    "ass", "ssa" -> "text/x-ssa"
                    else -> "application/x-subrip"
                }
                result.add(JellyfinExternalSubtitle(finalUrl, mime, st.displayTitle, st.language, st.isDefault))
            }
        }
        return result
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

            // 1. Jika user memilih DIRECT_PLAY murni: tetap ambil PlaybackInfo / ItemDetail agar dapat mediaSourceId, container, dan playSessionId asli (pola Findroid)
            if (mode == JellyfinStreamMode.DIRECT_PLAY) {
                val detail = getItemDetail(account, itemId).getOrNull()
                val pbQuick = runCatching {
                    val quickBody = JSONObject().apply {
                        put("UserId", account.userId)
                        put("EnableDirectPlay", true)
                        put("EnableDirectStream", true)
                        put("EnableTranscoding", false)
                        put("AutoOpenLiveStream", true)
                    }
                    requestJson(
                        url = "${account.baseUrl}/Items/$itemId/PlaybackInfo?UserId=${account.userId}",
                        method = "POST",
                        deviceId = account.deviceId,
                        token = account.accessToken,
                        body = quickBody.toString()
                    )
                }.getOrNull()

                val firstSrc = pbQuick?.optJSONArray("MediaSources")?.optJSONObject(0)
                val msId = firstSrc?.optString("Id")?.takeIf { it.isNotBlank() }
                    ?: detail?.mediaSourceId?.takeIf { it.isNotBlank() }
                    ?: itemId
                val container = (firstSrc?.optString("Container") ?: detail?.container).orEmpty()
                    .lowercase()
                    .substringBefore(",")
                    .filter { it.isLetterOrDigit() }
                val playSession = pbQuick?.optString("PlaySessionId")?.takeIf { it.isNotBlank() }
                    ?: UUID.randomUUID().toString().replace("-", "")
                val streamSegment = if (container.isNotBlank()) "stream.$container" else "stream"

                val directUrl = buildString {
                    append("${account.baseUrl}/Videos/$itemId/$streamSegment?static=true")
                    append("&mediaSourceId=${enc(msId)}")
                    append("&deviceId=${enc(account.deviceId)}")
                    append("&playSessionId=$playSession")
                    append("&api_key=${enc(account.accessToken)}")
                }
                val extSubs = extractExternalSubtitles(account, firstSrc, detail)
                return@runCatching JellyfinResolvedPlayback(
                    streamUrl = directUrl,
                    playSessionId = playSession,
                    mediaSourceId = msId,
                    isTranscoding = false,
                    badgeLabel = "DIRECT PLAY",
                    externalSubtitles = extSubs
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

    /**
     * Mengambil daftar segmen Intro/Outro dari Jellyfin 10.10+ (/MediaSegments/{itemId})
     * dengan fallback plugin Intro Skipper (/Episode/{itemId}/IntroTimestamps).
     */
    suspend fun getMediaSegments(
        account: JellyfinServerAccount,
        itemId: String
    ): List<JellyfinMediaSegment> = withContext(Dispatchers.IO) {
        val segments = mutableListOf<JellyfinMediaSegment>()
        // 1. Jellyfin 10.10+ native MediaSegments API
        runCatching {
            val json = requestJson(
                url = "${account.baseUrl}/MediaSegments/$itemId",
                method = "GET",
                deviceId = account.deviceId,
                token = account.accessToken,
                body = null
            )
            val arr = json.optJSONArray("Items") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val type = o.optString("Type", "")
                val startMs = (o.optLong("StartTicks", 0L) / 10_000L).coerceAtLeast(0L)
                val endMs = (o.optLong("EndTicks", 0L) / 10_000L).coerceAtLeast(0L)
                if (endMs > startMs && (type.equals("Intro", true) || type.equals("Outro", true) || type.equals("Recap", true))) {
                    segments.add(JellyfinMediaSegment(type = type, startMs = startMs, endMs = endMs))
                }
            }
        }
        if (segments.isNotEmpty()) return@withContext segments

        // 2. Fallback: plugin Intro Skipper klasik
        runCatching {
            val json = requestJson(
                url = "${account.baseUrl}/Episode/$itemId/IntroTimestamps",
                method = "GET",
                deviceId = account.deviceId,
                token = account.accessToken,
                body = null
            )
            val introStart = (json.optDouble("IntroStart", 0.0) * 1000.0).toLong()
            val introEnd = (json.optDouble("IntroEnd", 0.0) * 1000.0).toLong()
            if (introEnd > introStart) {
                segments.add(JellyfinMediaSegment(type = "Intro", startMs = introStart, endMs = introEnd))
            }
        }
        segments
    }

    /**
     * Mengunduh film/episode Jellyfin secara offline ke Movies/PX-Player agar langsung muncul di tab Lokal.
     */
    suspend fun downloadItemOffline(
        context: Context,
        account: JellyfinServerAccount,
        item: JellyfinMediaItem,
        onProgress: (Float) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val ext = item.container.lowercase().substringBefore(",").filter { it.isLetterOrDigit() }.ifBlank { "mkv" }
            val safeName = buildString {
                if (item.seriesName.isNotBlank()) append("${item.seriesName} ")
                if (item.episodeCode.isNotBlank()) append("${item.episodeCode} - ")
                append(item.name)
            }.replace(Regex("[/\\\\:*?\"<>|]"), "_").take(80).trim().ifBlank { "Jellyfin_${item.id}" }
            val fileName = "$safeName.$ext"
            val mime = when (ext) {
                "mp4", "m4v" -> "video/mp4"
                "webm" -> "video/webm"
                else -> "video/x-matroska"
            }

            val downloadUrl = "${account.baseUrl}/Items/${item.id}/Download?api_key=${enc(account.accessToken)}"
            val cv = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, mime)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/PX-Player")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val targetUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, cv)
                ?: error("Gagal membuat berkas tujuan di penyimpanan.")

            try {
                var currentUrl = downloadUrl
                var conn: HttpURLConnection? = null
                for (hop in 0 until 5) {
                    val c = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 15_000
                        readTimeout = 30_000
                        instanceFollowRedirects = false
                        setRequestProperty("User-Agent", USER_AGENT)
                        setRequestProperty("Authorization", buildAuthHeader(account.deviceId, account.accessToken))
                        setRequestProperty("X-Emby-Token", account.accessToken)
                    }
                    val code = c.responseCode
                    if (code in listOf(301, 302, 303, 307, 308)) {
                        val loc = c.getHeaderField("Location")
                        c.disconnect()
                        if (loc.isNullOrBlank()) error("Redirect gagal")
                        currentUrl = URL(URL(currentUrl), loc).toString()
                        continue
                    }
                    if (code !in 200..299) {
                        c.disconnect()
                        error("Server menolak unduhan (HTTP $code)")
                    }
                    conn = c
                    break
                }
                val activeConn = conn ?: error("Gagal menghubungi server untuk unduhan")
                val total = activeConn.contentLengthLong.coerceAtLeast(1L)
                var downloaded = 0L

                activeConn.inputStream.use { input ->
                    resolver.openOutputStream(targetUri)?.use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val r = input.read(buf)
                            if (r <= 0) break
                            output.write(buf, 0, r)
                            downloaded += r
                            onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                        }
                    } ?: error("Tidak dapat menulis berkas video")
                }
                activeConn.disconnect()

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val doneCv = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
                    resolver.update(targetUri, doneCv, null, null)
                }
                onProgress(1f)
                fileName
            } catch (e: Exception) {
                runCatching { resolver.delete(targetUri, null, null) }
                throw e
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
            requestRawWithFinalUrl(
                url = "${account.baseUrl}$endpoint",
                method = "POST",
                deviceId = account.deviceId,
                token = account.accessToken,
                body = body.toString()
            )
            Unit
        }
        Unit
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
        val favorite = userData?.optBoolean("IsFavorite", false) ?: false

        val firstSource = o.optJSONArray("MediaSources")?.optJSONObject(0)
        val msId = firstSource?.optString("Id").orEmpty().ifBlank { id }
        val container = firstSource?.optString("Container", "").orEmpty().uppercase()
        val supportsTrans = firstSource?.optBoolean("SupportsTranscoding", true) ?: true

        val genresList = buildList {
            val gArr = o.optJSONArray("Genres")
            if (gArr != null) {
                for (i in 0 until gArr.length()) {
                    val g = gArr.optString(i)
                    if (g.isNotBlank()) add(g)
                }
            }
        }
        val studiosList = buildList {
            val stArr = o.optJSONArray("Studios")
            if (stArr != null) {
                for (i in 0 until stArr.length()) {
                    val stName = stArr.optJSONObject(i)?.optString("Name").orEmpty().ifBlank { stArr.optString(i) }
                    if (stName.isNotBlank() && !stName.startsWith("{")) add(stName)
                }
            }
        }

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
                        isDefault = st.optBoolean("IsDefault", false),
                        isExternal = st.optBoolean("IsExternal", false),
                        deliveryUrl = st.optString("DeliveryUrl", "")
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
            isFavorite = favorite,
            supportsTranscoding = supportsTrans,
            genres = genresList,
            studios = studiosList,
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

    private data class HttpResponseWithUrl(val body: String, val finalUrl: String)

    private fun requestJson(
        url: String,
        method: String,
        deviceId: String,
        token: String?,
        body: String?
    ): JSONObject {
        val text = requestRawWithFinalUrl(url, method, deviceId, token, body).body
        return if (text.isBlank()) JSONObject() else JSONObject(text)
    }

    /**
     * Eksekusi HTTP dengan manual cross-protocol redirect (HTTP <-> HTTPS), header standar Jellyfin 10.9+
     * (Authorization + X-Emby-Authorization + X-Emby-Token), dan User-Agent aman untuk Cloudflare/Nginx.
     */
    private fun requestRawWithFinalUrl(
        url: String,
        method: String,
        deviceId: String,
        token: String?,
        body: String?,
        connectTimeoutMs: Int = 10_000,
        readTimeoutMs: Int = 15_000
    ): HttpResponseWithUrl {
        var currentUrl = url
        var currentMethod = method
        val authVal = buildAuthHeader(deviceId, token)

        for (hop in 0 until 6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = currentMethod
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Authorization", authVal)
                setRequestProperty("X-Emby-Authorization", authVal)
                if (!token.isNullOrBlank()) {
                    setRequestProperty("X-Emby-Token", token)
                }
                if (body != null && currentMethod != "GET") {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }
            }

            if (body != null && currentMethod != "GET") {
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }

            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) {
                    error("Server mengalihkan (HTTP $code) tanpa alamat tujuan.")
                }
                currentUrl = URL(URL(currentUrl), loc).toString()
                if (code == 303) currentMethod = "GET"
                continue
            }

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
            return HttpResponseWithUrl(body = resp, finalUrl = currentUrl)
        }
        error("Terlalu banyak pengalihan (redirect) dari server Jellyfin.")
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")
}
