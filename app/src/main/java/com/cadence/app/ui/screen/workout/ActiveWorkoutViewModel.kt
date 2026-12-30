package com.cadence.app.ui.screen.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadence.app.core.format.UnitFormatter
import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.OneRmFormula
import com.cadence.app.core.model.PulleyRatio
import com.cadence.app.core.model.RecordType
import com.cadence.app.core.model.SessionType
import com.cadence.app.core.model.SetType
import com.cadence.app.core.model.WeightEntryMode
import com.cadence.app.core.model.WeightUnit
import com.cadence.app.data.backup.AutoBackupManager
import com.cadence.app.data.preferences.UserPreferences
import com.cadence.app.data.preferences.UserPreferencesRepository
import com.cadence.app.domain.model.Equipment
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.ExerciseLog
import com.cadence.app.domain.model.PersonalRecord
import com.cadence.app.domain.model.PreviousExercisePerformance
import com.cadence.app.domain.model.SetLog
import com.cadence.app.domain.model.WorkoutSession
import com.cadence.app.domain.repository.EquipmentRepository
import com.cadence.app.domain.repository.ExerciseRepository
import com.cadence.app.domain.repository.PersonalRecordRepository
import com.cadence.app.domain.repository.RoutineRepository
import com.cadence.app.domain.repository.WorkoutRepository
import com.cadence.app.domain.timer.RestTimerState
import com.cadence.app.domain.usecase.CardioField
import com.cadence.app.domain.usecase.CardioMetricsCalculator
import com.cadence.app.domain.usecase.DetectRoutineModificationsUseCase
import com.cadence.app.domain.usecase.EffectiveWeightCalculator
import com.cadence.app.domain.usecase.ExerciseSetupHelper
import com.cadence.app.domain.usecase.FilterExercisesUseCase
import com.cadence.app.domain.usecase.OneRmCalculator
import com.cadence.app.domain.usecase.PlateBreakdown
import com.cadence.app.domain.usecase.PlateCalculatorUseCase
import com.cadence.app.domain.usecase.PropagateSetValuesUseCase
import com.cadence.app.domain.usecase.SessionTypeInferrer
import com.cadence.app.domain.usecase.SuggestSimilarExercisesUseCase
import com.cadence.app.domain.usecase.VolumeCalculator
import com.cadence.app.service.RestTimerController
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class KeypadField {
    WEIGHT,
    REPS,
    REPS_RIGHT,
    RIR,
    RIR_RIGHT,
    DURATION_SECONDS,
    DURATION_MINUTES,
    DISTANCE_METERS,
    DISTANCE_KM,
    INCLINE_PERCENT,
    AVG_SPEED_KMH,
    MACHINE_CALORIES,
    AVG_HEART_RATE,
}

data class KeypadTarget(
    val setLog: SetLog,
    val field: KeypadField,
    val title: String,
    val initialText: String,
    val allowDecimal: Boolean,
    val nextStepLabel: String? = null,
    val currentRir: Int? = null,
    val stepIndex: Int? = null,
    val unitSuffix: String? = null,
)

data class ActiveWorkoutUiState(
    val session: WorkoutSession? = null,
    val exercisesById: Map<String, Exercise> = emptyMap(),
    val allActiveExercises: List<Exercise> = emptyList(),
    val equipmentList: List<Equipment> = emptyList(),
    val equipmentById: Map<String, Equipment> = emptyMap(),
    val previousPerformances: Map<String, PreviousExercisePerformance> = emptyMap(),
    val collapsedLogIds: Set<String> = emptySet(),
    val preferences: UserPreferences = UserPreferences(),
    val timerState: RestTimerState = RestTimerState.Idle,
    val activeKeypadTarget: KeypadTarget? = null,
    val plateBreakdown: PlateBreakdown? = null,
    val liveTonnageKg: Double = 0.0,
    val completedSetsCount: Int = 0,
    val livePrExerciseIds: Set<String> = emptySet(),
    val liveMuscleVolume: Map<MuscleGroup, Double> = emptyMap(),
    val inferredSessionType: SessionType = SessionType.HYPERTROPHY,
)

sealed interface ActiveWorkoutEvent {
    data class SessionFinished(val completedSessionId: String?) : ActiveWorkoutEvent
    data class AskRoutineUpdate(val completedSession: WorkoutSession) : ActiveWorkoutEvent
}

@HiltViewModel
class ActiveWorkoutViewModel @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val routineRepository: RoutineRepository,
    private val exerciseRepository: ExerciseRepository,
    equipmentRepository: EquipmentRepository,
    personalRecordRepository: PersonalRecordRepository,
    preferencesRepository: UserPreferencesRepository,
    private val restTimerController: RestTimerController,
    private val plateCalculatorUseCase: PlateCalculatorUseCase,
    private val suggestSimilarExercisesUseCase: SuggestSimilarExercisesUseCase,
    private val filterExercisesUseCase: FilterExercisesUseCase,
    private val detectRoutineModificationsUseCase: DetectRoutineModificationsUseCase,
    private val effectiveWeightCalculator: EffectiveWeightCalculator,
    private val oneRmCalculator: OneRmCalculator,
    private val volumeCalculator: VolumeCalculator,
    private val sessionTypeInferrer: SessionTypeInferrer,
    private val propagateSetValuesUseCase: PropagateSetValuesUseCase,
    private val autoBackupManager: AutoBackupManager,
) : ViewModel() {

    private val collapsedIdsState = MutableStateFlow<Set<String>>(emptySet())
    private val prevPerfCache = MutableStateFlow<Map<String, PreviousExercisePerformance>>(emptyMap())
    private val keypadTargetState = MutableStateFlow<KeypadTarget?>(null)
    private val plateBreakdownState = MutableStateFlow<PlateBreakdown?>(null)
    private var plateCalcTargetWeightKg: Double = 0.0

    private val _events = MutableSharedFlow<ActiveWorkoutEvent>()
    val events: SharedFlow<ActiveWorkoutEvent> = _events.asSharedFlow()

    val uiState: StateFlow<ActiveWorkoutUiState> = combine(
        workoutRepository.observeActiveSession(),
        exerciseRepository.observeAll(),
        equipmentRepository.observeAll(),
        preferencesRepository.userPreferences,
        restTimerController.state,
        collapsedIdsState,
        prevPerfCache,
        keypadTargetState,
        plateBreakdownState,
        personalRecordRepository.observeAll(),
    ) { values ->
        val session = values[0] as WorkoutSession?
        @Suppress("UNCHECKED_CAST")
        val allExercises = values[1] as List<Exercise>
        @Suppress("UNCHECKED_CAST")
        val equipment = values[2] as List<Equipment>
        val prefs = values[3] as UserPreferences
        val timerState = values[4] as RestTimerState
        @Suppress("UNCHECKED_CAST")
        val collapsedIds = values[5] as Set<String>
        @Suppress("UNCHECKED_CAST")
        val prevPerfs = values[6] as Map<String, PreviousExercisePerformance>
        val keypadTarget = values[7] as KeypadTarget?
        val plateBreakdown = values[8] as PlateBreakdown?
        @Suppress("UNCHECKED_CAST")
        val existingRecords = values[9] as List<PersonalRecord>

        val exercisesById = allExercises.associateBy { it.id }
        val equipmentById = equipment.associateBy { it.id }
        val maxExisting1RmByExercise = existingRecords
            .filter { it.recordType == RecordType.ESTIMATED_1RM && it.value > 0.0 }
            .groupBy { it.exerciseId }
            .mapValues { (_, list) -> list.maxOf { it.value } }

        var liveTonnage = 0.0
        var completedSets = 0
        val livePrIds = mutableSetOf<String>()

        session?.exerciseLogs
            ?.filter { !it.isSkipped }
            ?.forEach { log ->
                val ex = exercisesById[log.exerciseId] ?: return@forEach
                val prevBest1Rm = maxExisting1RmByExercise[log.exerciseId]
                log.sets
                    .filter { it.isCompleted && it.setType != SetType.WARMUP }
                    .forEach { set ->
                        completedSets += 1
                        liveTonnage += effectiveWeightCalculator.setTonnageKg(
                            exercise = ex,
                            set = set,
                            weightEntryModeOverride = log.weightEntryModeOverride,
                            pulleyRatio = log.pulleyRatio,
                        )
                        if (prevBest1Rm != null && prevBest1Rm > 0.0) {
                            val est = oneRmCalculator.estimateSet1Rm(
                                exercise = ex,
                                set = set,
                                formula = OneRmFormula.EPLEY,
                                pulleyRatio = log.pulleyRatio,
                            )
                            if (est != null && est > prevBest1Rm + 0.05) {
                                livePrIds += log.exerciseId
                            }
                        }
                    }
            }

        val liveMuscleVolume = if (session != null) {
            volumeCalculator.sessionMuscleVolume(session, exercisesById)
        } else {
            emptyMap()
        }

        val inferredType = if (session != null) {
            sessionTypeInferrer.infer(session.exerciseLogs, exercisesById)
        } else {
            SessionType.HYPERTROPHY
        }

        ActiveWorkoutUiState(
            session = session,
            exercisesById = exercisesById,
            allActiveExercises = allExercises.filter { !it.isArchived },
            equipmentList = equipment,
            equipmentById = equipmentById,
            previousPerformances = prevPerfs,
            collapsedLogIds = collapsedIds,
            preferences = prefs,
            timerState = timerState,
            activeKeypadTarget = keypadTarget,
            plateBreakdown = plateBreakdown,
            liveTonnageKg = liveTonnage,
            completedSetsCount = completedSets,
            livePrExerciseIds = livePrIds,
            liveMuscleVolume = liveMuscleVolume,
            inferredSessionType = inferredType,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ActiveWorkoutUiState(),
    )

    fun ensureSessionStarted(defaultName: String) {
        viewModelScope.launch {
            val session = workoutRepository.startOrResumeFreeSession(defaultName)
            session.exerciseLogs.forEach { log ->
                loadPreviousPerformance(log.exerciseId)
            }
        }
    }

    fun toggleCollapse(exerciseLogId: String) {
        collapsedIdsState.update { current ->
            if (exerciseLogId in current) current - exerciseLogId else current + exerciseLogId
        }
    }

    fun addExercise(exerciseId: String) {
        val state = uiState.value
        val session = state.session ?: return
        val exercise = state.exercisesById[exerciseId]
        val defaultSets = if (ExerciseSetupHelper.isCardioBlockExercise(exercise)) {
            1
        } else {
            state.preferences.defaultSetsPerExercise.coerceIn(1, 5)
        }
        viewModelScope.launch {
            workoutRepository.addExerciseToSession(
                sessionId = session.id,
                exerciseId = exerciseId,
                defaultSetCount = defaultSets,
            )
            loadPreviousPerformance(exerciseId)
        }
    }

    fun replaceExercise(exerciseLogId: String, newExerciseId: String) {
        val state = uiState.value
        val exercise = state.exercisesById[newExerciseId]
        val defaultSets = if (ExerciseSetupHelper.isCardioBlockExercise(exercise)) {
            1
        } else {
            state.preferences.defaultSetsPerExercise.coerceIn(1, 5)
        }
        viewModelScope.launch {
            workoutRepository.replaceExerciseInLog(
                exerciseLogId = exerciseLogId,
                newExerciseId = newExerciseId,
                defaultSetCount = defaultSets,
            )
            loadPreviousPerformance(newExerciseId)
        }
    }

    fun updateLogSetup(
        log: ExerciseLog,
        modeOverride: WeightEntryMode?,
        pulleyRatio: PulleyRatio?,
        gripVariant: String,
    ) {
        viewModelScope.launch {
            workoutRepository.updateExerciseLogSetup(
                exerciseLogId = log.id,
                weightEntryModeOverride = modeOverride,
                pulleyRatio = pulleyRatio,
                gripVariant = gripVariant,
            )
        }
    }

    fun updateExercisePinnedNote(exerciseId: String, note: String) {
        viewModelScope.launch {
            exerciseRepository.updatePinnedNote(exerciseId, note.trim())
        }
    }

    fun toggleSkipExercise(log: ExerciseLog) {
        viewModelScope.launch {
            workoutRepository.setExerciseSkipped(log.id, !log.isSkipped)
        }
    }

    fun toggleSupersetWithNext(log: ExerciseLog) {
        val logs = uiState.value.session?.exerciseLogs ?: return
        val index = logs.indexOfFirst { it.id == log.id }
        if (index == -1) return

        viewModelScope.launch {
            if (log.supersetGroupId != null) {
                workoutRepository.setSupersetGroup(log.id, null)
            } else {
                val nextLog = logs.getOrNull(index + 1)
                val groupId = nextLog?.supersetGroupId ?: nextAvailableSupersetLabel(logs)
                workoutRepository.setSupersetGroup(log.id, groupId)
                if (nextLog != null && nextLog.supersetGroupId == null) {
                    workoutRepository.setSupersetGroup(nextLog.id, groupId)
                }
            }
        }
    }

    fun removeExerciseLog(exerciseLogId: String) {
        viewModelScope.launch {
            workoutRepository.removeExerciseLog(exerciseLogId)
        }
    }

    fun addOrCopySet(log: ExerciseLog) {
        viewModelScope.launch {
            val lastSet = log.sets.lastOrNull()
            val nextNumber = (lastSet?.setNumber ?: 0) + 1
            val newSet = SetLog(
                id = UUID.randomUUID().toString(),
                exerciseLogId = log.id,
                setNumber = nextNumber,
                setType = SetType.NORMAL,
                reps = lastSet?.reps,
                repsRight = lastSet?.repsRight,
                weightKg = lastSet?.weightKg,
                durationSeconds = lastSet?.durationSeconds,
                distanceMeters = lastSet?.distanceMeters,
                inclinePercent = lastSet?.inclinePercent,
                avgSpeedKmh = lastSet?.avgSpeedKmh,
                machineCalories = lastSet?.machineCalories,
                avgHeartRate = lastSet?.avgHeartRate,
                rir = lastSet?.rir,
                rirRight = lastSet?.rirRight,
                isCompleted = false,
            )
            workoutRepository.upsertSetLog(newSet)
        }
    }

    fun deleteSet(setLogId: String) {
        viewModelScope.launch {
            workoutRepository.deleteSetLog(setLogId)
        }
    }

    fun adjustWeight(setLog: SetLog, deltaKg: Double) {
        val next = ((setLog.weightKg ?: 0.0) + deltaKg).coerceAtLeast(0.0)
        val updated = setLog.copy(weightKg = next)
        viewModelScope.launch {
            upsertAndPropagate(updated = updated, propagateWeight = true)
        }
    }

    fun adjustReps(setLog: SetLog, delta: Double) {
        val next = ((setLog.reps ?: 0.0) + delta).coerceAtLeast(0.0)
        val updated = setLog.copy(reps = next)
        viewModelScope.launch {
            if (next > 0.0) {
                maybeAutoCompleteAndStartRest(original = setLog, updated = updated)
            } else {
                workoutRepository.upsertSetLog(updated)
            }
            propagateToSubsequentSets(updated = updated, propagateReps = true)
        }
    }

    fun adjustRepsRight(setLog: SetLog, delta: Double) {
        val base = setLog.repsRight ?: setLog.reps ?: 0.0
        val next = (base + delta).coerceAtLeast(0.0)
        val updated = setLog.copy(repsRight = next)
        viewModelScope.launch {
            if (next > 0.0) {
                maybeAutoCompleteAndStartRest(original = setLog, updated = updated)
            } else {
                workoutRepository.upsertSetLog(updated)
            }
            propagateToSubsequentSets(updated = updated, propagateRepsRight = true)
        }
    }

    fun toggleSetSplitSides(setLog: SetLog) {
        val hasSplit = setLog.repsRight != null || setLog.rirRight != null
        val updated = if (hasSplit) {
            setLog.copy(repsRight = null, rirRight = null)
        } else {
            setLog.copy(repsRight = setLog.reps ?: 0.0, rirRight = setLog.rir)
        }
        viewModelScope.launch {
            workoutRepository.upsertSetLog(updated)
        }
    }

    fun setRir(setLog: SetLog, rir: Int?) {
        val updated = setLog.copy(rir = rir)
        viewModelScope.launch {
            if (rir != null) {
                maybeAutoCompleteAndStartRest(original = setLog, updated = updated)
            } else {
                workoutRepository.upsertSetLog(updated)
            }
        }
    }

    fun setRirRight(setLog: SetLog, rirRight: Int?) {
        val updated = setLog.copy(rirRight = rirRight)
        viewModelScope.launch {
            if (rirRight != null) {
                maybeAutoCompleteAndStartRest(original = setLog, updated = updated)
            } else {
                workoutRepository.upsertSetLog(updated)
            }
        }
    }

    fun setSetType(setLog: SetLog, setType: SetType) {
        viewModelScope.launch {
            workoutRepository.upsertSetLog(
                setLog.copy(
                    setType = setType,
                    isFailed = setType == SetType.FAILURE,
                ),
            )
        }
    }

    fun moveExercise(exerciseLogId: String, delta: Int) {
        val sessionId = uiState.value.session?.id ?: return
        viewModelScope.launch {
            workoutRepository.moveExerciseLog(sessionId, exerciseLogId, delta)
        }
    }

    fun generateWarmupSets(exerciseLog: ExerciseLog) {
        val baseWeight = exerciseLog.sets
            .firstOrNull { it.setType != SetType.WARMUP && (it.weightKg ?: 0.0) > 0.0 }
            ?.weightKg
            ?: 40.0
        fun roundTo25(raw: Double): Double =
            (kotlin.math.round(raw / 2.5) * 2.5).coerceAtLeast(0.0)

        val warmupSpecs = listOf(
            roundTo25(baseWeight * 0.50) to 8.0,
            roundTo25(baseWeight * 0.70) to 4.0,
            roundTo25(baseWeight * 0.85) to 2.0,
        )
        viewModelScope.launch {
            exerciseLog.sets.forEach { existing ->
                workoutRepository.upsertSetLog(existing.copy(setNumber = existing.setNumber + warmupSpecs.size))
            }
            warmupSpecs.forEachIndexed { idx, (weight, reps) ->
                workoutRepository.upsertSetLog(
                    SetLog(
                        id = UUID.randomUUID().toString(),
                        exerciseLogId = exerciseLog.id,
                        setNumber = idx + 1,
                        setType = SetType.WARMUP,
                        reps = reps,
                        weightKg = weight,
                        restSeconds = 60,
                        isCompleted = false,
                    ),
                )
            }
        }
    }

    fun toggleSetCompleted(setLog: SetLog, exerciseName: String) {
        val newCompleted = !setLog.isCompleted
        val exercise = exerciseForLog(setLog.exerciseLogId)
        val isCardio = ExerciseSetupHelper.isCardioBlockExercise(exercise)
        val updated = setLog.copy(
            isCompleted = newCompleted,
            completedAt = if (newCompleted) Instant.now() else null,
        )
        viewModelScope.launch {
            workoutRepository.upsertSetLog(updated)
            if (newCompleted && !isCardio) {
                propagateToSubsequentSets(
                    updated = updated,
                    propagateWeight = updated.weightKg != null,
                    propagateReps = updated.reps != null,
                    propagateRepsRight = updated.repsRight != null,
                )
                if (setLog.setType != SetType.WARMUP) {
                    restTimerController.start(
                        durationSeconds = uiState.value.preferences.defaultRestSeconds,
                        exerciseName = exerciseName,
                    )
                }
            }
        }
    }

    fun openKeypad(setLog: SetLog, field: KeypadField, title: String) {
        val weightUnit = uiState.value.preferences.weightUnit
        val exercise = exerciseForLog(setLog.exerciseLogId)
        val tracking = exercise?.trackingType ?: ExerciseTrackingType.WEIGHT_REPS
        val hasReps = tracking == ExerciseTrackingType.WEIGHT_REPS ||
            tracking == ExerciseTrackingType.BODYWEIGHT_REPS ||
            tracking == ExerciseTrackingType.WEIGHTED_BODYWEIGHT ||
            tracking == ExerciseTrackingType.ASSISTED_BODYWEIGHT
        val isStrengthRirFlow = hasReps && !ExerciseSetupHelper.isCardioBlockExercise(exercise)

        val initialText = when (field) {
            KeypadField.WEIGHT -> {
                val kg = setLog.weightKg
                if (kg == null) {
                    ""
                } else {
                    val display = if (weightUnit == WeightUnit.LBS) UnitFormatter.kgToLbs(kg) else kg
                    UnitFormatter.formatDecimal(display, 2).replace(',', '.')
                }
            }

            KeypadField.REPS -> setLog.reps?.let {
                UnitFormatter.formatDecimal(it, 1).replace(',', '.')
            } ?: ""

            KeypadField.REPS_RIGHT -> setLog.repsRight?.let {
                UnitFormatter.formatDecimal(it, 1).replace(',', '.')
            } ?: ""

            KeypadField.RIR -> setLog.rir?.toString().orEmpty()
            KeypadField.RIR_RIGHT -> setLog.rirRight?.toString().orEmpty()

            KeypadField.DURATION_SECONDS -> setLog.durationSeconds?.toString() ?: ""
            KeypadField.DURATION_MINUTES -> setLog.durationSeconds?.let {
                UnitFormatter.formatDecimal(it / 60.0, 1).replace(',', '.')
            } ?: ""

            KeypadField.DISTANCE_METERS -> setLog.distanceMeters?.let {
                UnitFormatter.formatDecimal(it, 1).replace(',', '.')
            } ?: ""

            KeypadField.DISTANCE_KM -> setLog.distanceMeters?.let {
                UnitFormatter.formatDecimal(it / 1000.0, 2).replace(',', '.')
            } ?: ""

            KeypadField.INCLINE_PERCENT -> setLog.inclinePercent?.let {
                UnitFormatter.formatDecimal(it, 1).replace(',', '.')
            } ?: ""

            KeypadField.AVG_SPEED_KMH -> setLog.avgSpeedKmh?.let {
                UnitFormatter.formatDecimal(it, 1).replace(',', '.')
            } ?: ""

            KeypadField.MACHINE_CALORIES -> setLog.machineCalories?.toString() ?: ""
            KeypadField.AVG_HEART_RATE -> setLog.avgHeartRate?.toString() ?: ""
        }

        val (stepIndex, nextStepLabel) = when (field) {
            KeypadField.WEIGHT -> if (isStrengthRirFlow) 0 to "Suivant → Reps" else null to null
            KeypadField.REPS -> if (isStrengthRirFlow) 1 to "Suivant → RIR" else null to null
            KeypadField.REPS_RIGHT -> if (isStrengthRirFlow) 1 to "Suivant → RIR D" else null to null
            KeypadField.RIR -> 2 to null
            KeypadField.RIR_RIGHT -> 2 to null
            else -> null to null
        }

        val unitSuffix = when (field) {
            KeypadField.WEIGHT -> if (weightUnit == WeightUnit.LBS) "lbs" else "kg"
            KeypadField.DURATION_MINUTES -> "min"
            KeypadField.DURATION_SECONDS -> "s"
            KeypadField.DISTANCE_KM -> "km"
            KeypadField.DISTANCE_METERS -> "m"
            KeypadField.INCLINE_PERCENT -> "%"
            KeypadField.AVG_SPEED_KMH -> "km/h"
            KeypadField.MACHINE_CALORIES -> "kcal"
            KeypadField.AVG_HEART_RATE -> "bpm"
            else -> null
        }

        keypadTargetState.value = KeypadTarget(
            setLog = setLog,
            field = field,
            title = title,
            initialText = initialText,
            allowDecimal = field in setOf(
                KeypadField.WEIGHT,
                KeypadField.REPS,
                KeypadField.REPS_RIGHT,
                KeypadField.DURATION_MINUTES,
                KeypadField.DISTANCE_METERS,
                KeypadField.DISTANCE_KM,
                KeypadField.INCLINE_PERCENT,
                KeypadField.AVG_SPEED_KMH,
            ),
            nextStepLabel = nextStepLabel,
            currentRir = when (field) {
                KeypadField.RIR -> setLog.rir
                KeypadField.RIR_RIGHT -> setLog.rirRight
                else -> null
            },
            stepIndex = stepIndex,
            unitSuffix = unitSuffix,
        )
    }

    fun dismissKeypad() {
        keypadTargetState.value = null
    }

    fun commitKeypadValue(rawText: String, advanceToNext: Boolean = true) {
        val target = keypadTargetState.value ?: return
        val normalized = rawText.replace(',', '.').trim()
        val weightUnit = uiState.value.preferences.weightUnit
        val original = target.setLog
        val exercise = exerciseForLog(original.exerciseLogId)
        val isCardio = ExerciseSetupHelper.isCardioBlockExercise(exercise)
        val tracking = exercise?.trackingType ?: ExerciseTrackingType.WEIGHT_REPS
        val hasReps = tracking == ExerciseTrackingType.WEIGHT_REPS ||
            tracking == ExerciseTrackingType.BODYWEIGHT_REPS ||
            tracking == ExerciseTrackingType.WEIGHTED_BODYWEIGHT ||
            tracking == ExerciseTrackingType.ASSISTED_BODYWEIGHT
        val isStrengthRirFlow = hasReps && !isCardio

        var shouldAutoComplete = false
        var propagateWeight = false
        var propagateReps = false
        var propagateRepsRight = false

        val updated = when (target.field) {
            KeypadField.WEIGHT -> {
                val parsed = normalized.toDoubleOrNull()?.coerceAtLeast(0.0)
                val kg = if (parsed != null && weightUnit == WeightUnit.LBS) {
                    UnitFormatter.lbsToKg(parsed)
                } else {
                    parsed
                }
                propagateWeight = kg != null
                original.copy(weightKg = kg)
            }

            KeypadField.REPS -> {
                val parsed = normalized.toDoubleOrNull()?.coerceAtLeast(0.0)
                shouldAutoComplete = parsed != null && parsed > 0.0
                propagateReps = parsed != null
                original.copy(reps = parsed)
            }

            KeypadField.REPS_RIGHT -> {
                val parsed = normalized.toDoubleOrNull()?.coerceAtLeast(0.0)
                shouldAutoComplete = parsed != null && parsed > 0.0
                propagateRepsRight = parsed != null
                original.copy(repsRight = parsed)
            }

            KeypadField.RIR, KeypadField.RIR_RIGHT -> {
                keypadTargetState.value = null
                return
            }

            KeypadField.DURATION_SECONDS -> original.copy(
                durationSeconds = normalized.toIntOrNull()?.coerceAtLeast(0),
            ).let { CardioMetricsCalculator.deriveMissingMetrics(it, CardioField.DURATION) }

            KeypadField.DURATION_MINUTES -> {
                val mins = normalized.toDoubleOrNull()?.coerceAtLeast(0.0)
                val secs = mins?.let { kotlin.math.round(it * 60.0).toInt() }
                original.copy(durationSeconds = secs)
                    .let { CardioMetricsCalculator.deriveMissingMetrics(it, CardioField.DURATION) }
            }

            KeypadField.DISTANCE_METERS -> original.copy(
                distanceMeters = normalized.toDoubleOrNull()?.coerceAtLeast(0.0),
            ).let { CardioMetricsCalculator.deriveMissingMetrics(it, CardioField.DISTANCE) }

            KeypadField.DISTANCE_KM -> {
                val km = normalized.toDoubleOrNull()?.coerceAtLeast(0.0)
                original.copy(distanceMeters = km?.let { it * 1000.0 })
                    .let { CardioMetricsCalculator.deriveMissingMetrics(it, CardioField.DISTANCE) }
            }

            KeypadField.INCLINE_PERCENT -> original.copy(
                inclinePercent = normalized.toDoubleOrNull()?.coerceIn(0.0, 45.0),
            )

            KeypadField.AVG_SPEED_KMH -> original.copy(
                avgSpeedKmh = normalized.toDoubleOrNull()?.coerceIn(0.0, 60.0),
            ).let { CardioMetricsCalculator.deriveMissingMetrics(it, CardioField.SPEED) }

            KeypadField.MACHINE_CALORIES -> original.copy(
                machineCalories = normalized.toIntOrNull()?.coerceAtLeast(0),
            )

            KeypadField.AVG_HEART_RATE -> original.copy(
                avgHeartRate = normalized.toIntOrNull()?.coerceIn(30, 240),
            )
        }

        val persisted = if (shouldAutoComplete && !original.isCompleted) {
            updated.copy(isCompleted = true, completedAt = Instant.now())
        } else {
            updated
        }

        // Advance seamlessly inside the same sheet when chaining Poids -> Reps -> RIR
        if (advanceToNext && isStrengthRirFlow) {
            when (target.field) {
                KeypadField.WEIGHT -> {
                    val hasSplit = persisted.repsRight != null || persisted.rirRight != null
                    openKeypad(
                        setLog = persisted,
                        field = KeypadField.REPS,
                        title = if (hasSplit) "Répétitions (Gauche)" else "Répétitions",
                    )
                }

                KeypadField.REPS -> {
                    val hasSplit = persisted.repsRight != null || persisted.rirRight != null
                    openKeypad(
                        setLog = persisted,
                        field = KeypadField.RIR,
                        title = if (hasSplit) "RIR (Gauche)" else "RIR (Répétitions en réserve)",
                    )
                }

                KeypadField.REPS_RIGHT -> {
                    openKeypad(
                        setLog = persisted,
                        field = KeypadField.RIR_RIGHT,
                        title = "RIR (Droite)",
                    )
                }

                else -> keypadTargetState.value = null
            }
        } else {
            keypadTargetState.value = null
        }

        viewModelScope.launch {
            if (shouldAutoComplete) {
                maybeAutoCompleteAndStartRest(original = original, updated = updated)
            } else {
                workoutRepository.upsertSetLog(updated)
            }
            if (propagateWeight || propagateReps || propagateRepsRight) {
                propagateToSubsequentSets(
                    updated = persisted,
                    propagateWeight = propagateWeight,
                    propagateReps = propagateReps,
                    propagateRepsRight = propagateRepsRight,
                )
            }
        }
    }

    fun commitKeypadRir(rir: Int?) {
        val target = keypadTargetState.value ?: return
        val original = target.setLog
        val updated = when (target.field) {
            KeypadField.RIR -> original.copy(rir = rir)
            KeypadField.RIR_RIGHT -> original.copy(rirRight = rir)
            else -> {
                keypadTargetState.value = null
                return
            }
        }

        val hasSplit = updated.repsRight != null || updated.rirRight != null
        val persisted = if (rir != null && !original.isCompleted) {
            updated.copy(isCompleted = true, completedAt = Instant.now())
        } else {
            updated
        }

        if (target.field == KeypadField.RIR && hasSplit) {
            openKeypad(
                setLog = persisted,
                field = KeypadField.REPS_RIGHT,
                title = "Répétitions (Droite)",
            )
        } else {
            keypadTargetState.value = null
        }

        viewModelScope.launch {
            if (rir != null) {
                maybeAutoCompleteAndStartRest(original = original, updated = updated)
            } else {
                workoutRepository.upsertSetLog(updated)
            }
        }
    }

    fun openPlateCalculator(weightKg: Double, exercise: Exercise?) {
        val prefs = uiState.value.preferences
        plateCalcTargetWeightKg = weightKg
        val defaultBarKg = PlateCalculatorUseCase.defaultBarWeightKg(exercise, prefs.barbellWeightKg)
        plateBreakdownState.value = plateCalculatorUseCase(
            targetWeightKg = weightKg,
            barbellWeightKg = defaultBarKg,
            availablePlatesKg = prefs.availablePlatesKg,
        )
    }

    fun updatePlateCalculatorBarWeight(barWeightKg: Double) {
        val prefs = uiState.value.preferences
        plateBreakdownState.value = plateCalculatorUseCase(
            targetWeightKg = plateCalcTargetWeightKg,
            barbellWeightKg = barWeightKg,
            availablePlatesKg = prefs.availablePlatesKg,
        )
    }

    fun dismissPlateCalculator() {
        plateBreakdownState.value = null
    }

    fun startManualTimer() {
        restTimerController.start(
            durationSeconds = uiState.value.preferences.defaultRestSeconds,
            exerciseName = "",
        )
    }

    fun addTimerSeconds(deltaSeconds: Int) {
        restTimerController.addSeconds(deltaSeconds)
    }

    fun skipTimer() {
        restTimerController.skip()
    }

    fun getSimilarExercises(targetExercise: Exercise): List<Exercise> {
        val state = uiState.value
        val inSessionIds = state.session?.exerciseLogs?.map { it.exerciseId }?.toSet().orEmpty()
        return suggestSimilarExercisesUseCase(
            target = targetExercise,
            allExercises = state.allActiveExercises,
            equipmentList = state.equipmentList,
            alreadyInSessionExerciseIds = inSessionIds,
            onlyAvailableEquipment = false,
        )
    }

    fun filterPickerExercises(
        query: String,
        muscleGroup: MuscleGroup?,
        onlyAvailableEquipment: Boolean,
        favoritesOnly: Boolean,
    ): List<Exercise> {
        val state = uiState.value
        return filterExercisesUseCase(
            exercises = state.allActiveExercises,
            equipmentList = state.equipmentList,
            filter = com.cadence.app.domain.model.ExerciseFilter(
                query = query,
                muscleGroup = muscleGroup,
                onlyAvailableEquipment = onlyAvailableEquipment,
                favoritesOnly = favoritesOnly,
            ),
        )
    }

    fun finishSession(
        sessionRpe: Double?,
        preFatigueLevel: Int?,
        notes: String,
        sessionType: SessionType,
    ) {
        val session = uiState.value.session ?: return
        viewModelScope.launch {
            restTimerController.skip()
            workoutRepository.completeSession(
                sessionId = session.id,
                sessionRpe = sessionRpe,
                preFatigueLevel = preFatigueLevel,
                notes = notes,
                sessionType = sessionType,
            )
            launch { autoBackupManager.triggerAutoBackupIfEnabled() }

            val routineId = session.routineId
            val routineDayId = session.routineDayId
            if (routineId != null && routineDayId != null) {
                val routine = routineRepository.getById(routineId)
                val routineDay = routine?.days?.firstOrNull { it.id == routineDayId }
                if (detectRoutineModificationsUseCase(routineDay, session)) {
                    _events.emit(ActiveWorkoutEvent.AskRoutineUpdate(session))
                    return@launch
                }
            }
            _events.emit(ActiveWorkoutEvent.SessionFinished(session.id))
        }
    }

    fun confirmRoutineUpdate(completedSession: WorkoutSession) {
        val dayId = completedSession.routineDayId ?: return
        viewModelScope.launch {
            workoutRepository.updateRoutineDayFromSession(dayId, completedSession)
            _events.emit(ActiveWorkoutEvent.SessionFinished(completedSession.id))
        }
    }

    fun dismissRoutineUpdate(completedSessionId: String) {
        viewModelScope.launch {
            _events.emit(ActiveWorkoutEvent.SessionFinished(completedSessionId))
        }
    }

    fun cancelSession() {
        val sessionId = uiState.value.session?.id ?: return
        viewModelScope.launch {
            restTimerController.skip()
            workoutRepository.cancelSession(sessionId)
            _events.emit(ActiveWorkoutEvent.SessionFinished(null))
        }
    }

    private suspend fun upsertAndPropagate(
        updated: SetLog,
        propagateWeight: Boolean = false,
        propagateReps: Boolean = false,
        propagateRepsRight: Boolean = false,
    ) {
        workoutRepository.upsertSetLog(updated)
        propagateToSubsequentSets(
            updated = updated,
            propagateWeight = propagateWeight,
            propagateReps = propagateReps,
            propagateRepsRight = propagateRepsRight,
        )
    }

    private suspend fun propagateToSubsequentSets(
        updated: SetLog,
        propagateWeight: Boolean = false,
        propagateReps: Boolean = false,
        propagateRepsRight: Boolean = false,
    ) {
        val log = uiState.value.session?.exerciseLogs
            ?.firstOrNull { it.id == updated.exerciseLogId }
            ?: return
        val changed = propagateSetValuesUseCase(
            allSets = log.sets,
            editedSet = updated,
            propagateWeight = propagateWeight,
            propagateReps = propagateReps,
            propagateRepsRight = propagateRepsRight,
        )
        changed.forEach { set ->
            workoutRepository.upsertSetLog(set)
        }
    }

    private suspend fun maybeAutoCompleteAndStartRest(original: SetLog, updated: SetLog) {
        val exercise = exerciseForLog(updated.exerciseLogId)
        val isCardio = ExerciseSetupHelper.isCardioBlockExercise(exercise)
        if (!original.isCompleted) {
            workoutRepository.upsertSetLog(
                updated.copy(
                    isCompleted = true,
                    completedAt = Instant.now(),
                ),
            )
            if (updated.setType != SetType.WARMUP && !isCardio) {
                restTimerController.start(
                    durationSeconds = uiState.value.preferences.defaultRestSeconds,
                    exerciseName = exercise?.name.orEmpty(),
                )
            }
        } else {
            workoutRepository.upsertSetLog(updated)
        }
    }

    private fun exerciseForLog(exerciseLogId: String): Exercise? {
        val state = uiState.value
        val log = state.session?.exerciseLogs?.firstOrNull { it.id == exerciseLogId } ?: return null
        return state.exercisesById[log.exerciseId]
    }

    private fun exerciseNameFor(exerciseLogId: String): String =
        exerciseForLog(exerciseLogId)?.name.orEmpty()

    private fun loadPreviousPerformance(exerciseId: String) {
        if (exerciseId in prevPerfCache.value) return
        viewModelScope.launch {
            val perf = workoutRepository.getLastPerformance(exerciseId)
            if (perf != null) {
                prevPerfCache.update { it + (exerciseId to perf) }
            }
        }
    }

    private fun nextAvailableSupersetLabel(logs: List<ExerciseLog>): String {
        val used = logs.mapNotNull { it.supersetGroupId }.toSet()
        return ('A'..'Z').firstOrNull { it.toString() !in used }?.toString() ?: "S"
    }
}
