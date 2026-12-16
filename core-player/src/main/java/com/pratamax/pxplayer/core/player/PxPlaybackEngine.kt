package com.pratamax.pxplayer.core.player

import android.net.Uri
import com.pratamax.pxplayer.core.storage.AspectRatioMode
import com.pratamax.pxplayer.core.storage.DecoderMode
import com.pratamax.pxplayer.core.storage.ForcedAspectRatio
import kotlinx.coroutines.flow.StateFlow

enum class ActiveEngine { MEDIA3, MPV }

data class ExternalSubtitleSpec(
    val uri: Uri,
    val mimeType: String,
    val label: String,
    val language: String = "und",
    val isDefault: Boolean = false
)

data class PlayableMedia(
    val mediaKey: String,
    val title: String,
    val uri: Uri,
    val sourceType: String = "LOCAL",
    val startPositionMs: Long = 0L,
    val playbackBadge: String = "LOCAL",
    val httpHeaders: Map<String, String> = emptyMap(),
    val externalSubtitleUri: Uri? = null,
    val externalSubtitleMime: String? = null,
    val externalSubtitleLabel: String? = null,
    val serverSubtitles: List<ExternalSubtitleSpec> = emptyList()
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
    val videoPixelWidthHeightRatio: Float = 1f,
    val videoUnappliedRotation: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val aspectMode: AspectRatioMode = AspectRatioMode.FIT,
    val forcedAspectRatio: ForcedAspectRatio = ForcedAspectRatio.AUTO,
    val volumeBoostPercent: Int = 100, // 0..200% khas MX Player
    val audioDelayMs: Int = 0, // -1000..+1000ms untuk sync Bluetooth/TWS
    val abLoopStartMs: Long? = null,
    val abLoopEndMs: Long? = null,
    val repeatMode: Int = 0, // 0 = Off, 1 = Repeat One, 2 = Repeat All
    val eqPresetIndex: Int = 0, // 0 = Normal, 1 = Bass Boost, 2 = Vocal, 3 = Cinema, 4 = Rock, 5 = Pop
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
    fun setForcedAspectRatio(ratio: ForcedAspectRatio)
    fun setVolumeBoostPercent(percent: Int)
    fun setAudioDelayMs(delayMs: Int)
    fun setRepeatMode(mode: Int)
    fun setEqualizerPreset(presetIndex: Int)
    fun toggleAbLoopPoint()
    fun selectAudioTrack(trackId: String)
    fun selectSubtitleTrack(trackId: String?)
    fun attachExternalSubtitle(uri: Uri, mimeType: String, label: String)
    fun switchDecoderMode(mode: DecoderMode)
    fun pollPosition()
    fun release()
}
