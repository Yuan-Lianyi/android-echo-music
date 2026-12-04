package com.example.android_echo_music.data.download

import android.content.Context
import android.net.Uri
import android.os.Environment
import com.example.android_echo_music.data.model.LocalSong
import com.example.android_echo_music.data.model.MusicSource
import com.example.android_echo_music.data.model.Playable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * 网络歌曲下载与本地缓存。
 *
 * 下载地址优先取 Jamendo 官方 `audiodownload`（`audiodownload_allowed=false` 的曲目直接跳过），
 * 没有官方地址时才退回 `mediaUri` 流地址。
 *
 * 文件落在应用私有外部目录 `Music/我的下载/`，不需要存储权限：
 * - 下载完成后写一份同名 `.json` 侧车文件保存标题 / 艺术家 / 时长 / 封面；
 * - [scanSongs] 把目录里的 mp3 还原成 [LocalSong]，`folder = "我的下载"`，
 *   本地音乐页因此会多出一个独立文件夹；
 * - 进程重启后通过 [scanSongs] 恢复「已下载」标记。
 */
class MusicDownloadRepository(
    context: Context,
    private val scope: CoroutineScope,
    private val onDownloaded: () -> Unit = {}
) : DownloadRepository {

    private val directory = File(
        context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir,
        FOLDER_NAME
    ).apply { mkdirs() }

    private val _states = MutableStateFlow<Map<String, DownloadState>>(emptyMap())
    override val states: StateFlow<Map<String, DownloadState>> = _states.asStateFlow()

    init {
        // 启动时恢复已下载标记，网络列表里的按钮不会又变回「可下载」
        scope.launch { scanSongs() }
    }

    override fun download(song: Playable) {
        if (song.source != MusicSource.REMOTE || !song.downloadAllowed) return
        val downloadUrl = downloadUrlOf(song) ?: return
        if (_states.value[song.mediaId] is DownloadState.Downloading) return
        if (fileFor(song).exists()) {
            _states.update { it + (song.mediaId to DownloadState.Downloaded) }
            return
        }

        _states.update { it + (song.mediaId to DownloadState.Downloading(0)) }
        scope.launch { performDownload(song, downloadUrl) }
    }

    /**
     * 下载地址优先取 Jamendo 官方 `audiodownload`：直链 MP3、不带签名参数、长期有效；
     * 旧版收藏 / 歌单回退对象没有官方地址时，才退回 `mediaUri` 流地址。
     */
    private fun downloadUrlOf(song: Playable): String? =
        song.downloadUri?.takeIf { it.isNotBlank() }
            ?: song.mediaUri.takeIf { it.isNotBlank() }

    /** 扫描下载目录，供 [com.example.android_echo_music.data.local.DownloadedMusicDataSource] 合并进本地曲库。 */
    suspend fun scanSongs(): List<LocalSong> = withContext(Dispatchers.IO) {
        val files = directory.listFiles { file ->
            file.isFile && file.extension.equals("mp3", ignoreCase = true)
        }.orEmpty()

        val songs = files.mapNotNull(::readLocalSong)
        _states.update { current ->
            current + songs.associate { song ->
                val remoteId = song.mediaId
                    .removePrefix(LocalSong.MEDIA_ID_PREFIX + DOWNLOAD_ID_PREFIX)
                "remote:$remoteId" to DownloadState.Downloaded
            }
        }
        songs.sortedBy { it.title.lowercase() }
    }

    private suspend fun performDownload(song: Playable, url: String) = withContext(Dispatchers.IO) {
        val target = fileFor(song)
        val partial = File(directory, target.name + ".part")
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "EchoMusic/1.0 (Android)")
        }

        try {
            if (connection.responseCode !in 200..299) {
                throw IOException("HTTP ${connection.responseCode}")
            }
            val totalBytes = connection.contentLengthLong
            connection.inputStream.use { input ->
                partial.outputStream().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var copied = 0L
                    var lastPercent = -1
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        copied += read
                        val percent = if (totalBytes > 0) {
                            ((copied * 100) / totalBytes).toInt().coerceIn(0, 100)
                        } else {
                            0
                        }
                        if (percent != lastPercent) {
                            lastPercent = percent
                            _states.update {
                                it + (song.mediaId to DownloadState.Downloading(percent))
                            }
                        }
                    }
                    output.flush()
                }
            }

            if (target.exists()) target.delete()
            if (!partial.renameTo(target)) {
                partial.copyTo(target, overwrite = true)
                partial.delete()
            }
            writeMetadata(target, song)
            _states.update { it + (song.mediaId to DownloadState.Downloaded) }
            onDownloaded()
        } catch (e: Exception) {
            partial.delete()
            _states.update { it + (song.mediaId to DownloadState.Failed(e.message)) }
        } finally {
            connection.disconnect()
        }
    }

    private fun fileFor(song: Playable): File = File(directory, "${baseName(song)}.mp3")

    private fun baseName(song: Playable): String {
        val remoteId = song.mediaId.substringAfter(':')
        val safeTitle = song.title
            .replace(Regex("""[\\/:*?"<>|\s]+"""), "_")
            .trim('_')
            .take(MAX_TITLE_LENGTH)
            .ifBlank { "song" }
        return "${safeTitle}__$remoteId"
    }

    private fun writeMetadata(mp3: File, song: Playable) {
        val metadata = JSONObject().apply {
            put("remoteMediaId", song.mediaId.removePrefix("remote:"))
            put("title", song.title)
            put("artist", song.artist)
            put("album", song.album)
            put("durationMs", song.durationMs)
            put("albumArtUri", song.albumArtUri.orEmpty())
        }
        File(mp3.path.removeSuffix(".mp3") + ".json").writeText(metadata.toString())
    }

    private fun readLocalSong(mp3: File): LocalSong? = runCatching {
        val metadata = File(mp3.path.removeSuffix(".mp3") + ".json")
            .takeIf { it.exists() }
            ?.let { file -> runCatching { JSONObject(file.readText()) }.getOrNull() }

        val remoteId = metadata?.optString("remoteMediaId").orEmpty()
            .ifBlank { mp3.name.substringAfter("__").substringBefore(".") }
            .ifBlank { return@runCatching null }

        LocalSong(
            mediaId = LocalSong.MEDIA_ID_PREFIX + DOWNLOAD_ID_PREFIX + remoteId,
            title = metadata?.optString("title").orEmpty()
                .ifBlank { mp3.name.substringBefore("__").replace('_', ' ') },
            artist = metadata?.optString("artist").orEmpty(),
            album = metadata?.optString("album").orEmpty(),
            durationMs = metadata?.optLong("durationMs") ?: 0L,
            mediaUri = Uri.fromFile(mp3).toString(),
            albumArtUri = metadata?.optString("albumArtUri").orEmpty().ifBlank { null },
            folder = FOLDER_NAME
        )
    }.getOrNull()

    private companion object {
        /** 本地音乐里给下载歌曲单独分组的文件夹名。 */
        const val FOLDER_NAME = "我的下载"
        const val DOWNLOAD_ID_PREFIX = "download:"
        const val MAX_TITLE_LENGTH = 48
    }
}