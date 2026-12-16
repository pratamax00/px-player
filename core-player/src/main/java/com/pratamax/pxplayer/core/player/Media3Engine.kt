package com.pratamax.pxplayer.core.player

import android.content.Context
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import com.pratamax.pxplayer.core.storage.AspectRatioMode
import com.pratamax.pxplayer.core.storage.DecoderMode
import com.pratamax.pxplayer.core.storage.ForcedAspectRatio
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@OptIn(UnstableApi::class)
class Media3Engine(private val context: Context) : PxPlaybackEngine {

    private val _state = MutableStateFlow(PlayerUiState(activeEngine = ActiveEngine.MEDIA3))
    override val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    var exoPlayer: ExoPlayer? = null
        private set

    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var equalizer: Equalizer? = null
    private val audioDelayProcessor = AudioDelayProcessor()
    private val blacklistedCodecs = linkedSetOf<String>()
    private var forceSoftwareFallbackForCurrentMedia = false

    private fun buildCodecSelector(preferSoftware: Boolean): MediaCodecSelector {
        return MediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
            val all = MediaCodecSelector.DEFAULT.getDecoderInfos(
                mimeType,
                requiresSecureDecoder,
                requiresTunnelingDecoder
            )
            val filtered = if (blacklistedCodecs.isEmpty()) all else all.filterNot { it.name in blacklistedCodecs }
            val candidates = if (filtered.isNotEmpty()) filtered else all
            if (preferSoftware) {
                candidates.sortedByDescending { info ->
                    info.softwareOnly ||
                        info.name.startsWith("c2.android.", ignoreCase = true) ||
                        info.name.startsWith("OMX.google.", ignoreCase = true)
                }
            } else {
                candidates
            }
        }
    }

    private fun buildExoPlayer(decoderMode: DecoderMode, media: PlayableMedia): ExoPlayer {
        val httpHeaders = media.httpHeaders
        val preferSw = decoderMode == DecoderMode.SW || forceSoftwareFallbackForCurrentMedia
        val extMode = when {
            preferSw -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
            decoderMode == DecoderMode.HW -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF
            else -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
        }
        val renderersFactory = object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(audioDelayProcessor))
                    .build()
            }
        }.apply {
            setExtensionRendererMode(extMode)
            setEnableDecoderFallback(true)
            setMediaCodecSelector(buildCodecSelector(preferSoftware = preferSw))
        }
        val dataSourceFactory = if (media.uri.scheme.equals("smb", ignoreCase = true)) {
            SmbDataSource.Factory(
                username = httpHeaders["X-PX-SMB-USER"].orEmpty(),
                password = httpHeaders["X-PX-SMB-PASS"].orEmpty()
            )
        } else {
            val httpFactory = DefaultHttpDataSource.Factory()
                .setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(15_000)
                .setReadTimeoutMs(20_000)
                .setUserAgent("PX-Player/0.6.0 (Android)")
                .apply {
                    if (httpHeaders.isNotEmpty()) {
                        setDefaultRequestProperties(httpHeaders)
                    }
                }
            DefaultDataSource.Factory(context, httpFactory)
        }
        val extractorsFactory = DefaultExtractorsFactory()
            .setConstantBitrateSeekingEnabled(true)
        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory, extractorsFactory)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        return ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setAudioAttributes(audioAttrs, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                addListener(playerListener)
            }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            @Suppress("DEPRECATION")
            val unappliedRot = videoSize.unappliedRotationDegrees
            _state.update {
                it.copy(
                    videoWidth = videoSize.width,
                    videoHeight = videoSize.height,
                    videoPixelWidthHeightRatio = videoSize.pixelWidthHeightRatio.takeIf { r -> r > 0f } ?: 1f,
                    videoUnappliedRotation = unappliedRot
                )
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val player = exoPlayer ?: return
            _state.update {
                it.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    isEnded = playbackState == Player.STATE_ENDED,
                    durationMs = player.duration.coerceAtLeast(0L)
                )
            }
            if (playbackState == Player.STATE_READY) {
                attachLoudnessEnhancer(player.audioSessionId)
                attachEqualizer(player.audioSessionId)
            }
        }

        override fun onTracksChanged(tracks: Tracks) {
            val audios = mutableListOf<MediaTrackInfo>()
            val subs = mutableListOf<MediaTrackInfo>()
            tracks.groups.forEachIndexed { gIdx, group ->
                for (tIdx in 0 until group.length) {
                    val fmt = group.getTrackFormat(tIdx)
                    val id = "$gIdx:$tIdx"
                    val lang = fmt.language ?: "und"
                    val label = fmt.label ?: lang.uppercase()
                    val selected = group.isTrackSelected(tIdx)
                    when (group.type) {
                        C.TRACK_TYPE_AUDIO -> audios.add(
                            MediaTrackInfo(
                                id = id,
                                label = "$label (${fmt.sampleMimeType?.substringAfter('/')?.uppercase() ?: "AUDIO"})",
                                language = lang,
                                isSelected = selected
                            )
                        )
                        C.TRACK_TYPE_TEXT -> subs.add(
                            MediaTrackInfo(id = id, label = label, language = lang, isSelected = selected)
                        )
                    }
                }
            }
            _state.update { it.copy(audioTracks = audios, subtitleTracks = subs) }
        }

        override fun onPlayerError(error: PlaybackException) {
            val isDecoderErr = error.errorCode in setOf(
                PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED,
                PlaybackException.ERROR_CODE_DECODING_FAILED,
                PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
                PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED
            )
            val currentMedia = _state.value.media
            if (isDecoderErr && !forceSoftwareFallbackForCurrentMedia && currentMedia != null) {
                val rawMsg = "${error.localizedMessage.orEmpty()} ${error.cause?.localizedMessage.orEmpty()}"
                Regex("(c2\\.[a-zA-Z0-9._-]+|OMX\\.[a-zA-Z0-9._-]+)").find(rawMsg)?.value?.let { codecName ->
                    if (!codecName.startsWith("c2.android.", ignoreCase = true) &&
                        !codecName.startsWith("OMX.google.", ignoreCase = true)
                    ) {
                        blacklistedCodecs.add(codecName)
                    }
                }
                forceSoftwareFallbackForCurrentMedia = true
                val resumePos = exoPlayer?.currentPosition?.takeIf { it > 0L } ?: currentMedia.startPositionMs
                val curSpeed = _state.value.playbackSpeed
                loadInternal(currentMedia.copy(startPositionMs = resumePos), DecoderMode.SW, resetFallback = false)
                setSpeed(curSpeed)
                return
            }

            val detail = error.cause?.localizedMessage?.takeIf { it.isNotBlank() }
                ?: error.localizedMessage
                ?: "Gagal memutar berkas media"
            _state.update { it.copy(errorMessage = "${error.errorCodeName}: $detail") }
        }
    }

    private fun attachLoudnessEnhancer(audioSessionId: Int) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId == 0) return
        runCatching {
            loudnessEnhancer?.release()
            loudnessEnhancer = LoudnessEnhancer(audioSessionId).apply {
                val boost = (_state.value.volumeBoostPercent - 100).coerceAtLeast(0)
                setTargetGain(boost * 12)
                enabled = boost > 0
            }
        }
    }

    private fun attachEqualizer(audioSessionId: Int) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId == 0) return
        runCatching {
            equalizer?.release()
            equalizer = Equalizer(0, audioSessionId).apply {
                applyEqPresetToEffect(this, _state.value.eqPresetIndex)
            }
        }
    }

    private fun applyEqPresetToEffect(eq: Equalizer, presetIndex: Int) {
        val bands = eq.numberOfBands.toInt()
        if (bands <= 0) return
        val range = eq.bandLevelRange
        val minLvl = range[0].toInt()
        val maxLvl = range[1].toInt()
        // 5-band gain offsets (in millibels) for Normal, Bass Boost, Vocal, Cinema, Rock, Pop
        val curves = listOf(
            intArrayOf(0, 0, 0, 0, 0),           // 0: Normal
            intArrayOf(450, 320, 0, 100, 200),   // 1: Bass Boost
            intArrayOf(-150, 150, 400, 300, 50), // 2: Vocal / Dialog
            intArrayOf(350, 150, 200, 250, 300), // 3: Cinema
            intArrayOf(350, 200, -100, 250, 400),// 4: Rock
            intArrayOf(-100, 250, 350, 200, -50) // 5: Pop
        )
        val curve = curves.getOrElse(presetIndex) { curves[0] }
        eq.enabled = presetIndex != 0
        for (b in 0 until bands) {
            val mappedIdx = ((b.toFloat() / bands.coerceAtLeast(1)) * curve.size).toInt().coerceIn(0, curve.lastIndex)
            val target = curve[mappedIdx].coerceIn(minLvl, maxLvl).toShort()
            eq.setBandLevel(b.toShort(), target)
        }
    }

    override fun setRepeatMode(mode: Int) {
        val clamped = mode.coerceIn(0, 2)
        exoPlayer?.repeatMode = when (clamped) {
            1 -> Player.REPEAT_MODE_ONE
            2 -> Player.REPEAT_MODE_ALL
            else -> Player.REPEAT_MODE_OFF
        }
        _state.update { it.copy(repeatMode = clamped) }
    }

    override fun setEqualizerPreset(presetIndex: Int) {
        val clamped = presetIndex.coerceIn(0, 5)
        _state.update { it.copy(eqPresetIndex = clamped) }
        runCatching {
            equalizer?.let { applyEqPresetToEffect(it, clamped) }
        }
    }

    override fun load(media: PlayableMedia, decoderMode: DecoderMode) {
        loadInternal(media, decoderMode, resetFallback = true)
    }

    private fun loadInternal(media: PlayableMedia, decoderMode: DecoderMode, resetFallback: Boolean) {
        release()
        if (resetFallback) {
            forceSoftwareFallbackForCurrentMedia = false
        }
        val player = buildExoPlayer(decoderMode, media)
        exoPlayer = player
        _state.update {
            it.copy(
                media = media,
                activeEngine = ActiveEngine.MEDIA3,
                decoderMode = decoderMode,
                isEnded = false,
                isMuted = false,
                errorMessage = null,
                abLoopStartMs = null,
                abLoopEndMs = null
            )
        }
        val urlStr = media.uri.toString()
        val itemBuilder = MediaItem.Builder().setUri(media.uri)
        if (urlStr.contains(".m3u8", ignoreCase = true)) {
            itemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
        } else if (urlStr.contains(".mpd", ignoreCase = true)) {
            itemBuilder.setMimeType(MimeTypes.APPLICATION_MPD)
        }
        val subConfigs = mutableListOf<MediaItem.SubtitleConfiguration>()
        media.serverSubtitles.forEach { s ->
            subConfigs.add(
                MediaItem.SubtitleConfiguration.Builder(s.uri)
                    .setMimeType(s.mimeType)
                    .setLanguage(s.language.ifBlank { "und" })
                    .setLabel(s.label)
                    .setSelectionFlags(if (s.isDefault) C.SELECTION_FLAG_DEFAULT else 0)
                    .build()
            )
        }
        if (media.externalSubtitleUri != null && !media.externalSubtitleMime.isNullOrBlank()) {
            subConfigs.add(
                MediaItem.SubtitleConfiguration.Builder(media.externalSubtitleUri)
                    .setMimeType(media.externalSubtitleMime)
                    .setLabel(media.externalSubtitleLabel ?: "Subtitle Eksternal")
                    .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                    .build()
            )
        }
        if (subConfigs.isNotEmpty()) {
            itemBuilder.setSubtitleConfigurations(subConfigs)
        }
        player.setMediaItem(itemBuilder.build())
        if (media.startPositionMs > 0L) {
            player.seekTo(media.startPositionMs)
        }
        player.prepare()
        player.playWhenReady = true
    }

    override fun play() {
        exoPlayer?.play()
    }

    override fun pause() {
        exoPlayer?.pause()
    }

    override fun togglePlayPause() {
        val p = exoPlayer ?: return
        if (p.isPlaying) p.pause() else p.play()
    }

    override fun setMuted(muted: Boolean) {
        exoPlayer?.volume = if (muted) 0f else 1f
        _state.update { it.copy(isMuted = muted) }
    }

    override fun seekTo(positionMs: Long) {
        val p = exoPlayer ?: return
        val maxDur = p.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
        val clamped = positionMs.coerceIn(0L, maxDur)
        p.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped) }
    }

    override fun seekBy(deltaMs: Long) {
        val p = exoPlayer ?: return
        seekTo(p.currentPosition + deltaMs)
    }

    override fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 4.0f)
        exoPlayer?.playbackParameters = PlaybackParameters(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    override fun setAspectMode(mode: AspectRatioMode) {
        _state.update { it.copy(aspectMode = mode) }
    }

    override fun setForcedAspectRatio(ratio: ForcedAspectRatio) {
        _state.update { it.copy(forcedAspectRatio = ratio) }
    }

    override fun setVolumeBoostPercent(percent: Int) {
        val clamped = percent.coerceIn(0, 200)
        _state.update { it.copy(volumeBoostPercent = clamped) }
        val boost = (clamped - 100).coerceAtLeast(0)
        runCatching {
            loudnessEnhancer?.setTargetGain(boost * 12)
            loudnessEnhancer?.enabled = boost > 0
        }
    }

    override fun setAudioDelayMs(delayMs: Int) {
        val clamped = delayMs.coerceIn(-1000, 1000)
        audioDelayProcessor.setDelayMs(clamped)
        _state.update { it.copy(audioDelayMs = clamped) }
    }

    override fun toggleAbLoopPoint() {
        val pos = exoPlayer?.currentPosition ?: return
        _state.update { cur ->
            when {
                cur.abLoopStartMs == null -> cur.copy(abLoopStartMs = pos, abLoopEndMs = null)
                cur.abLoopEndMs == null && pos > cur.abLoopStartMs -> cur.copy(abLoopEndMs = pos)
                else -> cur.copy(abLoopStartMs = null, abLoopEndMs = null)
            }
        }
    }

    override fun selectAudioTrack(trackId: String) {
        val p = exoPlayer ?: return
        val parts = trackId.split(":")
        if (parts.size != 2) return
        val gIdx = parts[0].toIntOrNull() ?: return
        val tIdx = parts[1].toIntOrNull() ?: return
        val group = p.currentTracks.groups.getOrNull(gIdx) ?: return
        p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, tIdx))
            .build()
    }

    override fun selectSubtitleTrack(trackId: String?) {
        val p = exoPlayer ?: return
        if (trackId == null) {
            p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                .build()
            return
        }
        val parts = trackId.split(":")
        if (parts.size != 2) return
        val gIdx = parts[0].toIntOrNull() ?: return
        val tIdx = parts[1].toIntOrNull() ?: return
        val group = p.currentTracks.groups.getOrNull(gIdx) ?: return
        p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, tIdx))
            .build()
    }

    override fun attachExternalSubtitle(uri: Uri, mimeType: String, label: String) {
        val currentMedia = _state.value.media ?: return
        val currentPos = exoPlayer?.currentPosition ?: _state.value.positionMs
        val currentSpeed = _state.value.playbackSpeed
        load(
            currentMedia.copy(
                startPositionMs = currentPos,
                externalSubtitleUri = uri,
                externalSubtitleMime = mimeType,
                externalSubtitleLabel = label
            ),
            _state.value.decoderMode
        )
        setSpeed(currentSpeed)
    }

    override fun switchDecoderMode(mode: DecoderMode) {
        val currentMedia = _state.value.media ?: return
        val currentPos = exoPlayer?.currentPosition ?: _state.value.positionMs
        val currentSpeed = _state.value.playbackSpeed
        load(currentMedia.copy(startPositionMs = currentPos), mode)
        setSpeed(currentSpeed)
    }

    override fun pollPosition() {
        val p = exoPlayer ?: return
        val pos = p.currentPosition.coerceAtLeast(0L)
        val dur = p.duration.coerceAtLeast(0L)
        val cur = _state.value
        if (cur.abLoopStartMs != null && cur.abLoopEndMs != null && pos >= cur.abLoopEndMs) {
            p.seekTo(cur.abLoopStartMs)
        }
        _state.update { it.copy(positionMs = pos, durationMs = dur) }
    }

    override fun release() {
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
        runCatching { equalizer?.release() }
        equalizer = null
        exoPlayer?.removeListener(playerListener)
        exoPlayer?.release()
        exoPlayer = null
    }
}
