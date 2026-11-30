package com.example.android_echo_music.data.model

/**
 * 网络歌曲。
 *
 * @param mediaId 稳定播放 ID，格式为 remote:<serverSongId>
 * @param mediaUri 网络音频 URL
 */
data class RemoteSong(
    override val mediaId: String,
    override val title: String,
    override val artist: String,
    override val album: String,
    override val durationMs: Long,
    override val mediaUri: String,
    override val albumArtUri: String? = null,
    override val folder: String = "网络音乐"
) : Playable {

    override val source: MusicSource = MusicSource.REMOTE
}
