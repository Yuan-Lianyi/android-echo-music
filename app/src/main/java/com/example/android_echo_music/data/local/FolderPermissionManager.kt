package com.example.android_echo_music.data.local

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract

/**
 * 封装 SAF 文件夹授权和显示名解析。
 */
class FolderPermissionManager(
    private val context: Context
) {

    /**
     * 持久化用户授予的只读权限。
     *
     * 不申请写权限，App 不会修改或删除用户的音频文件。
     */
    fun persistReadPermission(treeUri: Uri) {
        context.contentResolver.takePersistableUriPermission(
            treeUri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
    }

    /**
     * 获取文件夹显示名；查询失败时从 documentId 中推断。
     */
    fun resolveDisplayName(treeUri: Uri): String {
        val documentId = DocumentsContract.getTreeDocumentId(treeUri)
        val documentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)
        val projection = arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME)

        context.contentResolver.query(documentUri, projection, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val name = cursor.getString(
                    cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                )
                if (!name.isNullOrBlank()) return name
            }
        }

        return documentId.substringAfterLast('/')
            .substringAfterLast(':')
            .ifBlank { documentId }
    }
}
