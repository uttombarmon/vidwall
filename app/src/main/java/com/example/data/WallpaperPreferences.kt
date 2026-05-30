package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class WallpaperPreferences(private val context: Context) {
    companion object {
        private val Context.dataStore by preferencesDataStore(name = "wallpaper_settings")
        val VIDEO_PATH_KEY = stringPreferencesKey("video_path")
        val MUTE_AUDIO_KEY = booleanPreferencesKey("mute_audio")
        val PAUSE_ON_TOUCH_KEY = booleanPreferencesKey("pause_on_touch")
        val PLAYBACK_SPEED_KEY = floatPreferencesKey("playback_speed")
    }

    val videoPathFlow: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[VIDEO_PATH_KEY]
    }

    val muteAudioFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[MUTE_AUDIO_KEY] ?: true // default to muted
    }

    val pauseOnTouchFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PAUSE_ON_TOUCH_KEY] ?: false
    }

    val playbackSpeedFlow: Flow<Float> = context.dataStore.data.map { preferences ->
        preferences[PLAYBACK_SPEED_KEY] ?: 1.0f
    }

    suspend fun saveVideoPath(path: String) {
        context.dataStore.edit { preferences ->
            preferences[VIDEO_PATH_KEY] = path
        }
    }

    suspend fun saveMuteAudio(mute: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[MUTE_AUDIO_KEY] = mute
        }
    }

    suspend fun savePauseOnTouch(pause: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PAUSE_ON_TOUCH_KEY] = pause
        }
    }

    suspend fun savePlaybackSpeed(speed: Float) {
        context.dataStore.edit { preferences ->
            preferences[PLAYBACK_SPEED_KEY] = speed
        }
    }
}
