package com.cadence.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.cadence.app.core.model.PulleyRatio
import com.cadence.app.core.model.WeightEntryMode
import com.cadence.app.data.local.entity.ExerciseLogEntity
import com.cadence.app.data.local.entity.ExerciseLogWithSets
import com.cadence.app.data.local.entity.SetLogEntity
import com.cadence.app.data.local.entity.WorkoutSessionEntity
import com.cadence.app.data.local.entity.WorkoutSessionWithLogs
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE status = 'IN_PROGRESS' ORDER BY started_at DESC LIMIT 1")
    fun observeActiveSession(): Flow<WorkoutSessionWithLogs?>

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE status = 'IN_PROGRESS' ORDER BY started_at DESC LIMIT 1")
    suspend fun getActiveSession(): WorkoutSessionWithLogs?

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE status = 'COMPLETED' ORDER BY date DESC, started_at DESC")
    fun observeCompletedSessions(): Flow<List<WorkoutSessionWithLogs>>

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE id = :sessionId LIMIT 1")
    fun observeSessionById(sessionId: String): Flow<WorkoutSessionWithLogs?>

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getSessionById(sessionId: String): WorkoutSessionWithLogs?

    @Transaction
    @Query(
        """
        SELECT el.* FROM exercise_logs el
        INNER JOIN workout_sessions ws ON ws.id = el.workout_session_id
        WHERE el.exercise_id = :exerciseId
          AND el.is_skipped = 0
          AND ws.status = 'COMPLETED'
        ORDER BY ws.date DESC, ws.started_at DESC
        LIMIT 1
        """,
    )
    suspend fun getLastCompletedExerciseLog(exerciseId: String): ExerciseLogWithSets?

    @Upsert
    suspend fun upsertSession(session: WorkoutSessionEntity)

    @Upsert
    suspend fun upsertExerciseLog(exerciseLog: ExerciseLogEntity)

    @Upsert
    suspend fun upsertSetLog(setLog: SetLogEntity)

    @Upsert
    suspend fun upsertSetLogs(setLogs: List<SetLogEntity>)

    @Query("DELETE FROM set_logs WHERE id = :setLogId")
    suspend fun deleteSetLogById(setLogId: String)

    @Query("DELETE FROM exercise_logs WHERE id = :exerciseLogId")
    suspend fun deleteExerciseLogById(exerciseLogId: String)

    @Query("DELETE FROM workout_sessions WHERE id = :sessionId")
    suspend fun deleteSessionById(sessionId: String)

    @Query("UPDATE exercise_logs SET is_skipped = :isSkipped WHERE id = :exerciseLogId")
    suspend fun updateExerciseSkipped(exerciseLogId: String, isSkipped: Boolean)

    @Query("UPDATE exercise_logs SET superset_group_id = :supersetGroupId WHERE id = :exerciseLogId")
    suspend fun updateSupersetGroup(exerciseLogId: String, supersetGroupId: String?)

    @Query("UPDATE exercise_logs SET order_index = :orderIndex WHERE id = :exerciseLogId")
    suspend fun updateExerciseOrder(exerciseLogId: String, orderIndex: Int)

    @Query(
        """
        UPDATE exercise_logs
        SET weight_entry_mode_override = :weightEntryModeOverride,
            pulley_ratio = :pulleyRatio,
            grip_variant = :gripVariant
        WHERE id = :exerciseLogId
        """,
    )
    suspend fun updateExerciseLogSetup(
        exerciseLogId: String,
        weightEntryModeOverride: WeightEntryMode?,
        pulleyRatio: PulleyRatio?,
        gripVariant: String,
    )

    @Query("SELECT EXISTS(SELECT 1 FROM workout_sessions WHERE external_source = :externalSource AND external_id = :externalId)")
    suspend fun existsByExternalId(externalSource: String, externalId: String): Boolean

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE date = :date ORDER BY started_at DESC")
    suspend fun getSessionsByDate(date: LocalDate): List<WorkoutSessionWithLogs>
}
