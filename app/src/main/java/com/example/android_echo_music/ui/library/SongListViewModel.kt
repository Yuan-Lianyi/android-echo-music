package com.example.android_echo_music.ui.library

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.android_echo_music.data.local.FolderPermissionManager
import com.example.android_echo_music.data.repository.MusicRepository
import com.example.android_echo_music.data.repository.ScanFolderRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 本地音乐列表的 ViewModel（[C] 维护）。
 *
 * 按文件夹聚合 [MusicRepository.observeFolderGroups]：同一个文件夹扫描出的歌曲
 * 合并为一个分组，不同文件夹各自成组；文件夹内的歌曲由 [FolderSongsViewModel] 提供。
 */
class SongListViewModel(
    private val repository: MusicRepository,
    private val scanFolderRepository: ScanFolderRepository,
    private val folderPermissionManager: FolderPermissionManager
) : ViewModel() {

    val folders: StateFlow<List<LocalFolder>> = repository.observeFolderGroups()
        .map { groups -> groups.map { (name, songs) -> LocalFolder(name, songs) } }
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