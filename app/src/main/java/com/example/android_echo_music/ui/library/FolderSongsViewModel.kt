package com.example.android_echo_music.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.android_echo_music.data.model.Playable
import com.example.android_echo_music.data.repository.MusicRepository
import com.example.android_echo_music.data.repository.PlaylistRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 文件夹歌曲页 ViewModel：只保留属于 [folderName] 的本地歌曲。
 *
 * 分组逻辑完全复用 [MusicRepository.observeFolderGroups]，页面不重复实现按路径匹配。
 */
class FolderSongsViewModel(
    private val musicRepository: MusicRepository,
    private val playlistRepository: PlaylistRepository,
    private val folderName: String
) : ViewModel() {

    val songs: StateFlow<List<Playable>> = musicRepository.observeFolderGroups()
        .map { groups -> groups[folderName].orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val collectedIds: StateFlow<Set<String>> = playlistRepository.observeFavoriteMediaIds()
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    init {
        viewModelScope.launch {
            runCatching { musicRepository.refreshLocalSongs() }
        }
    }

    fun toggleCollect(song: Playable) {
        viewModelScope.launch {
            runCatching { playlistRepository.toggleFavorite(song) }
        }
    }
}