package com.example.android_echo_music.data.model

/**
 * 本地歌曲（[B] 维护）。
 *
 * 音频来自用户通过 SAF 主动授权的文件夹，[mediaUri] 为 `content://` 文档 URI，
 * [mediaId] 使用 `local:` 前缀，避免与网络歌曲的字符串 ID 冲突。
 */
data class LocalSong(
    override val mediaId: String,
    override val title: String,
    override val artist: String,
    override val album: String,
    override val durationMs: Long,
    override val mediaUri: String,
    override val albumArtUri: String? = null,
    override val folder: String = ""
) : Playable {

    override val source: MusicSource = MusicSource.LOCAL

    companion object {
        const val MEDIA_ID_PREFIX = "local:"

        /** 由 SAF documentId 生成全局唯一 ID。 */
        fun mediaIdOf(documentId: String): String = MEDIA_ID_PREFIX + documentId
    }
}