package com.mamustique.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mamustique.ui.components.MiniPlayer
import com.mamustique.ui.components.VibeNavigationBar
import com.mamustique.ui.components.VibeNavigationDestination
import com.mamustique.ui.screens.LibraryScreen
import com.mamustique.ui.screens.PlayerScreen
import com.mamustique.ui.screens.PlaylistsScreen
import com.mamustique.ui.screens.SettingsScreen

@Composable
fun MaMusiqueApp(viewModel: AppViewModel) {
    val tracks by viewModel.tracks.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val recentHistory by viewModel.recentHistory.collectAsStateWithLifecycle()
    val topTracks by viewModel.topTracks.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    val destinations = remember {
        listOf(
            VibeNavigationDestination("Bibliothèque", Icons.Filled.LibraryMusic),
            VibeNavigationDestination("Playlists", Icons.AutoMirrored.Filled.QueueMusic),
            VibeNavigationDestination("Lecteur", Icons.Filled.PlayCircle),
            VibeNavigationDestination("Réglages", Icons.Filled.Settings),
        )
    }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.dismissMessage()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
                if (playerState.currentTrack != null && selectedTab != 2) {
                    MiniPlayer(
                        state = playerState,
                        onOpenPlayer = { selectedTab = 2 },
                        onTogglePlay = viewModel::togglePlay,
                        onNext = viewModel::playNext,
                        onPrevious = viewModel::playPrevious,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
                VibeNavigationBar(
                    destinations = destinations,
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it },
                )
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (selectedTab) {
                0 -> LibraryScreen(
                    tracks = tracks,
                    playlists = playlists,
                    query = query,
                    onQueryChange = viewModel::onQueryChange,
                    isScanning = isScanning,
                    onScan = viewModel::scanNow,
                    onPlayTracks = viewModel::playTracks,
                    onAddToPlaylist = viewModel::addToPlaylist,
                )
                1 -> PlaylistsScreen(
                    playlists = playlists,
                    recentHistory = recentHistory,
                    topTracks = topTracks,
                    onCreatePlaylist = viewModel::createPlaylist,
                    onRenamePlaylist = viewModel::renamePlaylist,
                    onDeletePlaylist = viewModel::deletePlaylist,
                    onRemoveFromPlaylist = viewModel::removeFromPlaylist,
                    onAddToPlaylist = viewModel::addToPlaylist,
                    onPlayTracks = viewModel::playTracks,
                    onPlayDailyMix = viewModel::playDailyMix,
                    onClearHistory = viewModel::clearHistory,
                )
                2 -> PlayerScreen(
                    state = playerState,
                    onTogglePlay = viewModel::togglePlay,
                    onNext = viewModel::playNext,
                    onPrevious = viewModel::playPrevious,
                    onSeek = viewModel::seekTo,
                    onShuffle = viewModel::setShuffle,
                    onRepeat = viewModel::cycleRepeat,
                    onSpeed = viewModel::setSpeed,
                    onSleepTimer = { minutes, endOfTrack -> viewModel.setSleepTimer(minutes, endOfTrack) },
                    onCancelSleep = viewModel::cancelSleepTimer,
                    onJumpTo = viewModel::jumpTo,
                    onOpenLibrary = { selectedTab = 0 },
                    onOpenEqualizer = { selectedTab = 3 },
                    onDismissError = viewModel::clearPlayerError,
                )
                3 -> SettingsScreen(
                    settings = settings,
                    trackCount = tracks.size,
                    isScanning = isScanning,
                    onScan = viewModel::scanNow,
                    onTheme = viewModel::setTheme,
                    onDynamicColors = viewModel::setDynamicColors,
                    onCrossfade = viewModel::setCrossfade,
                    onSpeed = viewModel::setSpeed,
                    onEqualizer = viewModel::setEqualizer,
                )
            }
        }
    }
}
