package com.cadence.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.cadence.app.core.model.EquipmentCategory
import java.time.Instant

@Entity(tableName = "equipment")
data class EquipmentEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "category")
    val category: EquipmentCategory,
    @ColumnInfo(name = "is_available")
    val isAvailable: Boolean,
    @ColumnInfo(name = "notes")
    val notes: String,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant,
)
