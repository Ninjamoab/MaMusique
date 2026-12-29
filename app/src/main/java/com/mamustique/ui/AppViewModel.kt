package com.mamustique.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mamustique.MaMusiqueApplication
import com.mamustique.data.model.AppSettings
import com.mamustique.data.model.AppTheme
import com.mamustique.data.model.EqualizerSettings
import com.mamustique.data.model.HistoryEntry
import com.mamustique.data.model.PlayerUiState
import com.mamustique.data.model.Playlist
import com.mamustique.data.model.TopTrack
import com.mamustique.data.model.Track
import com.mamustique.data.repository.EqualizerPresets
import com.mamustique.data.repository.MusicRepository
import com.mamustique.data.repository.SettingsRepository
import com.mamustique.player.PlayerConnection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AppViewModel(
    application: Application,
    private val musicRepository: MusicRepository,
    private val settingsRepository: SettingsRepository,
) : AndroidViewModel(application) {
    private val playerConnection = PlayerConnection(application)
    private val _tracks = MutableStateFlow<List<Track>>(emptyList())
    val tracks: StateFlow<List<Track>> = _tracks
    private val _playlists = MutableStateFlow<List<Playlist>>(emptyList())
    val playlists: StateFlow<List<Playlist>> = _playlists
    private val _recentHistory = MutableStateFlow<List<HistoryEntry>>(emptyList())
    val recentHistory: StateFlow<List<HistoryEntry>> = _recentHistory
    private val _topTracks = MutableStateFlow<List<TopTrack>>(emptyList())
    val topTracks: StateFlow<List<TopTrack>> = _topTracks
    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    val playerState: StateFlow<PlayerUiState> = playerConnection.state
    val isScanning: StateFlow<Boolean> = musicRepository.isScanning

    init {
        playerConnection.connect()
        viewModelScope.launch {
            musicRepository.tracks.collect { tracks ->
                _tracks.value = tracks
                playerConnection.setLibraryTracks(tracks)
            }
        }
        viewModelScope.launch {
            musicRepository.playlists.collect { _playlists.value = it }
        }
        viewModelScope.launch {
            musicRepository.recentHistory.collect { _recentHistory.value = it }
        }
        viewModelScope.launch {
            musicRepository.topTracks.collect { _topTracks.value = it }
        }
        viewModelScope.launch {
            settingsRepository.settings.collect { _settings.value = it }
        }
    }

    fun startLibrary() {
        viewModelScope.launch {
            try {
                val count = musicRepository.scanNow()
                musicRepository.startAutoScan()
                _message.value = if (count == 0) {
                    "Aucun fichier audio trouvé sur ce téléphone"
                } else {
                    "$count titre${if (count > 1) "s" else ""} indexé${if (count > 1) "s" else ""}"
                }
            } catch (error: SecurityException) {
                _message.value = "Autorisation audio refusée : impossible de scanner la bibliothèque"
            } catch (error: Exception) {
                _message.value = "Le scan a échoué : ${error.message ?: "erreur inconnue"}"
            }
        }
    }

    fun scanNow() {
        viewModelScope.launch {
            try {
                val count = musicRepository.scanNow()
                _message.value = "$count titre${if (count > 1) "s" else ""} trouvé${if (count > 1) "s" else ""}"
            } catch (error: SecurityException) {
                _message.value = "Autorisation audio refusée"
            } catch (error: Exception) {
                _message.value = "Le scan a échoué : ${error.message ?: "erreur inconnue"}"
            }
        }
    }

    fun onQueryChange(value: String) {
        _query.value = value
    }

    fun playTracks(tracks: List<Track>, startTrackId: Long? = null) {
        playerConnection.playTracks(tracks, startTrackId)
    }

    fun togglePlay() = playerConnection.togglePlay()
    fun playNext() = playerConnection.playNext()
    fun playPrevious() = playerConnection.playPrevious()
    fun seekTo(positionMs: Long) = playerConnection.seekTo(positionMs)
    fun jumpTo(index: Int) = playerConnection.jumpTo(index)
    fun setShuffle(enabled: Boolean) = playerConnection.setShuffle(enabled)
    fun cycleRepeat() = playerConnection.cycleRepeat()
    fun clearPlayerError() = playerConnection.clearError()

    fun setSpeed(speed: Float) {
        playerConnection.setSpeed(speed)
        viewModelScope.launch { settingsRepository.setPlaybackSpeed(speed) }
    }

    fun setSleepTimer(minutes: Int?, endOfTrack: Boolean = false) =
        playerConnection.setSleepTimer(minutes, endOfTrack)

    fun cancelSleepTimer() = playerConnection.cancelSleepTimer()

    fun playDailyMix() {
        viewModelScope.launch {
            val mix = musicRepository.dailyMix()
            if (mix.isEmpty()) {
                _message.value = "Ajoutez des titres à la bibliothèque pour créer le mix quotidien"
            } else {
                playerConnection.playTracks(mix)
                _message.value = "Mix quotidien lancé à partir de l'historique local"
            }
        }
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch {
            runCatching { musicRepository.createPlaylist(name) }
                .onSuccess { _message.value = "Playlist créée" }
                .onFailure { _message.value = it.message ?: "Impossible de créer la playlist" }
        }
    }

    fun renamePlaylist(playlistId: Long, name: String) {
        viewModelScope.launch {
            runCatching { musicRepository.renamePlaylist(playlistId, name) }
                .onSuccess { _message.value = "Playlist renommée" }
                .onFailure { _message.value = it.message ?: "Impossible de renommer la playlist" }
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            runCatching { musicRepository.deletePlaylist(playlistId) }
                .onSuccess { _message.value = "Playlist supprimée" }
                .onFailure { _message.value = it.message ?: "Impossible de supprimer la playlist" }
        }
    }

    fun addToPlaylist(playlistId: Long, trackId: Long) {
        viewModelScope.launch {
            runCatching { musicRepository.addToPlaylist(playlistId, trackId) }
                .onSuccess { added ->
                    _message.value = if (added) "Titre ajouté à la playlist" else "Ce titre est déjà dans la playlist"
                }
                .onFailure { _message.value = it.message ?: "Impossible d'ajouter le titre" }
        }
    }

    fun removeFromPlaylist(playlistId: Long, trackId: Long) {
        viewModelScope.launch {
            runCatching { musicRepository.removeFromPlaylist(playlistId, trackId) }
                .onSuccess { _message.value = "Titre retiré de la playlist" }
                .onFailure { _message.value = it.message ?: "Impossible de retirer le titre" }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            musicRepository.clearHistory()
            _message.value = "Historique effacé"
        }
    }

    fun setTheme(theme: AppTheme) {
        viewModelScope.launch { settingsRepository.setTheme(theme) }
    }

    fun setDynamicColors(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDynamicColors(enabled) }
    }

    fun setCrossfade(durationMs: Int) {
        viewModelScope.launch { settingsRepository.setCrossfade(durationMs) }
    }

    fun setEqualizer(settings: EqualizerSettings) {
        playerConnection.applyEqualizer(settings)
        viewModelScope.launch { settingsRepository.setEqualizer(settings) }
    }

    fun setEqualizerPreset(preset: String) {
        val current = _settings.value.equalizer
        val bands = EqualizerPresets.values[preset] ?: current.bands
        setEqualizer(current.copy(preset = preset, bands = bands))
    }

    fun setEqualizerBand(index: Int, level: Int) {
        val current = _settings.value.equalizer
        if (index !in current.bands.indices) return
        val bands = current.bands.toMutableList().apply { this[index] = level.coerceIn(-12, 12) }
        setEqualizer(current.copy(preset = "Personnalisé", bands = bands))
    }

    fun dismissMessage() {
        _message.value = null
    }

    override fun onCleared() {
        playerConnection.close()
        super.onCleared()
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(AppViewModel::class.java))
            val app = application as MaMusiqueApplication
            return AppViewModel(app, app.container.musicRepository, app.container.settingsRepository) as T
        }
    }
}
