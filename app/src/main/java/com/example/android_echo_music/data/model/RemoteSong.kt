package com.example.android_echo_music.data.model

/**
 * 网络歌曲（[B] 维护）。
 *
 * 元数据来自远程音乐服务 DTO，当前来源为 Jamendo，[mediaUri] 为音频 URL，
 * [mediaId] 使用 `remote:` 前缀，避免与本地文档 ID 冲突。
 */
data class RemoteSong(
    override val mediaId: String,
    override val title: String,
    override val artist: String,
    override val album: String,
    override val durationMs: Long,
    override val mediaUri: String,
    override val albumArtUri: String? = null,
    override val folder: String = "",
    /** Jamendo 官方下载地址（`audiodownload`），为空时下载退回 [mediaUri]。 */
    override val downloadUri: String? = null,
    /** Jamendo `audiodownload_allowed`；false 表示版权方不允许下载。 */
    override val downloadAllowed: Boolean = true
) : Playable {

    override val source: MusicSource = MusicSource.REMOTE

    companion object {
        const val MEDIA_ID_PREFIX = "remote:"

        /** 由服务端歌曲 ID 生成全局唯一 ID。 */
        fun mediaIdOf(serverSongId: String): String = MEDIA_ID_PREFIX + serverSongId
    }
}