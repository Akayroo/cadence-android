package com.cadence.app.ui.screen.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadence.app.ai.AiAssistant
import com.cadence.app.ai.AiMode
import com.cadence.app.ai.AiResult
import com.cadence.app.ai.AiWeeklySummaryRequest
import com.cadence.app.core.model.ThemeMode
import com.cadence.app.core.model.WeightUnit
import com.cadence.app.data.preferences.UserPreferences
import com.cadence.app.data.preferences.UserPreferencesRepository
import com.cadence.app.data.reminder.WorkoutReminderScheduler
import com.cadence.app.data.update.AppUpdateInfo
import com.cadence.app.data.update.AppUpdateManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.math.abs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UpdateUiState(
    val isChecking: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgressPercent: Int = 0,
    val updateInfo: AppUpdateInfo? = null,
    val statusMessage: String? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val reminderScheduler: WorkoutReminderScheduler,
    private val aiAssistant: AiAssistant,
    private val appUpdateManager: AppUpdateManager,
) : ViewModel() {

    private val _aiTestStatus = MutableStateFlow<String?>(null)
    val aiTestStatus: StateFlow<String?> = _aiTestStatus.asStateFlow()

    private val _updateState = MutableStateFlow(UpdateUiState())
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    val preferences: StateFlow<UserPreferences> = preferencesRepository.userPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences(),
        )

    fun setThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(themeMode)
        }
    }

    fun setShowNutritionModule(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setShowNutritionModule(enabled)
        }
    }

    fun setWeightUnit(weightUnit: WeightUnit) {
        viewModelScope.launch {
            preferencesRepository.setWeightUnit(weightUnit)
        }
    }

    fun setWeightStepKg(stepKg: Double) {
        viewModelScope.launch {
            preferencesRepository.setWeightStepKg(stepKg)
        }
    }

    fun setKeepScreenOnDuringWorkout(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setKeepScreenOnDuringWorkout(enabled)
        }
    }

    fun setDefaultRestSeconds(seconds: Int) {
        viewModelScope.launch {
            preferencesRepository.setDefaultRestSeconds(seconds)
        }
    }

    fun setDefaultSetsPerExercise(count: Int) {
        viewModelScope.launch {
            preferencesRepository.setDefaultSetsPerExercise(count)
        }
    }

    fun setBarbellWeightKg(weightKg: Double) {
        viewModelScope.launch {
            preferencesRepository.setBarbellWeightKg(weightKg)
        }
    }

    fun setRestTimerSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setRestTimerSoundEnabled(enabled)
        }
    }

    fun setRestTimerVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setRestTimerVibrationEnabled(enabled)
        }
    }

    fun togglePlateKg(plateKg: Double) {
        val current = preferences.value.availablePlatesKg
        val exists = current.any { abs(it - plateKg) < 0.01 }
        val updated = if (exists) {
            val remaining = current.filterNot { abs(it - plateKg) < 0.01 }
            if (remaining.isEmpty()) current else remaining
        } else {
            current + plateKg
        }
        viewModelScope.launch {
            preferencesRepository.setAvailablePlatesKg(updated)
        }
    }

    fun setWorkoutReminder(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            preferencesRepository.setWorkoutReminder(enabled, hour, minute)
            if (enabled) {
                reminderScheduler.scheduleDailyReminder(hour, minute)
            } else {
                reminderScheduler.cancelDailyReminder()
            }
        }
    }

    fun saveAiConfig(
        mode: AiMode,
        cloudApiKey: String,
        cloudModel: String,
        localServerUrl: String,
        localModel: String,
    ) {
        viewModelScope.launch {
            preferencesRepository.setAiConfig(
                mode = mode,
                cloudApiKey = cloudApiKey,
                cloudModel = cloudModel,
                localServerUrl = localServerUrl,
                localModel = localModel,
            )
            _aiTestStatus.value = null
        }
    }

    fun testAiWeeklySummary() {
        viewModelScope.launch {
            _aiTestStatus.value = "Requête en cours…"
            val result = aiAssistant.summarizeWeek(
                AiWeeklySummaryRequest(
                    completedSessionsCount = 3,
                    avgKcal = 2400,
                    avgProteinG = 160,
                    ewmaWeightDeltaKg = -0.2,
                ),
            )
            _aiTestStatus.value = when (result) {
                AiResult.Disabled -> "IA désactivée."
                is AiResult.Success -> result.data.summaryText
                is AiResult.Error -> "Erreur : ${result.message}"
            }
        }
    }

    fun saveGithubUpdateToken(token: String) {
        viewModelScope.launch {
            preferencesRepository.setGithubUpdateToken(token)
        }
    }

    fun checkForUpdate(tokenOverride: String? = null) {
        val token = tokenOverride ?: preferences.value.githubUpdateToken
        viewModelScope.launch {
            if (tokenOverride != null) {
                preferencesRepository.setGithubUpdateToken(tokenOverride)
            }
            _updateState.value = _updateState.value.copy(
                isChecking = true,
                statusMessage = null,
            )
            val result = appUpdateManager.checkForUpdate(token)
            _updateState.value = result.fold(
                onSuccess = { info ->
                    UpdateUiState(
                        updateInfo = info,
                        statusMessage = if (info.isUpdateAvailable) {
                            "Nouvelle version disponible : ${info.tagName}"
                        } else {
                            "Application à jour (${com.cadence.app.BuildConfig.VERSION_NAME})."
                        },
                    )
                },
                onFailure = { err ->
                    UpdateUiState(statusMessage = err.message ?: "Erreur vérification mise à jour")
                },
            )
        }
    }

    fun downloadAndInstallUpdate(tokenOverride: String? = null) {
        val info = _updateState.value.updateInfo ?: return
        val token = tokenOverride ?: preferences.value.githubUpdateToken
        viewModelScope.launch {
            _updateState.value = _updateState.value.copy(
                isDownloading = true,
                downloadProgressPercent = 0,
            )
            val result = appUpdateManager.downloadAndLaunchInstall(
                update = info,
                githubToken = token,
                onProgressPercent = { pct ->
                    _updateState.value = _updateState.value.copy(downloadProgressPercent = pct)
                },
            )
            _updateState.value = _updateState.value.copy(
                isDownloading = false,
                statusMessage = result.fold(
                    onSuccess = { "Installeur lancé pour ${info.tagName}." },
                    onFailure = { err -> err.message ?: "Échec du téléchargement" },
                ),
            )
        }
    }
}
