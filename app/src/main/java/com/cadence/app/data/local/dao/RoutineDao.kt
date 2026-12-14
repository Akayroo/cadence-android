package com.cadence.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.cadence.app.data.local.entity.RoutineDayEntity
import com.cadence.app.data.local.entity.RoutineEntity
import com.cadence.app.data.local.entity.RoutineEquipmentCrossRef
import com.cadence.app.data.local.entity.RoutineExerciseEntity
import com.cadence.app.data.local.entity.RoutineWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineDao {

    @Transaction
    @Query("SELECT * FROM routines ORDER BY is_active DESC, name COLLATE NOCASE ASC")
    fun observeAllWithDetails(): Flow<List<RoutineWithDetails>>

    @Transaction
    @Query("SELECT * FROM routines WHERE is_active = 1 AND is_archived = 0 LIMIT 1")
    fun observeActiveRoutine(): Flow<RoutineWithDetails?>

    @Transaction
    @Query("SELECT * FROM routines WHERE id = :routineId LIMIT 1")
    fun observeWithDetailsById(routineId: String): Flow<RoutineWithDetails?>

    @Transaction
    @Query("SELECT * FROM routines WHERE id = :routineId LIMIT 1")
    suspend fun getWithDetailsById(routineId: String): RoutineWithDetails?

    @Upsert
    suspend fun upsertRoutine(routine: RoutineEntity)

    @Query("DELETE FROM routine_equipment WHERE routine_id = :routineId")
    suspend fun deleteEquipmentForRoutine(routineId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEquipmentRefs(refs: List<RoutineEquipmentCrossRef>)

    @Query("DELETE FROM routine_days WHERE routine_id = :routineId")
    suspend fun deleteDaysForRoutine(routineId: String)

    @Upsert
    suspend fun upsertDays(days: List<RoutineDayEntity>)

    @Query("DELETE FROM routine_exercises WHERE routine_day_id = :routineDayId")
    suspend fun deleteExercisesForDay(routineDayId: String)

    @Upsert
    suspend fun upsertExercises(exercises: List<RoutineExerciseEntity>)

    @Query("UPDATE routines SET is_active = 0")
    suspend fun clearAllActive()

    @Query("UPDATE routines SET is_active = 1, updated_at = :updatedAt WHERE id = :routineId")
    suspend fun markActive(routineId: String, updatedAt: Long)

    @Query("UPDATE routines SET is_archived = :isArchived, is_active = CASE WHEN :isArchived = 1 THEN 0 ELSE is_active END, updated_at = :updatedAt WHERE id = :routineId")
    suspend fun updateArchived(routineId: String, isArchived: Boolean, updatedAt: Long)

    @Query("DELETE FROM routines WHERE id = :routineId")
    suspend fun deleteRoutineById(routineId: String)

    @Transaction
    suspend fun setActiveRoutine(routineId: String, updatedAt: Long) {
        clearAllActive()
        markActive(routineId, updatedAt)
    }

    @Transaction
    suspend fun saveFullRoutine(
        routine: RoutineEntity,
        equipmentRefs: List<RoutineEquipmentCrossRef>,
        days: List<RoutineDayEntity>,
        exercises: List<RoutineExerciseEntity>,
    ) {
        upsertRoutine(routine)
        deleteEquipmentForRoutine(routine.id)
        if (equipmentRefs.isNotEmpty()) {
            insertEquipmentRefs(equipmentRefs)
        }
        deleteDaysForRoutine(routine.id)
        if (days.isNotEmpty()) {
            upsertDays(days)
        }
        if (exercises.isNotEmpty()) {
            upsertExercises(exercises)
        }
    }

    @Transaction
    suspend fun replaceExercisesForDay(
        routineDayId: String,
        exercises: List<RoutineExerciseEntity>,
    ) {
        deleteExercisesForDay(routineDayId)
        if (exercises.isNotEmpty()) {
            upsertExercises(exercises)
        }
    }
}
