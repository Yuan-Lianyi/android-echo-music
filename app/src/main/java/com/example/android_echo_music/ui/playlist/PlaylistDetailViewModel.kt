package com.example.android_echo_music.ui.playlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.android_echo_music.data.model.Playable
import com.example.android_echo_music.data.model.Playlist
import com.example.android_echo_music.data.repository.MusicRepository
import com.example.android_echo_music.data.repository.PlaylistRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 歌单详情 ViewModel（[C] 维护）。
 *
 * Room 只返回有序 mediaId，这里与 [MusicRepository] 的本地 / 网络歌曲合并成可渲染的
 * [Playable]，已被删除的文件或当前不可用的网络歌曲会被自动过滤掉。
 */
class PlaylistDetailViewModel(
    private val playlistRepository: PlaylistRepository,
    private val musicRepository: MusicRepository,
    private val playlistId: Long
) : ViewModel() {

    val playlist: StateFlow<Playlist?> = playlistRepository.observePlaylist(playlistId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val songs: StateFlow<List<Playable>> = combine(
        playlistRepository.observePlaylistSongIds(playlistId),
        musicRepository.observeLocalSongs(),
        musicRepository.observeRemoteSongs()
    ) { mediaIds, localSongs, remoteSongs ->
        val playableByMediaId = (localSongs + remoteSongs).associateBy { it.mediaId }
        mediaIds.mapNotNull { mediaId -> playableByMediaId[mediaId] }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 列表行上的收藏黄星状态。 */
    val collectedIds: StateFlow<Set<String>> = playlistRepository.observeFavoriteMediaIds()
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        // 歌单可能同时包含本地与网络歌曲，进入详情页时确保两类数据都已加载
        viewModelScope.launch {
            runCatching { musicRepository.refreshLocalSongs() }
            runCatching {
                musicRepository.refreshRemoteSongs(page = 0, size = MusicRepository.DEFAULT_PAGE_SIZE)
            }
        }
    }

    fun renamePlaylist(name: String) = runOperation {
        playlistRepository.renamePlaylist(playlistId, name)
    }

    fun removeSong(mediaId: String) = runOperation {
        playlistRepository.removeSongFromPlaylist(playlistId, mediaId)
    }

    fun toggleCollect(song: Playable) = runOperation {
        playlistRepository.toggleFavorite(song)
    }

    /** 删除成功后回调，由 Fragment 关闭详情页。 */
    fun deletePlaylist(onDeleted: () -> Unit) {
        viewModelScope.launch {
            runCatching { playlistRepository.deletePlaylist(playlistId) }
                .onSuccess { onDeleted() }
                .onFailure { _errorMessage.value = it.message.orEmpty() }
        }
    }

    fun consumeError() {
        _errorMessage.value = null
    }

    private fun runOperation(block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }
                .onFailure { _errorMessage.value = it.message.orEmpty() }
        }
    }
}