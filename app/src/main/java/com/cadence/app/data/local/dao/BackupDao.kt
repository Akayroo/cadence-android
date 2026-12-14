package com.cadence.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.cadence.app.data.local.entity.BodyMetricEntity
import com.cadence.app.data.local.entity.DailyCheckInEntity
import com.cadence.app.data.local.entity.EquipmentEntity
import com.cadence.app.data.local.entity.ExerciseEntity
import com.cadence.app.data.local.entity.ExerciseEquipmentCrossRef
import com.cadence.app.data.local.entity.ExerciseLogEntity
import com.cadence.app.data.local.entity.ExerciseSecondaryMuscleCrossRef
import com.cadence.app.data.local.entity.ExerciseWithDetails
import com.cadence.app.data.local.entity.FoodEntity
import com.cadence.app.data.local.entity.MealWithItems
import com.cadence.app.data.local.entity.PersonalRecordEntity
import com.cadence.app.data.local.entity.RoutineDayEntity
import com.cadence.app.data.local.entity.RoutineEntity
import com.cadence.app.data.local.entity.RoutineEquipmentCrossRef
import com.cadence.app.data.local.entity.RoutineExerciseEntity
import com.cadence.app.data.local.entity.RoutineWithDetails
import com.cadence.app.data.local.entity.SetLogEntity
import com.cadence.app.data.local.entity.WorkoutSessionEntity
import com.cadence.app.data.local.entity.WorkoutSessionWithLogs

@Dao
interface BackupDao {

    @Query("SELECT * FROM equipment")
    suspend fun getAllEquipment(): List<EquipmentEntity>

    @Transaction
    @Query("SELECT * FROM exercises")
    suspend fun getAllExercisesWithDetails(): List<ExerciseWithDetails>

    @Query("SELECT * FROM exercises")
    suspend fun getAllExercises(): List<ExerciseEntity>

    @Transaction
    @Query("SELECT * FROM routines")
    suspend fun getAllRoutinesWithDetails(): List<RoutineWithDetails>

    @Transaction
    @Query("SELECT * FROM workout_sessions")
    suspend fun getAllWorkoutsWithLogs(): List<WorkoutSessionWithLogs>

    @Query("SELECT * FROM daily_check_ins")
    suspend fun getAllDailyCheckIns(): List<DailyCheckInEntity>

    @Query("SELECT * FROM personal_records")
    suspend fun getAllPersonalRecords(): List<PersonalRecordEntity>

    @Query("SELECT * FROM body_metrics")
    suspend fun getAllBodyMetrics(): List<BodyMetricEntity>

    @Query("SELECT * FROM foods")
    suspend fun getAllFoods(): List<FoodEntity>

    @Transaction
    @Query("SELECT * FROM meals")
    suspend fun getAllMealsWithItems(): List<MealWithItems>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEquipment(items: List<EquipmentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExercises(items: List<ExerciseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExerciseSecondaryMuscles(items: List<ExerciseSecondaryMuscleCrossRef>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExerciseEquipment(items: List<ExerciseEquipmentCrossRef>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutines(items: List<RoutineEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutineEquipment(items: List<RoutineEquipmentCrossRef>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutineDays(items: List<RoutineDayEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutineExercises(items: List<RoutineExerciseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkoutSessions(items: List<WorkoutSessionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExerciseLogs(items: List<ExerciseLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSetLogs(items: List<SetLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyCheckIns(items: List<DailyCheckInEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPersonalRecords(items: List<PersonalRecordEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBodyMetrics(items: List<BodyMetricEntity>)

    @Query("DELETE FROM exercise_secondary_muscles WHERE exercise_id = :exerciseId")
    suspend fun deleteSecondaryMusclesForExercise(exerciseId: String)

    @Query("DELETE FROM exercise_equipment WHERE exercise_id = :exerciseId")
    suspend fun deleteEquipmentForExercise(exerciseId: String)

    @Query("DELETE FROM routine_equipment WHERE routine_id = :routineId")
    suspend fun deleteEquipmentForRoutine(routineId: String)

    @Query("DELETE FROM routine_days WHERE routine_id = :routineId")
    suspend fun deleteDaysForRoutine(routineId: String)

    @Query("DELETE FROM exercise_logs WHERE workout_session_id = :sessionId")
    suspend fun deleteLogsForSession(sessionId: String)

    @Query("DELETE FROM personal_records")
    suspend fun deleteAllPersonalRecords()

    @Query("DELETE FROM set_logs")
    suspend fun deleteAllSetLogs()

    @Query("DELETE FROM exercise_logs")
    suspend fun deleteAllExerciseLogs()

    @Query("DELETE FROM workout_sessions")
    suspend fun deleteAllWorkoutSessions()

    @Query("DELETE FROM routine_exercises")
    suspend fun deleteAllRoutineExercises()

    @Query("DELETE FROM routine_days")
    suspend fun deleteAllRoutineDays()

    @Query("DELETE FROM routine_equipment")
    suspend fun deleteAllRoutineEquipment()

    @Query("DELETE FROM routines")
    suspend fun deleteAllRoutines()

    @Query("DELETE FROM exercise_equipment")
    suspend fun deleteAllExerciseEquipment()

    @Query("DELETE FROM exercise_secondary_muscles")
    suspend fun deleteAllExerciseSecondaryMuscles()

    @Query("DELETE FROM exercises")
    suspend fun deleteAllExercises()

    @Query("DELETE FROM equipment")
    suspend fun deleteAllEquipment()

    @Query("DELETE FROM daily_check_ins")
    suspend fun deleteAllDailyCheckIns()

    @Query("DELETE FROM body_metrics")
    suspend fun deleteAllBodyMetrics()

    @Transaction
    suspend fun clearAllUserData() {
        deleteAllPersonalRecords()
        deleteAllSetLogs()
        deleteAllExerciseLogs()
        deleteAllWorkoutSessions()
        deleteAllRoutineExercises()
        deleteAllRoutineDays()
        deleteAllRoutineEquipment()
        deleteAllRoutines()
        deleteAllExerciseEquipment()
        deleteAllExerciseSecondaryMuscles()
        deleteAllExercises()
        deleteAllEquipment()
        deleteAllDailyCheckIns()
        deleteAllBodyMetrics()
    }
}
