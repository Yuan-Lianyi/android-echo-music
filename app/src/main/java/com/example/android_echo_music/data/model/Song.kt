package com.example.android_echo_music.data.model

/**
 * 旧版歌曲模型，作为迁移到 [Playable] 的过渡类型。
 *
 * 保留现有 Long ID 和 uri 字段，避免一次性破坏播放层与 UI；后续本地和远程
 * 数据会分别迁移到 [LocalSong]、[RemoteSong]。
 */
data class Song(
    val id: Long,
    override val title: String,
    override val artist: String,
    override val album: String,
    override val durationMs: Long,
    val uri: String,
    override val albumArtUri: String? = null,
    override val folder: String = ""
) : Playable {

    override val mediaId: String = "local:$id"

    override val source: MusicSource = MusicSource.LOCAL

    override val mediaUri: String
        get() = uri
}
