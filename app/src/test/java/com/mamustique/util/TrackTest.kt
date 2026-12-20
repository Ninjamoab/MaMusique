package com.mamustique.util

import com.mamustique.data.model.EqualizerSettings
import com.mamustique.data.model.Track
import org.junit.Assert.assertEquals
import org.junit.Test

class TrackTest {
    @Test
    fun `lossless formats are identified from mime type`() {
        val track = track(mimeType = "audio/flac", bitrate = 900_000)
        assertEquals("Lossless", track.qualityLabel)
    }

    @Test
    fun `compressed bitrate determines quality label`() {
        assertEquals("Très haute qualité", track(mimeType = "audio/mpeg", bitrate = 320_000).qualityLabel)
        assertEquals("Haute qualité", track(mimeType = "audio/mpeg", bitrate = 192_000).qualityLabel)
        assertEquals("Qualité standard", track(mimeType = "audio/mpeg", bitrate = 128_000).qualityLabel)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `equalizer requires exactly five bands`() {
        EqualizerSettings(bands = listOf(0, 0, 0))
    }

    private fun track(mimeType: String, bitrate: Int) = Track(
        id = 1L,
        uri = "content://media/external/audio/media/1",
        title = "Titre",
        artist = "Artiste",
        album = "Album",
        albumId = 1L,
        genre = "Rock",
        folder = "Music",
        durationMs = 1_000L,
        bitrate = bitrate,
        mimeType = mimeType,
        dateAdded = 0L,
    )
}
