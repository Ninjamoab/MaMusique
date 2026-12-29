package com.mamustique.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mamustique.data.model.AppSettings
import com.mamustique.data.model.AppTheme
import com.mamustique.data.model.EqualizerSettings
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "mamusique_settings")

object EqualizerPresets {
    val values: LinkedHashMap<String, List<Int>> = linkedMapOf(
        "Personnalisé" to List(5) { 0 },
        "Rock" to listOf(5, 3, 0, 2, 4),
        "Pop" to listOf(2, 4, 3, 1, 2),
        "Jazz" to listOf(3, 2, 1, 3, 4),
        "Classique" to listOf(4, 2, 0, 2, 4),
        "Bass Boost" to listOf(8, 6, 2, 0, 0),
        "Voix" to listOf(0, 2, 5, 4, 1),
        "Électro" to listOf(5, 3, 1, 4, 5),
    )
}

class SettingsRepository(context: Context) {
    private val appContext = context.applicationContext
    private val themeKey = stringPreferencesKey("theme")
    private val dynamicColorsKey = booleanPreferencesKey("dynamic_colors")
    private val crossfadeKey = intPreferencesKey("crossfade_ms")
    private val speedKey = floatPreferencesKey("playback_speed")
    private val equalizerEnabledKey = booleanPreferencesKey("equalizer_enabled")
    private val equalizerPresetKey = stringPreferencesKey("equalizer_preset")
    private val bandKeys = List(5) { index -> intPreferencesKey("equalizer_band_$index") }

    val settings: Flow<AppSettings> = appContext.settingsDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            AppSettings(
                theme = runCatching { AppTheme.valueOf(preferences[themeKey] ?: AppTheme.DARK.name) }
                    .getOrDefault(AppTheme.DARK),
                dynamicColors = preferences[dynamicColorsKey] ?: false,
                crossfadeMs = (preferences[crossfadeKey] ?: 0).coerceIn(0, 10_000),
                playbackSpeed = (preferences[speedKey] ?: 1.0f).coerceIn(0.5f, 2.0f),
                equalizer = EqualizerSettings(
                    enabled = preferences[equalizerEnabledKey] ?: false,
                    preset = preferences[equalizerPresetKey] ?: "Personnalisé",
                    bands = bandKeys.map { key -> (preferences[key] ?: 0).coerceIn(-12, 12) },
                ),
            )
        }

    suspend fun setTheme(theme: AppTheme) {
        appContext.settingsDataStore.edit { it[themeKey] = theme.name }
    }

    suspend fun setDynamicColors(enabled: Boolean) {
        appContext.settingsDataStore.edit { it[dynamicColorsKey] = enabled }
    }

    suspend fun setCrossfade(durationMs: Int) {
        appContext.settingsDataStore.edit { it[crossfadeKey] = durationMs.coerceIn(0, 10_000) }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        appContext.settingsDataStore.edit { it[speedKey] = speed.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setEqualizer(settings: EqualizerSettings) {
        require(settings.bands.size == 5)
        appContext.settingsDataStore.edit { preferences ->
            preferences[equalizerEnabledKey] = settings.enabled
            preferences[equalizerPresetKey] = settings.preset
            settings.bands.forEachIndexed { index, level ->
                preferences[bandKeys[index]] = level.coerceIn(-12, 12)
            }
        }
    }
}
