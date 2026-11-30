package com.example.android_echo_music.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.android_echo_music.data.db.entity.ScanFolderEntity
import kotlinx.coroutines.flow.Flow

/** 用户授权扫描文件夹的 DAO（F01/F03，SAF 落地后由 B 接入）。 */
@Dao
interface ScanFolderDao {

    @Query("SELECT * FROM scan_folder ORDER BY selectedAt DESC")
    fun observeAll(): Flow<List<ScanFolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(folder: ScanFolderEntity)

    @Query("DELETE FROM scan_folder WHERE treeUri = :treeUri")
    suspend fun delete(treeUri: String)

    @Query("UPDATE scan_folder SET lastScannedAt = :scannedAt WHERE treeUri = :treeUri")
    suspend fun updateLastScannedAt(treeUri: String, scannedAt: Long)
}