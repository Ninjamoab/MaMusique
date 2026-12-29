package com.mamustique.player

import android.media.audiofx.Equalizer
import com.mamustique.data.model.EqualizerSettings

class EqualizerController {
    private var equalizer: Equalizer? = null
    private var audioSessionId: Int = -1

    fun apply(sessionId: Int, settings: EqualizerSettings) {
        try {
            if (equalizer == null || audioSessionId != sessionId) {
                equalizer?.release()
                equalizer = Equalizer(0, sessionId)
                audioSessionId = sessionId
            }
            val effect = equalizer ?: return
            effect.enabled = false
            val range = effect.bandLevelRange
            val minLevel = range[0].toInt()
            val maxLevel = range[1].toInt()
            val bandCount = effect.numberOfBands.toInt()
            settings.bands.take(bandCount).forEachIndexed { index, level ->
                val millibels = (level * 100).coerceIn(minLevel, maxLevel)
                effect.setBandLevel(index.toShort(), millibels.toShort())
            }
            effect.enabled = settings.enabled
        } catch (_: Exception) {
            equalizer = null
            audioSessionId = -1
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        equalizer = null
        audioSessionId = -1
    }
}
