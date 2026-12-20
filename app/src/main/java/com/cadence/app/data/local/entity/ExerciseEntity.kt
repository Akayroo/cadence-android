package com.cadence.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.cadence.app.core.model.DifficultyLevel
import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.MediaType
import com.cadence.app.core.model.MovementPattern
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.PaceUnit
import com.cadence.app.core.model.WeightEntryMode
import java.time.Instant

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "alternative_names")
    val alternativeNames: List<String>,
    @ColumnInfo(name = "primary_muscle")
    val primaryMuscle: MuscleGroup,
    @ColumnInfo(name = "movement_pattern")
    val movementPattern: MovementPattern,
    @ColumnInfo(name = "tracking_type")
    val trackingType: ExerciseTrackingType,
    @ColumnInfo(name = "weight_entry_mode")
    val weightEntryMode: WeightEntryMode,
    @ColumnInfo(name = "pace_unit")
    val paceUnit: PaceUnit?,
    @ColumnInfo(name = "difficulty")
    val difficulty: DifficultyLevel,
    @ColumnInfo(name = "instructions")
    val instructions: String,
    @ColumnInfo(name = "common_mistakes")
    val commonMistakes: String,
    @ColumnInfo(name = "variants_notes")
    val variantsNotes: String,
    @ColumnInfo(name = "progression_notes")
    val progressionNotes: String,
    @ColumnInfo(name = "tags")
    val tags: List<String>,
    @ColumnInfo(name = "media_path")
    val mediaPath: String?,
    @ColumnInfo(name = "media_type")
    val mediaType: MediaType,
    @ColumnInfo(name = "media_license")
    val mediaLicense: String,
    @ColumnInfo(name = "is_built_in")
    val isBuiltIn: Boolean,
    @ColumnInfo(name = "is_favorite")
    val isFavorite: Boolean = false,
    @ColumnInfo(name = "pinned_note")
    val pinnedNote: String = "",
    @ColumnInfo(name = "is_archived")
    val isArchived: Boolean,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant,
)
