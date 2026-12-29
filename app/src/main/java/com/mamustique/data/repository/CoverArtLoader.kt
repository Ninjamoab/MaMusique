package com.mamustique.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.util.LruCache
import androidx.core.net.toUri
import com.mamustique.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CoverArtLoader(context: Context) {
    private val appContext = context.applicationContext
    private val cache = object : LruCache<String, Bitmap>(cacheSize()) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    suspend fun load(track: Track, maxDimension: Int = 512): Bitmap? = withContext(Dispatchers.IO) {
        val key = "${track.id}:${track.albumId}:$maxDimension"
        cache.get(key)?.let { return@withContext it }
        val bitmap = readEmbeddedPicture(track, maxDimension) ?: readAlbumArt(track, maxDimension)
        if (bitmap != null) cache.put(key, bitmap)
        bitmap
    }

    private fun readEmbeddedPicture(track: Track, maxDimension: Int): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(appContext, track.uri.toUri())
            retriever.embeddedPicture?.let { decodeSampled(it, maxDimension) }
        } catch (_: RuntimeException) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun readAlbumArt(track: Track, maxDimension: Int): Bitmap? {
        if (track.coverUri.isBlank()) return null
        return try {
            appContext.contentResolver.openInputStream(track.coverUri.toUri())?.use { input ->
                decodeSampled(input.readBytes(), maxDimension)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeSampled(data: ByteArray, maxDimension: Int): Bitmap? {
        if (data.isEmpty()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(data, 0, data.size, bounds)
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeByteArray(data, 0, data.size, options)
    }

    private fun sampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var sample = 1
        while (width / (sample * 2) >= maxDimension && height / (sample * 2) >= maxDimension) {
            sample *= 2
        }
        return sample
    }

    private fun cacheSize(): Int = (Runtime.getRuntime().maxMemory() / 1024L / 8L)
        .coerceIn(1024L, 32_768L)
        .toInt()
}
