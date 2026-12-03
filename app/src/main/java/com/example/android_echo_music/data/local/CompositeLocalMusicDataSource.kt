package com.example.android_echo_music.data.local

import com.example.android_echo_music.data.model.LocalSong

/**
 * 把多个本地数据源合并成一条曲库（[C] 维护）。
 *
 * 当前包含「SAF 授权文件夹」与「网络下载目录」两个来源；
 * 去重按 mediaId，两个来源的 ID 前缀不同，不会互相覆盖。
 */
class CompositeLocalMusicDataSource(
    private val sources: List<LocalMusicDataSource>
) : LocalMusicDataSource {

    override suspend fun scanSongs(): List<LocalSong> =
        sources.flatMap { source -> source.scanSongs() }.distinctBy { it.mediaId }
}