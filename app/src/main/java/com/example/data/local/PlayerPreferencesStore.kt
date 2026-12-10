package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.playerPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "streamvault_prefs"
)

data class PlayerPreferences(
    val activeProfileId: Long? = null,
    val defaultSpeed: Float = 1.0f,
    val autoPlayNext: Boolean = true,
    val defaultResizeMode: Int = 0, // 0 = Fit, 1 = Fill, 2 = Zoom
    val subtitlesEnabled: Boolean = true,
    val disabledBuiltInProviders: Set<String> = emptySet()
)

class PlayerPreferencesStore(private val context: Context) {
    private object Keys {
        val ACTIVE_PROFILE_ID = longPreferencesKey("active_profile_id")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val DEFAULT_RESIZE_MODE = intPreferencesKey("default_resize_mode")
        val SUBTITLES_ENABLED = booleanPreferencesKey("subtitles_enabled")
        val DISABLED_BUILT_IN = stringSetPreferencesKey("disabled_built_in_providers")
    }

    val preferences: Flow<PlayerPreferences> = context.playerPrefsDataStore.data.map { prefs ->
        PlayerPreferences(
            activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID],
            defaultSpeed = prefs[Keys.DEFAULT_SPEED] ?: 1.0f,
            autoPlayNext = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
            defaultResizeMode = prefs[Keys.DEFAULT_RESIZE_MODE] ?: 0,
            subtitlesEnabled = prefs[Keys.SUBTITLES_ENABLED] ?: true,
            disabledBuiltInProviders = prefs[Keys.DISABLED_BUILT_IN] ?: emptySet()
        )
    }

    suspend fun setActiveProfileId(profileId: Long?) {
        context.playerPrefsDataStore.edit { prefs ->
            if (profileId == null) {
                prefs.remove(Keys.ACTIVE_PROFILE_ID)
            } else {
                prefs[Keys.ACTIVE_PROFILE_ID] = profileId
            }
        }
    }

    suspend fun setDefaultSpeed(speed: Float) {
        context.playerPrefsDataStore.edit { it[Keys.DEFAULT_SPEED] = speed }
    }

    suspend fun setAutoPlayNext(enabled: Boolean) {
        context.playerPrefsDataStore.edit { it[Keys.AUTO_PLAY_NEXT] = enabled }
    }

    suspend fun setDefaultResizeMode(mode: Int) {
        context.playerPrefsDataStore.edit { it[Keys.DEFAULT_RESIZE_MODE] = mode }
    }

    suspend fun setSubtitlesEnabled(enabled: Boolean) {
        context.playerPrefsDataStore.edit { it[Keys.SUBTITLES_ENABLED] = enabled }
    }

    suspend fun setBuiltInProviderEnabled(providerId: String, enabled: Boolean) {
        context.playerPrefsDataStore.edit { prefs ->
            val current = prefs[Keys.DISABLED_BUILT_IN]?.toMutableSet() ?: mutableSetOf()
            if (enabled) current.remove(providerId) else current.add(providerId)
            prefs[Keys.DISABLED_BUILT_IN] = current
        }
    }
}
