package com.example.android_echo_music.data.repository

import android.net.Uri
import com.example.android_echo_music.data.model.ScanFolder
import kotlinx.coroutines.flow.Flow

/**
 * 授权文件夹数据契约。
 *
 * 只负责文件夹授权记录的持久化，不负责音频扫描和播放。
 */
interface ScanFolderRepository {

    /** 观察全部授权文件夹，按授权时间倒序。 */
    fun observeFolders(): Flow<List<ScanFolder>>

    /** 新增或更新授权文件夹。 */
    suspend fun addFolder(treeUri: Uri, displayName: String, selectedAt: Long)

    /** 删除授权文件夹记录。 */
    suspend fun removeFolder(treeUri: String)

    /** 更新最近扫描时间。 */
    suspend fun markScanned(treeUri: String, scannedAt: Long)
}
