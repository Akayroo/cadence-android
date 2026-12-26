package com.cadence.app.domain.engine

import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.MovementPattern
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.RoutineGoal
import com.cadence.app.core.model.SessionStatus
import com.cadence.app.core.model.SessionType
import com.cadence.app.core.model.SetType
import com.cadence.app.domain.model.DecisionReason
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.GeneratedProgram
import com.cadence.app.domain.model.GeneratedWorkout
import com.cadence.app.domain.model.GeneratedWorkoutItem
import com.cadence.app.domain.model.GenerationMode
import com.cadence.app.domain.model.WorkoutGenerationRequest
import com.cadence.app.domain.model.WorkoutSession
import com.cadence.app.domain.usecase.FilterExercisesUseCase
import java.time.Instant
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * Rule-based deterministic workout and weekly program generator.
 * Enforces equipment compatibility, 48h muscle recovery, time budget,
 * compound-first ordering, fatigue volume modulation, and double progression.
 */
class WorkoutGeneratorEngine @Inject constructor(
    private val filterExercisesUseCase: FilterExercisesUseCase,
) {

    fun generate(
        request: WorkoutGenerationRequest,
        allExercises: List<Exercise>,
        recentCompletedSessions: List<WorkoutSession>,
        referenceNow: Instant = Instant.now(),
    ): GeneratedProgram {
        val eligible = filterEligibleExercises(request, allExercises)
        val fatiguedMuscles48h = computeFatiguedMuscles48h(
            sessions = recentCompletedSessions,
            exercisesById = allExercises.associateBy { it.id },
            referenceNow = referenceNow,
        )
        val lastPerfByExercise = buildLastPerformanceIndex(recentCompletedSessions)
        val isHighFatigue = request.fatigueLevel >= 4 || (request.sleepQuality != null && request.sleepQuality <= 2)

        return when (request.mode) {
            GenerationMode.SINGLE_SESSION -> {
                val workout = buildWorkout(
                    dayName = buildSingleSessionName(request),
                    targetMuscles = request.targetMuscleGroups,
                    request = request,
                    eligibleExercises = eligible,
                    fatiguedMuscles48h = if (request.allow48hOverride) emptySet() else fatiguedMuscles48h,
                    lastPerfByExercise = lastPerfByExercise,
                    isHighFatigue = isHighFatigue,
                    usedExerciseIdsInProgram = emptySet(),
                )
                GeneratedProgram(
                    name = workout.name,
                    goal = request.goal,
                    weeklyFrequency = 1,
                    days = listOf(workout),
                    decisions = workout.decisions,
                )
            }

            GenerationMode.WEEKLY_PROGRAM -> {
                val frequency = request.availableSessionsPerWeek.coerceIn(1, 6)
                val splitTemplates = buildWeeklySplit(frequency, request.targetMuscleGroups)
                val programDecisions = mutableListOf(
                    DecisionReason(
                        code = "WEEKLY_SPLIT",
                        title = "Répartition hebdomadaire ($frequency j/sem)",
                        detail = splitDescription(frequency),
                    ),
                )
                if (isHighFatigue) {
                    programDecisions += DecisionReason(
                        code = "FATIGUE_MODULATION",
                        title = "Modulation fatigue appliquée",
                        detail = "Volume réduit de ~25 % et +1 RIR en raison d’une fatigue élevée ou d’un sommeil dégradé.",
                    )
                }

                val usedInProgram = mutableSetOf<String>()
                val days = splitTemplates.mapIndexed { index, (dayTitle, dayMuscles) ->
                    val dayFatigued = if (index == 0 && !request.allow48hOverride) fatiguedMuscles48h else emptySet()
                    val workout = buildWorkout(
                        dayName = dayTitle,
                        targetMuscles = dayMuscles,
                        request = request,
                        eligibleExercises = eligible,
                        fatiguedMuscles48h = dayFatigued,
                        lastPerfByExercise = lastPerfByExercise,
                        isHighFatigue = isHighFatigue,
                        usedExerciseIdsInProgram = usedInProgram,
                    )
                    usedInProgram.addAll(workout.items.map { it.exercise.id })
                    workout
                }

                GeneratedProgram(
                    name = "Programme ${goalLabelFr(request.goal)} ($frequency j/sem)",
                    goal = request.goal,
                    weeklyFrequency = frequency,
                    days = days,
                    decisions = programDecisions,
                )
            }
        }
    }

    private fun filterEligibleExercises(
        request: WorkoutGenerationRequest,
        allExercises: List<Exercise>,
    ): List<Exercise> {
        return allExercises.filter { ex ->
            !ex.isArchived &&
                ex.id !in request.excludedExerciseIds &&
                ex.primaryMuscle !in request.painMuscles &&
                filterExercisesUseCase.isCompatibleWithEquipment(ex, request.availableEquipmentIds)
        }
    }

    private fun computeFatiguedMuscles48h(
        sessions: List<WorkoutSession>,
        exercisesById: Map<String, Exercise>,
        referenceNow: Instant,
    ): Set<MuscleGroup> {
        val cutoff = referenceNow.minusSeconds(48L * 3600L)
        val setsByMuscle = mutableMapOf<MuscleGroup, Int>()

        sessions
            .filter { it.status == SessionStatus.COMPLETED && !it.isDeload }
            .filter { (it.endedAt ?: it.startedAt).isAfter(cutoff) }
            .forEach { session ->
                session.exerciseLogs.filter { !it.isSkipped }.forEach { log ->
                    val exercise = exercisesById[log.exerciseId] ?: return@forEach
                    val effectiveSets = log.sets.count { it.isCompleted && it.setType != SetType.WARMUP }
                    if (effectiveSets > 0) {
                        setsByMuscle[exercise.primaryMuscle] =
                            (setsByMuscle[exercise.primaryMuscle] ?: 0) + effectiveSets
                    }
                }
            }

        return setsByMuscle.filterValues { it >= 2 }.keys
    }

    private fun buildWorkout(
        dayName: String,
        targetMuscles: Set<MuscleGroup>,
        request: WorkoutGenerationRequest,
        eligibleExercises: List<Exercise>,
        fatiguedMuscles48h: Set<MuscleGroup>,
        lastPerfByExercise: Map<String, LastExercisePerf>,
        isHighFatigue: Boolean,
        usedExerciseIdsInProgram: Set<String>,
    ): GeneratedWorkout {
        val decisions = mutableListOf<DecisionReason>()
        decisions += DecisionReason(
            code = "EQUIPMENT_FILTER",
            title = "Compatibilité matériel",
            detail = "${eligibleExercises.size} exercice(s) compatible(s) avec le matériel disponible et sans contrainte de douleur.",
        )

        val muscleMatched = if (targetMuscles.isEmpty()) {
            eligibleExercises.filter { it.primaryMuscle != MuscleGroup.CARDIO }
        } else {
            eligibleExercises.filter { ex ->
                ex.primaryMuscle in targetMuscles ||
                    ex.secondaryMuscles.any { it.muscleGroup in targetMuscles }
            }
        }

        val restedExercises = muscleMatched.filter { it.primaryMuscle !in fatiguedMuscles48h }
        val pool = if (restedExercises.isNotEmpty()) {
            if (restedExercises.size < muscleMatched.size) {
                decisions += DecisionReason(
                    code = "RECOVERY_48H",
                    title = "Récupération 48 h respectée",
                    detail = "Muscles sollicités récemment écartés (${(muscleMatched.size - restedExercises.size)} exercice(s) filtré(s)).",
                )
            }
            restedExercises
        } else {
            if (muscleMatched.isNotEmpty() && fatiguedMuscles48h.isNotEmpty()) {
                decisions += DecisionReason(
                    code = "RECOVERY_48H_FALLBACK",
                    title = "Récupération 48 h (repli)",
                    detail = "Tous les muscles ciblés ont été travaillés sous 48 h ; sélection allégée conservée.",
                )
            }
            muscleMatched
        }

        // Prefer exercises not already used in earlier days of a multi-day program, then favorites, then tier.
        val prioritizedPool = pool.sortedWith(
            compareBy<Exercise> { it.id in usedExerciseIdsInProgram }
                .thenBy { !it.isFavorite }
                .thenBy { movementPriorityTier(it.movementPattern) }
                .thenBy { it.name },
        )

        val selected = selectBalancedExercises(
            pool = prioritizedPool,
            targetMuscles = targetMuscles,
            maxCount = maxExercisesForDuration(request.availableMinutes),
        )

        val goalPrescription = prescriptionForGoal(request.goal)
        val mutableItems = selected.mapIndexed { index, ex ->
            val isCompound = isCompoundPattern(ex.movementPattern)
            val baseSets = if (isCompound) goalPrescription.compoundSets else goalPrescription.isolationSets
            val adjustedSets = if (isHighFatigue) {
                (baseSets * 0.72).roundToInt().coerceAtLeast(2)
            } else {
                baseSets
            }
            val targetRir = (goalPrescription.targetRir + if (isHighFatigue) 1 else 0).coerceAtMost(4)
            val restSec = if (isCompound) goalPrescription.compoundRestSeconds else goalPrescription.isolationRestSeconds

            val (suggestedWeight, progNote) = suggestLoadAndNote(
                exercise = ex,
                repsMin = goalPrescription.repsMin,
                repsMax = goalPrescription.repsMax,
                lastPerf = lastPerfByExercise[ex.id],
            )

            val tierLabel = if (isCompound) "Polyarticulaire" else "Isolation / Gainage"
            GeneratedWorkoutItem(
                exercise = ex,
                orderIndex = index,
                sets = adjustedSets,
                repsMin = if (ex.trackingType == ExerciseTrackingType.TIME) null else goalPrescription.repsMin,
                repsMax = if (ex.trackingType == ExerciseTrackingType.TIME) null else goalPrescription.repsMax,
                durationSeconds = if (ex.trackingType == ExerciseTrackingType.TIME) 45 else null,
                suggestedWeightKg = suggestedWeight,
                targetRir = targetRir,
                restSeconds = restSec,
                rationale = "$tierLabel · $progNote",
            )
        }.toMutableList()

        // Enforce strict time budget (Rule 3): 5 min warmup + 3 min/compound set + 2 min/isolation set.
        trimToTimeBudget(mutableItems, request.availableMinutes.coerceAtLeast(15))
        val reindexed = mutableItems.mapIndexed { idx, item -> item.copy(orderIndex = idx) }
        val estimatedMinutes = estimateDurationMinutes(reindexed)

        decisions += DecisionReason(
            code = "TIME_BUDGET",
            title = "Budget temps respecté (~$estimatedMinutes min)",
            detail = "${reindexed.size} exercice(s) ajusté(s) pour tenir dans ${request.availableMinutes} min.",
        )
        decisions += DecisionReason(
            code = "ORDERING",
            title = "Ordonnancement biomécanique",
            detail = "Polyarticulaires principaux placés en tête, suivis des isolations et du gainage.",
        )
        if (isHighFatigue) {
            decisions += DecisionReason(
                code = "FATIGUE_MODULATION",
                title = "Volume adapté à la fatigue",
                detail = "Séries réduites (~25 %) et RIR relevé d’1 point pour limiter la charge nerveuse.",
            )
        }

        val sessionType = when (request.goal) {
            RoutineGoal.STRENGTH -> SessionType.STRENGTH
            RoutineGoal.HYPERTROPHY -> SessionType.HYPERTROPHY
            RoutineGoal.ENDURANCE -> SessionType.ENDURANCE
            RoutineGoal.MAINTENANCE -> SessionType.HYBRID
            RoutineGoal.LIGHT_REHAB -> SessionType.RECOVERY
        }

        return GeneratedWorkout(
            name = dayName,
            sessionType = sessionType,
            items = reindexed,
            estimatedDurationMinutes = estimatedMinutes,
            decisions = decisions,
        )
    }

    private fun selectBalancedExercises(
        pool: List<Exercise>,
        targetMuscles: Set<MuscleGroup>,
        maxCount: Int,
    ): List<Exercise> {
        if (pool.isEmpty() || maxCount <= 0) return emptyList()
        val chosen = mutableListOf<Exercise>()
        val chosenIds = mutableSetOf<String>()
        val countByMuscle = mutableMapOf<MuscleGroup, Int>()
        val patternOrder = listOf(
            MovementPattern.SQUAT,
            MovementPattern.HORIZONTAL_PUSH,
            MovementPattern.HORIZONTAL_PULL,
            MovementPattern.HINGE,
            MovementPattern.VERTICAL_PULL,
            MovementPattern.VERTICAL_PUSH,
            MovementPattern.CORE,
            MovementPattern.ISOLATION,
            MovementPattern.CARRY,
            MovementPattern.CONDITIONING,
        )
        val allowRepeatedPrimaryMuscle = targetMuscles.size == 1

        // Pass 1: round-robin across movement patterns (max 1 per pattern, distinct primary muscle when possible).
        for (pattern in patternOrder) {
            if (chosen.size >= maxCount) break
            val candidate = pool.firstOrNull { ex ->
                ex.movementPattern == pattern &&
                    ex.id !in chosenIds &&
                    (allowRepeatedPrimaryMuscle || (countByMuscle[ex.primaryMuscle] ?: 0) == 0)
            }
            if (candidate != null) {
                chosen += candidate
                chosenIds += candidate.id
                countByMuscle[candidate.primaryMuscle] = (countByMuscle[candidate.primaryMuscle] ?: 0) + 1
            }
        }

        // Pass 2: maximize muscle diversity (at most 2 per primary muscle, 3 if targeting a single muscle).
        val muscleCap = if (allowRepeatedPrimaryMuscle) 3 else 2
        if (chosen.size < maxCount) {
            for (ex in pool) {
                if (chosen.size >= maxCount) break
                if (ex.id in chosenIds) continue
                val currentForMuscle = countByMuscle[ex.primaryMuscle] ?: 0
                if (currentForMuscle < muscleCap) {
                    chosen += ex
                    chosenIds += ex.id
                    countByMuscle[ex.primaryMuscle] = currentForMuscle + 1
                }
            }
        }

        // Pass 3: fill remaining slots if needed.
        if (chosen.size < maxCount) {
            for (ex in pool) {
                if (chosen.size >= maxCount) break
                if (ex.id !in chosenIds) {
                    chosen += ex
                    chosenIds += ex.id
                }
            }
        }

        // Re-sort chosen items strictly by movement tier (compounds first, then isolations/core).
        return chosen.sortedBy { movementPriorityTier(it.movementPattern) }
    }

    private fun trimToTimeBudget(
        items: MutableList<GeneratedWorkoutItem>,
        availableMinutes: Int,
    ) {
        if (items.isEmpty()) return
        // First reduce sets on the last items down to 2 sets minimum, then drop trailing items.
        var safetyCounter = 0
        while (estimateDurationMinutes(items) > availableMinutes && safetyCounter < 100) {
            safetyCounter++
            val reducibleIndex = items.indexOfLast { it.sets > 2 }
            if (reducibleIndex >= 0) {
                val current = items[reducibleIndex]
                items[reducibleIndex] = current.copy(sets = current.sets - 1)
            } else if (items.size > 1) {
                items.removeAt(items.lastIndex)
            } else {
                break
            }
        }
    }

    internal fun estimateDurationMinutes(items: List<GeneratedWorkoutItem>): Int {
        if (items.isEmpty()) return 0
        val workMinutes = items.sumOf { item ->
            val minPerSet = if (isCompoundPattern(item.exercise.movementPattern)) 3 else 2
            item.sets * minPerSet
        }
        return 5 + workMinutes
    }

    private fun maxExercisesForDuration(availableMinutes: Int): Int {
        return when {
            availableMinutes <= 30 -> 4
            availableMinutes <= 45 -> 5
            availableMinutes <= 60 -> 6
            else -> 7
        }
    }

    private fun suggestLoadAndNote(
        exercise: Exercise,
        repsMin: Int,
        repsMax: Int,
        lastPerf: LastExercisePerf?,
    ): Pair<Double?, String> {
        if (lastPerf == null) {
            return null to "Cible $repsMin–$repsMax reps (première référence)"
        }
        val lastWeight = lastPerf.topWeightKg
        val hitTopOfRange = lastPerf.completedReps.isNotEmpty() &&
            lastPerf.completedReps.all { it >= repsMax }

        if (lastWeight != null && lastWeight > 0.0 &&
            (exercise.trackingType == ExerciseTrackingType.WEIGHT_REPS ||
                exercise.trackingType == ExerciseTrackingType.WEIGHTED_BODYWEIGHT)
        ) {
            return if (hitTopOfRange) {
                val increment = if (lastWeight < 20.0) 1.0 else 2.5
                val nextWeight = lastWeight + increment
                nextWeight to "Double progression : plafond $repsMax reps atteint → +$increment kg"
            } else {
                lastWeight to "Double progression : maintenir $lastWeight kg et viser +1 rep"
            }
        }

        return lastWeight to "Cible $repsMin–$repsMax reps"
    }

    private fun buildLastPerformanceIndex(
        sessions: List<WorkoutSession>,
    ): Map<String, LastExercisePerf> {
        val result = mutableMapOf<String, LastExercisePerf>()
        val sorted = sessions
            .filter { it.status == SessionStatus.COMPLETED }
            .sortedByDescending { it.endedAt ?: it.startedAt }

        for (session in sorted) {
            for (log in session.exerciseLogs) {
                if (log.isSkipped || log.exerciseId in result) continue
                val validSets = log.sets.filter { it.isCompleted && it.setType != SetType.WARMUP }
                if (validSets.isEmpty()) continue
                val topWeight = validSets.mapNotNull { it.weightKg }.maxOrNull()
                val reps = validSets.mapNotNull { it.reps?.toInt() }
                result[log.exerciseId] = LastExercisePerf(topWeightKg = topWeight, completedReps = reps)
            }
        }
        return result
    }

    private fun movementPriorityTier(pattern: MovementPattern): Int = when (pattern) {
        MovementPattern.SQUAT,
        MovementPattern.HINGE,
        MovementPattern.HORIZONTAL_PUSH,
        MovementPattern.VERTICAL_PUSH,
        MovementPattern.HORIZONTAL_PULL,
        MovementPattern.VERTICAL_PULL,
        -> 1

        MovementPattern.CARRY -> 2
        MovementPattern.ISOLATION -> 3
        MovementPattern.CORE -> 4
        MovementPattern.CONDITIONING -> 5
    }

    private fun isCompoundPattern(pattern: MovementPattern): Boolean =
        movementPriorityTier(pattern) <= 2

    private fun prescriptionForGoal(goal: RoutineGoal): GoalPrescription = when (goal) {
        RoutineGoal.STRENGTH -> GoalPrescription(
            compoundSets = 4,
            isolationSets = 3,
            repsMin = 3,
            repsMax = 5,
            targetRir = 2,
            compoundRestSeconds = 150,
            isolationRestSeconds = 90,
        )

        RoutineGoal.HYPERTROPHY -> GoalPrescription(
            compoundSets = 4,
            isolationSets = 3,
            repsMin = 8,
            repsMax = 12,
            targetRir = 2,
            compoundRestSeconds = 120,
            isolationRestSeconds = 75,
        )

        RoutineGoal.ENDURANCE -> GoalPrescription(
            compoundSets = 3,
            isolationSets = 3,
            repsMin = 12,
            repsMax = 18,
            targetRir = 2,
            compoundRestSeconds = 60,
            isolationRestSeconds = 45,
        )

        RoutineGoal.MAINTENANCE -> GoalPrescription(
            compoundSets = 3,
            isolationSets = 2,
            repsMin = 6,
            repsMax = 10,
            targetRir = 2,
            compoundRestSeconds = 90,
            isolationRestSeconds = 60,
        )

        RoutineGoal.LIGHT_REHAB -> GoalPrescription(
            compoundSets = 2,
            isolationSets = 2,
            repsMin = 10,
            repsMax = 15,
            targetRir = 3,
            compoundRestSeconds = 75,
            isolationRestSeconds = 60,
        )
    }

    private fun buildWeeklySplit(
        frequency: Int,
        customTarget: Set<MuscleGroup>,
    ): List<Pair<String, Set<MuscleGroup>>> {
        if (customTarget.isNotEmpty() && frequency == 1) {
            return listOf("Séance ciblée" to customTarget)
        }
        val upper = setOf(
            MuscleGroup.CHEST,
            MuscleGroup.UPPER_BACK,
            MuscleGroup.LATS,
            MuscleGroup.FRONT_DELTS,
            MuscleGroup.SIDE_DELTS,
            MuscleGroup.REAR_DELTS,
            MuscleGroup.BICEPS,
            MuscleGroup.TRICEPS,
        )
        val lower = setOf(
            MuscleGroup.QUADS,
            MuscleGroup.HAMSTRINGS,
            MuscleGroup.GLUTES,
            MuscleGroup.CALVES,
            MuscleGroup.ADDUCTORS,
            MuscleGroup.ABS,
        )
        val push = setOf(
            MuscleGroup.CHEST,
            MuscleGroup.FRONT_DELTS,
            MuscleGroup.SIDE_DELTS,
            MuscleGroup.TRICEPS,
        )
        val pull = setOf(
            MuscleGroup.UPPER_BACK,
            MuscleGroup.LATS,
            MuscleGroup.REAR_DELTS,
            MuscleGroup.BICEPS,
            MuscleGroup.LOWER_BACK,
        )

        return when (frequency) {
            1 -> listOf("Full Body" to emptySet())
            2 -> listOf("Full Body A" to emptySet(), "Full Body B" to emptySet())
            3 -> listOf(
                "Full Body A" to emptySet(),
                "Full Body B" to emptySet(),
                "Full Body C" to emptySet(),
            )
            4 -> listOf(
                "Haut du corps A" to upper,
                "Bas du corps A" to lower,
                "Haut du corps B" to upper,
                "Bas du corps B" to lower,
            )
            5 -> listOf(
                "Poussée (Push)" to push,
                "Tirage (Pull)" to pull,
                "Jambes (Legs)" to lower,
                "Haut du corps" to upper,
                "Bas du corps & Gainage" to lower,
            )
            else -> listOf(
                "Poussée A" to push,
                "Tirage A" to pull,
                "Jambes A" to lower,
                "Poussée B" to push,
                "Tirage B" to pull,
                "Jambes B" to lower,
            )
        }
    }

    private fun splitDescription(frequency: Int): String = when {
        frequency <= 3 -> "Split Full Body pour stimuler chaque groupe musculaire plusieurs fois par semaine."
        frequency == 4 -> "Split Haut / Bas (2× haut, 2× bas) équilibrant volume et récupération."
        else -> "Split Push / Pull / Legs adapté à une fréquence élevée."
    }

    private fun buildSingleSessionName(request: WorkoutGenerationRequest): String {
        val goalLabel = goalLabelFr(request.goal)
        return "Séance $goalLabel (${request.availableMinutes} min)"
    }

    private fun goalLabelFr(goal: RoutineGoal): String = when (goal) {
        RoutineGoal.STRENGTH -> "Force"
        RoutineGoal.HYPERTROPHY -> "Hypertrophie"
        RoutineGoal.ENDURANCE -> "Endurance"
        RoutineGoal.MAINTENANCE -> "Maintien"
        RoutineGoal.LIGHT_REHAB -> "Reprise douce"
    }

    private data class LastExercisePerf(
        val topWeightKg: Double?,
        val completedReps: List<Int>,
    )

    private data class GoalPrescription(
        val compoundSets: Int,
        val isolationSets: Int,
        val repsMin: Int,
        val repsMax: Int,
        val targetRir: Int,
        val compoundRestSeconds: Int,
        val isolationRestSeconds: Int,
    )
}
