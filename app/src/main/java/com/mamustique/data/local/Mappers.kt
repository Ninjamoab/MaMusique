package com.mamustique.data.local

import com.mamustique.data.model.Track

fun Track.toEntity(): TrackEntity = TrackEntity(
    id = id,
    uri = uri,
    title = title,
    artist = artist,
    album = album,
    albumId = albumId,
    genre = genre,
    folder = folder,
    durationMs = durationMs,
    bitrate = bitrate,
    mimeType = mimeType,
    dateAdded = dateAdded,
    trackNumber = trackNumber,
)

fun TrackEntity.toTrack(): Track = Track(
    id = id,
    uri = uri,
    title = title,
    artist = artist,
    album = album,
    albumId = albumId,
    genre = genre,
    folder = folder,
    durationMs = durationMs,
    bitrate = bitrate,
    mimeType = mimeType,
    dateAdded = dateAdded,
    trackNumber = trackNumber,
)
