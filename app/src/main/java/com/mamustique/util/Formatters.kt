package com.mamustique.util

import java.util.Locale

object Formatters {
    fun duration(durationMs: Long): String {
        val totalSeconds = durationMs.coerceAtLeast(0L) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
        }
    }

    fun bitrate(bitrate: Int): String =
        if (bitrate <= 0) "Bitrate inconnu" else "${bitrate / 1000} kbit/s"

    fun speed(speed: Float): String = String.format(Locale.getDefault(), "%.2fx", speed)
}
