package com.cadence.app.data.di

import android.content.Context
import androidx.room.Room
import com.cadence.app.data.local.CadenceDatabase
import com.cadence.app.data.local.CadenceMigrations
import com.cadence.app.data.local.dao.AppMetadataDao
import com.cadence.app.data.local.dao.BackupDao
import com.cadence.app.data.local.dao.BodyMetricDao
import com.cadence.app.data.local.dao.DailyCheckInDao
import com.cadence.app.data.local.dao.EquipmentDao
import com.cadence.app.data.local.dao.ExerciseDao
import com.cadence.app.data.local.dao.NutritionDao
import com.cadence.app.data.local.dao.PersonalRecordDao
import com.cadence.app.data.local.dao.RoutineDao
import com.cadence.app.data.local.dao.WorkoutDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideCadenceDatabase(
        @ApplicationContext context: Context,
    ): CadenceDatabase = Room.databaseBuilder(
        context,
        CadenceDatabase::class.java,
        CadenceDatabase.DATABASE_NAME,
    )
        .addMigrations(
            CadenceMigrations.MIGRATION_1_2,
            CadenceMigrations.MIGRATION_2_3,
            CadenceMigrations.MIGRATION_3_4,
            CadenceMigrations.MIGRATION_4_5,
            CadenceMigrations.MIGRATION_5_6,
            CadenceMigrations.MIGRATION_6_7,
            CadenceMigrations.MIGRATION_7_8,
            CadenceMigrations.MIGRATION_8_9,
            CadenceMigrations.MIGRATION_9_10,
            CadenceMigrations.MIGRATION_10_11,
        )
        .build()

    @Provides
    fun provideAppMetadataDao(database: CadenceDatabase): AppMetadataDao =
        database.appMetadataDao()

    @Provides
    fun provideEquipmentDao(database: CadenceDatabase): EquipmentDao =
        database.equipmentDao()

    @Provides
    fun provideExerciseDao(database: CadenceDatabase): ExerciseDao =
        database.exerciseDao()

    @Provides
    fun provideWorkoutDao(database: CadenceDatabase): WorkoutDao =
        database.workoutDao()

    @Provides
    fun provideDailyCheckInDao(database: CadenceDatabase): DailyCheckInDao =
        database.dailyCheckInDao()

    @Provides
    fun provideRoutineDao(database: CadenceDatabase): RoutineDao =
        database.routineDao()

    @Provides
    fun providePersonalRecordDao(database: CadenceDatabase): PersonalRecordDao =
        database.personalRecordDao()

    @Provides
    fun provideBodyMetricDao(database: CadenceDatabase): BodyMetricDao =
        database.bodyMetricDao()

    @Provides
    fun provideBackupDao(database: CadenceDatabase): BackupDao =
        database.backupDao()

    @Provides
    fun provideNutritionDao(database: CadenceDatabase): NutritionDao =
        database.nutritionDao()
}
