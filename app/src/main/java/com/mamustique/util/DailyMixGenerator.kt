package com.mamustique.util

import com.mamustique.data.model.Track
import com.mamustique.data.model.TrackPlayCount
import java.time.LocalDate
import kotlin.random.Random

object DailyMixGenerator {
    fun generate(
        tracks: List<Track>,
        counts: List<TrackPlayCount>,
        day: LocalDate = LocalDate.now(),
        size: Int = 30,
    ): List<Track> {
        if (tracks.isEmpty() || size <= 0) return emptyList()
        val byId = tracks.associateBy { it.id }
        val weighted = counts.mapNotNull { count ->
            byId[count.trackId]?.let { track -> track to count.playCount.coerceAtLeast(1) }
        }
        val weightedIds = weighted.map { it.first.id }.toSet()
        val candidates = weighted.map { it.first } + tracks.filterNot { it.id in weightedIds }
        val random = Random(day.toEpochDay())
        return candidates
            .distinctBy { it.id }
            .sortedByDescending { track -> counts.firstOrNull { it.trackId == track.id }?.playCount ?: 0 }
            .let { ordered ->
                val favorites = ordered.take(12)
                val others = ordered.drop(12).shuffled(random)
                (favorites.shuffled(random) + others).distinctBy { it.id }.take(size)
            }
    }
}
