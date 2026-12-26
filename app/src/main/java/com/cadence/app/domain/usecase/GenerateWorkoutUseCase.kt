package com.cadence.app.domain.usecase

import com.cadence.app.core.model.SetType
import com.cadence.app.domain.engine.WorkoutGeneratorEngine
import com.cadence.app.domain.model.GeneratedProgram
import com.cadence.app.domain.model.GeneratedWorkout
import com.cadence.app.domain.model.Routine
import com.cadence.app.domain.model.RoutineDay
import com.cadence.app.domain.model.RoutineExercise
import com.cadence.app.domain.model.SetLog
import com.cadence.app.domain.model.WorkoutGenerationRequest
import com.cadence.app.domain.model.WorkoutSession
import com.cadence.app.domain.repository.DailyCheckInRepository
import com.cadence.app.domain.repository.ExerciseRepository
import com.cadence.app.domain.repository.RoutineRepository
import com.cadence.app.domain.repository.WorkoutRepository
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.first

class GenerateWorkoutUseCase @Inject constructor(
    private val engine: WorkoutGeneratorEngine,
    private val exerciseRepository: ExerciseRepository,
    private val workoutRepository: WorkoutRepository,
    private val routineRepository: RoutineRepository,
    private val dailyCheckInRepository: DailyCheckInRepository,
) {

    suspend fun generate(request: WorkoutGenerationRequest): GeneratedProgram {
        val exercises = exerciseRepository.observeAll().first()
        val sessions = workoutRepository.observeCompletedSessions().first()
        val todayCheckIn = dailyCheckInRepository.getByDate(LocalDate.now())
        val effectiveRequest = if (request.sleepQuality == null && todayCheckIn?.sleepQuality != null) {
            request.copy(sleepQuality = todayCheckIn.sleepQuality)
        } else {
            request
        }
        return engine.generate(
            request = effectiveRequest,
            allExercises = exercises,
            recentCompletedSessions = sessions,
        )
    }

    suspend fun startGeneratedWorkout(generatedWorkout: GeneratedWorkout): WorkoutSession {
        val session = workoutRepository.startOrResumeFreeSession(
            name = generatedWorkout.name,
            sessionType = generatedWorkout.sessionType,
        )
        for (item in generatedWorkout.items.sortedBy { it.orderIndex }) {
            val log = workoutRepository.addExerciseToSession(
                sessionId = session.id,
                exerciseId = item.exercise.id,
                defaultSetCount = 0,
            )
            for (setIndex in 1..item.sets) {
                workoutRepository.upsertSetLog(
                    SetLog(
                        id = UUID.randomUUID().toString(),
                        exerciseLogId = log.id,
                        setNumber = setIndex,
                        setType = SetType.NORMAL,
                        reps = item.repsMin?.toDouble(),
                        weightKg = item.suggestedWeightKg,
                        durationSeconds = item.durationSeconds,
                        rir = item.targetRir,
                        restSeconds = item.restSeconds,
                        isCompleted = false,
                    ),
                )
            }
        }
        return workoutRepository.getSessionById(session.id) ?: session
    }

    suspend fun saveProgramAsRoutine(
        program: GeneratedProgram,
        equipmentIds: Set<String>,
    ): Routine {
        val routineId = UUID.randomUUID().toString()
        val days = program.days.mapIndexed { dayIndex, day ->
            val dayId = UUID.randomUUID().toString()
            RoutineDay(
                id = dayId,
                routineId = routineId,
                name = day.name,
                orderIndex = dayIndex,
                notes = day.decisions.joinToString(" • ") { it.title },
                exercises = day.items.mapIndexed { exIndex, item ->
                    RoutineExercise(
                        id = UUID.randomUUID().toString(),
                        routineDayId = dayId,
                        exerciseId = item.exercise.id,
                        orderIndex = exIndex,
                        targetSets = item.sets,
                        targetRepsMin = item.repsMin,
                        targetRepsMax = item.repsMax,
                        targetWeightKg = item.suggestedWeightKg,
                        targetDurationSeconds = item.durationSeconds,
                        targetRir = item.targetRir,
                        restSeconds = item.restSeconds,
                        notes = item.rationale,
                    )
                },
            )
        }
        val routine = Routine(
            id = routineId,
            name = program.name,
            goal = program.goal,
            weeklyFrequency = program.weeklyFrequency,
            estimatedDurationMinutes = program.days.firstOrNull()?.estimatedDurationMinutes ?: 45,
            equipmentIds = equipmentIds,
            notes = program.decisions.joinToString("\n") { "${it.title} : ${it.detail}" },
            isActive = false,
            updatedAt = Instant.now(),
            days = days,
        )
        routineRepository.saveRoutine(routine)
        return routine
    }
}
