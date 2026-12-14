package com.cadence.app.ui.screen.routine

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadence.app.core.model.RoutineGoal
import com.cadence.app.domain.model.Routine
import com.cadence.app.domain.model.RoutineDay
import com.cadence.app.domain.repository.RoutineRepository
import com.cadence.app.domain.usecase.DuplicateRoutineUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RoutineListUiState(
    val routines: List<Routine> = emptyList(),
    val includeArchived: Boolean = false,
)

@HiltViewModel
class RoutineListViewModel @Inject constructor(
    private val routineRepository: RoutineRepository,
    private val duplicateRoutineUseCase: DuplicateRoutineUseCase,
) : ViewModel() {

    private val includeArchivedState = MutableStateFlow(false)

    private val _createdRoutineId = MutableSharedFlow<String>()
    val createdRoutineId: SharedFlow<String> = _createdRoutineId.asSharedFlow()

    val uiState: StateFlow<RoutineListUiState> = combine(
        routineRepository.observeAll(),
        includeArchivedState,
    ) { allRoutines, includeArchived ->
        val filtered = if (includeArchived) {
            allRoutines
        } else {
            allRoutines.filter { !it.isArchived }
        }
        RoutineListUiState(
            routines = filtered,
            includeArchived = includeArchived,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RoutineListUiState(),
    )

    fun toggleIncludeArchived() {
        includeArchivedState.value = !includeArchivedState.value
    }

    fun createEmptyRoutine(defaultName: String, defaultDayName: String) {
        viewModelScope.launch {
            val routineId = UUID.randomUUID().toString()
            val dayId = UUID.randomUUID().toString()
            val newRoutine = Routine(
                id = routineId,
                name = defaultName,
                goal = RoutineGoal.HYPERTROPHY,
                weeklyFrequency = 3,
                estimatedDurationMinutes = 60,
                isActive = uiState.value.routines.none { it.isActive },
                updatedAt = Instant.now(),
                days = listOf(
                    RoutineDay(
                        id = dayId,
                        routineId = routineId,
                        name = defaultDayName,
                        orderIndex = 0,
                    ),
                ),
            )
            routineRepository.saveRoutine(newRoutine)
            _createdRoutineId.emit(routineId)
        }
    }

    fun setActive(routineId: String) {
        viewModelScope.launch {
            routineRepository.setActiveRoutine(routineId)
        }
    }

    fun duplicate(routine: Routine) {
        viewModelScope.launch {
            val copy = duplicateRoutineUseCase(routine)
            routineRepository.saveRoutine(copy)
        }
    }

    fun toggleArchive(routine: Routine) {
        viewModelScope.launch {
            routineRepository.setArchived(routine.id, !routine.isArchived)
        }
    }
}
