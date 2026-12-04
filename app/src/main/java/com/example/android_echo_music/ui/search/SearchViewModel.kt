package com.example.android_echo_music.ui.search

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.android_echo_music.data.model.Playable
import com.example.android_echo_music.data.repository.MusicRepository
import com.example.android_echo_music.data.repository.PlaylistRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 搜索范围：首页搜索条搜网络曲库，本地音乐页搜索条搜本地歌曲。 */
enum class SearchScope {
    LOCAL,
    REMOTE
}

/** 搜索页的界面状态；网络搜索多出加载与失败两态。 */
sealed interface SearchUiState {
    data object Idle : SearchUiState
    data class Loading(val keyword: String) : SearchUiState
    data class Content(val songs: List<Playable>) : SearchUiState
    data class Empty(val keyword: String) : SearchUiState
    data class Error(val keyword: String) : SearchUiState
}

/**
 * 搜索页 ViewModel：输入防抖 250ms 后按 [scope] 查询本地或网络歌曲。
 *
 * 本地搜索直接过滤内存中的扫描结果；网络搜索走 [MusicRepository.searchRemote]，
 * 会显式发射加载 / 失败状态，失败后可通过 [retry] 重试。
 */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(
    private val musicRepository: MusicRepository,
    private val playlistRepository: PlaylistRepository,
    private val scope: SearchScope
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val retrySignal = MutableStateFlow(0)

    val state: StateFlow<SearchUiState> = combine(query, retrySignal) { keyword, _ -> keyword }
        .debounce(DEBOUNCE_MS)
        .flatMapLatest(::search)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState.Idle)

    /** 搜索结果行上的收藏黄星状态。 */
    val collectedIds: StateFlow<Set<String>> = playlistRepository.observeFavoriteMediaIds()
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    init {
        // 本地搜索依赖扫描缓存；直接进入搜索页时先补一次扫描
        if (scope == SearchScope.LOCAL) {
            viewModelScope.launch {
                runCatching { musicRepository.refreshLocalSongs() }
            }
        }
    }

    fun onQueryChanged(text: String) {
        query.value = text
    }

    fun retry() {
        retrySignal.update { it + 1 }
    }

    fun toggleCollect(song: Playable) {
        viewModelScope.launch {
            runCatching { playlistRepository.toggleFavorite(song) }
        }
    }

    private fun search(rawKeyword: String): Flow<SearchUiState> {
        val keyword = rawKeyword.trim()
        if (keyword.isEmpty()) return flowOf(SearchUiState.Idle)

        return when (scope) {
            SearchScope.LOCAL -> musicRepository.searchLocal(keyword)
                .map { songs -> toResult(keyword, songs) }

            SearchScope.REMOTE -> flow {
                emit(SearchUiState.Loading(keyword))
                val result = runCatching { musicRepository.searchRemote(keyword).first() }
                    .onFailure { error ->
                        // 输入变化会取消上一次搜索，取消异常必须继续向上抛，不能当成搜索失败
                        if (error is CancellationException) throw error
                        Log.w(TAG, "网络搜索失败：keyword=$keyword", error)
                    }
                emit(
                    result.fold(
                        onSuccess = { songs -> toResult(keyword, songs) },
                        onFailure = { SearchUiState.Error(keyword) }
                    )
                )
            }
        }
    }

    private fun toResult(keyword: String, songs: List<Playable>): SearchUiState =
        if (songs.isEmpty()) SearchUiState.Empty(keyword) else SearchUiState.Content(songs)

    private companion object {
        const val TAG = "SearchViewModel"
        const val DEBOUNCE_MS = 250L
    }
}