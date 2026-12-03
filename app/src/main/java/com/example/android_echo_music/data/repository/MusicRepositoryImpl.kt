package com.example.android_echo_music.data.repository

import com.example.android_echo_music.data.local.LocalMusicDataSource
import com.example.android_echo_music.data.model.Playable
import com.example.android_echo_music.data.remote.RemoteMusicDataSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * [MusicRepository] 的默认实现：聚合本地扫描与网络曲库两个独立数据源。
 *
 * 职责边界（[B]）：
 * - 只做「数据源 → 内存缓存 → Flow」的聚合，不感知 UI；
 * - 本地与网络各自维护一条缓存，互不污染；
 * - 真实 SAF / Retrofit 实现落地时只替换构造参数里的数据源，UI 不需要改。
 */
class MusicRepositoryImpl(
    private val localDataSource: LocalMusicDataSource,
    private val remoteDataSource: RemoteMusicDataSource
) : MusicRepository {

    private val localSongs = MutableStateFlow<List<Playable>>(emptyList())
    private val remoteSongs = MutableStateFlow<List<Playable>>(emptyList())

    private companion object {
        const val UNKNOWN_FOLDER = "未分类"
    }

    private val localRefreshMutex = Mutex()
    private val remoteRefreshMutex = Mutex()

    override fun observeLocalSongs(): Flow<List<Playable>> = localSongs.asStateFlow()

    override fun observeRemoteSongs(): Flow<List<Playable>> = remoteSongs.asStateFlow()

    override suspend fun refreshLocalSongs(): Int = localRefreshMutex.withLock {
        val scanned = localDataSource.scanSongs()
        localSongs.value = scanned
        scanned.size
    }

    override suspend fun refreshRemoteSongs(page: Int, size: Int): List<Playable> =
        remoteRefreshMutex.withLock {
            val fetched = remoteDataSource.fetchPage(page, size)
            remoteSongs.update { current ->
                if (page == 0) fetched else current + fetched
            }
            fetched
        }

    override fun searchLocal(keyword: String): Flow<List<Playable>> {
        val query = keyword.trim()
        if (query.isEmpty()) return localSongs.map { emptyList() }
        return localSongs.map { songs ->
            songs.filter { song ->
                song.title.contains(query, ignoreCase = true) ||
                    song.artist.contains(query, ignoreCase = true) ||
                    song.album.contains(query, ignoreCase = true)
            }
        }
    }

    override fun searchRemote(keyword: String): Flow<List<Playable>> {
        val query = keyword.trim()
        if (query.isEmpty()) return flowOf(emptyList())
        return flow {
            emit(
                remoteDataSource.searchSongs(
                    keyword = query,
                    page = 0,
                    size = MusicRepository.DEFAULT_PAGE_SIZE
                )
            )
        }
    }

    override fun observeFolderGroups(): Flow<Map<String, List<Playable>>> =
        localSongs.map { songs ->
            songs
                .groupBy { it.folder.ifBlank { UNKNOWN_FOLDER } }
                .toSortedMap()
        }
}