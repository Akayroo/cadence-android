package com.cadence.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "routine_equipment",
    primaryKeys = ["routine_id", "equipment_id"],
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routine_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = EquipmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["equipment_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["routine_id"]),
        Index(value = ["equipment_id"]),
    ],
)
data class RoutineEquipmentCrossRef(
    @ColumnInfo(name = "routine_id")
    val routineId: String,
    @ColumnInfo(name = "equipment_id")
    val equipmentId: String,
)
