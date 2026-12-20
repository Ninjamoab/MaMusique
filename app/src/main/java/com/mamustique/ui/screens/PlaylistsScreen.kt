package com.mamustique.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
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

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Text(
            text = "Votre musique, vos règles",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(vertical = 8.dp),
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(PlaylistTab.values().toList()) { tab ->
                FilterChip(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab; selectedPlaylistId = null },
                    label = { Text(tab.label) },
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
                    Button(
                        onClick = { dialogState = PlaylistDialogState(null, "") },
                        modifier = Modifier.padding(vertical = 8.dp),
                    ) {
                        Text("Créer une playlist")
                    }
                    if (playlists.isEmpty()) {
                        EmptyState(
                            title = "Aucune playlist",
                            description = "Créez une playlist puis ajoutez des titres depuis n'importe quelle vue de la bibliothèque.",
                        )
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(playlists, key = { it.id }) { playlist ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clickable { selectedPlaylistId = playlist.id },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(playlist.name, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${playlist.tracks.size} titre${if (playlist.tracks.size > 1) "s" else ""}",
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        IconButton(onClick = {
                                            dialogState = PlaylistDialogState(playlist.id, playlist.name)
                                        }) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Renommer ${playlist.name}")
                                        }
                                        IconButton(onClick = { playlistToDelete = playlist }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Supprimer ${playlist.name}")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            PlaylistTab.HISTORY -> {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Dernières écoutes", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = onClearHistory) { Text("Effacer") }
                }
                if (recentHistory.isEmpty()) {
                    EmptyState(title = "Historique vide", description = "Les titres lus apparaîtreont ici, uniquement sur cet appareil.")
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        itemsIndexed(
                            items = recentHistory,
                            key = { index, entry -> "${entry.playedAt}-$index-${entry.track.id}" },
                        ) { _, entry ->
                            TrackRow(
                                track = entry.track,
                                onClick = { onPlayTracks(recentHistory.map { it.track }, entry.track.id) },
                                onMore = { selectedTrack = entry.track },
                                trailingText = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                                    .format(Date(entry.playedAt)),
                            )
                        }
                    }
                }
            }
            PlaylistTab.TOP -> {
                if (topTracks.isEmpty()) {
                    EmptyState(title = "Pas encore de statistiques", description = "Les titres les plus écoutés seront classés ici.")
                } else {
                    TrackList(
                        tracks = topTracks.map { it.track },
                        onTrackClick = { onPlayTracks(topTracks.map { top -> top.track }, it.id) },
                        onTrackMore = { selectedTrack = it },
                        trailingText = { track ->
                            "${topTracks.firstOrNull { it.track.id == track.id }?.playCount ?: 0} lectures"
                        },
                    )
                }
            }
            PlaylistTab.MIX -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Mix quotidien", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Une sélection de 30 titres générée sur l'appareil à partir de vos écoutes des 30 derniers jours. Aucun serveur, aucun compte.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                    Button(onClick = onPlayDailyMix) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Text("Lancer le mix", modifier = Modifier.padding(start = 8.dp))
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
            title = { Text("Supprimer ${playlist.name} ?") },
            text = { Text("Les titres resteront dans la bibliothèque. Cette action est définitive." ) },
            confirmButton = {
                TextButton(onClick = {
                    onDeletePlaylist(playlist.id)
                    playlistToDelete = null
                }) { Text("Supprimer") }
            },
            dismissButton = {
                TextButton(onClick = { playlistToDelete = null }) { Text("Annuler") }
            },
        )
    }
    if (selectedPlaylist != null && selectedTrack != null) {
        AlertDialog(
            onDismissRequest = { selectedTrack = null },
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
            }
            Text(playlist.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            IconButton(onClick = { onPlayTracks(playlist.tracks, null) }, enabled = playlist.tracks.isNotEmpty()) {
                Icon(Icons.Filled.PlayArrow, contentDescription = "Lire la playlist")
            }
        }
        if (playlist.tracks.isEmpty()) {
            EmptyState(title = "Playlist vide", description = "Utilisez le menu ⋮ d'un titre pour l'ajouter ici.")
        } else {
            TrackList(
                tracks = playlist.tracks,
                onTrackClick = { onPlayTracks(playlist.tracks, it.id) },
                onTrackMore = onTrackMore,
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
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nom") },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) { Text("Enregistrer") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        },
    )
}
