package com.mamustique.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mamustique.data.model.PlayerUiState
import com.mamustique.data.model.RepeatMode
import com.mamustique.data.model.Track
import com.mamustique.ui.components.CoverArt
import com.mamustique.ui.components.EmptyState
import com.mamustique.util.Formatters

@Composable
fun PlayerScreen(
    state: PlayerUiState,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onShuffle: (Boolean) -> Unit,
    onRepeat: () -> Unit,
    onSpeed: (Float) -> Unit,
    onSleepTimer: (Int?, Boolean) -> Unit,
    onCancelSleep: () -> Unit,
    onJumpTo: (Int) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onDismissError: () -> Unit,
) {
    val track = state.currentTrack
    if (track == null) {
        EmptyState(
            title = "Aucune lecture en cours",
            description = "Choisissez un titre dans la bibliothèque ou lancez votre mix quotidien.",
            actionLabel = "Ouvrir la bibliothèque",
            onAction = onOpenLibrary,
        )
        return
    }
    var seekPreview by remember(track.id) { mutableStateOf<Long?>(null) }
    var speedMenuExpanded by remember { mutableStateOf(false) }
    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        AnimatedContent(
            targetState = track.id,
            transitionSpec = {
                (fadeIn() + scaleIn(initialScale = 0.92f)) togetherWith fadeOut()
            },
            label = "Pochette du titre",
        ) { targetId ->
            val displayedTrack = state.queue.firstOrNull { it.id == targetId } ?: track
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                CoverArt(
                    track = displayedTrack,
                    modifier = Modifier.padding(top = 12.dp).size(280.dp),
                    cornerRadius = 20.dp,
                )
            }
        }
        Text(
            text = track.displayTitle,
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 16.dp),
        )
        Text(
            text = "${track.displayArtist} • ${track.displayAlbum}",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "${track.qualityLabel} • ${Formatters.bitrate(track.bitrate)}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.isBuffering) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        }
        Slider(
            value = (seekPreview ?: state.positionMs)
                .coerceIn(0L, state.durationMs.coerceAtLeast(1L))
                .toFloat(),
            onValueChange = { seekPreview = it.toLong() },
            onValueChangeFinished = {
                seekPreview?.let(onSeek)
                seekPreview = null
            },
            valueRange = 0f..state.durationMs.coerceAtLeast(1L).toFloat(),
            enabled = state.durationMs > 0L,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(Formatters.duration(seekPreview ?: state.positionMs), style = MaterialTheme.typography.labelSmall)
            Text(Formatters.duration(state.durationMs), style = MaterialTheme.typography.labelSmall)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { onShuffle(!state.shuffleEnabled) }) {
                Icon(
                    Icons.Filled.Shuffle,
                    contentDescription = "Lecture aléatoire",
                    tint = if (state.shuffleEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onPrevious) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = "Titre précédent", modifier = Modifier.size(36.dp))
            }
            IconButton(onClick = onTogglePlay, modifier = Modifier.size(72.dp)) {
                Icon(
                    if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (state.isPlaying) "Pause" else "Lecture",
                    modifier = Modifier.size(52.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Filled.SkipNext, contentDescription = "Titre suivant", modifier = Modifier.size(36.dp))
            }
            IconButton(onClick = onRepeat) {
                Icon(
                    if (state.repeatMode == RepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                    contentDescription = "Mode répétition : ${state.repeatMode.name}",
                    tint = if (state.repeatMode == RepeatMode.OFF) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box {
                TextButton(onClick = { speedMenuExpanded = true }) {
                    Text("Vitesse ${Formatters.speed(state.playbackSpeed)}")
                }
                DropdownMenu(expanded = speedMenuExpanded, onDismissRequest = { speedMenuExpanded = false }) {
                    speeds.forEach { speed ->
                        DropdownMenuItem(
                            text = { Text(Formatters.speed(speed)) },
                            onClick = { onSpeed(speed); speedMenuExpanded = false },
                        )
                    }
                }
            }
            TextButton(onClick = onOpenEqualizer, modifier = Modifier.weight(1f)) {
                Text("Égaliseur 5 bandes")
            }
        }
        SleepTimerRow(state = state, onSleepTimer = onSleepTimer, onCancelSleep = onCancelSleep)
        state.errorMessage?.let { error ->
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(error, modifier = Modifier.weight(1f).padding(12.dp), color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onDismissError) { Text("Ignorer") }
                }
            }
        }
        Text(
            text = "File d'attente • ${state.queue.size} titre${if (state.queue.size > 1) "s" else ""}",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
        )
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            itemsIndexed(items = state.queue, key = { index, item -> "$index-${item.id}" }) { index, queueTrack ->
                QueueRow(
                    track = queueTrack,
                    selected = index == state.currentIndex,
                    onClick = { onJumpTo(index) },
                )
            }
        }
    }
}

@Composable
private fun SleepTimerRow(
    state: PlayerUiState,
    onSleepTimer: (Int?, Boolean) -> Unit,
    onCancelSleep: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(15, 30, 60).forEach { minutes ->
                TextButton(onClick = { onSleepTimer(minutes, false) }) { Text("${minutes} min") }
            }
            TextButton(onClick = { onSleepTimer(null, true) }) { Text("Fin du titre") }
        }
        if (state.sleepRemainingMs != null || state.sleepEndOfTrack) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (state.sleepEndOfTrack) {
                        "Arrêt à la fin du titre"
                    } else {
                        "Arrêt dans ${Formatters.duration(state.sleepRemainingMs ?: 0L)}"
                    },
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                TextButton(onClick = onCancelSleep) { Text("Annuler") }
            }
        }
    }
}

@Composable
private fun QueueRow(track: Track, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CoverArt(track = track, modifier = Modifier.size(42.dp), cornerRadius = 6.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(track.displayTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                track.displayArtist,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(Formatters.duration(track.durationMs), style = MaterialTheme.typography.labelSmall)
    }
}
