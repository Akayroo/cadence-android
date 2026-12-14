package com.cadence.app.domain.repository

import com.cadence.app.domain.model.Equipment
import kotlinx.coroutines.flow.Flow

interface EquipmentRepository {
    fun observeAll(): Flow<List<Equipment>>
    suspend fun getAll(): List<Equipment>
    suspend fun upsert(equipment: Equipment)
    suspend fun setAvailability(equipmentId: String, isAvailable: Boolean)
    suspend fun deleteById(equipmentId: String)
}
