package com.mamustique.data.model

enum class AppTheme {
    DARK,
    LIGHT,
    SYSTEM,
}

enum class RepeatMode {
    OFF,
    ONE,
    ALL,
}

data class EqualizerSettings(
    val enabled: Boolean = false,
    val preset: String = "Personnalisé",
    val bands: List<Int> = List(5) { 0 },
) {
    init {
        require(bands.size == 5) { "L'égaliseur MaMusique utilise cinq bandes" }
    }
}

data class AppSettings(
    val theme: AppTheme = AppTheme.DARK,
    val dynamicColors: Boolean = false,
    val crossfadeMs: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val equalizer: EqualizerSettings = EqualizerSettings(),
)

data class PlayerUiState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val playbackSpeed: Float = 1.0f,
    val errorMessage: String? = null,
    val sleepRemainingMs: Long? = null,
    val sleepEndOfTrack: Boolean = false,
)
