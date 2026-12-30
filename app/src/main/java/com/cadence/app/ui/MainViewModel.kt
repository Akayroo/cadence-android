package com.cadence.app.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadence.app.core.model.ThemeMode
import com.cadence.app.data.garmin.HealthConnectManager
import com.cadence.app.data.preferences.UserPreferencesRepository
import com.cadence.app.domain.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class MainViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    workoutRepository: WorkoutRepository,
    private val healthConnectManager: HealthConnectManager,
) : ViewModel() {

    private val _pendingSharedFileUri = MutableStateFlow<Uri?>(null)
    val pendingSharedFileUri: StateFlow<Uri?> = _pendingSharedFileUri.asStateFlow()

    private val _healthSyncMessage = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val healthSyncMessage: SharedFlow<String> = _healthSyncMessage.asSharedFlow()

    val themeMode: StateFlow<ThemeMode> = preferencesRepository.userPreferences
        .map { it.themeMode }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ThemeMode.DARK,
        )

    val activeSessionName: StateFlow<String?> = workoutRepository.observeActiveSession()
        .map { it?.name }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    val showNutritionModule: StateFlow<Boolean> = preferencesRepository.userPreferences
        .map { it.showNutritionModule }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = true,
        )

    fun onAppForegrounded() {
        viewModelScope.launch {
            val prefs = runCatching { preferencesRepository.userPreferences.first() }.getOrNull()
                ?: return@launch
            if (!prefs.autoSyncHealthConnectOnLaunch) return@launch
            val result = healthConnectManager.syncOnAppOpenIfAuthorized(days = 7L) ?: return@launch
            result.onSuccess { summary ->
                val totalUpdates = summary.importedActivities +
                    summary.updatedCheckIns +
                    summary.importedWeights
                if (totalUpdates > 0) {
                    val parts = buildList {
                        if (summary.importedActivities > 0) {
                            add("${summary.importedActivities} séance(s)")
                        }
                        if (summary.updatedCheckIns > 0) {
                            add("${summary.updatedCheckIns} check-in(s)")
                        }
                        if (summary.importedWeights > 0) {
                            add("${summary.importedWeights} pesée(s)")
                        }
                    }
                    _healthSyncMessage.tryEmit("Health Connect sync : ${parts.joinToString(", ")}")
                }
            }
        }
    }

    fun setPendingSharedFileUri(uri: Uri?) {
        _pendingSharedFileUri.value = uri
    }

    fun consumePendingSharedFileUri() {
        _pendingSharedFileUri.value = null
    }
}
