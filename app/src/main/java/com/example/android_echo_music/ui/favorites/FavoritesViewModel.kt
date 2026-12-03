package com.example.android_echo_music.ui.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.android_echo_music.data.model.Favorite
import com.example.android_echo_music.data.model.Playable
import com.example.android_echo_music.data.repository.MusicRepository
import com.example.android_echo_music.data.repository.PlaylistRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 「我的收藏」ViewModel（[C] 维护）。
 *
 * 收藏表已经保存完整歌曲元数据（v3），所以搜索结果里直接收藏的网络歌曲也能显示；
 * 旧版本（v2）收藏只有 mediaId，这里用本地 / 网络缓存回填标题与播放地址。
 */
class FavoritesViewModel(
    private val musicRepository: MusicRepository,
    private val playlistRepository: PlaylistRepository
) : ViewModel() {

    val songs: StateFlow<List<Playable>> = combine(
        playlistRepository.observeFavoriteSongs(),
        musicRepository.observeLocalSongs(),
        musicRepository.observeRemoteSongs()
    ) { favorites, localSongs, remoteSongs ->
        val playableByMediaId = (localSongs + remoteSongs).associateBy { it.mediaId }
        favorites.map { favorite ->
            if (favorite.title.isNotBlank()) {
                favorite
            } else {
                playableByMediaId[favorite.mediaId]
                    ?: (favorite as? Favorite)?.copy(title = "未知歌曲")
                    ?: favorite
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val collectedIds: StateFlow<Set<String>> = playlistRepository.observeFavoriteMediaIds()
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    init {
        // 旧收藏需要缓存回填；同时保证刚下载的本地歌曲能被解析
        viewModelScope.launch {
            runCatching { musicRepository.refreshLocalSongs() }
            runCatching {
                musicRepository.refreshRemoteSongs(
                    page = 0,
                    size = MusicRepository.DEFAULT_PAGE_SIZE
                )
            }
        }
    }

    fun toggleCollect(song: Playable) {
        viewModelScope.launch {
            runCatching { playlistRepository.toggleFavorite(song) }
        }
    }
}