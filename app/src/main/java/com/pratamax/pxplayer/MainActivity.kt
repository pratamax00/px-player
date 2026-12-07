package com.pratamax.pxplayer

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.pratamax.pxplayer.core.sources.LocalMediaRepository
import com.pratamax.pxplayer.core.updater.GitHubUpdater
import com.pratamax.pxplayer.ui.PxPlayerApp
import com.pratamax.pxplayer.ui.theme.PxPlayerTheme

class MainActivity : ComponentActivity() {

    private var refreshNonce by mutableIntStateOf(0)

    private val requestMediaPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) refreshNonce++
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
            PxPlayerTheme {
                PxPlayerApp(
                    store = app.store,
                    localRepo = localRepo,
                    updater = updater,
                    refreshNonce = refreshNonce,
                    onRequestPermission = { ensureVideoPermission() },
                    onPlayMedia = { title, uri, mediaKey, sourceType, startPosMs ->
                        val intent = Intent(this, PlayerActivity::class.java).apply {
                            data = uri
                            putExtra(PlayerActivity.EXTRA_TITLE, title)
                            putExtra(PlayerActivity.EXTRA_MEDIA_KEY, mediaKey)
                            putExtra(PlayerActivity.EXTRA_SOURCE_TYPE, sourceType)
                            putExtra(PlayerActivity.EXTRA_START_POS_MS, startPosMs)
                        }
                        startActivity(intent)
                    }
                )
            }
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
