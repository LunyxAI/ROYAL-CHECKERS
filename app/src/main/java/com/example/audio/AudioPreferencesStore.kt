package com.example.audio

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.audioDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "royal_checkers_audio_prefs"
)

data class LocalAudioPreferences(
    val sfxEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val sfxVolume: Float = 1.0f,
    val musicVolume: Float = 0.7f,
    val vibrationEnabled: Boolean = true,
    val notificationsEnabled: Boolean = false,
)

class AudioPreferencesStore(private val context: Context) {

    private val appContext = context.applicationContext

    val preferencesFlow: Flow<LocalAudioPreferences> = appContext.audioDataStore.data.map { prefs ->
        LocalAudioPreferences(
            sfxEnabled = prefs[KEY_SFX_ENABLED] ?: true,
            musicEnabled = prefs[KEY_MUSIC_ENABLED] ?: true,
            sfxVolume = (prefs[KEY_SFX_VOLUME] ?: 1.0f).coerceIn(0f, 1f),
            musicVolume = (prefs[KEY_MUSIC_VOLUME] ?: 0.7f).coerceIn(0f, 1f),
            vibrationEnabled = prefs[KEY_VIBRATION_ENABLED] ?: true,
            notificationsEnabled = prefs[KEY_NOTIFICATIONS_ENABLED] ?: false,
        )
    }

    suspend fun saveSettings(
        sfxEnabled: Boolean,
        musicEnabled: Boolean,
        sfxVolume: Float,
        musicVolume: Float,
        vibrationEnabled: Boolean,
        notificationsEnabled: Boolean,
    ) {
        appContext.audioDataStore.edit { prefs ->
            prefs[KEY_SFX_ENABLED] = sfxEnabled
            prefs[KEY_MUSIC_ENABLED] = musicEnabled
            prefs[KEY_SFX_VOLUME] = sfxVolume.coerceIn(0f, 1f)
            prefs[KEY_MUSIC_VOLUME] = musicVolume.coerceIn(0f, 1f)
            prefs[KEY_VIBRATION_ENABLED] = vibrationEnabled
            prefs[KEY_NOTIFICATIONS_ENABLED] = notificationsEnabled
        }
    }

    private companion object {
        val KEY_SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
        val KEY_MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val KEY_SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val KEY_MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val KEY_VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val KEY_NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    }
}
