package com.cadence.app.domain.repository

import com.cadence.app.domain.model.PersonalRecord
import kotlinx.coroutines.flow.Flow

interface PersonalRecordRepository {
    fun observeAll(): Flow<List<PersonalRecord>>
    fun observeByExercise(exerciseId: String): Flow<List<PersonalRecord>>
    suspend fun recalculateAllRecords()
}
