package com.cadence.app.ui.screen.routine

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.RoutineGoal
import com.cadence.app.domain.model.Equipment
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.ExerciseFilter
import com.cadence.app.domain.model.Routine
import com.cadence.app.domain.model.RoutineDay
import com.cadence.app.domain.model.RoutineExercise
import com.cadence.app.domain.repository.EquipmentRepository
import com.cadence.app.domain.repository.ExerciseRepository
import com.cadence.app.domain.repository.RoutineRepository
import com.cadence.app.domain.repository.WorkoutRepository
import com.cadence.app.domain.usecase.FilterExercisesUseCase
import com.cadence.app.ui.navigation.CadenceDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RoutineDetailUiState(
    val isLoading: Boolean = true,
    val routine: Routine? = null,
    val exercisesById: Map<String, Exercise> = emptyMap(),
    val allActiveExercises: List<Exercise> = emptyList(),
    val equipmentList: List<Equipment> = emptyList(),
)

@HiltViewModel
class RoutineDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val routineRepository: RoutineRepository,
    private val workoutRepository: WorkoutRepository,
    exerciseRepository: ExerciseRepository,
    equipmentRepository: EquipmentRepository,
    private val filterExercisesUseCase: FilterExercisesUseCase,
) : ViewModel() {

    private val route: CadenceDestination.RoutineDetailRoute = savedStateHandle.toRoute()

    private val _startWorkoutEvent = MutableSharedFlow<Unit>()
    val startWorkoutEvent: SharedFlow<Unit> = _startWorkoutEvent.asSharedFlow()

    val uiState: StateFlow<RoutineDetailUiState> = combine(
        routineRepository.observeById(route.routineId),
        exerciseRepository.observeAll(),
        equipmentRepository.observeAll(),
    ) { routine, exercises, equipment ->
        RoutineDetailUiState(
            isLoading = false,
            routine = routine,
            exercisesById = exercises.associateBy { it.id },
            allActiveExercises = exercises.filter { !it.isArchived },
            equipmentList = equipment,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RoutineDetailUiState(),
    )

    fun updateRoutineMeta(
        name: String,
        goal: RoutineGoal,
        weeklyFrequency: Int,
        estimatedDurationMinutes: Int,
    ) {
        val current = uiState.value.routine ?: return
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        saveUpdatedRoutine(
            current.copy(
                name = cleanName,
                goal = goal,
                weeklyFrequency = weeklyFrequency.coerceIn(1, 14),
                estimatedDurationMinutes = estimatedDurationMinutes.coerceIn(15, 240),
            ),
        )
    }

    fun addDay(dayName: String) {
        val current = uiState.value.routine ?: return
        val nextIndex = (current.days.maxOfOrNull { it.orderIndex } ?: -1) + 1
        val newDay = RoutineDay(
            id = UUID.randomUUID().toString(),
            routineId = current.id,
            name = dayName,
            orderIndex = nextIndex,
        )
        saveUpdatedRoutine(current.copy(days = current.days + newDay))
    }

    fun renameDay(dayId: String, newName: String) {
        val current = uiState.value.routine ?: return
        val clean = newName.trim()
        if (clean.isEmpty()) return
        val updatedDays = current.days.map { if (it.id == dayId) it.copy(name = clean) else it }
        saveUpdatedRoutine(current.copy(days = updatedDays))
    }

    fun removeDay(dayId: String) {
        val current = uiState.value.routine ?: return
        val updatedDays = current.days
            .filter { it.id != dayId }
            .mapIndexed { idx, d -> d.copy(orderIndex = idx) }
        saveUpdatedRoutine(current.copy(days = updatedDays))
    }

    fun addExerciseToDay(dayId: String, exerciseId: String) {
        val current = uiState.value.routine ?: return
        val updatedDays = current.days.map { day ->
            if (day.id != dayId) {
                day
            } else {
                val nextOrder = (day.exercises.maxOfOrNull { it.orderIndex } ?: -1) + 1
                val newEx = RoutineExercise(
                    id = UUID.randomUUID().toString(),
                    routineDayId = dayId,
                    exerciseId = exerciseId,
                    orderIndex = nextOrder,
                    targetSets = 3,
                    targetRepsMin = 8,
                    targetRepsMax = 12,
                    restSeconds = 90,
                )
                day.copy(exercises = day.exercises + newEx)
            }
        }
        saveUpdatedRoutine(current.copy(days = updatedDays))
    }

    fun adjustExerciseSets(dayId: String, routineExerciseId: String, delta: Int) {
        updateRoutineExercise(dayId, routineExerciseId) { ex ->
            ex.copy(targetSets = (ex.targetSets + delta).coerceIn(1, 20))
        }
    }

    fun updateExerciseTargets(
        dayId: String,
        routineExerciseId: String,
        targetSets: Int,
        repsMin: Int?,
        repsMax: Int?,
        weightKg: Double?,
        restSeconds: Int,
        notes: String,
    ) {
        updateRoutineExercise(dayId, routineExerciseId) { ex ->
            ex.copy(
                targetSets = targetSets.coerceIn(1, 20),
                targetRepsMin = repsMin?.coerceIn(1, 100),
                targetRepsMax = repsMax?.coerceIn(1, 100),
                targetWeightKg = weightKg?.takeIf { it >= 0.0 },
                restSeconds = restSeconds.coerceIn(15, 600),
                notes = notes.trim(),
            )
        }
    }

    fun moveExerciseInDay(dayId: String, routineExerciseId: String, delta: Int) {
        val current = uiState.value.routine ?: return
        val updatedDays = current.days.map { day ->
            if (day.id != dayId) {
                day
            } else {
                val sorted = day.exercises.sortedBy { it.orderIndex }.toMutableList()
                val idx = sorted.indexOfFirst { it.id == routineExerciseId }
                val targetIdx = idx + delta
                if (idx >= 0 && targetIdx in sorted.indices) {
                    val item = sorted.removeAt(idx)
                    sorted.add(targetIdx, item)
                    day.copy(exercises = sorted.mapIndexed { i, ex -> ex.copy(orderIndex = i) })
                } else {
                    day
                }
            }
        }
        saveUpdatedRoutine(current.copy(days = updatedDays))
    }

    fun removeExerciseFromDay(dayId: String, routineExerciseId: String) {
        val current = uiState.value.routine ?: return
        val updatedDays = current.days.map { day ->
            if (day.id != dayId) {
                day
            } else {
                val remaining = day.exercises
                    .filter { it.id != routineExerciseId }
                    .mapIndexed { idx, ex -> ex.copy(orderIndex = idx) }
                day.copy(exercises = remaining)
            }
        }
        saveUpdatedRoutine(current.copy(days = updatedDays))
    }

    fun startWorkoutFromDay(day: RoutineDay) {
        val routine = uiState.value.routine ?: return
        viewModelScope.launch {
            workoutRepository.startSessionFromRoutineDay(routine, day)
            _startWorkoutEvent.emit(Unit)
        }
    }

    fun filterPickerExercises(
        query: String,
        muscleGroup: MuscleGroup?,
        favoritesOnly: Boolean,
    ): List<Exercise> {
        val state = uiState.value
        return filterExercisesUseCase(
            exercises = state.allActiveExercises,
            equipmentList = state.equipmentList,
            filter = ExerciseFilter(
                query = query,
                muscleGroup = muscleGroup,
                favoritesOnly = favoritesOnly,
            ),
        )
    }

    private fun updateRoutineExercise(
        dayId: String,
        routineExerciseId: String,
        transform: (RoutineExercise) -> RoutineExercise,
    ) {
        val current = uiState.value.routine ?: return
        val updatedDays = current.days.map { day ->
            if (day.id != dayId) {
                day
            } else {
                day.copy(
                    exercises = day.exercises.map { ex ->
                        if (ex.id == routineExerciseId) transform(ex) else ex
                    },
                )
            }
        }
        saveUpdatedRoutine(current.copy(days = updatedDays))
    }

    private fun saveUpdatedRoutine(updated: Routine) {
        viewModelScope.launch {
            routineRepository.saveRoutine(updated.copy(updatedAt = Instant.now()))
        }
    }
}
