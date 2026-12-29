package com.mamustique.player

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer

class CrossfadeController(private val player: ExoPlayer) {
    private val handler = Handler(Looper.getMainLooper())
    private var durationMs: Int = 0
    private var fadeInStartedAt: Long = 0L
    private var running = false

    private val tick = object : Runnable {
        override fun run() {
            updateVolume()
            if (running) handler.postDelayed(this, 50L)
        }
    }

    fun setDuration(durationMs: Int) {
        this.durationMs = durationMs.coerceIn(0, 10_000)
        if (this.durationMs == 0) {
            stop()
            player.volume = 1.0f
        } else if (!running) {
            running = true
            handler.post(tick)
        }
    }

    fun onTrackChanged() {
        if (durationMs > 0) {
            fadeInStartedAt = SystemClock.elapsedRealtime()
            player.volume = 0.0f
        }
    }

    fun release() {
        stop()
        player.volume = 1.0f
    }

    private fun updateVolume() {
        if (durationMs <= 0) return
        val now = SystemClock.elapsedRealtime()
        if (fadeInStartedAt > 0L) {
            val fraction = (now - fadeInStartedAt).toFloat() / durationMs
            player.volume = fraction.coerceIn(0.0f, 1.0f)
            if (fraction >= 1.0f) fadeInStartedAt = 0L
            return
        }
        val trackDuration = player.duration
        if (!player.isPlaying || trackDuration <= 0L || trackDuration == C.TIME_UNSET) return
        val remaining = trackDuration - player.currentPosition
        if (remaining in 0L..durationMs.toLong()) {
            player.volume = (remaining.toFloat() / durationMs).coerceIn(0.0f, 1.0f)
        } else if (player.volume < 1.0f) {
            player.volume = 1.0f
        }
    }

    private fun stop() {
        running = false
        fadeInStartedAt = 0L
        handler.removeCallbacks(tick)
    }
}
