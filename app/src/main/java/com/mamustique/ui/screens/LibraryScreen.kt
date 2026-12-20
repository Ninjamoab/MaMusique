package com.mamustique.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import com.mamustique.data.model.Playlist
import com.mamustique.data.model.Track
import com.mamustique.ui.components.CoverArt
import com.mamustique.ui.components.EmptyState
import com.mamustique.ui.components.TrackList
import com.mamustique.ui.components.TrackOptionsDialog

enum class LibraryView(val label: String) {
    TITLES("Titres"),
    ARTISTS("Artistes"),
    ALBUMS("Albums"),
    FOLDERS("Dossiers"),
    GENRES("Genres"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    tracks: List<Track>,
    playlists: List<Playlist>,
    query: String,
    onQueryChange: (String) -> Unit,
    isScanning: Boolean,
    onScan: () -> Unit,
    onPlayTracks: (List<Track>, Long?) -> Unit,
    onAddToPlaylist: (Long, Long) -> Unit,
) {
    var selectedView by remember { mutableStateOf(LibraryView.TITLES) }
    var selectedGroup by remember { mutableStateOf<String?>(null) }
    var selectedTrack by remember { mutableStateOf<Track?>(null) }
    val filteredTracks = remember(tracks, query) {
        val needle = query.trim()
        if (needle.isEmpty()) {
            tracks
        } else {
            tracks.filter { track ->
                listOf(
                    track.displayTitle,
                    track.displayArtist,
                    track.displayAlbum,
                    track.displayGenre,
                    track.folder,
                ).any { it.contains(needle, ignoreCase = true) }
            }
        }
    }
    LaunchedEffect(selectedView, query) { selectedGroup = null }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text("Rechercher dans MaMusique") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            )
            IconButton(onClick = onScan) {
                Icon(Icons.Filled.Refresh, contentDescription = "Scanner la bibliothèque")
            }
        }
        if (isScanning) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        }
        LazyRow(
            modifier = Modifier.padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(LibraryView.values().toList()) { view ->
                FilterChip(
                    selected = selectedView == view,
                    onClick = { selectedView = view },
                    label = { Text(view.label) },
                )
            }
        }
        Text(
            text = "${filteredTracks.size} titre${if (filteredTracks.size > 1) "s" else ""} • stockage local",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        if (tracks.isEmpty() && !isScanning) {
            EmptyState(
                title = "Aucun fichier trouvé",
                description = "Placez vos MP3, FLAC, OGG, M4A, WAV ou OPUS dans Musique ou sur la carte SD, puis lancez un scan.",
                actionLabel = "Scanner le stockage",
                onAction = onScan,
            )
        } else if (filteredTracks.isEmpty()) {
            EmptyState(
                title = "Aucun résultat",
                description = "Essayez un autre titre, artiste, album, dossier ou genre.",
            )
        } else if (selectedView == LibraryView.TITLES) {
            TrackList(
                tracks = filteredTracks,
                onTrackClick = { onPlayTracks(filteredTracks, it.id) },
                onTrackMore = { selectedTrack = it },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val groups = remember(filteredTracks, selectedView) {
                filteredTracks.groupBy { track ->
                    when (selectedView) {
                        LibraryView.ARTISTS -> track.displayArtist
                        LibraryView.ALBUMS -> track.displayAlbum
                        LibraryView.FOLDERS -> track.folder.ifBlank { "Stockage" }
                        LibraryView.GENRES -> track.displayGenre
                        LibraryView.TITLES -> track.displayTitle
                    }
                }.toList().sortedBy { it.first.lowercase() }
            }
            val activeGroup = selectedGroup?.let { name -> groups.firstOrNull { it.first == name } }
            if (activeGroup != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { selectedGroup = null }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour aux groupes")
                    }
                    Text(activeGroup.first, style = MaterialTheme.typography.titleLarge)
                }
                TrackList(
                    tracks = activeGroup.second,
                    onTrackClick = { onPlayTracks(activeGroup.second, it.id) },
                    onTrackMore = { selectedTrack = it },
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(groups, key = { it.first }) { group ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { selectedGroup = group.first },
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CoverArt(group.second.firstOrNull(), modifier = Modifier.size(52.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(group.first, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${group.second.size} titre${if (group.second.size > 1) "s" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    TrackOptionsDialog(
        track = selectedTrack,
        playlists = playlists,
        onDismiss = { selectedTrack = null },
        onPlay = { onPlayTracks(filteredTracks, it.id) },
        onAddToPlaylist = onAddToPlaylist,
    )
}
