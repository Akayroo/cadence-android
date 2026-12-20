package com.cadence.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.cadence.app.data.local.entity.ExerciseEntity
import com.cadence.app.data.local.entity.ExerciseEquipmentCrossRef
import com.cadence.app.data.local.entity.ExerciseSecondaryMuscleCrossRef
import com.cadence.app.data.local.entity.ExerciseWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {

    @Transaction
    @Query("SELECT * FROM exercises ORDER BY name COLLATE NOCASE ASC")
    fun observeAllWithDetails(): Flow<List<ExerciseWithDetails>>

    @Transaction
    @Query("SELECT * FROM exercises WHERE id = :exerciseId LIMIT 1")
    fun observeWithDetailsById(exerciseId: String): Flow<ExerciseWithDetails?>

    @Transaction
    @Query("SELECT * FROM exercises ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllWithDetails(): List<ExerciseWithDetails>

    @Transaction
    @Query("SELECT * FROM exercises WHERE id = :exerciseId LIMIT 1")
    suspend fun getWithDetailsById(exerciseId: String): ExerciseWithDetails?

    @Query("SELECT id FROM exercises")
    suspend fun getAllIds(): List<String>

    @Upsert
    suspend fun upsertExercise(exercise: ExerciseEntity)

    @Query("DELETE FROM exercise_secondary_muscles WHERE exercise_id = :exerciseId")
    suspend fun deleteSecondaryMusclesForExercise(exerciseId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSecondaryMuscles(muscles: List<ExerciseSecondaryMuscleCrossRef>)

    @Query("DELETE FROM exercise_equipment WHERE exercise_id = :exerciseId")
    suspend fun deleteEquipmentForExercise(exerciseId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEquipmentRequirements(requirements: List<ExerciseEquipmentCrossRef>)

    @Query("UPDATE exercises SET is_archived = :isArchived, updated_at = :updatedAt WHERE id = :exerciseId")
    suspend fun updateArchived(exerciseId: String, isArchived: Boolean, updatedAt: Long)

    @Query("UPDATE exercises SET is_favorite = :isFavorite, updated_at = :updatedAt WHERE id = :exerciseId")
    suspend fun updateFavorite(exerciseId: String, isFavorite: Boolean, updatedAt: Long)

    @Query("UPDATE exercises SET pinned_note = :pinnedNote, updated_at = :updatedAt WHERE id = :exerciseId")
    suspend fun updatePinnedNote(exerciseId: String, pinnedNote: String, updatedAt: Long)

    @Transaction
    suspend fun upsertExerciseWithDetails(
        exercise: ExerciseEntity,
        secondaryMuscles: List<ExerciseSecondaryMuscleCrossRef>,
        equipmentRequirements: List<ExerciseEquipmentCrossRef>,
    ) {
        upsertExercise(exercise)
        deleteSecondaryMusclesForExercise(exercise.id)
        if (secondaryMuscles.isNotEmpty()) {
            insertSecondaryMuscles(secondaryMuscles)
        }
        deleteEquipmentForExercise(exercise.id)
        if (equipmentRequirements.isNotEmpty()) {
            insertEquipmentRequirements(equipmentRequirements)
        }
    }
}
