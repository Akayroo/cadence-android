package com.cadence.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.cadence.app.data.local.entity.DailyCheckInEntity
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyCheckInDao {

    @Query("SELECT * FROM daily_check_ins WHERE date = :date LIMIT 1")
    fun observeByDate(date: LocalDate): Flow<DailyCheckInEntity?>

    @Query("SELECT * FROM daily_check_ins WHERE date = :date LIMIT 1")
    suspend fun getByDate(date: LocalDate): DailyCheckInEntity?

    @Upsert
    suspend fun upsert(checkIn: DailyCheckInEntity)
}
