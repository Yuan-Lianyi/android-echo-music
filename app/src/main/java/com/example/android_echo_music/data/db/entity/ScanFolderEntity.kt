package com.example.android_echo_music.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 用户通过 SAF 授权的扫描文件夹（ADR 0001 §3）。
 *
 * App 只保存 tree URI 与授权时间，不复制、不迁移音频文件。
 */
@Entity(tableName = "scan_folder")
data class ScanFolderEntity(
    @PrimaryKey val treeUri: String,
    val displayName: String,
    /** 授权时间，毫秒时间戳。 */
    val selectedAt: Long,
    /** 最近扫描时间，毫秒时间戳；尚未扫描过为 null。 */
    val lastScannedAt: Long? = null
)