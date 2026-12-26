package com.cadence.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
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
import com.cadence.app.data.local.entity.AppMetadataEntity
import com.cadence.app.data.local.entity.BodyMetricEntity
import com.cadence.app.data.local.entity.DailyCheckInEntity
import com.cadence.app.data.local.entity.EquipmentEntity
import com.cadence.app.data.local.entity.ExerciseEntity
import com.cadence.app.data.local.entity.ExerciseEquipmentCrossRef
import com.cadence.app.data.local.entity.ExerciseLogEntity
import com.cadence.app.data.local.entity.ExerciseSecondaryMuscleCrossRef
import com.cadence.app.data.local.entity.FoodEntity
import com.cadence.app.data.local.entity.FoodServingEntity
import com.cadence.app.data.local.entity.MealEntity
import com.cadence.app.data.local.entity.MealItemEntity
import com.cadence.app.data.local.entity.MealTemplateEntity
import com.cadence.app.data.local.entity.MealTemplateItemEntity
import com.cadence.app.data.local.entity.NutritionGoalEntity
import com.cadence.app.data.local.entity.PersonalRecordEntity
import com.cadence.app.data.local.entity.RecipeEntity
import com.cadence.app.data.local.entity.RecipeIngredientEntity
import com.cadence.app.data.local.entity.RoutineDayEntity
import com.cadence.app.data.local.entity.RoutineEntity
import com.cadence.app.data.local.entity.RoutineEquipmentCrossRef
import com.cadence.app.data.local.entity.RoutineExerciseEntity
import com.cadence.app.data.local.entity.SetLogEntity
import com.cadence.app.data.local.entity.WorkoutSessionEntity

@Database(
    entities = [
        AppMetadataEntity::class,
        EquipmentEntity::class,
        ExerciseEntity::class,
        ExerciseSecondaryMuscleCrossRef::class,
        ExerciseEquipmentCrossRef::class,
        WorkoutSessionEntity::class,
        ExerciseLogEntity::class,
        SetLogEntity::class,
        DailyCheckInEntity::class,
        RoutineEntity::class,
        RoutineEquipmentCrossRef::class,
        RoutineDayEntity::class,
        RoutineExerciseEntity::class,
        PersonalRecordEntity::class,
        BodyMetricEntity::class,
        FoodEntity::class,
        FoodServingEntity::class,
        MealEntity::class,
        MealItemEntity::class,
        MealTemplateEntity::class,
        MealTemplateItemEntity::class,
        NutritionGoalEntity::class,
        RecipeEntity::class,
        RecipeIngredientEntity::class,
    ],
    version = 10,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class CadenceDatabase : RoomDatabase() {

    abstract fun appMetadataDao(): AppMetadataDao

    abstract fun equipmentDao(): EquipmentDao

    abstract fun exerciseDao(): ExerciseDao

    abstract fun workoutDao(): WorkoutDao

    abstract fun dailyCheckInDao(): DailyCheckInDao

    abstract fun routineDao(): RoutineDao

    abstract fun personalRecordDao(): PersonalRecordDao

    abstract fun bodyMetricDao(): BodyMetricDao

    abstract fun backupDao(): BackupDao

    abstract fun nutritionDao(): NutritionDao

    companion object {
        const val DATABASE_NAME: String = "cadence.db"
    }
}
