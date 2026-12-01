package com.example.android_echo_music.data.repository

import android.net.Uri
import com.example.android_echo_music.data.db.dao.ScanFolderDao
import com.example.android_echo_music.data.db.entity.ScanFolderEntity
import com.example.android_echo_music.data.model.ScanFolder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * [ScanFolderRepository] 的 Room 实现。
 */
class ScanFolderRepositoryImpl(
    private val scanFolderDao: ScanFolderDao
) : ScanFolderRepository {

    override fun observeFolders(): Flow<List<ScanFolder>> =
        scanFolderDao.observeAll().map { entities ->
            entities.map { it.toDomain() }
        }

    override suspend fun addFolder(treeUri: Uri, displayName: String, selectedAt: Long) {
        scanFolderDao.upsert(
            ScanFolderEntity(
                treeUri = treeUri.toString(),
                displayName = displayName,
                selectedAt = selectedAt,
                lastScannedAt = null
            )
        )
    }

    override suspend fun removeFolder(treeUri: String) {
        scanFolderDao.delete(treeUri)
    }

    override suspend fun markScanned(treeUri: String, scannedAt: Long) {
        scanFolderDao.updateLastScannedAt(treeUri, scannedAt)
    }

    private fun ScanFolderEntity.toDomain(): ScanFolder = ScanFolder(
        treeUri = treeUri,
        displayName = displayName,
        selectedAt = selectedAt,
        lastScannedAt = lastScannedAt
    )
}
