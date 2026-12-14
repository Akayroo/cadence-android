package com.cadence.app.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

data class ExerciseLogWithSets(
    @Embedded
    val exerciseLog: ExerciseLogEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "exercise_log_id",
    )
    val sets: List<SetLogEntity>,
)

data class WorkoutSessionWithLogs(
    @Embedded
    val session: WorkoutSessionEntity,
    @Relation(
        entity = ExerciseLogEntity::class,
        parentColumn = "id",
        entityColumn = "workout_session_id",
    )
    val exerciseLogs: List<ExerciseLogWithSets>,
)
