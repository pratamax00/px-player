package com.pratamax.pxplayer.core.jellyfin

import com.pratamax.pxplayer.core.storage.JellyfinPolicyMode

data class TranscodePreset(
    val label: String,
    val maxBitrateBps: Int,
    val maxHeight: Int
)

data class JellyfinPlaybackDecision(
    val policyMode: JellyfinPolicyMode,
    val enableDirectPlay: Boolean,
    val enableDirectStream: Boolean,
    val enableTranscoding: Boolean,
    val maxBitrateBps: Int?,
    val badgeLabel: String
)

object JellyfinPlaybackPolicy {
    val presets: List<TranscodePreset> = listOf(
        TranscodePreset("Asli (Direct)", 120_000_000, 2160),
        TranscodePreset("1080p · 8 Mbps", 8_000_000, 1080),
        TranscodePreset("720p · 4 Mbps", 4_000_000, 720),
        TranscodePreset("480p · 1.5 Mbps", 1_500_000, 480)
    )

    fun resolve(policyMode: JellyfinPolicyMode, maxBitrateMbps: Int): JellyfinPlaybackDecision {
        return when (policyMode) {
            JellyfinPolicyMode.DIRECT_PLAY_ONLY -> JellyfinPlaybackDecision(
                policyMode = policyMode,
                enableDirectPlay = true,
                enableDirectStream = false,
                enableTranscoding = false,
                maxBitrateBps = null,
                badgeLabel = "DIRECT"
            )
            JellyfinPolicyMode.SMART_AUTO -> JellyfinPlaybackDecision(
                policyMode = policyMode,
                enableDirectPlay = true,
                enableDirectStream = true,
                enableTranscoding = true,
                maxBitrateBps = maxBitrateMbps * 1_000_000,
                badgeLabel = "AUTO"
            )
            JellyfinPolicyMode.FORCE_TRANSCODE -> JellyfinPlaybackDecision(
                policyMode = policyMode,
                enableDirectPlay = false,
                enableDirectStream = false,
                enableTranscoding = true,
                maxBitrateBps = maxBitrateMbps * 1_000_000,
                badgeLabel = "TRANSCODE ${maxBitrateMbps}M"
            )
        }
    }
}
