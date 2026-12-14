package com.cadence.app.ui.screen.generator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.RoutineGoal
import com.cadence.app.domain.model.GeneratedProgram
import com.cadence.app.domain.model.GeneratedWorkout
import com.cadence.app.domain.model.GenerationMode
import com.cadence.app.domain.model.WorkoutGenerationRequest
import com.cadence.app.domain.repository.EquipmentRepository
import com.cadence.app.domain.usecase.GenerateWorkoutUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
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

sealed interface GeneratorEvent {
    data object WorkoutStarted : GeneratorEvent
    data class RoutineSaved(val routineId: String) : GeneratorEvent
}

data class WorkoutGeneratorUiState(
    val mode: GenerationMode = GenerationMode.SINGLE_SESSION,
    val goal: RoutineGoal = RoutineGoal.HYPERTROPHY,
    val availableMinutes: Int = 45,
    val sessionsPerWeek: Int = 3,
    val fatigueLevel: Int = 2,
    val targetMuscles: Set<MuscleGroup> = emptySet(),
    val availableEquipmentCount: Int = 0,
    val isGenerating: Boolean = false,
    val generatedProgram: GeneratedProgram? = null,
)

@HiltViewModel
class WorkoutGeneratorViewModel @Inject constructor(
    private val equipmentRepository: EquipmentRepository,
    private val generateWorkoutUseCase: GenerateWorkoutUseCase,
) : ViewModel() {

    private data class GeneratorConfig(
        val mode: GenerationMode = GenerationMode.SINGLE_SESSION,
        val goal: RoutineGoal = RoutineGoal.HYPERTROPHY,
        val availableMinutes: Int = 45,
        val sessionsPerWeek: Int = 3,
        val fatigueLevel: Int = 2,
        val targetMuscles: Set<MuscleGroup> = emptySet(),
    )

    private val configState = MutableStateFlow(GeneratorConfig())
    private val busyState = MutableStateFlow(false)
    private val programState = MutableStateFlow<GeneratedProgram?>(null)
    private val availableEquipmentIdsState = MutableStateFlow<Set<String>>(emptySet())

    private val _events = MutableSharedFlow<GeneratorEvent>()
    val events: SharedFlow<GeneratorEvent> = _events.asSharedFlow()

    val uiState: StateFlow<WorkoutGeneratorUiState> = combine(
        configState,
        equipmentRepository.observeAll(),
        busyState,
        programState,
    ) { config, equipmentList, isGenerating, program ->
        val availableIds = equipmentList.filter { it.isAvailable }.map { it.id }.toSet()
        availableEquipmentIdsState.value = availableIds

        WorkoutGeneratorUiState(
            mode = config.mode,
            goal = config.goal,
            availableMinutes = config.availableMinutes,
            sessionsPerWeek = config.sessionsPerWeek,
            fatigueLevel = config.fatigueLevel,
            targetMuscles = config.targetMuscles,
            availableEquipmentCount = availableIds.size,
            isGenerating = isGenerating,
            generatedProgram = program,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WorkoutGeneratorUiState(),
    )

    fun setMode(mode: GenerationMode) {
        configState.value = configState.value.copy(mode = mode)
        programState.value = null
    }

    fun setGoal(goal: RoutineGoal) {
        configState.value = configState.value.copy(goal = goal)
    }

    fun setDuration(minutes: Int) {
        configState.value = configState.value.copy(availableMinutes = minutes)
    }

    fun setFrequency(sessions: Int) {
        configState.value = configState.value.copy(sessionsPerWeek = sessions)
    }

    fun setFatigue(level: Int) {
        configState.value = configState.value.copy(fatigueLevel = level.coerceIn(1, 5))
    }

    fun toggleMusclePreset(muscles: Set<MuscleGroup>) {
        val current = configState.value.targetMuscles
        val updated = if (muscles.all { it in current }) {
            current - muscles
        } else {
            current + muscles
        }
        configState.value = configState.value.copy(targetMuscles = updated)
    }

    fun generate() {
        viewModelScope.launch {
            busyState.value = true
            val config = configState.value
            val request = WorkoutGenerationRequest(
                mode = config.mode,
                goal = config.goal,
                availableSessionsPerWeek = config.sessionsPerWeek,
                availableMinutes = config.availableMinutes,
                availableEquipmentIds = availableEquipmentIdsState.value,
                targetMuscleGroups = config.targetMuscles,
                fatigueLevel = config.fatigueLevel,
            )
            programState.value = generateWorkoutUseCase.generate(request)
            busyState.value = false
        }
    }

    fun startWorkout(workout: GeneratedWorkout) {
        viewModelScope.launch {
            busyState.value = true
            generateWorkoutUseCase.startGeneratedWorkout(workout)
            busyState.value = false
            _events.emit(GeneratorEvent.WorkoutStarted)
        }
    }

    fun saveAsRoutine() {
        val program = programState.value ?: return
        viewModelScope.launch {
            busyState.value = true
            val saved = generateWorkoutUseCase.saveProgramAsRoutine(
                program = program,
                equipmentIds = availableEquipmentIdsState.value,
            )
            busyState.value = false
            _events.emit(GeneratorEvent.RoutineSaved(saved.id))
        }
    }
}
