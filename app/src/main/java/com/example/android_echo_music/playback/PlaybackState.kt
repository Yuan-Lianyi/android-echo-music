package com.example.android_echo_music.playback

import com.example.android_echo_music.data.model.Playable

/**
 * 播放状态（[A] 维护，UI 直接渲染）。
 *
 * 不可变 data class，每次变化整体替换，避免 UI 读到半更新的字段。
 * 当前播放项统一用 [Playable]，本地与网络歌曲共用同一套播放页逻辑。
 */
data class PlaybackState(
    val currentPlayable: Playable? = null,
    val queueIndex: Int = -1,
    val queueSize: Int = 0,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val mode: PlayMode = PlayMode.SEQUENTIAL
)