package com.example.utils

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore(name = "settings")

class PrefsManager(private val context: Context) {
    companion object {
        val BEST_SCORE_KEY = intPreferencesKey("best_score")
        val SELECTED_SKIN_KEY = intPreferencesKey("selected_skin")
        val SOUND_ENABLED_KEY = booleanPreferencesKey("sound_enabled")
    }

    val bestScoreFlow: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[BEST_SCORE_KEY] ?: 0
    }

    suspend fun saveBestScore(score: Int) {
        context.dataStore.edit { preferences ->
            val currentBest = preferences[BEST_SCORE_KEY] ?: 0
            if (score > currentBest) {
                preferences[BEST_SCORE_KEY] = score
            }
        }
    }

    val selectedSkinFlow: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[SELECTED_SKIN_KEY] ?: 0
    }

    suspend fun saveSelectedSkin(skinId: Int) {
        context.dataStore.edit { preferences ->
            preferences[SELECTED_SKIN_KEY] = skinId
        }
    }

    val soundEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[SOUND_ENABLED_KEY] ?: true
    }

    suspend fun saveSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[SOUND_ENABLED_KEY] = enabled
        }
    }
}
