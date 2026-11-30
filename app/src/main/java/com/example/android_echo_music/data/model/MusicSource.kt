package com.example.android_echo_music.data.model

/**
 * 歌曲来源。
 *
 * - [LOCAL]：用户授权文件夹中的本地音频。
 * - [REMOTE]：网络服务提供的音频。
 */
enum class MusicSource {
    LOCAL,
    REMOTE
}
