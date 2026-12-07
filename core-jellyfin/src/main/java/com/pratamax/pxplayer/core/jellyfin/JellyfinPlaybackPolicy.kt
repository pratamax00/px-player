package com.pratamax.pxplayer.core.jellyfin

import com.pratamax.pxplayer.core.storage.JellyfinStreamMode

object JellyfinPlaybackPolicy {
    fun modeBadge(mode: JellyfinStreamMode, bitrateMbps: Int): String = when (mode) {
        JellyfinStreamMode.DIRECT_PLAY -> "DIRECT PLAY"
        JellyfinStreamMode.SMART_AUTO -> "AUTO"
        JellyfinStreamMode.TRANSCODE -> "TRANSCODE ${bitrateMbps}M"
    }
}
