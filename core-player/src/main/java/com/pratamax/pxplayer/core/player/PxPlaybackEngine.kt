package com.pratamax.pxplayer.core.player

import android.net.Uri
import com.pratamax.pxplayer.core.storage.AspectRatioMode
import com.pratamax.pxplayer.core.storage.DecoderMode
import kotlinx.coroutines.flow.StateFlow

enum class ActiveEngine { MEDIA3, MPV }

data class PlayableMedia(
    val mediaKey: String,
    val title: String,
    val uri: Uri,
    val sourceType: String = "LOCAL",
    val startPositionMs: Long = 0L,
    val playbackBadge: String = "LOCAL",
    val httpHeaders: Map<String, String> = emptyMap()
)

data class MediaTrackInfo(
    val id: String,
    val label: String,
    val language: String,
    val isSelected: Boolean
)

data class PlayerUiState(
    val media: PlayableMedia? = null,
    val activeEngine: ActiveEngine = ActiveEngine.MEDIA3,
    val decoderMode: DecoderMode = DecoderMode.HW_PLUS,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isEnded: Boolean = false,
    val isMuted: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val aspectMode: AspectRatioMode = AspectRatioMode.FIT,
    val volumeBoostPercent: Int = 100, // 0..200% khas MX Player
    val abLoopStartMs: Long? = null,
    val abLoopEndMs: Long? = null,
    val audioTracks: List<MediaTrackInfo> = emptyList(),
    val subtitleTracks: List<MediaTrackInfo> = emptyList(),
    val errorMessage: String? = null
)

interface PxPlaybackEngine {
    val state: StateFlow<PlayerUiState>

    fun load(media: PlayableMedia, decoderMode: DecoderMode)
    fun play()
    fun pause()
    fun togglePlayPause()
    fun setMuted(muted: Boolean)
    fun seekTo(positionMs: Long)
    fun seekBy(deltaMs: Long)
    fun setSpeed(speed: Float)
    fun setAspectMode(mode: AspectRatioMode)
    fun setVolumeBoostPercent(percent: Int)
    fun toggleAbLoopPoint()
    fun selectAudioTrack(trackId: String)
    fun selectSubtitleTrack(trackId: String?)
    fun switchDecoderMode(mode: DecoderMode)
    fun pollPosition()
    fun release()
}
