package com.cadence.app.data.repository

import com.cadence.app.data.local.dao.ExerciseDao
import com.cadence.app.data.local.dao.PersonalRecordDao
import com.cadence.app.data.local.dao.WorkoutDao
import com.cadence.app.data.mapper.toDomain
import com.cadence.app.data.mapper.toEntity
import com.cadence.app.domain.model.PersonalRecord
import com.cadence.app.domain.repository.PersonalRecordRepository
import com.cadence.app.domain.usecase.PersonalRecordEvaluator
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

@Singleton
class PersonalRecordRepositoryImpl @Inject constructor(
    private val personalRecordDao: PersonalRecordDao,
    private val workoutDao: WorkoutDao,
    private val exerciseDao: ExerciseDao,
    private val evaluator: PersonalRecordEvaluator,
) : PersonalRecordRepository {

    override fun observeAll(): Flow<List<PersonalRecord>> =
        personalRecordDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeByExercise(exerciseId: String): Flow<List<PersonalRecord>> =
        personalRecordDao.observeByExercise(exerciseId).map { list -> list.map { it.toDomain() } }

    override suspend fun recalculateAllRecords() {
        val completedSessions = workoutDao.observeCompletedSessions().first().map { it.toDomain() }
        val exercisesById = exerciseDao.getAllWithDetails().map { it.toDomain() }.associateBy { it.id }
        val records = evaluator.evaluateAll(completedSessions, exercisesById)
        personalRecordDao.replaceAll(records.map { it.toEntity() })
    }
}
