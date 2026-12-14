package com.cadence.app.data.repository

import com.cadence.app.data.local.dao.BodyMetricDao
import com.cadence.app.data.mapper.toDomain
import com.cadence.app.data.mapper.toEntity
import com.cadence.app.domain.model.BodyMetric
import com.cadence.app.domain.repository.BodyMetricRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class BodyMetricRepositoryImpl @Inject constructor(
    private val bodyMetricDao: BodyMetricDao,
) : BodyMetricRepository {

    override fun observeAllDesc(): Flow<List<BodyMetric>> =
        bodyMetricDao.observeAllDesc().map { list -> list.map { it.toDomain() } }

    override suspend fun upsert(metric: BodyMetric) {
        bodyMetricDao.upsert(metric.toEntity())
    }

    override suspend fun deleteById(metricId: String) {
        bodyMetricDao.deleteById(metricId)
    }
}
