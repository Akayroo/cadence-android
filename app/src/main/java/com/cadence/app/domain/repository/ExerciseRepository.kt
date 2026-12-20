package com.cadence.app.domain.repository

import com.cadence.app.domain.model.Exercise
import kotlinx.coroutines.flow.Flow

interface ExerciseRepository {
    fun observeAll(): Flow<List<Exercise>>
    fun observeById(exerciseId: String): Flow<Exercise?>
    suspend fun getAll(): List<Exercise>
    suspend fun getById(exerciseId: String): Exercise?
    suspend fun upsert(exercise: Exercise)
    suspend fun setArchived(exerciseId: String, isArchived: Boolean)
    suspend fun setFavorite(exerciseId: String, isFavorite: Boolean)
    suspend fun updatePinnedNote(exerciseId: String, pinnedNote: String)
    suspend fun importExercises(exercises: List<Exercise>, overwriteExisting: Boolean): Int
}
