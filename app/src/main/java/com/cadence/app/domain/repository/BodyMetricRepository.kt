package com.cadence.app.domain.repository

import com.cadence.app.domain.model.BodyMetric
import kotlinx.coroutines.flow.Flow

interface BodyMetricRepository {
    fun observeAllDesc(): Flow<List<BodyMetric>>
    suspend fun upsert(metric: BodyMetric)
    suspend fun deleteById(metricId: String)
}
