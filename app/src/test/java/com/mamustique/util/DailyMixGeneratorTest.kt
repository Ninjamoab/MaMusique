package com.mamustique.util

import com.mamustique.data.model.Track
import com.mamustique.data.model.TrackPlayCount
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyMixGeneratorTest {
    private val tracks = (1L..40L).map { id ->
        Track(
            id = id,
            uri = "content://media/external/audio/media/$id",
            title = "Titre $id",
            artist = "Artiste",
            album = "Album",
            albumId = id,
            genre = "Rock",
            folder = "Music",
            durationMs = 180_000L,
            bitrate = 320_000,
            mimeType = "audio/mpeg",
            dateAdded = 0L,
        )
    }

    @Test
    fun `empty library returns empty mix`() {
        assertTrue(DailyMixGenerator.generate(emptyList(), emptyList()).isEmpty())
    }

    @Test
    fun `mix is deterministic for same day and without duplicates`() {
        val day = LocalDate.of(2026, 1, 15)
        val counts = listOf(TrackPlayCount(4L, 12, 1000L), TrackPlayCount(8L, 8, 2000L))
        val first = DailyMixGenerator.generate(tracks, counts, day, size = 30)
        val second = DailyMixGenerator.generate(tracks, counts, day, size = 30)
        assertEquals(first.map { it.id }, second.map { it.id })
        assertEquals(30, first.size)
        assertEquals(first.size, first.map { it.id }.toSet().size)
    }

    @Test
    fun `mix respects requested size and ignores deleted tracks`() {
        val counts = listOf(TrackPlayCount(999L, 50, 1000L), TrackPlayCount(2L, 2, 2000L))
        val mix = DailyMixGenerator.generate(tracks, counts, LocalDate.of(2026, 2, 1), size = 5)
        assertEquals(5, mix.size)
        assertTrue(mix.none { it.id == 999L })
    }

    @Test
    fun `non positive size returns empty mix`() {
        assertTrue(DailyMixGenerator.generate(tracks, emptyList(), size = 0).isEmpty())
    }
}
