package com.cadence.app.domain.repository

import com.cadence.app.core.model.PulleyRatio
import com.cadence.app.core.model.SessionType
import com.cadence.app.core.model.WeightEntryMode
import com.cadence.app.domain.model.ExerciseLog
import com.cadence.app.domain.model.ImportedActivity
import com.cadence.app.domain.model.PreviousExercisePerformance
import com.cadence.app.domain.model.Routine
import com.cadence.app.domain.model.RoutineDay
import com.cadence.app.domain.model.SetLog
import com.cadence.app.domain.model.WorkoutSession
import kotlinx.coroutines.flow.Flow

interface WorkoutRepository {
    fun observeActiveSession(): Flow<WorkoutSession?>
    fun observeCompletedSessions(): Flow<List<WorkoutSession>>
    fun observeSessionById(sessionId: String): Flow<WorkoutSession?>
    suspend fun getSessionById(sessionId: String): WorkoutSession?
    suspend fun startOrResumeFreeSession(name: String, sessionType: SessionType = SessionType.HYPERTROPHY): WorkoutSession
    suspend fun startSessionFromRoutineDay(routine: Routine, day: RoutineDay): WorkoutSession
    suspend fun updateRoutineDayFromSession(routineDayId: String, session: WorkoutSession)
    suspend fun getLastPerformance(exerciseId: String): PreviousExercisePerformance?
    suspend fun addExerciseToSession(
        sessionId: String,
        exerciseId: String,
        defaultSetCount: Int = 3,
    ): ExerciseLog
    suspend fun replaceExerciseInLog(
        exerciseLogId: String,
        newExerciseId: String,
        defaultSetCount: Int = 3,
    )
    suspend fun updateExerciseLogSetup(
        exerciseLogId: String,
        weightEntryModeOverride: WeightEntryMode?,
        pulleyRatio: PulleyRatio?,
        gripVariant: String,
    )
    suspend fun setExerciseSkipped(exerciseLogId: String, isSkipped: Boolean)
    suspend fun setSupersetGroup(exerciseLogId: String, supersetGroupId: String?)
    suspend fun moveExerciseLog(sessionId: String, exerciseLogId: String, delta: Int)
    suspend fun removeExerciseLog(exerciseLogId: String)
    suspend fun upsertSetLog(setLog: SetLog)
    suspend fun deleteSetLog(setLogId: String)
    suspend fun completeSession(
        sessionId: String,
        sessionRpe: Double?,
        preFatigueLevel: Int?,
        notes: String,
        sessionType: SessionType? = null,
    )
    suspend fun cancelSession(sessionId: String)
    suspend fun updateSessionNotes(sessionId: String, notes: String)
    suspend fun deleteSession(sessionId: String)
    suspend fun isActivityAlreadyImported(externalSource: String, externalId: String): Boolean
    suspend fun findMatchingSessionCandidate(activity: ImportedActivity): WorkoutSession?
    suspend fun importGarminActivity(activity: ImportedActivity, attachToSessionId: String? = null): WorkoutSession
}
