package com.cadence.app.data.serialization

import com.cadence.app.core.model.DifficultyLevel
import com.cadence.app.core.model.EquipmentCategory
import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.MediaType
import com.cadence.app.core.model.MovementPattern
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.PaceUnit
import com.cadence.app.core.model.WeightEntryMode
import com.cadence.app.domain.model.Equipment
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.ExerciseEquipmentRequirement
import com.cadence.app.domain.model.SecondaryMuscle
import java.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class ExerciseLibraryPayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val equipment: List<EquipmentDto> = emptyList(),
    val exercises: List<ExerciseDto> = emptyList(),
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION: Int = 1
    }
}

@Serializable
data class EquipmentDto(
    val id: String,
    val name: String,
    val category: EquipmentCategory,
    val isAvailable: Boolean = true,
    val notes: String = "",
    val updatedAtEpochMillis: Long? = null,
)

@Serializable
data class SecondaryMuscleDto(
    val muscleGroup: MuscleGroup,
    val weightFactor: Double = 0.5,
)

@Serializable
data class ExerciseEquipmentDto(
    val equipmentId: String,
    val isRequired: Boolean = true,
    val alternativeGroup: Int? = null,
)

@Serializable
data class ExerciseDto(
    val id: String,
    val name: String,
    val alternativeNames: List<String> = emptyList(),
    val primaryMuscle: MuscleGroup,
    val secondaryMuscles: List<SecondaryMuscleDto> = emptyList(),
    val movementPattern: MovementPattern,
    val trackingType: ExerciseTrackingType,
    val weightEntryMode: WeightEntryMode = WeightEntryMode.TOTAL_LOAD,
    val paceUnit: PaceUnit? = null,
    val difficulty: DifficultyLevel = DifficultyLevel.INTERMEDIATE,
    val equipmentRequirements: List<ExerciseEquipmentDto> = emptyList(),
    val instructions: String = "",
    val commonMistakes: String = "",
    val variantsNotes: String = "",
    val progressionNotes: String = "",
    val tags: List<String> = emptyList(),
    val mediaPath: String? = null,
    val mediaType: MediaType = MediaType.NONE,
    val mediaLicense: String = "",
    val isBuiltIn: Boolean = false,
    val isFavorite: Boolean = false,
    val pinnedNote: String = "",
    val isArchived: Boolean = false,
    val updatedAtEpochMillis: Long? = null,
)

data class DecodedExerciseLibrary(
    val equipment: List<Equipment>,
    val exercises: List<Exercise>,
)

class ExerciseJsonSerializer {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(
        exercises: List<Exercise>,
        equipment: List<Equipment> = emptyList(),
    ): String {
        val payload = ExerciseLibraryPayload(
            schemaVersion = ExerciseLibraryPayload.CURRENT_SCHEMA_VERSION,
            equipment = equipment.map { item ->
                EquipmentDto(
                    id = item.id,
                    name = item.name,
                    category = item.category,
                    isAvailable = item.isAvailable,
                    notes = item.notes,
                    updatedAtEpochMillis = item.updatedAt.toEpochMilli(),
                )
            },
            exercises = exercises.map { ex ->
                ExerciseDto(
                    id = ex.id,
                    name = ex.name,
                    alternativeNames = ex.alternativeNames,
                    primaryMuscle = ex.primaryMuscle,
                    secondaryMuscles = ex.secondaryMuscles.map {
                        SecondaryMuscleDto(it.muscleGroup, it.weightFactor)
                    },
                    movementPattern = ex.movementPattern,
                    trackingType = ex.trackingType,
                    weightEntryMode = ex.weightEntryMode,
                    paceUnit = ex.paceUnit,
                    difficulty = ex.difficulty,
                    equipmentRequirements = ex.equipmentRequirements.map {
                        ExerciseEquipmentDto(it.equipmentId, it.isRequired, it.alternativeGroup)
                    },
                    instructions = ex.instructions,
                    commonMistakes = ex.commonMistakes,
                    variantsNotes = ex.variantsNotes,
                    progressionNotes = ex.progressionNotes,
                    tags = ex.tags,
                    mediaPath = ex.mediaPath,
                    mediaType = ex.mediaType,
                    mediaLicense = ex.mediaLicense,
                    isBuiltIn = ex.isBuiltIn,
                    isFavorite = ex.isFavorite,
                    pinnedNote = ex.pinnedNote,
                    isArchived = ex.isArchived,
                    updatedAtEpochMillis = ex.updatedAt.toEpochMilli(),
                )
            },
        )
        return json.encodeToString(payload)
    }

    fun decode(rawJson: String): Result<DecodedExerciseLibrary> = runCatching {
        val payload = json.decodeFromString<ExerciseLibraryPayload>(rawJson)
        require(payload.schemaVersion in 1..ExerciseLibraryPayload.CURRENT_SCHEMA_VERSION) {
            "Unsupported schema version: ${payload.schemaVersion}"
        }

        val now = Instant.now()
        val seenEquipmentIds = HashSet<String>()
        val equipmentList = payload.equipment.map { dto ->
            val cleanId = dto.id.trim()
            val cleanName = dto.name.trim()
            require(cleanId.isNotEmpty()) { "Equipment id must not be blank" }
            require(cleanName.isNotEmpty()) { "Equipment name must not be blank for id=$cleanId" }
            require(seenEquipmentIds.add(cleanId)) { "Duplicate equipment id: $cleanId" }

            Equipment(
                id = cleanId,
                name = cleanName,
                category = dto.category,
                isAvailable = dto.isAvailable,
                notes = dto.notes.trim(),
                updatedAt = dto.updatedAtEpochMillis?.let(Instant::ofEpochMilli) ?: now,
            )
        }

        val seenExerciseIds = HashSet<String>()
        val exerciseList = payload.exercises.map { dto ->
            val cleanId = dto.id.trim()
            val cleanName = dto.name.trim()
            require(cleanId.isNotEmpty()) { "Exercise id must not be blank" }
            require(cleanName.isNotEmpty()) { "Exercise name must not be blank for id=$cleanId" }
            require(seenExerciseIds.add(cleanId)) { "Duplicate exercise id: $cleanId" }

            Exercise(
                id = cleanId,
                name = cleanName,
                alternativeNames = dto.alternativeNames.map { it.trim() }.filter { it.isNotEmpty() },
                primaryMuscle = dto.primaryMuscle,
                secondaryMuscles = dto.secondaryMuscles.map {
                    SecondaryMuscle(
                        muscleGroup = it.muscleGroup,
                        weightFactor = it.weightFactor.coerceIn(0.1, 1.0),
                    )
                },
                movementPattern = dto.movementPattern,
                trackingType = dto.trackingType,
                weightEntryMode = dto.weightEntryMode,
                paceUnit = dto.paceUnit,
                difficulty = dto.difficulty,
                equipmentRequirements = dto.equipmentRequirements.map {
                    ExerciseEquipmentRequirement(
                        equipmentId = it.equipmentId.trim(),
                        isRequired = it.isRequired,
                        alternativeGroup = it.alternativeGroup,
                    )
                },
                instructions = dto.instructions.trim(),
                commonMistakes = dto.commonMistakes.trim(),
                variantsNotes = dto.variantsNotes.trim(),
                progressionNotes = dto.progressionNotes.trim(),
                tags = dto.tags.map { it.trim() }.filter { it.isNotEmpty() },
                mediaPath = dto.mediaPath?.takeIf { it.isNotBlank() },
                mediaType = dto.mediaType,
                mediaLicense = dto.mediaLicense.trim(),
                isBuiltIn = dto.isBuiltIn,
                isFavorite = dto.isFavorite,
                pinnedNote = dto.pinnedNote.trim(),
                isArchived = dto.isArchived,
                updatedAt = dto.updatedAtEpochMillis?.let(Instant::ofEpochMilli) ?: now,
            )
        }

        DecodedExerciseLibrary(
            equipment = equipmentList,
            exercises = exerciseList,
        )
    }
}
