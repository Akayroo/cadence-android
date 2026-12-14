package com.cadence.app.ui.screen.training

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadence.app.domain.repository.EquipmentRepository
import com.cadence.app.domain.repository.ExerciseRepository
import com.cadence.app.domain.repository.RoutineRepository
import com.cadence.app.domain.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class TrainingHubUiState(
    val activeExerciseCount: Int = 0,
    val availableEquipmentCount: Int = 0,
    val totalEquipmentCount: Int = 0,
    val completedSessionCount: Int = 0,
    val activeSessionName: String? = null,
    val activeRoutineName: String? = null,
    val routineCount: Int = 0,
)

@HiltViewModel
class TrainingViewModel @Inject constructor(
    exerciseRepository: ExerciseRepository,
    equipmentRepository: EquipmentRepository,
    workoutRepository: WorkoutRepository,
    routineRepository: RoutineRepository,
) : ViewModel() {

    val uiState: StateFlow<TrainingHubUiState> = combine(
        exerciseRepository.observeAll(),
        equipmentRepository.observeAll(),
        workoutRepository.observeCompletedSessions(),
        workoutRepository.observeActiveSession(),
        routineRepository.observeAll(),
    ) { exercises, equipment, completedSessions, activeSession, routines ->
        val activeRoutines = routines.filter { !it.isArchived }
        TrainingHubUiState(
            activeExerciseCount = exercises.count { !it.isArchived },
            availableEquipmentCount = equipment.count { it.isAvailable },
            totalEquipmentCount = equipment.size,
            completedSessionCount = completedSessions.size,
            activeSessionName = activeSession?.name,
            activeRoutineName = activeRoutines.firstOrNull { it.isActive }?.name,
            routineCount = activeRoutines.size,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TrainingHubUiState(),
    )
}
