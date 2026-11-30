package com.example.android_echo_music.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.android_echo_music.data.model.Playable
import com.example.android_echo_music.data.repository.MusicRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 搜索页 ViewModel：输入防抖 250ms 后查询本地歌曲。
 *
 * 按 ADR 的数据边界，搜索先只覆盖本地歌单；网络搜索后续再与 [MusicRepository] 合并。
 */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(
    private val repository: MusicRepository
) : ViewModel() {

    private val query = MutableStateFlow("")

    val results: StateFlow<List<Playable>> = query
        .debounce(DEBOUNCE_MS)
        .flatMapLatest { keyword -> repository.searchLocal(keyword) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        // 直接进入搜索页时也保证本地歌曲已加载
        viewModelScope.launch {
            runCatching { repository.refreshLocalSongs() }
        }
    }

    fun onQueryChanged(text: String) {
        query.value = text
    }

    private companion object {
        const val DEBOUNCE_MS = 250L
    }
}