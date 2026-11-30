package com.example.android_echo_music.data.repository

import com.example.android_echo_music.data.model.Song
import kotlinx.coroutines.flow.Flow

/**
 * 媒体库数据契约（[B] 维护）。
 *
 * 当前仍为过渡接口，后续会扩展为本地 SAF 与远程网络歌曲的统一数据契约。
 */
interface MusicRepository {

    /** 观察全部歌曲；数据变化时自动推送新列表。 */
    fun observeSongs(): Flow<List<Song>>

    /** 触发一次媒体库刷新，返回本次加载到的歌曲数。 */
    suspend fun refresh(): Int

    /** 按歌名 / 艺术家 / 专辑模糊搜索。 */
    fun search(keyword: String): Flow<List<Song>>
}