package com.mamustique.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Text("Réglages", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(vertical = 12.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Thème", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                        AppTheme.values().forEach { theme ->
                            FilterChip(
                                selected = settings.theme == theme,
                                onClick = { onTheme(theme) },
                                label = {
                                    Text(
                                        when (theme) {
                                            AppTheme.DARK -> "Sombre"
                                            AppTheme.LIGHT -> "Clair"
                                            AppTheme.SYSTEM -> "Système"
                                        },
                                    )
                                },
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Couleurs dynamiques")
                            Text(
                                "Disponibles à partir d'Android 12",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = settings.dynamicColors,
                            onCheckedChange = onDynamicColors,
                            enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                        )
                    }
                }
            }
        }
        item {
            SectionTitle("Lecture")
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Fondu enchaîné : ${settings.crossfadeMs / 1000} s")
                    Slider(
                        value = settings.crossfadeMs.toFloat(),
                        onValueChange = { onCrossfade(it.toInt()) },
                        valueRange = 0f..10_000f,
                        steps = 19,
                    )
                    Text(
                        "Fondu de volume en fin et en début de piste. Zéro désactive l'effet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text("Vitesse : ${Formatters.speed(settings.playbackSpeed)}", modifier = Modifier.padding(top = 12.dp))
                    Slider(
                        value = settings.playbackSpeed,
                        onValueChange = { onSpeed(it) },
                        valueRange = 0.5f..2.0f,
                        steps = 5,
                    )
                }
            }
        }
        item {
            SectionTitle("Égaliseur 5 bandes")
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Activer l'égaliseur", modifier = Modifier.weight(1f))
                        Switch(
                            checked = settings.equalizer.enabled,
                            onCheckedChange = { enabled ->
                                onEqualizer(settings.equalizer.copy(enabled = enabled))
                            },
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Preset : ${settings.equalizer.preset}", modifier = Modifier.weight(1f))
                        TextButton(onClick = { presetMenuExpanded = true }) { Text("Choisir") }
                        DropdownMenu(expanded = presetMenuExpanded, onDismissRequest = { presetMenuExpanded = false }) {
                            EqualizerPresets.values.keys.forEach { preset ->
                                DropdownMenuItem(
                                    text = { Text(preset) },
                                    onClick = {
                                        val bands = EqualizerPresets.values[preset] ?: settings.equalizer.bands
                                        onEqualizer(settings.equalizer.copy(preset = preset, bands = bands))
                                        presetMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }
                    val frequencies = listOf("60 Hz", "230 Hz", "910 Hz", "3,6 kHz", "14 kHz")
                    settings.equalizer.bands.forEachIndexed { index, level ->
                        Text("${frequencies[index]} : ${level.takeIf { it > 0 }?.let { "+$it" } ?: level} dB")
                        Slider(
                            value = level.toFloat(),
                            onValueChange = { value ->
                                val bands = settings.equalizer.bands.toMutableList()
                                bands[index] = value.toInt().coerceIn(-12, 12)
                                onEqualizer(settings.equalizer.copy(preset = "Personnalisé", bands = bands))
                            },
                            valueRange = -12f..12f,
                            steps = 23,
                            enabled = settings.equalizer.enabled,
                        )
                    }
                    Text(
                        "Les bandes réellement disponibles dépendent du moteur audio de votre téléphone. Les valeurs sont bornées à sa plage matérielle.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item {
            SectionTitle("Bibliothèque")
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("${trackCount} titre${if (trackCount > 1) "s" else ""} indexé${if (trackCount > 1) "s" else ""}")
                    Button(
                        onClick = onScan,
                        enabled = !isScanning,
                        modifier = Modifier.padding(top = 12.dp),
                    ) {
                        Text(if (isScanning) "Scan en cours…" else "Rescanner le stockage")
                    }
                }
            }
        }
        item {
            SectionTitle("Confidentialité")
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("100 % hors-ligne")
                    Text(
                        "MaMusique ne déclare aucune permission réseau, ne contient aucun traceur et ne crée aucun compte. Vos playlists et votre historique restent dans la base Room de l'application.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Text("MaMusique ${BuildConfig.VERSION_NAME} • Android 8 à 15")
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
    )
}
