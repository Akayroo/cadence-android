package com.cadence.app.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.cadence.app.core.model.ThemeMode
import com.cadence.app.core.model.WeightUnit
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

@Singleton
class UserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {

    val userPreferences: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            UserPreferences(
                themeMode = preferences[KEY_THEME_MODE]
                    ?.let { raw -> runCatching { ThemeMode.valueOf(raw) }.getOrNull() }
                    ?: ThemeMode.DARK,
                weightUnit = preferences[KEY_WEIGHT_UNIT]
                    ?.let { raw -> runCatching { WeightUnit.valueOf(raw) }.getOrNull() }
                    ?: WeightUnit.KG,
                weightStepKg = (preferences[KEY_WEIGHT_STEP_KG] ?: 2.5).coerceAtLeast(0.5),
                keepScreenOnDuringWorkout = preferences[KEY_KEEP_SCREEN_ON] ?: true,
            )
        }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        dataStore.edit { preferences ->
            preferences[KEY_THEME_MODE] = themeMode.name
        }
    }

    suspend fun setWeightUnit(weightUnit: WeightUnit) {
        dataStore.edit { preferences ->
            preferences[KEY_WEIGHT_UNIT] = weightUnit.name
        }
    }

    suspend fun setWeightStepKg(stepKg: Double) {
        dataStore.edit { preferences ->
            preferences[KEY_WEIGHT_STEP_KG] = stepKg.coerceAtLeast(0.5)
        }
    }

    suspend fun setKeepScreenOnDuringWorkout(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_KEEP_SCREEN_ON] = enabled
        }
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_WEIGHT_UNIT = stringPreferencesKey("weight_unit")
        val KEY_WEIGHT_STEP_KG = doublePreferencesKey("weight_step_kg")
        val KEY_KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on_during_workout")
    }
}
