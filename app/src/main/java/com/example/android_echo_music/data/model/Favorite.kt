package com.example.android_echo_music.data.model

/**
 * 收藏歌曲（[C] 维护）。
 *
 * Room 的 `favorite` 表已保存完整元数据，收藏列表因此不再依赖「当前是否加载过这首歌」，
 * 网络搜索里直接收藏的歌曲也能在「我的收藏」里正常展示与播放。
 */
data class Favorite(
    override val mediaId: String,
    override val source: MusicSource,
    override val title: String,
    override val artist: String,
    override val album: String,
    override val durationMs: Long,
    override val mediaUri: String,
    override val albumArtUri: String?,
    override val folder: String,
    val createdAt: Long
) : Playable