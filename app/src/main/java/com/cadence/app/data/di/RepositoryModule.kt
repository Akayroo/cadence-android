package com.cadence.app.data.di

import com.cadence.app.data.repository.BodyMetricRepositoryImpl
import com.cadence.app.data.repository.DailyCheckInRepositoryImpl
import com.cadence.app.data.repository.EquipmentRepositoryImpl
import com.cadence.app.data.repository.ExerciseRepositoryImpl
import com.cadence.app.data.repository.NutritionRepositoryImpl
import com.cadence.app.data.repository.PersonalRecordRepositoryImpl
import com.cadence.app.data.repository.RoutineRepositoryImpl
import com.cadence.app.data.repository.WorkoutRepositoryImpl
import com.cadence.app.domain.repository.BodyMetricRepository
import com.cadence.app.domain.repository.DailyCheckInRepository
import com.cadence.app.domain.repository.EquipmentRepository
import com.cadence.app.domain.repository.ExerciseRepository
import com.cadence.app.domain.repository.NutritionRepository
import com.cadence.app.domain.repository.PersonalRecordRepository
import com.cadence.app.domain.repository.RoutineRepository
import com.cadence.app.domain.repository.WorkoutRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindEquipmentRepository(impl: EquipmentRepositoryImpl): EquipmentRepository

    @Binds
    @Singleton
    abstract fun bindExerciseRepository(impl: ExerciseRepositoryImpl): ExerciseRepository

    @Binds
    @Singleton
    abstract fun bindWorkoutRepository(impl: WorkoutRepositoryImpl): WorkoutRepository

    @Binds
    @Singleton
    abstract fun bindDailyCheckInRepository(impl: DailyCheckInRepositoryImpl): DailyCheckInRepository

    @Binds
    @Singleton
    abstract fun bindRoutineRepository(impl: RoutineRepositoryImpl): RoutineRepository

    @Binds
    @Singleton
    abstract fun bindPersonalRecordRepository(impl: PersonalRecordRepositoryImpl): PersonalRecordRepository

    @Binds
    @Singleton
    abstract fun bindBodyMetricRepository(impl: BodyMetricRepositoryImpl): BodyMetricRepository

    @Binds
    @Singleton
    abstract fun bindNutritionRepository(impl: NutritionRepositoryImpl): NutritionRepository
}
