package com.example.android_echo_music.data.local

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioFileFilterTest {

    private val filter = AudioFileFilter()

    @Test
    fun audioMimeTypeIsAccepted() {
        assertTrue(filter.isAudio("audio/mpeg", "song.txt"))
        assertTrue(filter.isAudio("audio/flac", "song"))
    }

    @Test
    fun audioExtensionIsAcceptedWhenMimeTypeMissing() {
        assertTrue(filter.isAudio(null, "song.mp3"))
        assertTrue(filter.isAudio(null, "song.FLAC"))
        assertTrue(filter.isAudio("application/octet-stream", "song.m4a"))
    }

    @Test
    fun nonAudioFileIsRejected() {
        assertFalse(filter.isAudio("image/jpeg", "cover.jpg"))
        assertFalse(filter.isAudio(null, "note.txt"))
    }

    @Test
    fun shortAudioIsFilteredButUnknownDurationIsKept() {
        assertFalse(filter.shouldKeep(29_999L))
        assertTrue(filter.shouldKeep(30_000L))
        assertTrue(filter.shouldKeep(0L))
    }
}
