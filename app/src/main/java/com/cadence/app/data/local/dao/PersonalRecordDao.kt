package com.cadence.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.cadence.app.data.local.entity.PersonalRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonalRecordDao {

    @Query("SELECT * FROM personal_records ORDER BY date DESC")
    fun observeAll(): Flow<List<PersonalRecordEntity>>

    @Query("SELECT * FROM personal_records WHERE exercise_id = :exerciseId ORDER BY record_type ASC")
    fun observeByExercise(exerciseId: String): Flow<List<PersonalRecordEntity>>

    @Query("DELETE FROM personal_records")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<PersonalRecordEntity>)

    @Transaction
    suspend fun replaceAll(records: List<PersonalRecordEntity>) {
        deleteAll()
        if (records.isNotEmpty()) {
            insertAll(records)
        }
    }
}
