package com.pratamax.pxplayer

import android.Manifest
import android.app.Activity
import android.app.RecoverableSecurityException
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.FragmentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.pratamax.pxplayer.core.sources.LocalMediaRepository
import com.pratamax.pxplayer.core.updater.GitHubUpdater
import com.pratamax.pxplayer.ui.PlayRequest
import com.pratamax.pxplayer.ui.PxPlayerApp
import java.io.File
import kotlin.concurrent.thread

class MainActivity : FragmentActivity() {

    private var refreshNonce by mutableIntStateOf(0)
    private var toastFeedback by mutableStateOf<String?>(null)

    private var pendingDeleteMediaKey: String? = null
    private var pendingDeleteUri: Uri? = null
    private var pendingRenameUri: Uri? = null
    private var pendingRenameDisplayName: String? = null

    private val requestMediaPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) refreshNonce++
    }

    private val deleteMediaLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                pendingDeleteUri?.let { uri ->
                    runCatching { contentResolver.delete(uri, null, null) }
                }
            }
            pendingDeleteMediaKey?.let { key ->
                (application as PxPlayerApplication).store.removeHistoryItem(key)
            }
            toastFeedback = "Video berhasil dihapus"
            refreshNonce++
        }
        pendingDeleteMediaKey = null
        pendingDeleteUri = null
    }

    private val renameWriteLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val uri = pendingRenameUri
        val newName = pendingRenameDisplayName
        pendingRenameUri = null
        pendingRenameDisplayName = null
        if (result.resultCode == Activity.RESULT_OK && uri != null && !newName.isNullOrBlank()) {
            val ok = performMediaStoreRename(uri, newName)
            if (ok) {
                toastFeedback = "Nama berkas diubah menjadi $newName"
                refreshNonce++
            } else {
                toastFeedback = "Gagal mengganti nama berkas"
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        enableHighestRefreshRate()
        cleanupUpdateCache()
        ensureVideoPermission()

        val app = application as PxPlayerApplication
        val localRepo = LocalMediaRepository(this)
        val updater = GitHubUpdater(this)

        setContent {
            PxPlayerApp(
                store = app.store,
                localRepo = localRepo,
                updater = updater,
                refreshNonce = refreshNonce,
                externalFeedback = toastFeedback,
                onConsumeFeedback = { toastFeedback = null },
                onRequestPermission = { ensureVideoPermission() },
                onPlayMedia = { req -> launchPlayer(req) },
                onRenameLocalVideo = { uri, newName, origTitle -> renameLocalVideo(uri, newName, origTitle) },
                onDeleteLocalVideo = { uri, mediaKey -> deleteLocalVideo(uri, mediaKey) },
                onShareLocalVideo = { uri, title -> shareLocalVideo(uri, title) },
                onOpenExternalVideo = { uri, title -> openExternalVideo(uri, title) }
            )
        }
    }

    private fun launchPlayer(req: PlayRequest) {
        val intent = Intent(this, PlayerActivity::class.java).apply {
            data = req.uri
            putExtra(PlayerActivity.EXTRA_TITLE, req.title)
            putExtra(PlayerActivity.EXTRA_MEDIA_KEY, req.mediaKey)
            putExtra(PlayerActivity.EXTRA_SOURCE_TYPE, req.sourceType)
            putExtra(PlayerActivity.EXTRA_START_POS_MS, req.startPosMs)
            putExtra(PlayerActivity.EXTRA_FORCE_BG_PLAY, req.forceBackgroundPlay)
            req.overrideDecoder?.let { putExtra(PlayerActivity.EXTRA_OVERRIDE_DECODER, it.name) }

            if (req.jellyfinItemId.isNotBlank()) {
                putExtra(PlayerActivity.EXTRA_JELLYFIN_ITEM_ID, req.jellyfinItemId)
                putExtra(PlayerActivity.EXTRA_JELLYFIN_MEDIA_SOURCE_ID, req.jellyfinMediaSourceId)
                putExtra(PlayerActivity.EXTRA_JELLYFIN_PLAY_SESSION_ID, req.jellyfinPlaySessionId)
                putExtra(PlayerActivity.EXTRA_JELLYFIN_BADGE, req.jellyfinBadge)
            }

            if (req.serverSubUrls.isNotEmpty()) {
                putStringArrayListExtra(PlayerActivity.EXTRA_SERVER_SUB_URLS, ArrayList(req.serverSubUrls))
                putStringArrayListExtra(PlayerActivity.EXTRA_SERVER_SUB_MIMES, ArrayList(req.serverSubMimes))
                putStringArrayListExtra(PlayerActivity.EXTRA_SERVER_SUB_LABELS, ArrayList(req.serverSubLabels))
            }

            if (req.httpHeaders.isNotEmpty()) {
                putStringArrayListExtra(PlayerActivity.EXTRA_HTTP_HEADER_KEYS, ArrayList(req.httpHeaders.keys))
                putStringArrayListExtra(PlayerActivity.EXTRA_HTTP_HEADER_VALUES, ArrayList(req.httpHeaders.values))
            }

            if (req.playlistUris.isNotEmpty()) {
                putStringArrayListExtra(PlayerActivity.EXTRA_PLAYLIST_URIS, ArrayList(req.playlistUris))
                putStringArrayListExtra(PlayerActivity.EXTRA_PLAYLIST_TITLES, ArrayList(req.playlistTitles))
                putStringArrayListExtra(PlayerActivity.EXTRA_PLAYLIST_KEYS, ArrayList(req.playlistKeys))
                if (req.playlistJellyfinIds.isNotEmpty()) {
                    putStringArrayListExtra(PlayerActivity.EXTRA_PLAYLIST_JELLYFIN_IDS, ArrayList(req.playlistJellyfinIds))
                }
                putExtra(PlayerActivity.EXTRA_PLAYLIST_INDEX, req.playlistIndex)
            }
        }
        startActivity(intent)
    }

    private fun renameLocalVideo(uri: Uri, rawNewName: String, originalTitle: String) {
        val sanitized = rawNewName.trim().replace(Regex("[/\\\\:*?\"<>|]"), "_")
        if (sanitized.isBlank()) {
            toastFeedback = "Nama berkas tidak valid"
            return
        }
        val origExt = originalTitle.substringAfterLast('.', "").takeIf { it.isNotBlank() && it.length <= 6 }
        val finalDisplayName = if (origExt != null && !sanitized.endsWith(".$origExt", ignoreCase = true)) {
            "$sanitized.$origExt"
        } else {
            sanitized
        }

        try {
            if (performMediaStoreRename(uri, finalDisplayName)) {
                toastFeedback = "Nama berkas diubah menjadi $finalDisplayName"
                refreshNonce++
                return
            }
        } catch (sec: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pendingRenameUri = uri
                pendingRenameDisplayName = finalDisplayName
                val pi = MediaStore.createWriteRequest(contentResolver, listOf(uri))
                renameWriteLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                return
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && sec is RecoverableSecurityException) {
                pendingRenameUri = uri
                pendingRenameDisplayName = finalDisplayName
                renameWriteLauncher.launch(IntentSenderRequest.Builder(sec.userAction.actionIntent.intentSender).build())
                return
            }
        } catch (_: Exception) {
            // fallback ke createWriteRequest di Android 11+
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                pendingRenameUri = uri
                pendingRenameDisplayName = finalDisplayName
                val pi = MediaStore.createWriteRequest(contentResolver, listOf(uri))
                renameWriteLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
            }.onFailure {
                toastFeedback = "Tidak dapat mengganti nama berkas ini"
            }
        } else {
            toastFeedback = "Gagal mengganti nama berkas"
        }
    }

    private fun performMediaStoreRename(uri: Uri, finalDisplayName: String): Boolean {
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, finalDisplayName)
        }
        return contentResolver.update(uri, values, null, null) > 0
    }

    private fun deleteLocalVideo(uri: Uri, mediaKey: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                pendingDeleteUri = uri
                pendingDeleteMediaKey = mediaKey
                val pi = MediaStore.createDeleteRequest(contentResolver, listOf(uri))
                deleteMediaLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
            }.onFailure {
                toastFeedback = "Gagal meminta izin hapus berkas"
            }
            return
        }

        try {
            val rows = contentResolver.delete(uri, null, null)
            if (rows > 0) {
                (application as PxPlayerApplication).store.removeHistoryItem(mediaKey)
                toastFeedback = "Video berhasil dihapus"
                refreshNonce++
            } else {
                toastFeedback = "Gagal menghapus berkas video"
            }
        } catch (sec: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && sec is RecoverableSecurityException) {
                pendingDeleteUri = uri
                pendingDeleteMediaKey = mediaKey
                deleteMediaLauncher.launch(IntentSenderRequest.Builder(sec.userAction.actionIntent.intentSender).build())
            } else {
                toastFeedback = "Izin hapus ditolak oleh sistem"
            }
        }
    }

    private fun shareLocalVideo(uri: Uri, title: String) {
        runCatching {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "video/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(shareIntent, "Bagikan $title"))
        }.onFailure {
            toastFeedback = "Tidak dapat membagikan video"
        }
    }

    private fun openExternalVideo(uri: Uri, title: String) {
        runCatching {
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "video/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(viewIntent, "Buka $title dengan..."))
        }.onFailure {
            toastFeedback = "Tidak ada aplikasi pemutar lain ditemukan"
        }
    }

    override fun onResume() {
        super.onResume()
        refreshNonce++
    }

    private fun ensureVideoPermission() {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_VIDEO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (ContextCompat.checkSelfPermission(this, perm) != PackageManager.PERMISSION_GRANTED) {
            requestMediaPermission.launch(perm)
        }
    }

    private fun cleanupUpdateCache() {
        thread(start = true, isDaemon = true, name = "px-update-cleanup") {
            runCatching {
                File(cacheDir, "updates").listFiles()
                    ?.filter { it.isFile && it.name.endsWith(".apk", ignoreCase = true) }
                    ?.forEach { it.delete() }
            }
        }
    }

    private fun enableHighestRefreshRate() {
        val currentDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) display else null
        val modes = currentDisplay?.supportedModes ?: return
        val bestMode = modes.maxByOrNull { it.refreshRate } ?: return
        val params = window.attributes
        if (params.preferredDisplayModeId != bestMode.modeId) {
            params.preferredDisplayModeId = bestMode.modeId
            window.attributes = params
        }
    }
}
