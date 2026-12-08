package com.pratamax.pxplayer.core.network

import android.util.Base64
import com.pratamax.pxplayer.core.storage.NetworkProtocol
import com.pratamax.pxplayer.core.storage.NetworkServerConfig
import jcifs.CIFSContext
import jcifs.config.PropertyConfiguration
import jcifs.context.BaseContext
import jcifs.smb.NtlmPasswordAuthenticator
import jcifs.smb.SmbFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.util.Properties

data class NetworkMediaEntry(
    val name: String,
    val fullPathOrUrl: String,
    val isDirectory: Boolean,
    val sizeBytes: Long = 0L,
    val httpHeaders: Map<String, String> = emptyMap()
)

object NetworkBrowserClient {

    private val videoExtensions = setOf(
        "mp4", "mkv", "avi", "mov", "wmv", "flv", "webm", "m4v", "ts", "m2ts", "3gp", "mpg", "mpeg", "m3u8"
    )

    private fun isVideoFile(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in videoExtensions
    }

    suspend fun listDirectory(
        server: NetworkServerConfig,
        currentPathOrUrl: String? = null
    ): Result<Pair<String, List<NetworkMediaEntry>>> = withContext(Dispatchers.IO) {
        runCatching {
            when (server.protocol) {
                NetworkProtocol.SMB -> listSmb(server, currentPathOrUrl)
                NetworkProtocol.WEBDAV -> listWebDav(server, currentPathOrUrl)
                NetworkProtocol.HTTP_INDEX -> listHttpIndex(server, currentPathOrUrl)
            }
        }
    }

    private fun buildSmbContext(server: NetworkServerConfig): CIFSContext {
        val props = Properties().apply {
            setProperty("jcifs.smb.client.minVersion", "SMB1")
            setProperty("jcifs.smb.client.maxVersion", "SMB311")
            setProperty("jcifs.smb.client.responseTimeout", "12000")
            setProperty("jcifs.smb.client.soTimeout", "15000")
        }
        val base = BaseContext(PropertyConfiguration(props))
        return if (server.username.isNotBlank()) {
            base.withCredentials(NtlmPasswordAuthenticator("", server.username, server.password))
        } else {
            base.withGuestCrendentials()
        }
    }

    private fun listSmb(
        server: NetworkServerConfig,
        currentUrl: String?
    ): Pair<String, List<NetworkMediaEntry>> {
        val baseUrl = if (!currentUrl.isNullOrBlank()) {
            currentUrl
        } else {
            val cleanHost = server.hostOrUrl.trim()
                .removePrefix("smb://")
                .trimEnd('/')
            val cleanShare = server.sharePath.trim().trim('/')
            if (cleanShare.isNotBlank()) "smb://$cleanHost/$cleanShare/" else "smb://$cleanHost/"
        }
        val normalizedUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        val ctx = buildSmbContext(server)
        val dir = SmbFile(normalizedUrl, ctx)
        val headers = buildMap {
            if (server.username.isNotBlank()) {
                put("X-PX-SMB-USER", server.username)
                put("X-PX-SMB-PASS", server.password)
            }
        }
        val children = dir.listFiles()?.mapNotNull { f ->
            val rawName = f.name.trimEnd('/')
            if (rawName.isBlank() || rawName.startsWith(".") || rawName.endsWith("$")) return@mapNotNull null
            val isDir = runCatching { f.isDirectory }.getOrDefault(false)
            if (!isDir && !isVideoFile(rawName)) return@mapNotNull null
            NetworkMediaEntry(
                name = rawName,
                fullPathOrUrl = f.canonicalPath,
                isDirectory = isDir,
                sizeBytes = if (isDir) 0L else runCatching { f.length() }.getOrDefault(0L),
                httpHeaders = headers
            )
        }.orEmpty()
            .sortedWith(compareByDescending<NetworkMediaEntry> { it.isDirectory }.thenBy { it.name.lowercase() })

        return normalizedUrl to children
    }

    private fun buildBasicAuthHeaders(server: NetworkServerConfig): Map<String, String> {
        if (server.username.isBlank() && server.password.isBlank()) return emptyMap()
        val raw = "${server.username}:${server.password}"
        val encoded = Base64.encodeToString(raw.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        return mapOf("Authorization" to "Basic $encoded")
    }

    private fun normalizeHttpUrl(raw: String): String {
        val trimmed = raw.trim()
        val withScheme = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "http://$trimmed"
        }
        return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
    }

    private fun listWebDav(
        server: NetworkServerConfig,
        currentUrl: String?
    ): Pair<String, List<NetworkMediaEntry>> {
        val targetUrl = normalizeHttpUrl(currentUrl ?: server.hostOrUrl)
        val headers = buildBasicAuthHeaders(server)
        val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "PROPFIND"
            connectTimeout = 12_000
            readTimeout = 15_000
            setRequestProperty("Depth", "1")
            setRequestProperty("Content-Type", "application/xml; charset=utf-8")
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        val code = conn.responseCode
        if (code !in 200..299) {
            conn.disconnect()
            error("WebDAV error HTTP $code")
        }
        val xml = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()

        val baseParsed = URL(targetUrl)
        val basePathNorm = baseParsed.path.trimEnd('/')
        val responseRegex = Regex("<(?:[a-zA-Z0-9]+:)?response[^>]*>(.*?)</(?:[a-zA-Z0-9]+:)?response>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val hrefRegex = Regex("<(?:[a-zA-Z0-9]+:)?href[^>]*>(.*?)</(?:[a-zA-Z0-9]+:)?href>", RegexOption.IGNORE_CASE)
        val sizeRegex = Regex("<(?:[a-zA-Z0-9]+:)?getcontentlength[^>]*>(\\d+)</(?:[a-zA-Z0-9]+:)?getcontentlength>", RegexOption.IGNORE_CASE)

        val entries = mutableListOf<NetworkMediaEntry>()
        for (match in responseRegex.findAll(xml)) {
            val block = match.groupValues[1]
            val hrefRaw = hrefRegex.find(block)?.groupValues?.get(1)?.trim() ?: continue
            val resolvedUrl = URL(baseParsed, hrefRaw)
            val resolvedPathNorm = resolvedUrl.path.trimEnd('/')
            if (resolvedPathNorm == basePathNorm) continue // skip self directory
            val isDir = block.contains("collection", ignoreCase = true) || hrefRaw.endsWith("/")
            val decodedName = runCatching {
                URLDecoder.decode(resolvedPathNorm.substringAfterLast('/'), "UTF-8")
            }.getOrDefault(resolvedPathNorm.substringAfterLast('/'))
            if (decodedName.isBlank() || decodedName.startsWith(".")) continue
            if (!isDir && !isVideoFile(decodedName)) continue
            val size = sizeRegex.find(block)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
            entries.add(
                NetworkMediaEntry(
                    name = decodedName,
                    fullPathOrUrl = resolvedUrl.toString(),
                    isDirectory = isDir,
                    sizeBytes = size,
                    httpHeaders = headers
                )
            )
        }
        val sorted = entries.sortedWith(compareByDescending<NetworkMediaEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
        return targetUrl to sorted
    }

    private fun listHttpIndex(
        server: NetworkServerConfig,
        currentUrl: String?
    ): Pair<String, List<NetworkMediaEntry>> {
        val targetUrl = normalizeHttpUrl(currentUrl ?: server.hostOrUrl)
        val headers = buildBasicAuthHeaders(server)
        val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 15_000
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        val code = conn.responseCode
        if (code !in 200..299) {
            conn.disconnect()
            error("HTTP Folder error $code")
        }
        val html = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()

        val baseParsed = URL(targetUrl)
        val linkRegex = Regex("<a\\s+[^>]*href=[\"']([^\"']+)[\"'][^>]*>(.*?)</a>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val entries = mutableListOf<NetworkMediaEntry>()
        val seen = hashSetOf<String>()

        for (m in linkRegex.findAll(html)) {
            val href = m.groupValues[1].trim()
            if (href.isBlank() || href.startsWith("?") || href.startsWith("#") || href == "../" || href == "/") continue
            val resolved = runCatching { URL(baseParsed, href).toString() }.getOrNull() ?: continue
            if (!seen.add(resolved)) continue
            val isDir = href.endsWith("/")
            val rawName = href.trimEnd('/').substringAfterLast('/')
            val decoded = runCatching { URLDecoder.decode(rawName, "UTF-8") }.getOrDefault(rawName)
            if (decoded.isBlank() || decoded == "." || decoded == "..") continue
            if (!isDir && !isVideoFile(decoded)) continue
            entries.add(
                NetworkMediaEntry(
                    name = decoded,
                    fullPathOrUrl = resolved,
                    isDirectory = isDir,
                    httpHeaders = headers
                )
            )
        }
        val sorted = entries.sortedWith(compareByDescending<NetworkMediaEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
        return targetUrl to sorted
    }
}
