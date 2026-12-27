package com.cadence.app.ui.screen.history

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.SetType
import com.cadence.app.core.model.WeightUnit
import com.cadence.app.data.preferences.UserPreferencesRepository
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.WorkoutSession
import com.cadence.app.domain.repository.BodyMetricRepository
import com.cadence.app.domain.repository.ExerciseRepository
import com.cadence.app.domain.repository.WorkoutRepository
import com.cadence.app.domain.usecase.CalorieBurnEstimator
import com.cadence.app.domain.usecase.EffectiveWeightCalculator
import com.cadence.app.domain.usecase.VolumeCalculator
import com.cadence.app.ui.navigation.CadenceDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.math.roundToInt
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
    val estimatedKcal: Int = 0,
    val durationMinutes: Int = 0,
    val totalTonnageKg: Double = 0.0,
    val muscleVolume: Map<MuscleGroup, Double> = emptyMap(),
)

@HiltViewModel
class HistoryDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val workoutRepository: WorkoutRepository,
    exerciseRepository: ExerciseRepository,
    bodyMetricRepository: BodyMetricRepository,
    preferencesRepository: UserPreferencesRepository,
    private val calorieBurnEstimator: CalorieBurnEstimator,
    private val effectiveWeightCalculator: EffectiveWeightCalculator,
    private val volumeCalculator: VolumeCalculator,
) : ViewModel() {

    private val route: CadenceDestination.HistoryDetailRoute = savedStateHandle.toRoute()

    private val _deletedEvent = MutableSharedFlow<Unit>()
    val deletedEvent: SharedFlow<Unit> = _deletedEvent.asSharedFlow()

    private val _repeatStartedEvent = MutableSharedFlow<Unit>()
    val repeatStartedEvent: SharedFlow<Unit> = _repeatStartedEvent.asSharedFlow()

    val uiState: StateFlow<HistoryDetailUiState> = combine(
        workoutRepository.observeSessionById(route.sessionId),
        exerciseRepository.observeAll(),
        bodyMetricRepository.observeAllDesc(),
        preferencesRepository.userPreferences,
    ) { session, exercises, metrics, prefs ->
        val exercisesById = exercises.associateBy { it.id }
        val latestWeight = metrics.firstOrNull { it.weightKg != null }?.weightKg
        val kcal = session?.let { calorieBurnEstimator.estimateKcal(it, latestWeight) } ?: 0
        val durationMin = session?.let { calorieBurnEstimator.sessionDurationMinutes(it).roundToInt() } ?: 0
        val tonnage = session?.exerciseLogs
            ?.filter { !it.isSkipped }
            ?.sumOf { log ->
                val ex = exercisesById[log.exerciseId] ?: return@sumOf 0.0
                log.sets.filter { it.isCompleted && it.setType != SetType.WARMUP }.sumOf { set ->
                    effectiveWeightCalculator.setTonnageKg(
                        exercise = ex,
                        set = set,
                        weightEntryModeOverride = log.weightEntryModeOverride,
                        pulleyRatio = log.pulleyRatio,
                    )
                }
            } ?: 0.0

        val muscleVolume = session?.let {
            volumeCalculator.sessionMuscleVolume(it, exercisesById)
        }.orEmpty()

        HistoryDetailUiState(
            isLoading = false,
            session = session,
            exercisesById = exercisesById,
            weightUnit = prefs.weightUnit,
            estimatedKcal = kcal,
            durationMinutes = durationMin,
            totalTonnageKg = tonnage,
            muscleVolume = muscleVolume,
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

    fun repeatSession() {
        val source = uiState.value.session ?: return
        viewModelScope.launch {
            val newSession = workoutRepository.startOrResumeFreeSession(
                name = source.name,
                sessionType = source.sessionType,
            )
            source.exerciseLogs
                .filter { !it.isSkipped }
                .sortedBy { it.orderIndex }
                .forEach { log ->
                    workoutRepository.addExerciseToSession(newSession.id, log.exerciseId)
                }
            _repeatStartedEvent.emit(Unit)
        }
    }
}
