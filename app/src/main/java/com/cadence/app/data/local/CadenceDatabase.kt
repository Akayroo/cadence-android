package com.cadence.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.cadence.app.data.local.dao.AppMetadataDao
import com.cadence.app.data.local.entity.AppMetadataEntity

@Database(
    entities = [AppMetadataEntity::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class CadenceDatabase : RoomDatabase() {

    abstract fun appMetadataDao(): AppMetadataDao

    companion object {
        const val DATABASE_NAME: String = "cadence.db"
    }
}
