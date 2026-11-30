package com.example.android_echo_music.data.repository

import com.example.android_echo_music.data.local.LocalMusicDataSource
import com.example.android_echo_music.data.model.LocalSong
import com.example.android_echo_music.data.model.RemoteSong
import com.example.android_echo_music.data.remote.RemoteMusicDataSource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [MusicRepositoryImpl] 的纯逻辑单测，重点验证 ADR 0001 的数据源边界：
 * 本地刷新只影响本地歌单，网络刷新只影响网络歌单，搜索不串数据。
 */
class MusicRepositoryImplTest {

    private fun localSong(id: Int, title: String = "local-$id") = LocalSong(
        mediaId = LocalSong.mediaIdOf("doc-$id"),
        title = title,
        artist = "本地歌手",
        album = "本地专辑",
        durationMs = 60_000L,
        mediaUri = "content://demo/doc-$id"
    )

    private fun remoteSong(id: Int, title: String = "remote-$id") = RemoteSong(
        mediaId = RemoteSong.mediaIdOf(id.toString()),
        title = title,
        artist = "网络歌手",
        album = "网络专辑",
        durationMs = 60_000L,
        mediaUri = "https://example.com/$id.mp3"
    )

    private class StubLocalSource(
        private val songs: List<LocalSong>
    ) : LocalMusicDataSource {
        override suspend fun scanSongs(): List<LocalSong> = songs
    }

    private class StubRemoteSource(
        private val pages: Map<Int, List<RemoteSong>>
    ) : RemoteMusicDataSource {
        override suspend fun fetchPage(page: Int, size: Int): List<RemoteSong> =
            pages[page].orEmpty()
    }

    @Test
    fun `refreshing local songs only updates the local list`() = runBlocking {
        val local = localSong(1)
        val repository = MusicRepositoryImpl(
            localDataSource = StubLocalSource(listOf(local)),
            remoteDataSource = StubRemoteSource(mapOf(0 to listOf(remoteSong(1))))
        )

        assertEquals(1, repository.refreshLocalSongs())

        assertEquals(listOf(local.mediaId), repository.observeLocalSongs().first().map { it.mediaId })
        assertTrue(repository.observeRemoteSongs().first().isEmpty())
    }

    @Test
    fun `refreshing remote songs only updates the remote list`() = runBlocking {
        val remote = remoteSong(2)
        val repository = MusicRepositoryImpl(
            localDataSource = StubLocalSource(listOf(localSong(1))),
            remoteDataSource = StubRemoteSource(mapOf(0 to listOf(remote)))
        )

        val firstPage = repository.refreshRemoteSongs(page = 0, size = 10)

        assertEquals(listOf(remote), firstPage)
        assertEquals(
            listOf(remote.mediaId),
            repository.observeRemoteSongs().first().map { it.mediaId }
        )
        assertTrue(repository.observeLocalSongs().first().isEmpty())
    }

    @Test
    fun `page zero replaces remote list and later pages append`() = runBlocking {
        val first = remoteSong(1)
        val second = remoteSong(2)
        val repository = MusicRepositoryImpl(
            localDataSource = StubLocalSource(emptyList()),
            remoteDataSource = StubRemoteSource(
                mapOf(0 to listOf(first), 1 to listOf(second))
            )
        )

        repository.refreshRemoteSongs(page = 0, size = 1)
        repository.refreshRemoteSongs(page = 1, size = 1)
        assertEquals(
            listOf(first.mediaId, second.mediaId),
            repository.observeRemoteSongs().first().map { it.mediaId }
        )

        repository.refreshRemoteSongs(page = 0, size = 1)
        assertEquals(
            listOf(first.mediaId),
            repository.observeRemoteSongs().first().map { it.mediaId }
        )
    }

    @Test
    fun `searchLocal matches only local songs`() = runBlocking {
        val repository = MusicRepositoryImpl(
            localDataSource = StubLocalSource(
                listOf(
                    localSong(1, title = "夜行列车"),
                    localSong(2, title = "海边的信号")
                )
            ),
            remoteDataSource = StubRemoteSource(mapOf(0 to listOf(remoteSong(1, "夜行列车"))))
        )
        repository.refreshLocalSongs()
        repository.refreshRemoteSongs(page = 0, size = 10)

        val results = repository.searchLocal("夜行").first()

        assertEquals(1, results.size)
        assertEquals(LocalSong.mediaIdOf("doc-1"), results.single().mediaId)
        assertTrue(repository.searchLocal("  ").first().isEmpty())
    }
}