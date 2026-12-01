package com.example.android_echo_music.data.db

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.android_echo_music.data.db.entity.FavoriteEntity
import com.example.android_echo_music.data.db.entity.PlaylistEntity
import com.example.android_echo_music.data.db.entity.ScanFolderEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Room 表结构与 DAO 基础行为测试，必须在真机或模拟器上运行。
 *
 * v2 起歌曲统一用 `mediaId + source` 标识，见 ADR 0001。
 */
@RunWith(AndroidJUnit4::class)
class PlaylistDatabaseTest {

    private lateinit var database: EchoMusicDatabase

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, EchoMusicDatabase::class.java).build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun playlist_addDuplicateAndOrderedSongs_countAndCascadeDelete() = runBlocking {
        val playlistId = database.playlistDao().insertPlaylist(
            PlaylistEntity(name = "通勤歌单", createdAt = 100L)
        )

        database.playlistDao().addSongToPlaylist(playlistId, mediaId = "local:10", source = "LOCAL")
        database.playlistDao().addSongToPlaylist(playlistId, mediaId = "local:10", source = "LOCAL")
        database.playlistDao().addSongToPlaylist(playlistId, mediaId = "remote:20", source = "REMOTE")

        assertEquals(
            listOf("local:10", "remote:20"),
            database.playlistDao().observeSongIds(playlistId).first()
        )
        assertEquals(2, database.playlistDao().observeSongCount(playlistId).first())

        val playlistWithCount = database.playlistDao().observePlaylistsWithSongCount().first().single()
        assertEquals("通勤歌单", playlistWithCount.playlist.name)
        assertEquals(2, playlistWithCount.songCount)

        database.playlistDao().deletePlaylistById(playlistId)

        assertTrue(database.playlistDao().observeSongIds(playlistId).first().isEmpty())
    }

    @Test
    fun favorite_upsertAndDelete() = runBlocking {
        database.favoriteDao().upsert(
            FavoriteEntity(mediaId = "local:30", source = "LOCAL", createdAt = 100L)
        )

        assertTrue(database.favoriteDao().isFavorite("local:30"))
        assertEquals(
            listOf("local:30"),
            database.favoriteDao().observeFavoriteMediaIds().first()
        )

        database.favoriteDao().delete("local:30")

        assertFalse(database.favoriteDao().isFavorite("local:30"))
        assertTrue(database.favoriteDao().observeFavoriteMediaIds().first().isEmpty())
    }

    @Test
    fun scanFolder_upsertUpdateAndDelete() = runBlocking {
        val folder = ScanFolderEntity(
            treeUri = "content://com.android.externalstorage.documents/tree/primary%3AMusic",
            displayName = "Music",
            selectedAt = 100L
        )
        database.scanFolderDao().upsert(folder)
        database.scanFolderDao().updateLastScannedAt(folder.treeUri, 200L)

        val saved = database.scanFolderDao().observeAll().first().single()
        assertEquals("Music", saved.displayName)
        assertEquals(200L, saved.lastScannedAt)

        database.scanFolderDao().delete(folder.treeUri)
        assertTrue(database.scanFolderDao().observeAll().first().isEmpty())
    }

    @Test
    fun playHistory_sameSongUpsert_incrementsCountAndUpdatesTime() = runBlocking {
        database.playHistoryDao().upsertPlay(mediaId = "remote:40", source = "REMOTE", playedAt = 100L)
        database.playHistoryDao().upsertPlay(mediaId = "remote:40", source = "REMOTE", playedAt = 200L)

        val history = database.playHistoryDao().observeHistory().first()

        assertEquals(1, history.size)
        assertEquals("remote:40", history.single().mediaId)
        assertEquals("REMOTE", history.single().source)
        assertEquals(200L, history.single().playedAt)
        assertEquals(2, history.single().playCount)
    }
}