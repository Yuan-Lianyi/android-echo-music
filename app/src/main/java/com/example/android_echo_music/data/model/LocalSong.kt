package com.example.android_echo_music.data.model

/**
 * 本地歌曲。
 *
 * @param mediaId 稳定播放 ID，格式为 local:<documentId>
 * @param mediaUri SAF 授权的 content URI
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
}
