package com.mamustique.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mamustique.data.model.PlayerUiState
import com.mamustique.data.model.RepeatMode
import com.mamustique.data.model.Track
import com.mamustique.ui.components.CoverArt
import com.mamustique.ui.components.EmptyState
import com.mamustique.ui.components.VibeCard
import com.mamustique.ui.components.VibeChip
import com.mamustique.ui.components.VibeIconButton
import com.mamustique.ui.components.VibePlayButton
import com.mamustique.ui.components.VibeSecondaryButton
import com.mamustique.ui.components.VibeSectionTitle
import com.mamustique.ui.theme.VibeShapes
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                AnimatedContent(
                    targetState = track.id,
                    transitionSpec = {
                        (fadeIn() + scaleIn(initialScale = 0.94f)) togetherWith fadeOut()
                    },
                    label = "Pochette du titre",
                ) { targetId ->
                    val displayedTrack = state.queue.firstOrNull { it.id == targetId } ?: track
                    CoverArt(
                        track = displayedTrack,
                        modifier = Modifier.size(280.dp),
                        cornerRadius = 28.dp,
                    )
                }
            }
        }
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                VibeSectionTitle(text = "EN LECTURE")
                Text(
                    text = track.displayTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text(
                    text = "${track.displayArtist} • ${track.displayAlbum}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${track.qualityLabel.uppercase()} • ${Formatters.bitrate(track.bitrate)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
        if (state.isBuffering) {
            item {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.outlineVariant,
                )
            }
        }
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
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
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = Formatters.duration(seekPreview ?: state.positionMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = Formatters.duration(state.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VibeIconButton(
                    icon = Icons.Filled.Shuffle,
                    contentDescription = "Lecture aléatoire",
                    onClick = { onShuffle(!state.shuffleEnabled) },
                    selected = state.shuffleEnabled,
                )
                VibeIconButton(
                    icon = Icons.Filled.SkipPrevious,
                    contentDescription = "Titre précédent",
                    onClick = onPrevious,
                    size = 52.dp,
                )
                VibePlayButton(
                    isPlaying = state.isPlaying,
                    onClick = onTogglePlay,
                    size = 76.dp,
                )
                VibeIconButton(
                    icon = Icons.Filled.SkipNext,
                    contentDescription = "Titre suivant",
                    onClick = onNext,
                    size = 52.dp,
                )
                VibeIconButton(
                    icon = if (state.repeatMode == RepeatMode.ONE) {
                        Icons.Filled.RepeatOne
                    } else {
                        Icons.Filled.Repeat
                    },
                    contentDescription = "Mode répétition : ${state.repeatMode.name}",
                    onClick = onRepeat,
                    selected = state.repeatMode != RepeatMode.OFF,
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    VibeSecondaryButton(
                        text = "Vitesse ${Formatters.speed(state.playbackSpeed)}",
                        onClick = { speedMenuExpanded = true },
                        icon = Icons.Filled.Speed,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    DropdownMenu(
                        expanded = speedMenuExpanded,
                        onDismissRequest = { speedMenuExpanded = false },
                    ) {
                        speeds.forEach { speed ->
                            DropdownMenuItem(
                                text = { Text(Formatters.speed(speed)) },
                                onClick = {
                                    onSpeed(speed)
                                    speedMenuExpanded = false
                                },
                            )
                        }
                    }
                }
                VibeSecondaryButton(
                    text = "Égaliseur",
                    onClick = onOpenEqualizer,
                    icon = Icons.Filled.Equalizer,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item {
            SleepTimerRow(
                state = state,
                onSleepTimer = onSleepTimer,
                onCancelSleep = onCancelSleep,
            )
        }
        state.errorMessage?.let { error ->
            item {
                VibeCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    borderColor = MaterialTheme.colorScheme.error,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = error,
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        TextButton(onClick = onDismissError) { Text("Ignorer") }
                    }
                }
            }
        }
        item {
            VibeSectionTitle(
                text = "FILE D'ATTENTE • ${state.queue.size} TITRE${if (state.queue.size > 1) "S" else ""}",
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        itemsIndexed(items = state.queue, key = { index, item -> "$index-${item.id}" }) { index, queueTrack ->
            QueueRow(
                track = queueTrack,
                selected = index == state.currentIndex,
                onClick = { onJumpTo(index) },
            )
        }
        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun SleepTimerRow(
    state: PlayerUiState,
    onSleepTimer: (Int?, Boolean) -> Unit,
    onCancelSleep: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        VibeSectionTitle(text = "MINUTERIE D'ARRÊT")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf(15, 30, 60)) { minutes ->
                VibeChip(
                    label = "$minutes min",
                    selected = false,
                    onClick = { onSleepTimer(minutes, false) },
                )
            }
            item {
                VibeChip(
                    label = "Fin du titre",
                    selected = state.sleepEndOfTrack,
                    onClick = { onSleepTimer(null, true) },
                )
            }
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
                VibeSecondaryButton(text = "Annuler", onClick = onCancelSleep)
            }
        }
    }
}

@Composable
private fun QueueRow(
    track: Track,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(VibeShapes.row)
            .clickable(onClick = onClick),
        shape = VibeShapes.row,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            1.dp,
            if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CoverArt(track = track, modifier = Modifier.size(44.dp), cornerRadius = 12.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = track.displayArtist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = Formatters.duration(track.durationMs),
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}
