package com.cadence.app.domain.repository

import com.cadence.app.domain.model.DailyCheckIn
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface DailyCheckInRepository {
    fun observeByDate(date: LocalDate): Flow<DailyCheckIn?>
    suspend fun getByDate(date: LocalDate): DailyCheckIn?
    suspend fun upsert(checkIn: DailyCheckIn)
}
