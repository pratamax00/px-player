package com.pratamax.pxplayer

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.pratamax.pxplayer.core.sources.LocalMediaRepository
import com.pratamax.pxplayer.core.storage.DecoderMode
import com.pratamax.pxplayer.core.updater.GitHubUpdater
import com.pratamax.pxplayer.ui.PlayRequest
import com.pratamax.pxplayer.ui.PxPlayerApp

class MainActivity : ComponentActivity() {

    private var refreshNonce by mutableIntStateOf(0)
    private var toastFeedback by mutableStateOf<String?>(null)

    private val requestMediaPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) refreshNonce++
    }

    private val exportBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        val app = application as PxPlayerApplication
        runCatching {
            val json = app.store.toJson(app.store.load())
            contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
            }
            Toast.makeText(this, "Cadangan .pxplayer berhasil disimpan", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(this, "Gagal menyimpan cadangan", Toast.LENGTH_SHORT).show()
        }
    }

    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        val app = application as PxPlayerApplication
        runCatching {
            val raw = contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                ?: error("Berkas kosong")
            val restored = app.store.importBackupJson(raw)
            if (restored != null) {
                refreshNonce++
                Toast.makeText(this, "Cadangan .pxplayer berhasil dipulihkan", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Format berkas .pxplayer tidak valid", Toast.LENGTH_SHORT).show()
            }
        }.onFailure {
            Toast.makeText(this, "Gagal membaca berkas cadangan", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        enableHighestRefreshRate()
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
                onExportBackup = { exportBackupLauncher.launch("px-player-backup.pxplayer") },
                onImportBackup = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                onPlayMedia = { req -> launchPlayer(req) }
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
            if (req.playlistUris.isNotEmpty()) {
                putStringArrayListExtra(PlayerActivity.EXTRA_PLAYLIST_URIS, ArrayList(req.playlistUris))
                putStringArrayListExtra(PlayerActivity.EXTRA_PLAYLIST_TITLES, ArrayList(req.playlistTitles))
                putStringArrayListExtra(PlayerActivity.EXTRA_PLAYLIST_KEYS, ArrayList(req.playlistKeys))
                putExtra(PlayerActivity.EXTRA_PLAYLIST_INDEX, req.playlistIndex)
            }
        }
        startActivity(intent)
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
