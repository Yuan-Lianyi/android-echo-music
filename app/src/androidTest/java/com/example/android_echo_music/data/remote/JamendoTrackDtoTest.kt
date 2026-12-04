package com.example.android_echo_music.data.remote

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.android_echo_music.data.model.MusicSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class JamendoTrackDtoTest {

    @Test
    fun validResponseMapsToRemoteSong() {
        val json = """
            {
              "headers": { "code": 0, "error_message": "" },
              "results": [
                {
                  "id": "123",
                  "name": "Test Song",
                  "duration": 120,
                  "artist_name": "Test Artist",
                  "album_name": "Test Album",
                  "audio": "https://example.com/song.mp3",
                  "image": "https://example.com/cover.jpg",
                  "audiodownload": "https://example.com/download.mp3",
                  "audiodownload_allowed": true
                }
              ]
            }
        """.trimIndent()

        val song = JamendoTrackDto.listFrom(json).single().toRemoteSong()

        assertEquals("remote:123", song.mediaId)
        assertEquals("Test Song", song.title)
        assertEquals("Test Artist", song.artist)
        assertEquals("Test Album", song.album)
        assertEquals(120_000L, song.durationMs)
        assertEquals("https://example.com/song.mp3", song.mediaUri)
        assertEquals("https://example.com/cover.jpg", song.albumArtUri)
        assertEquals(MusicSource.REMOTE, song.source)
        assertEquals("https://example.com/download.mp3", song.downloadUri)
        assertEquals(true, song.downloadAllowed)
    }

    @Test
    fun disallowedDownloadClearsOfficialUrl() {
        val json = """
            {
              "headers": { "code": 0 },
              "results": [
                {
                  "id": "789",
                  "name": "No Download",
                  "duration": 90,
                  "artist_name": "Artist",
                  "album_name": "Album",
                  "audio": "https://example.com/stream.mp3",
                  "audiodownload": "https://example.com/download.mp3",
                  "audiodownload_allowed": false
                }
              ]
            }
        """.trimIndent()

        val song = JamendoTrackDto.listFrom(json).single().toRemoteSong()

        assertEquals(null, song.downloadUri)
        assertEquals(false, song.downloadAllowed)
    }

    @Test
    fun singleWithEmptyAlbumUsesFallback() {
        val json = """
            {
              "headers": { "code": 0 },
              "results": [
                {
                  "id": "456",
                  "name": "Single",
                  "duration": 60,
                  "artist_name": "Artist",
                  "album_name": "",
                  "audio": "https://example.com/single.mp3",
                  "image": ""
                }
              ]
            }
        """.trimIndent()

        val song = JamendoTrackDto.listFrom(json).single().toRemoteSong()

        assertEquals("单曲", song.album)
        assertEquals(null, song.albumArtUri)
    }

    @Test(expected = IOException::class)
    fun errorResponseThrowsIOException() {
        val json = """
            {
              "headers": { "code": 5, "error_message": "invalid client" },
              "results": []
            }
        """.trimIndent()

        JamendoTrackDto.listFrom(json)
    }

    @Test
    fun emptyResultsReturnEmptyList() {
        val json = """
            {
              "headers": { "code": 0 },
              "results": []
            }
        """.trimIndent()

        assertTrue(JamendoTrackDto.listFrom(json).isEmpty())
    }
}
