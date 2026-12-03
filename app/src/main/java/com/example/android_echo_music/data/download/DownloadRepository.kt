package com.example.android_echo_music.data.download

import com.example.android_echo_music.data.model.Playable
import kotlinx.coroutines.flow.StateFlow

/** 网络歌曲的下载状态，UI 用它决定按钮图标与可点击性。 */
sealed interface DownloadState {
    data class Downloading(val progress: Int) : DownloadState
    data object Downloaded : DownloadState
    data class Failed(val message: String?) : DownloadState
}

/** 下载能力契约（[C] 维护）；UI 只依赖本接口，不关心文件落在哪。 */
interface DownloadRepository {

    /** 以网络歌曲的 mediaId 为 key 的下载状态。 */
    val states: StateFlow<Map<String, DownloadState>>

    /** 下载一首网络歌曲；本地歌曲直接忽略。 */
    fun download(song: Playable)
}