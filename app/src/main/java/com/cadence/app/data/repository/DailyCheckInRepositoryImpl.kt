package com.cadence.app.data.repository

import com.cadence.app.data.local.dao.DailyCheckInDao
import com.cadence.app.data.mapper.toDomain
import com.cadence.app.data.mapper.toEntity
import com.cadence.app.domain.model.DailyCheckIn
import com.cadence.app.domain.repository.DailyCheckInRepository
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class DailyCheckInRepositoryImpl @Inject constructor(
    private val dailyCheckInDao: DailyCheckInDao,
) : DailyCheckInRepository {

    override fun observeByDate(date: LocalDate): Flow<DailyCheckIn?> =
        dailyCheckInDao.observeByDate(date).map { it?.toDomain() }

    override suspend fun getByDate(date: LocalDate): DailyCheckIn? =
        dailyCheckInDao.getByDate(date)?.toDomain()

    override suspend fun upsert(checkIn: DailyCheckIn) {
        dailyCheckInDao.upsert(checkIn.toEntity())
    }
}
