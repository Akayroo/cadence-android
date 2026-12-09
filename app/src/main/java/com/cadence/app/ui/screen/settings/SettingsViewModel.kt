package com.cadence.app.ui.screen.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadence.app.core.model.ThemeMode
import com.cadence.app.core.model.WeightUnit
import com.cadence.app.data.preferences.UserPreferences
import com.cadence.app.data.preferences.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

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
}
