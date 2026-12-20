package com.mamustique.player

import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.mamustique.data.model.Track

fun Track.toMediaItem(): MediaItem {
    val metadata = MediaMetadata.Builder()
        .setTitle(displayTitle)
        .setArtist(displayArtist)
        .setAlbumTitle(displayAlbum)
        .setTrackNumber(trackNumber.takeIf { it > 0 })
        .apply {
            if (coverUri.isNotBlank()) setArtworkUri(coverUri.toUri())
        }
        .build()
    return MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(uri)
        .setMediaMetadata(metadata)
        .build()
}

fun MediaItem.toTrack(durationMs: Long = 0L): Track {
    val id = mediaId.toLongOrNull() ?: 0L
    val artwork = mediaMetadata.artworkUri?.toString().orEmpty()
    return Track(
        id = id,
        uri = localConfiguration?.uri?.toString().orEmpty(),
        title = mediaMetadata.title?.toString().orEmpty(),
        artist = mediaMetadata.artist?.toString().orEmpty(),
        album = mediaMetadata.albumTitle?.toString().orEmpty(),
        albumId = artwork.substringAfterLast('/').toLongOrNull() ?: 0L,
        genre = "",
        folder = "",
        durationMs = durationMs,
        bitrate = 0,
        mimeType = "",
        dateAdded = 0L,
        trackNumber = mediaMetadata.trackNumber ?: 0,
    )
}
