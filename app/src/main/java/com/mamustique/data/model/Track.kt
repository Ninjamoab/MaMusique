package com.mamustique.data.model

data class Track(
    val id: Long,
    val uri: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val genre: String,
    val folder: String,
    val durationMs: Long,
    val bitrate: Int,
    val mimeType: String,
    val dateAdded: Long,
    val trackNumber: Int = 0,
) {
    val coverUri: String
        get() = if (albumId > 0) "content://media/external/audio/albumart/$albumId" else ""

    val displayTitle: String
        get() = title.ifBlank { "Titre inconnu" }

    val displayArtist: String
        get() = artist.ifBlank { "Artiste inconnu" }

    val displayAlbum: String
        get() = album.ifBlank { "Album inconnu" }

    val displayGenre: String
        get() = genre.ifBlank { "Genre inconnu" }

    val qualityLabel: String
        get() = when {
            mimeType.contains("flac", ignoreCase = true) ||
                mimeType.contains("wav", ignoreCase = true) ||
                mimeType.contains("aiff", ignoreCase = true) -> "Lossless"
            bitrate >= 320_000 -> "Très haute qualité"
            bitrate >= 192_000 -> "Haute qualité"
            bitrate > 0 -> "Qualité standard"
            else -> "Qualité inconnue"
        }
}
