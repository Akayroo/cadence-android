package com.cadence.app.ui.screen.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadence.app.core.format.UnitFormatter
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.OneRmFormula
import com.cadence.app.core.model.SessionType
import com.cadence.app.core.model.SetType
import com.cadence.app.core.model.WeightUnit
import com.cadence.app.data.preferences.UserPreferencesRepository
import com.cadence.app.domain.model.BodyMetric
import com.cadence.app.domain.model.DailyCheckIn
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.ExerciseSessionStats
import com.cadence.app.domain.model.PersonalRecord
import com.cadence.app.domain.model.StagnationAlert
import com.cadence.app.domain.model.WeightTrendPoint
import com.cadence.app.domain.model.WorkoutSession
import com.cadence.app.domain.repository.BodyMetricRepository
import com.cadence.app.domain.repository.DailyCheckInRepository
import com.cadence.app.domain.repository.ExerciseRepository
import com.cadence.app.domain.repository.NutritionRepository
import com.cadence.app.domain.repository.PersonalRecordRepository
import com.cadence.app.domain.repository.WorkoutRepository
import com.cadence.app.domain.usecase.EffectiveWeightCalculator
import com.cadence.app.domain.usecase.EnduranceRecordsSummary
import com.cadence.app.domain.usecase.EnduranceRecordsUseCase
import com.cadence.app.domain.usecase.NutritionCalculator
import com.cadence.app.domain.usecase.OneRmCalculator
import com.cadence.app.domain.usecase.SessionTypeInferrer
import com.cadence.app.domain.usecase.StagnationDetector
import com.cadence.app.domain.usecase.TrainingLoadSummary
import com.cadence.app.domain.usecase.TrainingLoadUseCase
import com.cadence.app.domain.usecase.VolumeCalculator
import com.cadence.app.domain.usecase.WeightTrendCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ActivityDayKind {
    NONE,
    STRENGTH,
    CARDIO,
    HYBRID,
}

data class WeeklyRecapSummary(
    val thisWeekSessions: Int,
    val prevWeekSessions: Int,
    val thisWeekTonnageKg: Double,
    val prevWeekTonnageKg: Double,
    val thisWeekSets: Int,
)

data class ProgressUiState(
    val weightUnit: WeightUnit = WeightUnit.KG,
    val selectedFormula: OneRmFormula = OneRmFormula.EPLEY,
    val exercisesWithData: List<Exercise> = emptyList(),
    val selectedExercise: Exercise? = null,
    val selectedExerciseStats: List<ExerciseSessionStats> = emptyList(),
    val selectedExerciseRecords: List<PersonalRecord> = emptyList(),
    val stagnationAlerts: List<StagnationAlert> = emptyList(),
    val weeklyMuscleVolume: List<Pair<MuscleGroup, Double>> = emptyList(),
    val bodyMetrics: List<BodyMetric> = emptyList(),
    val weightTrendPoints: List<WeightTrendPoint> = emptyList(),
    val trainingLoad: TrainingLoadSummary? = null,
    val dailyKcalHistory: List<Pair<LocalDate, Double>> = emptyList(),
    val activityHeatmap: List<Pair<LocalDate, ActivityDayKind>> = emptyList(),
    val weeklyRecap: WeeklyRecapSummary? = null,
    val enduranceRecords: EnduranceRecordsSummary? = null,
)

@HiltViewModel
class ProgressViewModel @Inject constructor(
    workoutRepository: WorkoutRepository,
    exerciseRepository: ExerciseRepository,
    personalRecordRepository: PersonalRecordRepository,
    private val bodyMetricRepository: BodyMetricRepository,
    dailyCheckInRepository: DailyCheckInRepository,
    private val nutritionRepository: NutritionRepository,
    preferencesRepository: UserPreferencesRepository,
    private val effectiveWeightCalculator: EffectiveWeightCalculator,
    private val oneRmCalculator: OneRmCalculator,
    private val volumeCalculator: VolumeCalculator,
    private val stagnationDetector: StagnationDetector,
    private val weightTrendCalculator: WeightTrendCalculator,
    private val trainingLoadUseCase: TrainingLoadUseCase,
    private val enduranceRecordsUseCase: EnduranceRecordsUseCase,
    private val nutritionCalculator: NutritionCalculator,
    private val sessionTypeInferrer: SessionTypeInferrer,
) : ViewModel() {

    private val selectedExerciseIdState = MutableStateFlow<String?>(null)
    private val selectedFormulaState = MutableStateFlow(OneRmFormula.EPLEY)
    private val dailyKcalState = MutableStateFlow<List<Pair<LocalDate, Double>>>(emptyList())

    init {
        viewModelScope.launch {
            val today = LocalDate.now()
            val meals = nutritionRepository.getMealsInRange(today.minusDays(29), today)
            val grouped = meals
                .groupBy { it.date }
                .entries
                .sortedBy { it.key }
                .map { (d, dayMeals) ->
                    d to nutritionCalculator.calculateDailySummary(d, dayMeals, 0, null).consumed.kcal
                }
                .filter { it.second > 0.0 }
            dailyKcalState.value = grouped
        }
    }

    val uiState: StateFlow<ProgressUiState> = combine(
        workoutRepository.observeCompletedSessions(),
        exerciseRepository.observeAll(),
        personalRecordRepository.observeAll(),
        bodyMetricRepository.observeAllDesc(),
        dailyCheckInRepository.observeByDate(LocalDate.now()),
        preferencesRepository.userPreferences,
        selectedExerciseIdState,
        selectedFormulaState,
        dailyKcalState,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val sessions = values[0] as List<WorkoutSession>
        @Suppress("UNCHECKED_CAST")
        val allExercises = values[1] as List<Exercise>
        @Suppress("UNCHECKED_CAST")
        val allRecords = values[2] as List<PersonalRecord>
        @Suppress("UNCHECKED_CAST")
        val bodyMetrics = values[3] as List<BodyMetric>
        val todayCheckIn = values[4] as DailyCheckIn?
        val prefs = values[5] as com.cadence.app.data.preferences.UserPreferences
        val requestedExId = values[6] as String?
        val formula = values[7] as OneRmFormula
        @Suppress("UNCHECKED_CAST")
        val kcalHistory = values[8] as List<Pair<LocalDate, Double>>

        val exercisesById = allExercises.associateBy { it.id }
        val performedIds = sessions
            .flatMap { it.exerciseLogs }
            .filter { !it.isSkipped }
            .map { it.exerciseId }
            .toSet()

        val exercisesWithData = allExercises
            .filter { it.id in performedIds || !it.isArchived }
            .sortedWith(compareByDescending<Exercise> { it.id in performedIds }.thenBy { it.name })

        val selectedExercise = requestedExId?.let { exercisesById[it] }
            ?: exercisesWithData.firstOrNull { it.id in performedIds }
            ?: exercisesWithData.firstOrNull()

        val exerciseStats = if (selectedExercise != null) {
            buildExerciseStats(selectedExercise, sessions, formula)
        } else {
            emptyList()
        }

        val exerciseRecords = if (selectedExercise != null) {
            allRecords.filter { it.exerciseId == selectedExercise.id }
        } else {
            emptyList()
        }

        val today = LocalDate.now()
        val startOfWeek = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val thisWeekSessions = sessions.filter { !it.date.isBefore(startOfWeek) && !it.date.isAfter(today) }
        val weeklyVolume = volumeCalculator.muscleGroupVolume(thisWeekSessions, exercisesById)
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }

        val alerts = stagnationDetector.detectAll(sessions, exercisesById, today)
        val trendPoints = weightTrendCalculator(bodyMetrics)
        val trainingLoad = trainingLoadUseCase(sessions, todayCheckIn, today)
        val enduranceRecords = enduranceRecordsUseCase(sessions, today)

        val prevWeekStart = startOfWeek.minusWeeks(1)
        val prevWeekEnd = startOfWeek.minusDays(1)
        val prevWeekSessions = sessions.filter { !it.date.isBefore(prevWeekStart) && !it.date.isAfter(prevWeekEnd) }

        fun sumTonnage(list: List<WorkoutSession>): Double = list.sumOf { s ->
            s.exerciseLogs.filter { !it.isSkipped }.sumOf { log ->
                val ex = exercisesById[log.exerciseId] ?: return@sumOf 0.0
                log.sets.filter { it.isCompleted && it.setType != SetType.WARMUP }.sumOf { set ->
                    effectiveWeightCalculator.setTonnageKg(
                        exercise = ex,
                        set = set,
                        weightEntryModeOverride = log.weightEntryModeOverride,
                        pulleyRatio = log.pulleyRatio,
                    )
                }
            }
        }

        val thisWeekSets = thisWeekSessions.sumOf { s ->
            s.exerciseLogs.filter { !it.isSkipped }.sumOf { log ->
                log.sets.count { it.isCompleted && it.setType != SetType.WARMUP }
            }
        }

        val weeklyRecap = WeeklyRecapSummary(
            thisWeekSessions = thisWeekSessions.size,
            prevWeekSessions = prevWeekSessions.size,
            thisWeekTonnageKg = sumTonnage(thisWeekSessions),
            prevWeekTonnageKg = sumTonnage(prevWeekSessions),
            thisWeekSets = thisWeekSets,
        )

        val heatmapStart = startOfWeek.minusWeeks(11)
        val sessionsByDate = sessions.groupBy { it.date }
        val activityHeatmap = (0 until 84).map { offset ->
            val date = heatmapStart.plusDays(offset.toLong())
            val daySessions = sessionsByDate[date].orEmpty()
            val kind = when {
                daySessions.isEmpty() -> ActivityDayKind.NONE
                daySessions.size > 1 -> {
                    val hasCardio = daySessions.any { isCardioSession(it, exercisesById) }
                    val hasStrength = daySessions.any { isStrengthSession(it, exercisesById) }
                    when {
                        hasCardio && hasStrength -> ActivityDayKind.HYBRID
                        hasCardio -> ActivityDayKind.CARDIO
                        hasStrength -> ActivityDayKind.STRENGTH
                        else -> ActivityDayKind.HYBRID
                    }
                }
                else -> {
                    val s = daySessions.first()
                    when {
                        isCardioSession(s, exercisesById) -> ActivityDayKind.CARDIO
                        isStrengthSession(s, exercisesById) -> ActivityDayKind.STRENGTH
                        else -> ActivityDayKind.HYBRID
                    }
                }
            }
            date to kind
        }

        ProgressUiState(
            weightUnit = prefs.weightUnit,
            selectedFormula = formula,
            exercisesWithData = exercisesWithData,
            selectedExercise = selectedExercise,
            selectedExerciseStats = exerciseStats,
            selectedExerciseRecords = exerciseRecords,
            stagnationAlerts = alerts,
            weeklyMuscleVolume = weeklyVolume,
            bodyMetrics = bodyMetrics,
            weightTrendPoints = trendPoints,
            trainingLoad = trainingLoad,
            dailyKcalHistory = kcalHistory,
            activityHeatmap = activityHeatmap,
            weeklyRecap = weeklyRecap,
            enduranceRecords = enduranceRecords,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProgressUiState(),
    )

    fun selectExercise(exerciseId: String) {
        selectedExerciseIdState.value = exerciseId
    }

    fun selectFormula(formula: OneRmFormula) {
        selectedFormulaState.value = formula
    }

    fun addBodyMetric(
        weightInput: String,
        waistInput: String,
        armInput: String,
        chestInput: String,
        thighInput: String,
        calfInput: String,
    ) {
        val rawWeight = weightInput.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 }
        val weightKg = if (rawWeight != null && uiState.value.weightUnit == WeightUnit.LBS) {
            UnitFormatter.lbsToKg(rawWeight)
        } else {
            rawWeight
        }
        val waist = waistInput.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 }
        val arm = armInput.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 }
        val chest = chestInput.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 }
        val thigh = thighInput.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 }
        val calf = calfInput.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 }

        if (weightKg == null && waist == null && arm == null && chest == null && thigh == null && calf == null) {
            return
        }

        viewModelScope.launch {
            bodyMetricRepository.upsert(
                BodyMetric(
                    id = UUID.randomUUID().toString(),
                    date = LocalDate.now(),
                    weightKg = weightKg,
                    waistCm = waist,
                    armCm = arm,
                    chestCm = chest,
                    thighCm = thigh,
                    calfCm = calf,
                    updatedAt = Instant.now(),
                ),
            )
        }
    }

    fun deleteBodyMetric(metricId: String) {
        viewModelScope.launch {
            bodyMetricRepository.deleteById(metricId)
        }
    }

    private fun buildExerciseStats(
        exercise: Exercise,
        sessions: List<WorkoutSession>,
        formula: OneRmFormula,
    ): List<ExerciseSessionStats> = sessions
        .sortedWith(compareBy({ it.date }, { it.startedAt }))
        .mapNotNull { session ->
            val log = session.exerciseLogs.firstOrNull {
                it.exerciseId == exercise.id && !it.isSkipped
            } ?: return@mapNotNull null

            val completedSets = log.sets.filter { it.isCompleted && it.setType != SetType.WARMUP }
            if (completedSets.isEmpty()) return@mapNotNull null

            val bestWeight = completedSets.mapNotNull {
                effectiveWeightCalculator.effectiveWeightKg(
                    exercise = exercise,
                    set = it,
                    pulleyRatio = log.pulleyRatio,
                )
            }.maxOrNull()

            val bestE1Rm = completedSets.mapNotNull {
                oneRmCalculator.estimateSet1Rm(
                    exercise = exercise,
                    set = it,
                    formula = formula,
                    pulleyRatio = log.pulleyRatio,
                )
            }.maxOrNull()

            val totalTonnage = completedSets.sumOf {
                effectiveWeightCalculator.setTonnageKg(
                    exercise = exercise,
                    set = it,
                    weightEntryModeOverride = log.weightEntryModeOverride,
                    pulleyRatio = log.pulleyRatio,
                )
            }

            val maxReps = completedSets.flatMap { listOfNotNull(it.reps, it.repsRight) }.maxOrNull()
            val totalDuration = completedSets.sumOf { it.durationSeconds ?: 0 }
            val totalDistance = completedSets.sumOf { it.distanceMeters ?: 0.0 }

            ExerciseSessionStats(
                sessionId = session.id,
                date = session.date,
                bestWeightKg = bestWeight,
                bestE1RmKg = bestE1Rm,
                totalTonnageKg = totalTonnage,
                maxReps = maxReps,
                totalDurationSeconds = totalDuration,
                totalDistanceMeters = totalDistance,
            )
        }

    private fun effectiveSessionType(
        session: WorkoutSession,
        exercisesById: Map<String, Exercise>,
    ): SessionType {
        if (session.sessionType != SessionType.HYBRID) return session.sessionType
        if (session.exerciseLogs.isEmpty()) return session.sessionType
        return sessionTypeInferrer.infer(session.exerciseLogs, exercisesById)
    }

    private fun isCardioSession(
        session: WorkoutSession,
        exercisesById: Map<String, Exercise>,
    ): Boolean {
        val type = effectiveSessionType(session, exercisesById)
        return type == SessionType.RUNNING ||
            type == SessionType.SWIMMING ||
            type == SessionType.CYCLING ||
            type == SessionType.ENDURANCE
    }

    private fun isStrengthSession(
        session: WorkoutSession,
        exercisesById: Map<String, Exercise>,
    ): Boolean {
        val type = effectiveSessionType(session, exercisesById)
        return type == SessionType.STRENGTH ||
            type == SessionType.HYPERTROPHY
    }
}
