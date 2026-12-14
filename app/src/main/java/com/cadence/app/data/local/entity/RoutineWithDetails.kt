package com.cadence.app.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

data class RoutineDayWithExercises(
    @Embedded
    val day: RoutineDayEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "routine_day_id",
    )
    val exercises: List<RoutineExerciseEntity>,
)

data class RoutineWithDetails(
    @Embedded
    val routine: RoutineEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "routine_id",
    )
    val equipmentRefs: List<RoutineEquipmentCrossRef>,
    @Relation(
        entity = RoutineDayEntity::class,
        parentColumn = "id",
        entityColumn = "routine_id",
    )
    val days: List<RoutineDayWithExercises>,
)
