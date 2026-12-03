package com.example.android_echo_music.data.repository

import com.example.android_echo_music.data.model.MusicSource
import com.example.android_echo_music.data.model.PlayHistory
import com.example.android_echo_music.data.model.Playable
import com.example.android_echo_music.data.model.Playlist
import kotlinx.coroutines.flow.Flow

/**
 * 歌单、收藏与播放历史的数据契约（[B] 维护）。
 *
 * 这里只暴露领域模型和 `mediaId + source`，不向 UI 暴露 Room Entity / DAO。
 * 歌曲详情由 [MusicRepository] 从本地 / 网络数据源按 mediaId 组装。
 */
interface PlaylistRepository {

    fun observePlaylists(): Flow<List<Playlist>>

    fun observePlaylist(playlistId: Long): Flow<Playlist?>

    suspend fun createPlaylist(
        name: String,
        now: Long = System.currentTimeMillis()
    ): Long

    suspend fun renamePlaylist(playlistId: Long, name: String)

    suspend fun deletePlaylist(playlistId: Long)

    /** 歌单内的歌曲 mediaId，按歌单内顺序返回。 */
    fun observePlaylistSongIds(playlistId: Long): Flow<List<String>>

    suspend fun addSongToPlaylist(playlistId: Long, mediaId: String, source: MusicSource)

    suspend fun removeSongFromPlaylist(playlistId: Long, mediaId: String)

    fun observeFavoriteMediaIds(): Flow<List<String>>

    /** 收藏歌曲（含元数据），按收藏时间倒序；收藏列表页直接渲染。 */
    fun observeFavoriteSongs(): Flow<List<Playable>>

    fun observeIsFavorite(mediaId: String): Flow<Boolean>

    suspend fun setFavorite(
        song: Playable,
        favorite: Boolean,
        now: Long = System.currentTimeMillis()
    )

    /** 收藏 / 取消收藏；写入时保存完整元数据，搜索结果也能直接展示。 */
    suspend fun toggleFavorite(song: Playable)

    fun observePlayHistory(): Flow<List<PlayHistory>>

    suspend fun recordPlay(
        mediaId: String,
        source: MusicSource,
        playedAt: Long = System.currentTimeMillis()
    )

    suspend fun clearPlayHistory()
}