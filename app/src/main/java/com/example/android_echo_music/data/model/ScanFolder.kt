package com.example.android_echo_music.data.model

/**
 * 用户授权扫描的文件夹。
 *
 * @param treeUri SAF tree URI
 * @param displayName 文件夹显示名
 * @param selectedAt 授权时间，毫秒时间戳
 * @param lastScannedAt 最近扫描时间，毫秒时间戳；未扫描过为 null
 */
data class ScanFolder(
    val treeUri: String,
    val displayName: String,
    val selectedAt: Long,
    val lastScannedAt: Long? = null
)
