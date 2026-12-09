package com.cadence.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.cadence.app.data.local.entity.AppMetadataEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AppMetadataDao {

    @Query("SELECT * FROM app_metadata WHERE `key` = :key LIMIT 1")
    suspend fun getByKey(key: String): AppMetadataEntity?

    @Query("SELECT * FROM app_metadata WHERE `key` = :key LIMIT 1")
    fun observeByKey(key: String): Flow<AppMetadataEntity?>

    @Upsert
    suspend fun upsert(metadata: AppMetadataEntity)
}
