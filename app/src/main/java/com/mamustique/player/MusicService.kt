package com.mamustique.player

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.mamustique.MainActivity
import com.mamustique.MaMusiqueApplication
import com.mamustique.data.model.EqualizerSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class MusicService : MediaSessionService() {
    private lateinit var player: ExoPlayer
    private var mediaSession: MediaSession? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val equalizerController = EqualizerController()
    private lateinit var crossfadeController: CrossfadeController
    private lateinit var sleepTimer: SleepTimerController

    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()
        player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        crossfadeController = CrossfadeController(player)
        sleepTimer = SleepTimerController { player.pause() }
        player.addListener(ServicePlayerListener())
        val sessionIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionIntent)
            .build()
        serviceScope.launch {
            val container = (application as MaMusiqueApplication).container
            container.settingsRepository.settings.collect { settings ->
                player.playbackParameters = PlaybackParameters(settings.playbackSpeed, 1.0f)
                crossfadeController.setDuration(settings.crossfadeMs)
                equalizerController.apply(player.audioSessionId, settings.equalizer)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val currentIntent = intent
        if (currentIntent != null) {
            when (currentIntent.action) {
                ACTION_SLEEP_TIMER -> {
                    if (currentIntent.getBooleanExtra(EXTRA_END_OF_TRACK, false)) {
                        sleepTimer.startAtEndOfTrack()
                    } else {
                        sleepTimer.start(currentIntent.getIntExtra(EXTRA_MINUTES, 0))
                    }
                }
                ACTION_CANCEL_SLEEP_TIMER -> sleepTimer.cancel()
                ACTION_APPLY_EQUALIZER -> {
                    val settings = EqualizerSettings(
                        enabled = currentIntent.getBooleanExtra(EXTRA_EQUALIZER_ENABLED, false),
                        preset = currentIntent.getStringExtra(EXTRA_EQUALIZER_PRESET) ?: "Personnalisé",
                        bands = currentIntent.getIntArrayExtra(EXTRA_EQUALIZER_BANDS)?.toList() ?: List(5) { 0 },
                    )
                    equalizerController.apply(player.audioSessionId, settings)
                }
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        serviceScope.cancel()
        sleepTimer.cancel()
        crossfadeController.release()
        equalizerController.release()
        mediaSession?.release()
        mediaSession = null
        player.release()
        super.onDestroy()
    }

    private inner class ServicePlayerListener : Player.Listener {
        override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
            crossfadeController.onTrackChanged()
            if (mediaItem == null || reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) return
            val trackId = mediaItem.mediaId.toLongOrNull() ?: return
            serviceScope.launch {
                (application as MaMusiqueApplication).container.musicRepository.recordPlay(trackId)
            }
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) {
            if (sleepTimer.endOfTrack && reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION) {
                player.pause()
                player.seekTo(oldPosition.mediaItemIndex, oldPosition.positionMs)
                sleepTimer.cancel()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val nextIndex = player.currentMediaItemIndex + 1
            if (nextIndex < player.mediaItemCount) {
                player.seekTo(nextIndex, 0L)
                player.prepare()
                player.play()
            } else {
                player.pause()
            }
        }
    }

    companion object {
        const val ACTION_SLEEP_TIMER = "com.mamustique.action.SLEEP_TIMER"
        const val ACTION_CANCEL_SLEEP_TIMER = "com.mamustique.action.CANCEL_SLEEP_TIMER"
        const val ACTION_APPLY_EQUALIZER = "com.mamustique.action.APPLY_EQUALIZER"
        const val EXTRA_MINUTES = "minutes"
        const val EXTRA_END_OF_TRACK = "end_of_track"
        const val EXTRA_EQUALIZER_ENABLED = "equalizer_enabled"
        const val EXTRA_EQUALIZER_PRESET = "equalizer_preset"
        const val EXTRA_EQUALIZER_BANDS = "equalizer_bands"
    }
}
