package com.example.android_echo_music.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.android_echo_music.data.model.Playable
import com.example.android_echo_music.data.repository.MusicRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** 首页网络曲库的界面状态。 */
sealed interface HomeUiState {
    data object Loading : HomeUiState
    data object Empty : HomeUiState
    data class Content(val songs: List<Playable>) : HomeUiState
    data object Error : HomeUiState
}

/**
 * 首页网络歌单 ViewModel（[C] 维护）。
 *
 * 只消费 [MusicRepository.observeRemoteSongs]，与本地媒体库完全分离：
 * 网络加载失败时展示错误态，不影响底部导航里的本地歌曲。
 */
class HomeViewModel(
    private val repository: MusicRepository
) : ViewModel() {

    private val loading = MutableStateFlow(true)
    private val failed = MutableStateFlow(false)

    private var loadJob: Job? = null

    val state: StateFlow<HomeUiState> = combine(
        repository.observeRemoteSongs(),
        loading,
        failed
    ) { songs, isLoading, hasError ->
        when {
            hasError -> HomeUiState.Error
            isLoading && songs.isEmpty() -> HomeUiState.Loading
            songs.isEmpty() -> HomeUiState.Empty
            else -> HomeUiState.Content(songs)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState.Loading)

    init {
        refresh()
    }

    /** 重新拉取网络曲库首屏；已有内容时保留列表，避免刷新闪空。 */
    fun refresh() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            loading.value = true
            failed.value = false
            runCatching {
                repository.refreshRemoteSongs(page = 0, size = PAGE_SIZE)
            }.onFailure {
                failed.value = true
            }
            loading.value = false
        }
    }

    private companion object {
        const val PAGE_SIZE = 20
    }
}