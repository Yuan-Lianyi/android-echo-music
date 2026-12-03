package com.example.android_echo_music.data.local

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import com.example.android_echo_music.data.model.LocalSong
import com.example.android_echo_music.data.repository.ScanFolderRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * 基于 SAF 的本地音乐数据源。
 *
 * 只扫描用户已授权并持久化在 Room 中的文件夹，不读取整个设备音频库。
 */
class SafLocalMusicDataSource(
    context: Context,
    private val scanFolderRepository: ScanFolderRepository,
    private val audioFileFilter: AudioFileFilter = AudioFileFilter()
) : LocalMusicDataSource {

    private val appContext = context.applicationContext
    private val contentResolver get() = appContext.contentResolver

    override suspend fun scanSongs(): List<LocalSong> = withContext(Dispatchers.IO) {
        val folders = scanFolderRepository.observeFolders().first()
        buildList {
            folders.forEach { folder ->
                val treeUri = Uri.parse(folder.treeUri)
                addAll(scanTree(treeUri, folder.displayName))
                scanFolderRepository.markScanned(folder.treeUri, System.currentTimeMillis())
            }
        }
            .distinctBy { it.mediaId }
            .sortedBy { it.title.lowercase() }
    }

    private fun scanTree(treeUri: Uri, rootDisplayName: String): List<LocalSong> {
        val rootDocumentId = DocumentsContract.getTreeDocumentId(treeUri)
        return scanDocument(
            treeUri = treeUri,
            documentId = rootDocumentId,
            folder = rootDisplayName
        )
    }

    private fun scanDocument(
        treeUri: Uri,
        documentId: String,
        folder: String
    ): List<LocalSong> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, documentId)
        val result = mutableListOf<LocalSong>()

        contentResolver.query(childrenUri, PROJECTION, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val childDocumentId = cursor.getString(
                    cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                )
                val displayName = cursor.getString(
                    cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                ).orEmpty()
                val mimeType = cursor.getString(
                    cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                )

                if (mimeType == DocumentsContract.Document.MIME_TYPE_DIR) {
                    // 向下传递真实相对路径（根目录/子目录/...），支撑文件夹视图分组
                    val childFolder = "$folder/$displayName"
                    result += scanDocument(treeUri, childDocumentId, childFolder)
                } else if (audioFileFilter.isAudio(mimeType, displayName)) {
                    val documentUri = DocumentsContract.buildDocumentUriUsingTree(
                        treeUri,
                        childDocumentId
                    )
                    val song = buildLocalSong(
                        treeUri = treeUri,
                        documentId = childDocumentId,
                        documentUri = documentUri,
                        fallbackName = displayName,
                        folder = folder
                    )
                    if (song != null && audioFileFilter.shouldKeep(song.durationMs)) {
                        result += song
                    }
                }
            }
        }
        return result
    }

    private fun buildLocalSong(
        treeUri: Uri,
        documentId: String,
        documentUri: Uri,
        fallbackName: String,
        folder: String
    ): LocalSong? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(appContext, documentUri)

            val durationMs = retriever.extractMetadata(
                MediaMetadataRetriever.METADATA_KEY_DURATION
            )?.toLongOrNull() ?: 0L

            val title = retriever.extractMetadata(
                MediaMetadataRetriever.METADATA_KEY_TITLE
            )?.takeIf { it.isNotBlank() } ?: fallbackName.substringBeforeLast('.')

            val artist = retriever.extractMetadata(
                MediaMetadataRetriever.METADATA_KEY_ARTIST
            )?.takeIf { it.isNotBlank() } ?: UNKNOWN_ARTIST

            val album = retriever.extractMetadata(
                MediaMetadataRetriever.METADATA_KEY_ALBUM
            )?.takeIf { it.isNotBlank() } ?: UNKNOWN_ALBUM

            LocalSong(
                mediaId = LocalSong.mediaIdOf("${treeUri.authority}:$documentId"),
                title = title,
                artist = artist,
                album = album,
                durationMs = durationMs,
                mediaUri = documentUri.toString(),
                albumArtUri = null,
                folder = folder
            )
        } catch (_: Exception) {
            null
        } finally {
            retriever.release()
        }
    }

    private companion object {
        private const val UNKNOWN_ARTIST = "未知艺术家"
        private const val UNKNOWN_ALBUM = "未知专辑"

        val PROJECTION = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
    }
}
