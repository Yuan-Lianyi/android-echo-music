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
}