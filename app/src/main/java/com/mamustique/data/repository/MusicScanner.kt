package com.mamustique.data.repository

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.provider.BaseColumns
import android.provider.MediaStore
import com.mamustique.data.model.Track
import java.io.File

class MusicScanner(private val context: Context) {
    fun scan(): List<Track> {
        val genres = readGenres()
        val collection = audioCollection()
        val projection = mutableListOf(
            BaseColumns._ID,
            MediaStore.Audio.AudioColumns.TITLE,
            MediaStore.Audio.AudioColumns.ARTIST,
            MediaStore.Audio.AudioColumns.ALBUM,
            MediaStore.Audio.AudioColumns.ALBUM_ID,
            MediaStore.Audio.AudioColumns.DURATION,
            MediaStore.Audio.AudioColumns.TRACK,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_ADDED,
            "bitrate",
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            projection += MediaStore.MediaColumns.RELATIVE_PATH
        } else {
            projection += MediaStore.MediaColumns.DATA
        }

        val tracks = mutableListOf<Track>()
        context.contentResolver.query(
            collection,
            projection.distinct().toTypedArray(),
            null,
            null,
            "${MediaStore.Audio.AudioColumns.TITLE} COLLATE NOCASE ASC",
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                runCatching { readTrack(cursor, genres) }.getOrNull()?.let(tracks::add)
            }
        }
        return tracks
    }

    private fun readTrack(cursor: Cursor, genres: Map<Long, String>): Track? {
        val id = cursor.long(BaseColumns._ID) ?: return null
        val uri = cursor.string(MediaStore.MediaColumns.DATA)
        val contentUri = Uri.withAppendedPath(audioCollection(), id.toString()).toString()
        val displayName = cursor.string(MediaStore.MediaColumns.DISPLAY_NAME).orEmpty()
        val durationMs = cursor.long(MediaStore.Audio.AudioColumns.DURATION) ?: 0L
        val size = cursor.long(MediaStore.MediaColumns.SIZE) ?: 0L
        val storedBitrate = cursor.int("bitrate") ?: 0
        val bitrate = if (storedBitrate > 0) {
            storedBitrate
        } else if (durationMs > 0 && size > 0) {
            (size * 8.0 / (durationMs / 1000.0)).toLong()
                .coerceIn(0L, Int.MAX_VALUE.toLong())
                .toInt()
        } else {
            0
        }
        val relativePath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            cursor.string(MediaStore.MediaColumns.RELATIVE_PATH)
        } else {
            null
        }
        val dataPath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            cursor.string(MediaStore.MediaColumns.DATA)
        } else {
            uri
        }
        val title = cursor.string(MediaStore.Audio.AudioColumns.TITLE)
            ?.takeIf { it.isNotBlank() }
            ?: displayName.substringBeforeLast('.').ifBlank { "Titre inconnu" }
        val trackNumber = cursor.string(MediaStore.Audio.AudioColumns.TRACK)
            ?.substringBefore('/')
            ?.toIntOrNull() ?: 0
        val dateAdded = (cursor.long(MediaStore.MediaColumns.DATE_ADDED) ?: 0L) * 1000L

        return Track(
            id = id,
            uri = contentUri,
            title = title,
            artist = cursor.string(MediaStore.Audio.AudioColumns.ARTIST).orEmpty(),
            album = cursor.string(MediaStore.Audio.AudioColumns.ALBUM).orEmpty(),
            albumId = cursor.long(MediaStore.Audio.AudioColumns.ALBUM_ID) ?: 0L,
            genre = genres[id].orEmpty(),
            folder = folderName(relativePath, dataPath),
            durationMs = durationMs.coerceAtLeast(0L),
            bitrate = bitrate,
            mimeType = cursor.string(MediaStore.MediaColumns.MIME_TYPE).orEmpty(),
            dateAdded = dateAdded,
            trackNumber = trackNumber,
        )
    }

    private fun readGenres(): Map<Long, String> {
        val result = mutableMapOf<Long, String>()
        val volume = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.VOLUME_EXTERNAL
        } else {
            "external"
        }
        runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Genres.EXTERNAL_CONTENT_URI,
                arrayOf(BaseColumns._ID, MediaStore.Audio.GenresColumns.NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val genreId = cursor.long(BaseColumns._ID) ?: continue
                    val name = cursor.string(MediaStore.Audio.GenresColumns.NAME).orEmpty()
                    val membersUri = MediaStore.Audio.Genres.Members.getContentUri(volume, genreId)
                    runCatching {
                        context.contentResolver.query(
                            membersUri,
                            arrayOf(MediaStore.Audio.Genres.Members.AUDIO_ID),
                            null,
                            null,
                            null,
                        )?.use { members ->
                            while (members.moveToNext()) {
                                val audioId = members.long(MediaStore.Audio.Genres.Members.AUDIO_ID)
                                if (audioId != null && name.isNotBlank()) {
                                    result.putIfAbsent(audioId, name)
                                }
                            }
                        }
                    }
                }
            }
        }
        return result
    }

    private fun audioCollection(): Uri =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

    private fun folderName(relativePath: String?, dataPath: String?): String {
        relativePath?.trim('/')?.takeIf { it.isNotBlank() }?.let { return it }
        dataPath?.takeIf { it.isNotBlank() }?.let { path ->
            return File(path).parentFile?.path?.ifBlank { "Stockage" } ?: "Stockage"
        }
        return "Stockage"
    }

    private fun Cursor.string(column: String): String? =
        getColumnIndex(column).takeIf { it >= 0 }?.let { index ->
            if (isNull(index)) null else getString(index)
        }

    private fun Cursor.long(column: String): Long? =
        getColumnIndex(column).takeIf { it >= 0 }?.let { index ->
            if (isNull(index)) null else getLong(index)
        }

    private fun Cursor.int(column: String): Int? =
        getColumnIndex(column).takeIf { it >= 0 }?.let { index ->
            if (isNull(index)) null else getInt(index)
        }
}
