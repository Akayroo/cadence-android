package com.cadence.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.cadence.app.data.local.entity.EquipmentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EquipmentDao {

    @Query("SELECT * FROM equipment ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<EquipmentEntity>>

    @Query("SELECT * FROM equipment ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAll(): List<EquipmentEntity>

    @Query("SELECT id FROM equipment")
    suspend fun getAllIds(): List<String>

    @Upsert
    suspend fun upsert(equipment: EquipmentEntity)

    @Upsert
    suspend fun upsertAll(equipment: List<EquipmentEntity>)

    @Query("UPDATE equipment SET is_available = :isAvailable, updated_at = :updatedAt WHERE id = :equipmentId")
    suspend fun updateAvailability(equipmentId: String, isAvailable: Boolean, updatedAt: Long)

    @Query("DELETE FROM equipment WHERE id = :equipmentId")
    suspend fun deleteById(equipmentId: String)
}
