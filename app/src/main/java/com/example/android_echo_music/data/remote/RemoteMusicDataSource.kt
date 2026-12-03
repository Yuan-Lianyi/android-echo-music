package com.example.android_echo_music.data.remote

import com.example.android_echo_music.data.model.RemoteSong

/**
 * 网络歌曲数据源（[B] 维护）。
 *
 * 当前由 [JamendoRemoteMusicDataSource] 请求 Jamendo Tracks，并把 DTO 映射为 [RemoteSong]。
 */
interface RemoteMusicDataSource {

    /**
     * 拉取一页歌曲。
     *
     * @param page 从 0 开始。
     * @param size 每页条数。
     */
    suspend fun fetchPage(page: Int, size: Int): List<RemoteSong>

    /**
     * 按关键词搜索歌曲（歌名 / 艺术家 / 专辑模糊匹配）。
     *
     * @param keyword 非空关键词；空白时调用方应直接得到空结果。
     * @param page 从 0 开始。
     * @param size 每页条数。
     */
    suspend fun searchSongs(
        keyword: String,
        page: Int,
        size: Int
    ): List<RemoteSong>
}