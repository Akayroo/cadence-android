package com.cadence.app.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadence.app.core.model.ThemeMode
import com.cadence.app.data.preferences.UserPreferencesRepository
import com.cadence.app.domain.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class MainViewModel @Inject constructor(
    preferencesRepository: UserPreferencesRepository,
    workoutRepository: WorkoutRepository,
) : ViewModel() {

    private val _pendingSharedFileUri = MutableStateFlow<Uri?>(null)
    val pendingSharedFileUri: StateFlow<Uri?> = _pendingSharedFileUri.asStateFlow()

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

    fun setPendingSharedFileUri(uri: Uri?) {
        _pendingSharedFileUri.value = uri
    }

    fun consumePendingSharedFileUri() {
        _pendingSharedFileUri.value = null
    }
}
