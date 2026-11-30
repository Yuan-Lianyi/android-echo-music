package com.example.android_echo_music.data.repository

import com.example.android_echo_music.data.model.Playable
import kotlinx.coroutines.flow.Flow

/**
 * 媒体库数据契约（[B] 维护）。
 *
 * 本地与网络是两个独立的数据来源，接口上显式拆开，UI 不得依赖具体实现：
 * - 本地歌曲来自用户授权的 SAF 文件夹，见 [com.example.android_echo_music.data.local.LocalMusicDataSource]；
 * - 网络歌曲来自自建音乐服务，见 [com.example.android_echo_music.data.remote.RemoteMusicDataSource]。
 *
 * 约定：UI 只拿 [Playable] 列表，不接触 Cursor、Uri 权限细节或网络 DTO。
 */
interface MusicRepository {

    /** 观察本地歌曲；扫描结果变化时自动推送新列表。 */
    fun observeLocalSongs(): Flow<List<Playable>>

    /** 观察网络歌曲；首页加载/翻页后自动推送新列表。 */
    fun observeRemoteSongs(): Flow<List<Playable>>

    /** 触发一次本地文件夹扫描，返回本次扫描到的歌曲数。 */
    suspend fun refreshLocalSongs(): Int

    /**
     * 拉取一页网络歌曲。
     *
     * @param page 从 0 开始；0 表示首屏或刷新（覆盖列表），其余为追加。
     * @return 本页歌曲，供 ViewModel 判断是否还有下一页。
     */
    suspend fun refreshRemoteSongs(
        page: Int = 0,
        size: Int = DEFAULT_PAGE_SIZE
    ): List<Playable>

    /** 按歌名 / 艺术家 / 专辑模糊搜索本地歌曲。 */
    fun searchLocal(keyword: String): Flow<List<Playable>>

    companion object {
        const val DEFAULT_PAGE_SIZE = 20
    }
}