package com.example.android_echo_music.data.model

/**
 * 可播放内容的公共契约。
 *
 * 本地歌曲和网络歌曲都实现该接口，使播放队列、播放页、歌单、收藏和历史
 * 可以使用统一的数据类型。
 */
interface Playable {

    /** 全局唯一播放 ID；本地歌曲使用 local: 前缀，网络歌曲使用 remote: 前缀。 */
    val mediaId: String

    /** 歌曲来源。 */
    val source: MusicSource

    /** 歌曲标题。 */
    val title: String

    /** 艺术家。 */
    val artist: String

    /** 专辑名称。 */
    val album: String

    /** 歌曲时长，单位毫秒。 */
    val durationMs: Long

    /** 可播放地址：本地 SAF content URI 或网络音频 URL。 */
    val mediaUri: String

    /** 专辑封面地址，可为空。 */
    val albumArtUri: String?

    /** 所属文件夹或来源分组。 */
    val folder: String
}
