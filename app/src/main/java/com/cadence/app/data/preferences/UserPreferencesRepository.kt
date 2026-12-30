package com.cadence.app.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.cadence.app.ai.AiMode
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
                showNutritionModule = preferences[KEY_SHOW_NUTRITION_MODULE] ?: true,
                weightUnit = preferences[KEY_WEIGHT_UNIT]
                    ?.let { raw -> runCatching { WeightUnit.valueOf(raw) }.getOrNull() }
                    ?: WeightUnit.KG,
                weightStepKg = (preferences[KEY_WEIGHT_STEP_KG] ?: 2.5).coerceAtLeast(0.5),
                keepScreenOnDuringWorkout = preferences[KEY_KEEP_SCREEN_ON] ?: true,
                defaultRestSeconds = (preferences[KEY_DEFAULT_REST_SECONDS] ?: 90).coerceIn(15, 600),
                defaultSetsPerExercise = (preferences[KEY_DEFAULT_SETS_PER_EXERCISE] ?: 3).coerceIn(1, 5),
                barbellWeightKg = (preferences[KEY_BARBELL_WEIGHT_KG] ?: 20.0).coerceAtLeast(0.0),
                availablePlatesKg = parsePlates(preferences[KEY_AVAILABLE_PLATES_KG]),
                restTimerSoundEnabled = preferences[KEY_REST_TIMER_SOUND] ?: true,
                restTimerVibrationEnabled = preferences[KEY_REST_TIMER_VIBRATION] ?: true,
                autoBackupFolderUri = preferences[KEY_AUTO_BACKUP_FOLDER_URI]?.takeIf { it.isNotBlank() },
                autoBackupAfterWorkout = preferences[KEY_AUTO_BACKUP_AFTER_WORKOUT] ?: false,
                lastBackupAtMillis = preferences[KEY_LAST_BACKUP_AT_MILLIS],
                workoutReminderEnabled = preferences[KEY_WORKOUT_REMINDER_ENABLED] ?: false,
                workoutReminderHour = (preferences[KEY_WORKOUT_REMINDER_HOUR] ?: 18).coerceIn(0, 23),
                workoutReminderMinute = (preferences[KEY_WORKOUT_REMINDER_MINUTE] ?: 0).coerceIn(0, 59),
                autoSyncHealthConnectOnLaunch = preferences[KEY_AUTO_SYNC_HEALTH_CONNECT] ?: true,
                aiMode = preferences[KEY_AI_MODE]
                    ?.let { raw -> runCatching { AiMode.valueOf(raw) }.getOrNull() }
                    ?: AiMode.DISABLED,
                aiCloudApiKey = preferences[KEY_AI_CLOUD_API_KEY].orEmpty(),
                aiCloudModel = preferences[KEY_AI_CLOUD_MODEL]?.takeIf { it.isNotBlank() } ?: "gemini-2.0-flash",
                aiLocalServerUrl = preferences[KEY_AI_LOCAL_URL]?.takeIf { it.isNotBlank() } ?: "http://192.168.1.10:11434",
                aiLocalModel = preferences[KEY_AI_LOCAL_MODEL]?.takeIf { it.isNotBlank() } ?: "llama3.2",
                githubUpdateToken = preferences[KEY_GITHUB_UPDATE_TOKEN].orEmpty(),
            )
        }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        dataStore.edit { preferences ->
            preferences[KEY_THEME_MODE] = themeMode.name
        }
    }

    suspend fun setShowNutritionModule(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_SHOW_NUTRITION_MODULE] = enabled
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

    suspend fun setDefaultRestSeconds(seconds: Int) {
        dataStore.edit { preferences ->
            preferences[KEY_DEFAULT_REST_SECONDS] = seconds.coerceIn(15, 600)
        }
    }

    suspend fun setDefaultSetsPerExercise(count: Int) {
        dataStore.edit { preferences ->
            preferences[KEY_DEFAULT_SETS_PER_EXERCISE] = count.coerceIn(1, 5)
        }
    }

    suspend fun setBarbellWeightKg(weightKg: Double) {
        dataStore.edit { preferences ->
            preferences[KEY_BARBELL_WEIGHT_KG] = weightKg.coerceAtLeast(0.0)
        }
    }

    suspend fun setRestTimerSoundEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_REST_TIMER_SOUND] = enabled
        }
    }

    suspend fun setRestTimerVibrationEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_REST_TIMER_VIBRATION] = enabled
        }
    }

    suspend fun setAvailablePlatesKg(platesKg: List<Double>) {
        val sanitized = platesKg
            .filter { it > 0.0 }
            .distinct()
            .sortedDescending()
            .ifEmpty { UserPreferences.DEFAULT_AVAILABLE_PLATES_KG }
        dataStore.edit { preferences ->
            preferences[KEY_AVAILABLE_PLATES_KG] = sanitized.joinToString(",")
        }
    }

    suspend fun setAutoBackupFolderUri(uri: String?) {
        dataStore.edit { preferences ->
            if (uri.isNullOrBlank()) {
                preferences.remove(KEY_AUTO_BACKUP_FOLDER_URI)
            } else {
                preferences[KEY_AUTO_BACKUP_FOLDER_URI] = uri
            }
        }
    }

    suspend fun setAutoBackupAfterWorkout(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_AUTO_BACKUP_AFTER_WORKOUT] = enabled
        }
    }

    suspend fun setLastBackupAtMillis(timestampMillis: Long) {
        dataStore.edit { preferences ->
            preferences[KEY_LAST_BACKUP_AT_MILLIS] = timestampMillis
        }
    }

    suspend fun setWorkoutReminder(enabled: Boolean, hour: Int, minute: Int) {
        dataStore.edit { preferences ->
            preferences[KEY_WORKOUT_REMINDER_ENABLED] = enabled
            preferences[KEY_WORKOUT_REMINDER_HOUR] = hour.coerceIn(0, 23)
            preferences[KEY_WORKOUT_REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setAiConfig(
        mode: AiMode,
        cloudApiKey: String,
        cloudModel: String,
        localServerUrl: String,
        localModel: String,
    ) {
        dataStore.edit { preferences ->
            preferences[KEY_AI_MODE] = mode.name
            preferences[KEY_AI_CLOUD_API_KEY] = cloudApiKey.trim()
            preferences[KEY_AI_CLOUD_MODEL] = cloudModel.trim().ifBlank { "gemini-2.0-flash" }
            preferences[KEY_AI_LOCAL_URL] = localServerUrl.trim().ifBlank { "http://192.168.1.10:11434" }
            preferences[KEY_AI_LOCAL_MODEL] = localModel.trim().ifBlank { "llama3.2" }
        }
    }

    suspend fun setGithubUpdateToken(token: String) {
        dataStore.edit { preferences ->
            preferences[KEY_GITHUB_UPDATE_TOKEN] = token.trim()
        }
    }

    suspend fun setAutoSyncHealthConnectOnLaunch(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_AUTO_SYNC_HEALTH_CONNECT] = enabled
        }
    }

    private fun parsePlates(raw: String?): List<Double> {
        if (raw.isNullOrBlank()) return UserPreferences.DEFAULT_AVAILABLE_PLATES_KG
        return raw.split(",")
            .mapNotNull { it.trim().toDoubleOrNull() }
            .filter { it > 0.0 }
            .distinct()
            .sortedDescending()
            .ifEmpty { UserPreferences.DEFAULT_AVAILABLE_PLATES_KG }
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_SHOW_NUTRITION_MODULE = booleanPreferencesKey("show_nutrition_module")
        val KEY_WEIGHT_UNIT = stringPreferencesKey("weight_unit")
        val KEY_WEIGHT_STEP_KG = doublePreferencesKey("weight_step_kg")
        val KEY_KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on_during_workout")
        val KEY_DEFAULT_REST_SECONDS = intPreferencesKey("default_rest_seconds")
        val KEY_DEFAULT_SETS_PER_EXERCISE = intPreferencesKey("default_sets_per_exercise")
        val KEY_BARBELL_WEIGHT_KG = doublePreferencesKey("barbell_weight_kg")
        val KEY_AVAILABLE_PLATES_KG = stringPreferencesKey("available_plates_kg")
        val KEY_REST_TIMER_SOUND = booleanPreferencesKey("rest_timer_sound_enabled")
        val KEY_REST_TIMER_VIBRATION = booleanPreferencesKey("rest_timer_vibration_enabled")
        val KEY_AUTO_BACKUP_FOLDER_URI = stringPreferencesKey("auto_backup_folder_uri")
        val KEY_AUTO_BACKUP_AFTER_WORKOUT = booleanPreferencesKey("auto_backup_after_workout")
        val KEY_LAST_BACKUP_AT_MILLIS = longPreferencesKey("last_backup_at_millis")
        val KEY_WORKOUT_REMINDER_ENABLED = booleanPreferencesKey("workout_reminder_enabled")
        val KEY_WORKOUT_REMINDER_HOUR = intPreferencesKey("workout_reminder_hour")
        val KEY_WORKOUT_REMINDER_MINUTE = intPreferencesKey("workout_reminder_minute")
        val KEY_AUTO_SYNC_HEALTH_CONNECT = booleanPreferencesKey("auto_sync_health_connect_on_launch")
        val KEY_AI_MODE = stringPreferencesKey("ai_mode")
        val KEY_AI_CLOUD_API_KEY = stringPreferencesKey("ai_cloud_api_key")
        val KEY_AI_CLOUD_MODEL = stringPreferencesKey("ai_cloud_model")
        val KEY_AI_LOCAL_URL = stringPreferencesKey("ai_local_server_url")
        val KEY_AI_LOCAL_MODEL = stringPreferencesKey("ai_local_model")
        val KEY_GITHUB_UPDATE_TOKEN = stringPreferencesKey("github_update_token")
    }
}
