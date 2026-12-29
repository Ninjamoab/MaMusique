package com.mamustique.ui.screens

import android.os.Build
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mamustique.BuildConfig
import com.mamustique.data.model.AppSettings
import com.mamustique.data.model.AppTheme
import com.mamustique.data.model.EqualizerSettings
import com.mamustique.data.repository.EqualizerPresets
import com.mamustique.ui.components.VibeButton
import com.mamustique.ui.components.VibeCard
import com.mamustique.ui.components.VibeChip
import com.mamustique.ui.components.VibeScreenHeader
import com.mamustique.ui.components.VibeSecondaryButton
import com.mamustique.ui.components.VibeSectionTitle
import com.mamustique.util.Formatters

@Composable
fun SettingsScreen(
    settings: AppSettings,
    trackCount: Int,
    isScanning: Boolean,
    onScan: () -> Unit,
    onTheme: (AppTheme) -> Unit,
    onDynamicColors: (Boolean) -> Unit,
    onCrossfade: (Int) -> Unit,
    onSpeed: (Float) -> Unit,
    onEqualizer: (EqualizerSettings) -> Unit,
) {
    var presetMenuExpanded by remember { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            VibeScreenHeader(
                title = "Réglages",
                subtitle = "Une interface sombre, des réglages simples.",
            )
        }
        item { VibeSectionTitle(text = "APPARENCE") }
        item {
            VibeCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Thème de l'interface",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "La palette Vibe est utilisée par défaut.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppTheme.values().forEach { theme ->
                            VibeChip(
                                label = when (theme) {
                                    AppTheme.DARK -> "Sombre"
                                    AppTheme.LIGHT -> "Clair"
                                    AppTheme.SYSTEM -> "Système"
                                },
                                selected = settings.theme == theme,
                                onClick = { onTheme(theme) },
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Couleurs dynamiques",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "Optionnelles à partir d'Android 12. Désactivez-les pour retrouver la palette Vibe.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = settings.dynamicColors,
                            onCheckedChange = onDynamicColors,
                            enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                                uncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            ),
                        )
                    }
                }
            }
        }
        item {
            VibeSectionTitle(
                text = "LECTURE",
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        item {
            VibeCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Fondu enchaîné : ${settings.crossfadeMs / 1000} s",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Slider(
                        value = settings.crossfadeMs.toFloat(),
                        onValueChange = { onCrossfade(it.toInt()) },
                        valueRange = 0f..10_000f,
                        steps = 19,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                    )
                    Text(
                        text = "Fondu de volume en fin et en début de piste. Zéro désactive l'effet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Vitesse : ${Formatters.speed(settings.playbackSpeed)}",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Slider(
                        value = settings.playbackSpeed,
                        onValueChange = { onSpeed(it) },
                        valueRange = 0.5f..2.0f,
                        steps = 5,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                    )
                }
            }
        }
        item {
            VibeSectionTitle(
                text = "ÉGALISEUR 5 BANDES",
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        item {
            VibeCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Activer l'égaliseur",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = settings.equalizer.enabled,
                            onCheckedChange = { enabled ->
                                onEqualizer(settings.equalizer.copy(enabled = enabled))
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                                uncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            ),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Preset : ${settings.equalizer.preset}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Box {
                            VibeSecondaryButton(
                                text = "Choisir",
                                onClick = { presetMenuExpanded = true },
                            )
                            DropdownMenu(
                                expanded = presetMenuExpanded,
                                onDismissRequest = { presetMenuExpanded = false },
                            ) {
                                EqualizerPresets.values.keys.forEach { preset ->
                                    DropdownMenuItem(
                                        text = { Text(preset) },
                                        onClick = {
                                            val bands = EqualizerPresets.values[preset]
                                                ?: settings.equalizer.bands
                                            onEqualizer(
                                                settings.equalizer.copy(
                                                    preset = preset,
                                                    bands = bands,
                                                ),
                                            )
                                            presetMenuExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                    val frequencies = listOf("60 Hz", "230 Hz", "910 Hz", "3,6 kHz", "14 kHz")
                    settings.equalizer.bands.forEachIndexed { index, level ->
                        Text(
                            text = "${frequencies[index]} : ${level.takeIf { it > 0 }?.let { "+$it" } ?: level} dB",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Slider(
                            value = level.toFloat(),
                            onValueChange = { value ->
                                val bands = settings.equalizer.bands.toMutableList()
                                bands[index] = value.toInt().coerceIn(-12, 12)
                                onEqualizer(
                                    settings.equalizer.copy(
                                        preset = "Personnalisé",
                                        bands = bands,
                                    ),
                                )
                            },
                            valueRange = -12f..12f,
                            steps = 23,
                            enabled = settings.equalizer.enabled,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                            ),
                        )
                    }
                    Text(
                        text = "Les bandes réellement disponibles dépendent du moteur audio de votre téléphone. Les valeurs sont bornées à sa plage matérielle.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item {
            VibeSectionTitle(
                text = "BIBLIOTHÈQUE",
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        item {
            VibeCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "${trackCount} titre${if (trackCount > 1) "s" else ""} indexé${if (trackCount > 1) "s" else ""}",
                    style = MaterialTheme.typography.titleMedium,
                )
                VibeButton(
                    text = if (isScanning) "Scan en cours…" else "Rescanner le stockage",
                    onClick = onScan,
                    enabled = !isScanning,
                    icon = Icons.Filled.Refresh,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                )
            }
        }
        item {
            VibeSectionTitle(
                text = "CONFIDENTIALITÉ",
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        item {
            VibeCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "100 % HORS-LIGNE",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                Text(
                    text = "MaMusique ne déclare aucune permission réseau, ne contient aucun traceur et ne crée aucun compte. Vos playlists et votre historique restent dans la base Room de l'application.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp),
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
                Text(
                    text = "MAMUSIQUE ${BuildConfig.VERSION_NAME} • ANDROID 8 À 15",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
