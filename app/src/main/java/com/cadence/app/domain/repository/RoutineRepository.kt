package com.cadence.app.domain.repository

import com.cadence.app.domain.model.Routine
import kotlinx.coroutines.flow.Flow

interface RoutineRepository {
    fun observeAll(): Flow<List<Routine>>
    fun observeActiveRoutine(): Flow<Routine?>
    fun observeById(routineId: String): Flow<Routine?>
    suspend fun getById(routineId: String): Routine?
    suspend fun saveRoutine(routine: Routine)
    suspend fun setActiveRoutine(routineId: String)
    suspend fun setArchived(routineId: String, isArchived: Boolean)
    suspend fun deleteRoutine(routineId: String)
}
