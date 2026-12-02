package com.example.android_echo_music.ui.library

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.android_echo_music.data.local.FolderPermissionManager
import com.example.android_echo_music.data.model.Playable
import com.example.android_echo_music.data.repository.MusicRepository
import com.example.android_echo_music.data.repository.ScanFolderRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 本地音乐列表的 ViewModel（[C] 维护）。
 *
 * 只消费 [MusicRepository.observeLocalSongs]；文件夹授权由用户主动触发，
 * 不做自动全量扫描。空态、扫描失败都由页面兜底，这里保持失败时保留上一次结果。
 */
class SongListViewModel(
    private val repository: MusicRepository,
    private val scanFolderRepository: ScanFolderRepository,
    private val folderPermissionManager: FolderPermissionManager
) : ViewModel() {

    val songs: StateFlow<List<Playable>> = repository.observeLocalSongs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        refresh()
    }

    /** 重新扫描已授权文件夹；失败时保留上一次结果，不打断浏览。 */
    fun refresh() {
        viewModelScope.launch {
            runCatching { repository.refreshLocalSongs() }
        }
    }

    /** 用户选择文件夹后，持久化授权、保存记录并重新扫描。 */
    fun onFolderSelected(treeUri: Uri?) {
        if (treeUri == null) return
        viewModelScope.launch {
            runCatching {
                folderPermissionManager.persistReadPermission(treeUri)
                val displayName = folderPermissionManager.resolveDisplayName(treeUri)
                scanFolderRepository.addFolder(
                    treeUri = treeUri,
                    displayName = displayName,
                    selectedAt = System.currentTimeMillis()
                )
                repository.refreshLocalSongs()
            }
        }
    }
}