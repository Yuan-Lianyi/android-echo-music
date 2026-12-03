package com.example.android_echo_music.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.android_echo_music.data.download.DownloadRepository
import com.example.android_echo_music.data.download.DownloadState
import com.example.android_echo_music.data.repository.PlaylistRepository
import com.example.android_echo_music.playback.PlaybackState
import com.example.android_echo_music.playback.PlayerController
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** 播放页 ViewModel：只做转调，播放逻辑全在 PlayerController。 */
class PlayerViewModel(
    private val controller: PlayerController,
    private val playlistRepository: PlaylistRepository,
    private val downloadRepository: DownloadRepository
) : ViewModel() {

    val state: StateFlow<PlaybackState> = controller.state

    /** 当前歌曲是否已收藏；切歌时自动切换订阅目标。 */
    @OptIn(ExperimentalCoroutinesApi::class)
    val isCollected: StateFlow<Boolean> = controller.state
        .map { it.currentPlayable?.mediaId }
        .distinctUntilChanged()
        .flatMapLatest { mediaId ->
            if (mediaId == null) flowOf(false)
            else playlistRepository.observeIsFavorite(mediaId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** 当前歌曲的下载状态（仅网络歌曲使用）。 */
    val downloadStates: StateFlow<Map<String, DownloadState>> = downloadRepository.states

    fun toggle() = controller.toggle()

    fun next() = controller.next()

    fun previous() = controller.previous()

    fun seekTo(positionMs: Long) = controller.seekTo(positionMs)

    fun cycleMode() = controller.setMode(controller.state.value.mode.next())

    /** 收藏 / 取消收藏当前歌曲。 */
    fun toggleCollect() {
        val song = controller.state.value.currentPlayable ?: return
        viewModelScope.launch {
            runCatching { playlistRepository.toggleFavorite(song) }
        }
    }

    /** 下载当前播放的网络歌曲。 */
    fun downloadCurrentSong() {
        val song = controller.state.value.currentPlayable ?: return
        downloadRepository.download(song)
    }
}