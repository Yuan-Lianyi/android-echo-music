package com.example.android_echo_music.data.remote

import com.example.android_echo_music.data.model.RemoteSong

/**
 * 网络歌曲数据源（[B] 维护）。
 *
 * 真实实现将使用 Retrofit/OkHttp 请求自建 Java 服务，并把 DTO 映射为 [RemoteSong]；
 * 当前由 [FakeRemoteMusicDataSource] 提供演示曲库，接口形状与服务端分页保持一致。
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