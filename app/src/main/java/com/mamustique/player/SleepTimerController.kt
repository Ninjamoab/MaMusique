package com.mamustique.player

import android.os.Handler
import android.os.Looper

class SleepTimerController(private val onTimeout: () -> Unit) {
    private val handler = Handler(Looper.getMainLooper())
    private var timeout: Runnable? = null
    var endOfTrack: Boolean = false
        private set

    fun start(minutes: Int) {
        cancel()
        val delayMs = minutes.coerceAtLeast(1) * 60_000L
        val runnable = Runnable {
            timeout = null
            endOfTrack = false
            onTimeout()
        }
        timeout = runnable
        handler.postDelayed(runnable, delayMs)
    }

    fun startAtEndOfTrack() {
        cancel()
        endOfTrack = true
    }

    fun cancel() {
        timeout?.let(handler::removeCallbacks)
        timeout = null
        endOfTrack = false
    }
}
