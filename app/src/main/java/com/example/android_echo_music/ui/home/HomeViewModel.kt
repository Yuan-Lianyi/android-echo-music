package com.example.android_echo_music.ui.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.android_echo_music.data.model.Playable
import com.example.android_echo_music.data.repository.MusicRepository
import com.example.android_echo_music.data.repository.PlaylistRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 首页网络曲库的界面状态。 */
sealed interface HomeUiState {
    data object Loading : HomeUiState
    data object Empty : HomeUiState
    data class Content(
        val songs: List<Playable>,
        val hasMore: Boolean,
        val isLoadingMore: Boolean,
        val loadMoreFailed: Boolean
    ) : HomeUiState

    data object Error : HomeUiState
}

/**
 * 首页网络歌单 ViewModel（[C] 维护）。
 *
 * 分页策略：
 * - `page = 0` 是首屏 / 刷新，Repository 会覆盖列表；
 * - `page + 1` 是滚动加载，Repository 会追加；
 * - 返回条数小于页大小即视为没有更多，避免服务端额外提供 hasNext 字段。
 *
 * 首屏失败展示整页错误 + 重试；加载更多失败只显示底部重试，已加载的列表保留。
 */
class HomeViewModel(
    private val repository: MusicRepository,
    private val playlistRepository: PlaylistRepository
) : ViewModel() {

    private data class PagingState(
        val loading: Boolean = true,
        val failed: Boolean = false,
        val loadingMore: Boolean = false,
        val hasMore: Boolean = true,
        val loadMoreFailed: Boolean = false
    )

    private val paging = MutableStateFlow(PagingState())
    private var nextPage = 1
    private var refreshJob: Job? = null
    private var loadMoreJob: Job? = null

    val state: StateFlow<HomeUiState> = combine(
        repository.observeRemoteSongs(),
        paging
    ) { songs, pagingState ->
        when {
            pagingState.failed -> HomeUiState.Error
            pagingState.loading && songs.isEmpty() -> HomeUiState.Loading
            songs.isEmpty() && !pagingState.loadingMore -> HomeUiState.Empty
            else -> HomeUiState.Content(
                songs = songs,
                hasMore = pagingState.hasMore,
                isLoadingMore = pagingState.loadingMore,
                loadMoreFailed = pagingState.loadMoreFailed
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState.Loading)

    /** 列表行上的收藏黄星状态。 */
    val collectedIds: StateFlow<Set<String>> = playlistRepository.observeFavoriteMediaIds()
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    init {
        refresh()
    }

    fun toggleCollect(song: Playable) {
        viewModelScope.launch {
            runCatching { playlistRepository.toggleFavorite(song) }
        }
    }

    /** 重新拉取首屏；同时取消正在进行的翻页请求，避免旧页追加到新列表。 */
    fun refresh() {
        if (refreshJob?.isActive == true) return
        loadMoreJob?.cancel()
        loadMoreJob = null
        refreshJob = viewModelScope.launch {
            paging.update {
                it.copy(
                    loading = true,
                    failed = false,
                    loadingMore = false,
                    loadMoreFailed = false
                )
            }
            nextPage = 1
            try {
                val firstPage = repository.refreshRemoteSongs(page = 0, size = PAGE_SIZE)
                paging.update {
                    it.copy(loading = false, hasMore = firstPage.size >= PAGE_SIZE)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "首屏加载失败（page=0, size=$PAGE_SIZE）", e)
                paging.update { it.copy(loading = false, failed = true) }
            }
        }
    }

    /** 滚动到底时加载下一页；请求去重，失败后由底部「点击重试」再次触发。 */
    fun loadMore() {
        val snapshot = paging.value
        if (snapshot.loading || snapshot.loadingMore || !snapshot.hasMore || snapshot.failed) return
        if (loadMoreJob?.isActive == true) return

        loadMoreJob = viewModelScope.launch {
            paging.update { it.copy(loadingMore = true, loadMoreFailed = false) }
            val page = nextPage
            try {
                val fetched = repository.refreshRemoteSongs(page = page, size = PAGE_SIZE)
                nextPage = page + 1
                paging.update {
                    it.copy(loadingMore = false, hasMore = fetched.size >= PAGE_SIZE)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "加载更多失败（page=$page, size=$PAGE_SIZE）", e)
                paging.update { it.copy(loadingMore = false, loadMoreFailed = true) }
            }
        }
    }

    fun retryLoadMore() {
        if (!paging.value.loadMoreFailed) return
        paging.update { it.copy(loadMoreFailed = false) }
        loadMore()
    }

    private companion object {
        const val TAG = "HomeViewModel"
        const val PAGE_SIZE = MusicRepository.DEFAULT_PAGE_SIZE
    }
}