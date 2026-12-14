package com.cadence.app.data.repository

import com.cadence.app.data.local.dao.EquipmentDao
import com.cadence.app.data.mapper.toDomain
import com.cadence.app.data.mapper.toEntity
import com.cadence.app.domain.model.Equipment
import com.cadence.app.domain.repository.EquipmentRepository
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class EquipmentRepositoryImpl @Inject constructor(
    private val equipmentDao: EquipmentDao,
) : EquipmentRepository {

    override fun observeAll(): Flow<List<Equipment>> =
        equipmentDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getAll(): List<Equipment> =
        equipmentDao.getAll().map { it.toDomain() }

    override suspend fun upsert(equipment: Equipment) {
        equipmentDao.upsert(equipment.toEntity())
    }

    override suspend fun setAvailability(equipmentId: String, isAvailable: Boolean) {
        equipmentDao.updateAvailability(
            equipmentId = equipmentId,
            isAvailable = isAvailable,
            updatedAt = Instant.now().toEpochMilli(),
        )
    }

    override suspend fun deleteById(equipmentId: String) {
        equipmentDao.deleteById(equipmentId)
    }
}
