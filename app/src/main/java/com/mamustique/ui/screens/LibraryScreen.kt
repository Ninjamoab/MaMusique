package com.mamustique.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mamustique.data.model.Playlist
import com.mamustique.data.model.Track
import com.mamustique.ui.components.CoverArt
import com.mamustique.ui.components.EmptyState
import com.mamustique.ui.components.TrackList
import com.mamustique.ui.components.TrackOptionsDialog
import com.mamustique.ui.components.VibeCard
import com.mamustique.ui.components.VibeChip
import com.mamustique.ui.components.VibeIconButton
import com.mamustique.ui.components.VibeScreenHeader
import com.mamustique.ui.components.VibeSectionTitle
import com.mamustique.ui.theme.VibeShapes

enum class LibraryView(val label: String) {
    TITLES("Titres"),
    ARTISTS("Artistes"),
    ALBUMS("Albums"),
    FOLDERS("Dossiers"),
    GENRES("Genres"),
}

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

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        VibeScreenHeader(
            title = "Bibliothèque",
            subtitle = "Vos titres locaux, sans compte et sans connexion.",
            modifier = Modifier.padding(top = 8.dp),
            actions = {
                VibeIconButton(
                    icon = Icons.Filled.Refresh,
                    contentDescription = "Scanner la bibliothèque",
                    onClick = onScan,
                    enabled = !isScanning,
                )
            },
        )
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = VibeShapes.field,
            placeholder = { Text("Rechercher un titre, un artiste…") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Filled.Close, contentDescription = "Effacer la recherche")
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                cursorColor = MaterialTheme.colorScheme.primary,
            ),
        )
        if (isScanning) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .height(3.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outlineVariant,
            )
        }
        LazyRow(
            modifier = Modifier.padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(LibraryView.values().toList()) { view ->
                VibeChip(
                    label = view.label,
                    selected = selectedView == view,
                    onClick = { selectedView = view },
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VibeSectionTitle(
                text = selectedView.label.uppercase(),
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${filteredTracks.size} TITRE${if (filteredTracks.size > 1) "S" else ""}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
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
                contentPadding = PaddingValues(bottom = 12.dp),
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
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VibeIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Retour aux groupes",
                        onClick = { selectedGroup = null },
                        size = 42.dp,
                    )
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(
                            text = activeGroup.first,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${activeGroup.second.size} titres",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                TrackList(
                    tracks = activeGroup.second,
                    onTrackClick = { onPlayTracks(activeGroup.second, it.id) },
                    onTrackMore = { selectedTrack = it },
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 12.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(groups, key = { it.first }) { group ->
                        VibeCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(12.dp),
                            onClick = { selectedGroup = group.first },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CoverArt(
                                    track = group.second.firstOrNull(),
                                    modifier = Modifier.size(56.dp),
                                    cornerRadius = 14.dp,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = group.first,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${group.second.size} titre${if (group.second.size > 1) "s" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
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
