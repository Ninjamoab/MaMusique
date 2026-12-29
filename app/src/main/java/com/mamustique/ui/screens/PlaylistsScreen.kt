package com.mamustique.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mamustique.data.model.HistoryEntry
import com.mamustique.data.model.Playlist
import com.mamustique.data.model.TopTrack
import com.mamustique.data.model.Track
import com.mamustique.ui.components.EmptyState
import com.mamustique.ui.components.TrackList
import com.mamustique.ui.components.TrackOptionsDialog
import com.mamustique.ui.components.TrackRow
import com.mamustique.ui.components.VibeButton
import com.mamustique.ui.components.VibeCard
import com.mamustique.ui.components.VibeChip
import com.mamustique.ui.components.VibeIconButton
import com.mamustique.ui.components.VibeLogo
import com.mamustique.ui.components.VibeScreenHeader
import com.mamustique.ui.components.VibeSecondaryButton
import com.mamustique.ui.components.VibeSectionTitle
import com.mamustique.ui.theme.VibeShapes
import java.text.DateFormat
import java.util.Date

private enum class PlaylistTab(val label: String) {
    PLAYLISTS("Playlists"),
    HISTORY("Historique"),
    TOP("Plus joués"),
    MIX("Mix quotidien"),
}

private data class PlaylistDialogState(val id: Long?, val name: String)

@Composable
fun PlaylistsScreen(
    playlists: List<Playlist>,
    recentHistory: List<HistoryEntry>,
    topTracks: List<TopTrack>,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (Long, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onRemoveFromPlaylist: (Long, Long) -> Unit,
    onAddToPlaylist: (Long, Long) -> Unit,
    onPlayTracks: (List<Track>, Long?) -> Unit,
    onPlayDailyMix: () -> Unit,
    onClearHistory: () -> Unit,
) {
    var selectedTab by remember { mutableStateOf(PlaylistTab.PLAYLISTS) }
    var selectedPlaylistId by remember { mutableStateOf<Long?>(null) }
    var dialogState by remember { mutableStateOf<PlaylistDialogState?>(null) }
    var playlistToDelete by remember { mutableStateOf<Playlist?>(null) }
    var selectedTrack by remember { mutableStateOf<Track?>(null) }
    val selectedPlaylist = playlists.firstOrNull { it.id == selectedPlaylistId }
    LaunchedEffect(playlists, selectedPlaylistId) {
        if (selectedPlaylistId != null && selectedPlaylist == null) selectedPlaylistId = null
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        VibeScreenHeader(
            title = "Playlists",
            subtitle = "Vos collections, uniquement sur cet appareil.",
            modifier = Modifier.padding(top = 8.dp),
        )
        LazyRow(
            modifier = Modifier.padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(PlaylistTab.values().toList()) { tab ->
                VibeChip(
                    label = tab.label,
                    selected = selectedTab == tab,
                    onClick = {
                        selectedTab = tab
                        selectedPlaylistId = null
                    },
                )
            }
        }
        when (selectedTab) {
            PlaylistTab.PLAYLISTS -> {
                if (selectedPlaylist != null) {
                    PlaylistDetail(
                        playlist = selectedPlaylist,
                        onBack = { selectedPlaylistId = null },
                        onPlayTracks = onPlayTracks,
                        onTrackMore = { selectedTrack = it },
                        onRemove = { track -> onRemoveFromPlaylist(selectedPlaylist.id, track.id) },
                    )
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        VibeButton(
                            text = "Nouvelle playlist",
                            onClick = { dialogState = PlaylistDialogState(null, "") },
                            icon = Icons.Filled.Add,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        )
                        if (playlists.isEmpty()) {
                            EmptyState(
                                title = "Aucune playlist",
                                description = "Créez une playlist puis ajoutez des titres depuis n'importe quelle vue de la bibliothèque.",
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(top = 12.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(playlists, key = { it.id }) { playlist ->
                                    VibeCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentPadding = PaddingValues(12.dp),
                                        onClick = { selectedPlaylistId = playlist.id },
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(VibeShapes.icon)
                                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                                Text(
                                                    text = playlist.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "${playlist.tracks.size} titre${if (playlist.tracks.size > 1) "s" else ""}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    dialogState = PlaylistDialogState(playlist.id, playlist.name)
                                                },
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Edit,
                                                    contentDescription = "Renommer ${playlist.name}",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            IconButton(onClick = { playlistToDelete = playlist }) {
                                                Icon(
                                                    imageVector = Icons.Filled.Delete,
                                                    contentDescription = "Supprimer ${playlist.name}",
                                                    tint = MaterialTheme.colorScheme.error,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            PlaylistTab.HISTORY -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        VibeSectionTitle(
                            text = "DERNIÈRES ÉCOUTES",
                            modifier = Modifier.weight(1f),
                        )
                        VibeSecondaryButton(
                            text = "Effacer",
                            onClick = onClearHistory,
                            enabled = recentHistory.isNotEmpty(),
                        )
                    }
                    if (recentHistory.isEmpty()) {
                        EmptyState(
                            title = "Historique vide",
                            description = "Les titres lus apparaîtront ici, uniquement sur cet appareil.",
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 12.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            itemsIndexed(
                                items = recentHistory,
                                key = { index, entry -> "${entry.playedAt}-$index-${entry.track.id}" },
                            ) { _, entry ->
                                TrackRow(
                                    track = entry.track,
                                    onClick = { onPlayTracks(recentHistory.map { it.track }, entry.track.id) },
                                    onMore = { selectedTrack = entry.track },
                                    trailingText = DateFormat.getDateTimeInstance(
                                        DateFormat.SHORT,
                                        DateFormat.SHORT,
                                    ).format(Date(entry.playedAt)),
                                )
                            }
                        }
                    }
                }
            }
            PlaylistTab.TOP -> {
                if (topTracks.isEmpty()) {
                    EmptyState(
                        title = "Pas encore de statistiques",
                        description = "Les titres les plus écoutés seront classés ici.",
                    )
                } else {
                    TrackList(
                        tracks = topTracks.map { it.track },
                        onTrackClick = { onPlayTracks(topTracks.map { top -> top.track }, it.id) },
                        onTrackMore = { selectedTrack = it },
                        trailingText = { track ->
                            "${topTracks.firstOrNull { it.track.id == track.id }?.playCount ?: 0} lectures"
                        },
                        modifier = Modifier.fillMaxSize().padding(top = 8.dp),
                        contentPadding = PaddingValues(bottom = 12.dp),
                    )
                }
            }
            PlaylistTab.MIX -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    VibeCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(24.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            VibeLogo(size = 72.dp)
                            VibeSectionTitle(
                                text = "GÉNÉRÉ SUR CET APPAREIL",
                                modifier = Modifier.padding(top = 20.dp),
                            )
                            Text(
                                text = "Mix quotidien",
                                style = MaterialTheme.typography.headlineMedium,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                            Text(
                                text = "Une sélection de 30 titres générée à partir de vos écoutes des 30 derniers jours. Aucun serveur, aucun compte.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 16.dp),
                            )
                            VibeButton(
                                text = "Lancer le mix",
                                onClick = onPlayDailyMix,
                                icon = Icons.Filled.PlayArrow,
                            )
                        }
                    }
                }
            }
        }
    }

    dialogState?.let { state ->
        PlaylistFormDialog(
            title = if (state.id == null) "Nouvelle playlist" else "Renommer la playlist",
            initialName = state.name,
            onDismiss = { dialogState = null },
            onConfirm = { name ->
                if (state.id == null) onCreatePlaylist(name) else onRenamePlaylist(state.id, name)
                dialogState = null
            },
        )
    }
    playlistToDelete?.let { playlist ->
        AlertDialog(
            onDismissRequest = { playlistToDelete = null },
            shape = VibeShapes.dialog,
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            title = { Text("Supprimer ${playlist.name} ?") },
            text = { Text("Les titres resteront dans la bibliothèque. Cette action est définitive.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePlaylist(playlist.id)
                        playlistToDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) { Text("Supprimer") }
            },
            dismissButton = {
                TextButton(onClick = { playlistToDelete = null }) { Text("Annuler") }
            },
        )
    }
    if (selectedPlaylist != null && selectedTrack != null) {
        AlertDialog(
            onDismissRequest = { selectedTrack = null },
            shape = VibeShapes.dialog,
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            title = { Text(selectedTrack!!.displayTitle) },
            text = { Text("Que voulez-vous faire dans ${selectedPlaylist.name} ?") },
            confirmButton = {
                TextButton(onClick = {
                    onRemoveFromPlaylist(selectedPlaylist.id, selectedTrack!!.id)
                    selectedTrack = null
                }) { Text("Retirer de la playlist") }
            },
            dismissButton = {
                TextButton(onClick = { selectedTrack = null }) { Text("Annuler") }
            },
        )
    } else {
        TrackOptionsDialog(
            track = selectedTrack,
            playlists = playlists,
            onDismiss = { selectedTrack = null },
            onPlay = { track ->
                val queue = when (selectedTab) {
                    PlaylistTab.HISTORY -> recentHistory.map { it.track }
                    PlaylistTab.TOP -> topTracks.map { it.track }
                    else -> selectedPlaylist?.tracks.orEmpty()
                }
                onPlayTracks(queue, track.id)
            },
            onAddToPlaylist = onAddToPlaylist,
        )
    }
}

@Composable
private fun PlaylistDetail(
    playlist: Playlist,
    onBack: () -> Unit,
    onPlayTracks: (List<Track>, Long?) -> Unit,
    onTrackMore: (Track) -> Unit,
    onRemove: (Track) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VibeIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Retour",
                onClick = onBack,
                size = 42.dp,
            )
            Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                VibeSectionTitle(text = "PLAYLIST")
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            VibeIconButton(
                icon = Icons.Filled.PlayArrow,
                contentDescription = "Lire la playlist",
                onClick = { onPlayTracks(playlist.tracks, null) },
                enabled = playlist.tracks.isNotEmpty(),
                selected = true,
                size = 48.dp,
            )
        }
        if (playlist.tracks.isEmpty()) {
            EmptyState(
                title = "Playlist vide",
                description = "Utilisez le menu ⋮ d'un titre pour l'ajouter ici.",
            )
        } else {
            TrackList(
                tracks = playlist.tracks,
                onTrackClick = { onPlayTracks(playlist.tracks, it.id) },
                onTrackMore = onTrackMore,
                contentPadding = PaddingValues(bottom = 12.dp),
            )
        }
    }
}

@Composable
private fun PlaylistFormDialog(
    title: String,
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = VibeShapes.dialog,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nom") },
                singleLine = true,
                shape = VibeShapes.field,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) {
                Text("Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        },
    )
}
