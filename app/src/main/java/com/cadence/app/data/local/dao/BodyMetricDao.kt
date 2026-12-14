package com.cadence.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.cadence.app.data.local.entity.BodyMetricEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BodyMetricDao {

    @Query("SELECT * FROM body_metrics ORDER BY date DESC, updated_at DESC")
    fun observeAllDesc(): Flow<List<BodyMetricEntity>>

    @Query("SELECT * FROM body_metrics ORDER BY date ASC, updated_at ASC")
    suspend fun getAllAsc(): List<BodyMetricEntity>

    @Upsert
    suspend fun upsert(metric: BodyMetricEntity)

    @Query("DELETE FROM body_metrics WHERE id = :metricId")
    suspend fun deleteById(metricId: String)
}
