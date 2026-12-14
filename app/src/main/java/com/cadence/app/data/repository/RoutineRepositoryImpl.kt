package com.cadence.app.data.repository

import com.cadence.app.data.local.dao.EquipmentDao
import com.cadence.app.data.local.dao.RoutineDao
import com.cadence.app.data.mapper.toDomain
import com.cadence.app.data.mapper.toEntity
import com.cadence.app.data.mapper.toEquipmentRefs
import com.cadence.app.domain.model.Routine
import com.cadence.app.domain.repository.RoutineRepository
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class RoutineRepositoryImpl @Inject constructor(
    private val routineDao: RoutineDao,
    private val equipmentDao: EquipmentDao,
) : RoutineRepository {

    override fun observeAll(): Flow<List<Routine>> =
        routineDao.observeAllWithDetails().map { list -> list.map { it.toDomain() } }

    override fun observeActiveRoutine(): Flow<Routine?> =
        routineDao.observeActiveRoutine().map { it?.toDomain() }

    override fun observeById(routineId: String): Flow<Routine?> =
        routineDao.observeWithDetailsById(routineId).map { it?.toDomain() }

    override suspend fun getById(routineId: String): Routine? =
        routineDao.getWithDetailsById(routineId)?.toDomain()

    override suspend fun saveRoutine(routine: Routine) {
        val validEquipmentIds = equipmentDao.getAllIds().toHashSet()
        val filteredRefs = routine.toEquipmentRefs().filter { it.equipmentId in validEquipmentIds }
        val dayEntities = routine.days.map { it.toEntity() }
        val exerciseEntities = routine.days.flatMap { day ->
            day.exercises.map { it.toEntity() }
        }
        routineDao.saveFullRoutine(
            routine = routine.toEntity(),
            equipmentRefs = filteredRefs,
            days = dayEntities,
            exercises = exerciseEntities,
        )
    }

    override suspend fun setActiveRoutine(routineId: String) {
        routineDao.setActiveRoutine(routineId, Instant.now().toEpochMilli())
    }

    override suspend fun setArchived(routineId: String, isArchived: Boolean) {
        routineDao.updateArchived(routineId, isArchived, Instant.now().toEpochMilli())
    }

    override suspend fun deleteRoutine(routineId: String) {
        routineDao.deleteRoutineById(routineId)
    }
}
