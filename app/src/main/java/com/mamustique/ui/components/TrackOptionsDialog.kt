package com.mamustique.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mamustique.data.model.Playlist
import com.mamustique.data.model.Track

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
        title = { Text(currentTrack.displayTitle, maxLines = 2) },
        text = {
            Column {
                TextButton(onClick = { onPlay(currentTrack); onDismiss() }) {
                    Text("Lire ce titre")
                }
                Text(
                    text = "Ajouter à une playlist",
                    style = MaterialTheme.typography.titleSmall,
                )
                if (playlists.isEmpty()) {
                    Text(
                        text = "Créez d'abord une playlist dans l'onglet Playlists.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                        items(playlists, key = { it.id }) { playlist ->
                            TextButton(
                                onClick = {
                                    onAddToPlaylist(playlist.id, currentTrack.id)
                                    onDismiss()
                                },
                            ) {
                                Text("${playlist.name} (${playlist.tracks.size})")
                            }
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
