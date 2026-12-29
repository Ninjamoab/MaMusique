package com.mamustique.data.model

data class Playlist(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val tracks: List<Track> = emptyList(),
)

data class HistoryEntry(
    val track: Track,
    val playedAt: Long,
)

data class TrackPlayCount(
    val trackId: Long,
    val playCount: Int,
    val lastPlayedAt: Long,
)
