package com.cadence.app.data.repository

import com.cadence.app.data.local.dao.EquipmentDao
import com.cadence.app.data.local.dao.ExerciseDao
import com.cadence.app.data.mapper.toDomain
import com.cadence.app.data.mapper.toEntity
import com.cadence.app.data.mapper.toEquipmentCrossRefs
import com.cadence.app.data.mapper.toSecondaryMuscleCrossRefs
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.repository.ExerciseRepository
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class ExerciseRepositoryImpl @Inject constructor(
    private val exerciseDao: ExerciseDao,
    private val equipmentDao: EquipmentDao,
) : ExerciseRepository {

    override fun observeAll(): Flow<List<Exercise>> =
        exerciseDao.observeAllWithDetails().map { list -> list.map { it.toDomain() } }

    override fun observeById(exerciseId: String): Flow<Exercise?> =
        exerciseDao.observeWithDetailsById(exerciseId).map { it?.toDomain() }

    override suspend fun getAll(): List<Exercise> =
        exerciseDao.getAllWithDetails().map { it.toDomain() }

    override suspend fun getById(exerciseId: String): Exercise? =
        exerciseDao.getWithDetailsById(exerciseId)?.toDomain()

    override suspend fun upsert(exercise: Exercise) {
        val validEquipmentIds = equipmentDao.getAllIds().toHashSet()
        val filteredEquipment = exercise.toEquipmentCrossRefs()
            .filter { it.equipmentId in validEquipmentIds }

        exerciseDao.upsertExerciseWithDetails(
            exercise = exercise.toEntity(),
            secondaryMuscles = exercise.toSecondaryMuscleCrossRefs(),
            equipmentRequirements = filteredEquipment,
        )
    }

    override suspend fun setArchived(exerciseId: String, isArchived: Boolean) {
        exerciseDao.updateArchived(
            exerciseId = exerciseId,
            isArchived = isArchived,
            updatedAt = Instant.now().toEpochMilli(),
        )
    }

    override suspend fun setFavorite(exerciseId: String, isFavorite: Boolean) {
        exerciseDao.updateFavorite(
            exerciseId = exerciseId,
            isFavorite = isFavorite,
            updatedAt = Instant.now().toEpochMilli(),
        )
    }

    override suspend fun updatePinnedNote(exerciseId: String, pinnedNote: String) {
        exerciseDao.updatePinnedNote(
            exerciseId = exerciseId,
            pinnedNote = pinnedNote,
            updatedAt = Instant.now().toEpochMilli(),
        )
    }

    override suspend fun importExercises(
        exercises: List<Exercise>,
        overwriteExisting: Boolean,
    ): Int {
        val existingIds = exerciseDao.getAllIds().toHashSet()
        val validEquipmentIds = equipmentDao.getAllIds().toHashSet()
        var importedCount = 0

        for (exercise in exercises) {
            if (!overwriteExisting && exercise.id in existingIds) {
                continue
            }
            val filteredEquipment = exercise.toEquipmentCrossRefs()
                .filter { it.equipmentId in validEquipmentIds }

            exerciseDao.upsertExerciseWithDetails(
                exercise = exercise.toEntity(),
                secondaryMuscles = exercise.toSecondaryMuscleCrossRefs(),
                equipmentRequirements = filteredEquipment,
            )
            existingIds.add(exercise.id)
            importedCount++
        }
        return importedCount
    }
}
