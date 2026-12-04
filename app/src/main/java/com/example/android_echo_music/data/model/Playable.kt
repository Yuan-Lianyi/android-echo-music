package com.example.android_echo_music.data.model

/**
 * 歌曲来源（[B] 维护，全组共享契约）。
 *
 * 播放层、Room 和 UI 都通过 [Playable.source] 区分本地歌曲与网络歌曲，
 * 不再用负数 ID 之类的约定隐式表达来源。
 */
enum class MusicSource {
    LOCAL,
    REMOTE
}

/**
 * 统一的播放契约（[B] 维护，A/C 共同评审）。
 *
 * 本地歌（SAF 文档）和网络歌（服务端曲库）都实现本接口，
 * 因此播放队列、歌单、收藏、播放历史与搜索可以共用一套逻辑。
 *
 * ID 规则见 ADR 0001：
 * - 本地：`local:<documentId>`
 * - 网络：`remote:<serverSongId>`
 *
 * Media3 的 `MediaItem.mediaId` 直接使用 [mediaId]，播放层不做任何类型转换。
 */
interface Playable {
    /** 全局唯一的媒体 ID（含来源前缀）。 */
    val mediaId: String

    /** 歌曲来源。 */
    val source: MusicSource

    val title: String
    val artist: String
    val album: String

    /** 时长（毫秒）；网络歌曲未知时可为 0。 */
    val durationMs: Long

    /** 可播放地址：本地为 SAF content URI，网络为音频 URL。 */
    val mediaUri: String

    /** 封面地址，可为空。 */
    val albumArtUri: String?

    /** 所在文件夹 / 分类，列表分组和展示用；网络歌曲可为空串。 */
    val folder: String

    /**
     * 官方下载地址；为空表示没有可用的官方链接。
     *
     * 目前只有网络歌曲（Jamendo `audiodownload`）会提供；
     * 本地歌与旧版收藏回退对象默认无此地址，下载时退回 [mediaUri]。
     */
    val downloadUri: String? get() = null

    /** 服务端是否允许下载；明确禁止时 UI 不展示下载入口。 */
    val downloadAllowed: Boolean get() = true
}