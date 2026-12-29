package com.mamustique.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mamustique.data.model.Playlist
import com.mamustique.data.model.Track
import com.mamustique.ui.theme.VibeShapes

@Composable
fun TrackOptionsDialog(
    track: Track?,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onPlay: (Track) -> Unit,
    onAddToPlaylist: (Long, Long) -> Unit,
) {
    val currentTrack = track ?: return
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = VibeShapes.dialog,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        title = { Text(currentTrack.displayTitle, maxLines = 2) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                VibeButton(
                    text = "Lire ce titre",
                    onClick = { onPlay(currentTrack); onDismiss() },
                    icon = Icons.Filled.PlayArrow,
                    modifier = Modifier.fillMaxWidth(),
                )
                VibeSectionTitle(
                    text = "AJOUTER À UNE PLAYLIST",
                    modifier = Modifier.padding(top = 8.dp),
                )
                if (playlists.isEmpty()) {
                    Text(
                        text = "Créez d'abord une playlist dans l'onglet Playlists.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(playlists, key = { it.id }) { playlist ->
                            VibeSecondaryButton(
                                text = "${playlist.name} • ${playlist.tracks.size}",
                                onClick = {
                                    onAddToPlaylist(playlist.id, currentTrack.id)
                                    onDismiss()
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fermer") }
        },
    )
}
