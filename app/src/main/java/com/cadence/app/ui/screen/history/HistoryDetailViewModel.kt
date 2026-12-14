package com.cadence.app.ui.screen.history

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.cadence.app.core.model.WeightUnit
import com.cadence.app.data.preferences.UserPreferencesRepository
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.WorkoutSession
import com.cadence.app.domain.repository.ExerciseRepository
import com.cadence.app.domain.repository.WorkoutRepository
import com.cadence.app.ui.navigation.CadenceDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HistoryDetailUiState(
    val isLoading: Boolean = true,
    val session: WorkoutSession? = null,
    val exercisesById: Map<String, Exercise> = emptyMap(),
    val weightUnit: WeightUnit = WeightUnit.KG,
)

@HiltViewModel
class HistoryDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val workoutRepository: WorkoutRepository,
    exerciseRepository: ExerciseRepository,
    preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val route: CadenceDestination.HistoryDetailRoute = savedStateHandle.toRoute()

    private val _deletedEvent = MutableSharedFlow<Unit>()
    val deletedEvent: SharedFlow<Unit> = _deletedEvent.asSharedFlow()

    val uiState: StateFlow<HistoryDetailUiState> = combine(
        workoutRepository.observeSessionById(route.sessionId),
        exerciseRepository.observeAll(),
        preferencesRepository.userPreferences,
    ) { session, exercises, prefs ->
        HistoryDetailUiState(
            isLoading = false,
            session = session,
            exercisesById = exercises.associateBy { it.id },
            weightUnit = prefs.weightUnit,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryDetailUiState(),
    )

    fun updateNotes(notes: String) {
        viewModelScope.launch {
            workoutRepository.updateSessionNotes(route.sessionId, notes)
        }
    }

    fun deleteSession() {
        viewModelScope.launch {
            workoutRepository.deleteSession(route.sessionId)
            _deletedEvent.emit(Unit)
        }
    }
}
