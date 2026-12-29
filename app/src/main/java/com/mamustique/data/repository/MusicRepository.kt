package com.mamustique.data.repository

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.room.withTransaction
import com.mamustique.data.local.MusicDatabase
import com.mamustique.data.local.PlayHistoryEntity
import com.mamustique.data.local.PlaylistEntity
import com.mamustique.data.local.PlaylistTrackEntity
import com.mamustique.data.local.toEntity
import com.mamustique.data.local.toTrack
import com.mamustique.data.model.HistoryEntry
import com.mamustique.data.model.Playlist
import com.mamustique.data.model.TopTrack
import com.mamustique.data.model.Track
import com.mamustique.util.DailyMixGenerator
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class MusicRepository(context: Context, val database: MusicDatabase) {
    private val appContext = context.applicationContext
    private val scanner = MusicScanner(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val scanMutex = Mutex()
    private var observer: ContentObserver? = null
    private var pendingScan: Job? = null
    private val scanning = MutableStateFlow(false)

    val isScanning: StateFlow<Boolean> = scanning

    val tracks: Flow<List<Track>> = database.trackDao().observeAll()
        .map { entities -> entities.map { it.toTrack() } }

    val playlists: Flow<List<Playlist>> = combine(
        database.playlistDao().observePlaylists(),
        database.playlistDao().observeAllTracks(),
        tracks,
    ) { entities, relations, allTracks ->
        val tracksById = allTracks.associateBy { it.id }
        val relationsByPlaylist = relations.groupBy { it.playlistId }
        entities.map { entity ->
            Playlist(
                id = entity.id,
                name = entity.name,
                createdAt = entity.createdAt,
                updatedAt = entity.updatedAt,
                tracks = relationsByPlaylist[entity.id].orEmpty()
                    .sortedBy { it.position }
                    .mapNotNull { tracksById[it.trackId] },
            )
        }
    }

    val recentHistory: Flow<List<HistoryEntry>> = combine(
        database.historyDao().observeRecent(100),
        tracks,
    ) { entries, allTracks ->
        val tracksById = allTracks.associateBy { it.id }
        entries.mapNotNull { entry ->
            tracksById[entry.trackId]?.let { HistoryEntry(it, entry.playedAt) }
        }
    }

    val topTracks: Flow<List<TopTrack>> = combine(
        database.historyDao().observeTop(100),
        tracks,
    ) { counts, allTracks ->
        val tracksById = allTracks.associateBy { it.id }
        counts.mapNotNull { count ->
            tracksById[count.trackId]?.let { TopTrack(it, count.playCount, count.lastPlayedAt) }
        }
    }

    fun startAutoScan() {
        if (observer != null) return
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val contentObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                pendingScan?.cancel()
                pendingScan = scope.launch {
                    delay(750)
                    runCatching { scanNow() }
                }
            }
        }
        observer = contentObserver
        appContext.contentResolver.registerContentObserver(collection, true, contentObserver)
    }

    fun stopAutoScan() {
        observer?.let { appContext.contentResolver.unregisterContentObserver(it) }
        observer = null
        pendingScan?.cancel()
    }

    suspend fun scanNow(): Int = scanMutex.withLock {
        scanning.value = true
        try {
            val scanned = scanner.scan()
            database.withTransaction {
                database.trackDao().deleteAll()
                database.trackDao().insertAll(scanned.map { it.toEntity() })
            }
            scanned.size
        } finally {
            scanning.value = false
        }
    }

    suspend fun createPlaylist(name: String): Long {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Le nom de la playlist est vide" }
        val now = System.currentTimeMillis()
        return database.playlistDao().insert(PlaylistEntity(name = cleanName, createdAt = now, updatedAt = now))
    }

    suspend fun renamePlaylist(playlistId: Long, name: String) {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Le nom de la playlist est vide" }
        database.playlistDao().updateName(playlistId, cleanName, System.currentTimeMillis())
    }

    suspend fun deletePlaylist(playlistId: Long) {
        database.playlistDao().getById(playlistId)?.let { database.playlistDao().delete(it) }
    }

    suspend fun addToPlaylist(playlistId: Long, trackId: Long): Boolean =
        database.withTransaction {
            val position = database.playlistDao().nextPosition(playlistId)
            val inserted = database.playlistDao().insertTrack(
                PlaylistTrackEntity(
                    playlistId = playlistId,
                    trackId = trackId,
                    position = position,
                    addedAt = System.currentTimeMillis(),
                ),
            )
            database.playlistDao().touch(playlistId, System.currentTimeMillis())
            inserted != -1L
        }

    suspend fun removeFromPlaylist(playlistId: Long, trackId: Long) {
        database.playlistDao().deleteTrack(playlistId, trackId)
        database.playlistDao().touch(playlistId, System.currentTimeMillis())
    }

    suspend fun recordPlay(trackId: Long, durationListenedMs: Long = 0L) {
        database.historyDao().insert(
            PlayHistoryEntity(
                trackId = trackId,
                playedAt = System.currentTimeMillis(),
                durationListenedMs = durationListenedMs,
            ),
        )
    }

    suspend fun clearHistory() {
        database.historyDao().clear()
    }

    suspend fun dailyMix(): List<Track> {
        val allTracks = tracks.first()
        val since = LocalDate.now().minusDays(30).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val counts = database.historyDao().topSince(since)
        return DailyMixGenerator.generate(allTracks, counts)
    }

    fun close() {
        stopAutoScan()
        scope.cancel()
    }
}
