package com.example.android_echo_music.data.local

import com.example.android_echo_music.data.model.LocalSong

/**
 * 本地歌曲数据源（[B] 维护）。
 *
 * 真实实现将使用 SAF tree URI + `DocumentsContract` 递归扫描 + `MediaMetadataRetriever`
 * 读取元数据；为不影响 W1/W2 的联调，当前由 [FakeLocalMusicDataSource] 提供演示数据。
 */
interface LocalMusicDataSource {

    /** 扫描用户授权文件夹中的音频，按标题排序返回。 */
    suspend fun scanSongs(): List<LocalSong>
}