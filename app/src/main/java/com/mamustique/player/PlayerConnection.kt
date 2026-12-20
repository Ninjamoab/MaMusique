package com.mamustique.player

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.mamustique.data.model.EqualizerSettings
import com.mamustique.data.model.PlayerUiState
import com.mamustique.data.model.RepeatMode
import com.mamustique.data.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class PlayerConnection(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mutableState = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = mutableState

    private var controller: MediaController? = null
    private var libraryTracks: List<Track> = emptyList()
    private var pendingPlay: PendingPlay? = null
    private var positionJob: Job? = null
    private var sleepJob: Job? = null

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            mutableState.value = mutableState.value.copy(isPlaying = isPlaying)
            refresh()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            refresh()
        }

        override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
            mutableState.value = mutableState.value.copy(errorMessage = null)
            refresh()
        }

        override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
            refresh()
        }

        override fun onPositionDiscontinuity(reason: Int) {
            refresh()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            refresh()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            refresh()
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            refresh()
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            mutableState.value = mutableState.value.copy(
                errorMessage = error.message ?: "Fichier audio illisible",
            )
            refresh()
        }
    }

    fun connect() {
        if (controller != null) return
        val token = SessionToken(
            appContext,
            ComponentName(appContext, MusicService::class.java),
        )
        val future = MediaController.Builder(appContext, token).buildAsync()
        future.addListener(
            {
                try {
                    val connectedController = future.get()
                    controller = connectedController
                    connectedController.addListener(listener)
                    refresh()
                    positionJob = scope.launch {
                        while (isActive) {
                            refreshPosition()
                            delay(500)
                        }
                    }
                    pendingPlay?.let { pending ->
                        pendingPlay = null
                        playTracks(pending.tracks, pending.startTrackId)
                    }
                } catch (error: Exception) {
                    mutableState.value = mutableState.value.copy(
                        errorMessage = "Le service de lecture est indisponible",
                    )
                }
            },
            ContextCompat.getMainExecutor(appContext),
        )
    }

    fun setLibraryTracks(tracks: List<Track>) {
        libraryTracks = tracks
        refresh()
    }

    fun playTracks(tracks: List<Track>, startTrackId: Long? = null) {
        val distinctTracks = tracks.distinctBy { it.id }
        if (distinctTracks.isEmpty()) return
        val activeController = controller
        if (activeController == null) {
            pendingPlay = PendingPlay(distinctTracks, startTrackId)
            connect()
            return
        }
        val startIndex = startTrackId
            ?.let { id -> distinctTracks.indexOfFirst { it.id == id } }
            ?.takeIf { it >= 0 }
            ?: 0
        activeController.setMediaItems(distinctTracks.map { it.toMediaItem() }, startIndex, 0L)
        activeController.prepare()
        activeController.play()
    }

    fun togglePlay() {
        val activeController = controller ?: return
        if (activeController.isPlaying) {
            activeController.pause()
        } else {
            if (activeController.playbackState == Player.STATE_IDLE) activeController.prepare()
            activeController.play()
        }
    }

    fun playNext() {
        controller?.seekToNextMediaItem()
    }

    fun playPrevious() {
        val activeController = controller ?: return
        if (activeController.currentPosition > 3_000L) {
            activeController.seekTo(0L)
        } else {
            activeController.seekToPreviousMediaItem()
        }
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
    }

    fun jumpTo(index: Int) {
        val activeController = controller ?: return
        if (index in 0 until activeController.mediaItemCount) {
            activeController.seekTo(index, 0L)
        }
    }

    fun setShuffle(enabled: Boolean) {
        controller?.setShuffleModeEnabled(enabled)
    }

    fun cycleRepeat() {
        val nextMode = when (mutableState.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        val playerMode = when (nextMode) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
        controller?.setRepeatMode(playerMode)
    }

    fun setSpeed(speed: Float) {
        controller?.setPlaybackParameters(PlaybackParameters(speed.coerceIn(0.5f, 2.0f), 1.0f))
    }

    fun setSleepTimer(minutes: Int?, endOfTrack: Boolean = false) {
        if (minutes == null && !endOfTrack) {
            cancelSleepTimer()
            return
        }
        sendServiceAction(MusicService.ACTION_SLEEP_TIMER) { intent ->
            intent.putExtra(MusicService.EXTRA_END_OF_TRACK, endOfTrack)
            if (minutes != null) intent.putExtra(MusicService.EXTRA_MINUTES, minutes)
        }
        sleepJob?.cancel()
        if (endOfTrack) {
            mutableState.value = mutableState.value.copy(
                sleepRemainingMs = null,
                sleepEndOfTrack = true,
            )
            return
        }
        val durationMs = (minutes ?: 0) * 60_000L
        val deadline = SystemClock.elapsedRealtime() + durationMs
        sleepJob = scope.launch {
            while (isActive) {
                val remaining = deadline - SystemClock.elapsedRealtime()
                if (remaining <= 0L) {
                    controller?.pause()
                    mutableState.value = mutableState.value.copy(
                        sleepRemainingMs = null,
                        sleepEndOfTrack = false,
                    )
                    break
                }
                mutableState.value = mutableState.value.copy(
                    sleepRemainingMs = remaining,
                    sleepEndOfTrack = false,
                )
                delay(1_000L)
            }
        }
    }

    fun cancelSleepTimer() {
        sendServiceAction(MusicService.ACTION_CANCEL_SLEEP_TIMER)
        sleepJob?.cancel()
        sleepJob = null
        mutableState.value = mutableState.value.copy(
            sleepRemainingMs = null,
            sleepEndOfTrack = false,
        )
    }

    fun applyEqualizer(settings: EqualizerSettings) {
        sendServiceAction(MusicService.ACTION_APPLY_EQUALIZER) { intent ->
            intent.putExtra(MusicService.EXTRA_EQUALIZER_ENABLED, settings.enabled)
            intent.putExtra(MusicService.EXTRA_EQUALIZER_PRESET, settings.preset)
            intent.putExtra(MusicService.EXTRA_EQUALIZER_BANDS, settings.bands.toIntArray())
        }
    }

    fun clearError() {
        mutableState.value = mutableState.value.copy(errorMessage = null)
    }

    fun close() {
        positionJob?.cancel()
        sleepJob?.cancel()
        scope.cancel()
        controller?.removeListener(listener)
        controller?.release()
        controller = null
    }

    private fun refresh() {
        val activeController = controller ?: return
        val tracksById = libraryTracks.associateBy { it.id }
        val queue = (0 until activeController.mediaItemCount).map { index ->
            val item = activeController.getMediaItemAt(index)
            val id = item.mediaId.toLongOrNull()
            (if (id != null) tracksById[id] else null) ?: item.toTrack()
        }
        val currentItem = activeController.currentMediaItem
        val currentId = currentItem?.mediaId?.toLongOrNull()
        val currentTrack = currentItem?.let { item ->
            (if (currentId != null) tracksById[currentId] else null)
                ?: item.toTrack(activeController.duration.coerceAtLeast(0L))
        }
        val duration = activeController.duration
            .takeIf { it > 0L && it != C.TIME_UNSET }
            ?: currentTrack?.durationMs
            ?: 0L
        mutableState.value = mutableState.value.copy(
            currentTrack = currentTrack,
            queue = queue,
            currentIndex = activeController.currentMediaItemIndex,
            isPlaying = activeController.isPlaying,
            isBuffering = activeController.playbackState == Player.STATE_BUFFERING,
            positionMs = activeController.currentPosition.coerceAtLeast(0L),
            durationMs = duration,
            shuffleEnabled = activeController.shuffleModeEnabled,
            repeatMode = when (activeController.repeatMode) {
                Player.REPEAT_MODE_ONE -> RepeatMode.ONE
                Player.REPEAT_MODE_ALL -> RepeatMode.ALL
                else -> RepeatMode.OFF
            },
            playbackSpeed = activeController.playbackParameters.speed,
        )
    }

    private fun refreshPosition() {
        val activeController = controller ?: return
        mutableState.value = mutableState.value.copy(
            positionMs = activeController.currentPosition.coerceAtLeast(0L),
            durationMs = activeController.duration
                .takeIf { it > 0L && it != C.TIME_UNSET }
                ?: mutableState.value.durationMs,
            isPlaying = activeController.isPlaying,
            isBuffering = activeController.playbackState == Player.STATE_BUFFERING,
        )
    }

    private fun sendServiceAction(action: String, configure: (Intent) -> Unit = {}) {
        val intent = Intent(appContext, MusicService::class.java).setAction(action)
        configure(intent)
        try {
            appContext.startService(intent)
        } catch (error: RuntimeException) {
            mutableState.value = mutableState.value.copy(
                errorMessage = "Impossible de contacter le service de lecture",
            )
        }
    }

    private data class PendingPlay(
        val tracks: List<Track>,
        val startTrackId: Long?,
    )
}
