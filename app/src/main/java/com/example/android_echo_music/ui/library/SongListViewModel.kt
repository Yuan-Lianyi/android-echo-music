package com.example.android_echo_music.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.android_echo_music.data.model.Playable
import com.example.android_echo_music.data.repository.MusicRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 本地音乐列表的 ViewModel（[C] 维护）。
 *
 * 只消费 [MusicRepository.observeLocalSongs]，与首页的网络歌单完全分离；
 * 首次进入触发一次本地扫描（SAF 落地后由 B 的实现负责授权与扫描）。
 */
class SongListViewModel(
    private val repository: MusicRepository
) : ViewModel() {

    val songs: StateFlow<List<Playable>> = repository.observeLocalSongs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        refresh()
    }

    /** 重新扫描本地文件夹；失败时保留上一次结果，不打断浏览。 */
    fun refresh() {
        viewModelScope.launch {
            runCatching { repository.refreshLocalSongs() }
        }
    }
}