package com.cadence.app.ui.screen.exercise

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.cadence.app.core.model.DifficultyLevel
import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.MediaType
import com.cadence.app.core.model.MovementPattern
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.PaceUnit
import com.cadence.app.core.model.WeightEntryMode
import com.cadence.app.data.media.LocalMediaManager
import com.cadence.app.domain.model.Equipment
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.ExerciseEquipmentRequirement
import com.cadence.app.domain.model.SecondaryMuscle
import com.cadence.app.domain.repository.EquipmentRepository
import com.cadence.app.domain.repository.ExerciseRepository
import com.cadence.app.ui.navigation.CadenceDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExerciseEditUiState(
    val isLoading: Boolean = true,
    val isEditMode: Boolean = false,
    val isBuiltIn: Boolean = false,
    val isFavorite: Boolean = false,
    val pinnedNote: String = "",
    val isArchived: Boolean = false,
    val name: String = "",
    val alternativeNamesInput: String = "",
    val tagsInput: String = "",
    val primaryMuscle: MuscleGroup = MuscleGroup.CHEST,
    val secondaryMuscles: Set<MuscleGroup> = emptySet(),
    val movementPattern: MovementPattern = MovementPattern.HORIZONTAL_PUSH,
    val trackingType: ExerciseTrackingType = ExerciseTrackingType.WEIGHT_REPS,
    val weightEntryMode: WeightEntryMode = WeightEntryMode.TOTAL_LOAD,
    val paceUnit: PaceUnit? = null,
    val difficulty: DifficultyLevel = DifficultyLevel.INTERMEDIATE,
    val selectedEquipmentIds: Set<String> = emptySet(),
    val availableEquipment: List<Equipment> = emptyList(),
    val instructions: String = "",
    val commonMistakes: String = "",
    val variantsNotes: String = "",
    val progressionNotes: String = "",
    val mediaPath: String? = null,
    val mediaType: MediaType = MediaType.NONE,
    val mediaLicense: String = "",
    val showNameError: Boolean = false,
)

sealed interface ExerciseEditEvent {
    data object Saved : ExerciseEditEvent
    data object MediaImportFailed : ExerciseEditEvent
}

@HiltViewModel
class ExerciseEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val exerciseRepository: ExerciseRepository,
    private val equipmentRepository: EquipmentRepository,
    private val localMediaManager: LocalMediaManager,
) : ViewModel() {

    private val route: CadenceDestination.ExerciseEditRoute = savedStateHandle.toRoute()
    private val editingId: String? = route.exerciseId
    private var initialMediaPath: String? = null

    private val _uiState = MutableStateFlow(ExerciseEditUiState(isEditMode = editingId != null))
    val uiState: StateFlow<ExerciseEditUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<ExerciseEditEvent>()
    val events: SharedFlow<ExerciseEditEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            val equipment = equipmentRepository.getAll()
            val existing = editingId?.let { exerciseRepository.getById(it) }
            if (existing != null) {
                initialMediaPath = existing.mediaPath
                _uiState.value = ExerciseEditUiState(
                    isLoading = false,
                    isEditMode = true,
                    isBuiltIn = existing.isBuiltIn,
                    isFavorite = existing.isFavorite,
                    pinnedNote = existing.pinnedNote,
                    isArchived = existing.isArchived,
                    name = existing.name,
                    alternativeNamesInput = existing.alternativeNames.joinToString(", "),
                    tagsInput = existing.tags.joinToString(", "),
                    primaryMuscle = existing.primaryMuscle,
                    secondaryMuscles = existing.secondaryMuscles.map { it.muscleGroup }.toSet(),
                    movementPattern = existing.movementPattern,
                    trackingType = existing.trackingType,
                    weightEntryMode = existing.weightEntryMode,
                    paceUnit = existing.paceUnit,
                    difficulty = existing.difficulty,
                    selectedEquipmentIds = existing.equipmentRequirements.map { it.equipmentId }.toSet(),
                    availableEquipment = equipment,
                    instructions = existing.instructions,
                    commonMistakes = existing.commonMistakes,
                    variantsNotes = existing.variantsNotes,
                    progressionNotes = existing.progressionNotes,
                    mediaPath = existing.mediaPath,
                    mediaType = existing.mediaType,
                    mediaLicense = existing.mediaLicense,
                )
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        availableEquipment = equipment,
                    )
                }
            }
        }
    }

    fun updateName(value: String) {
        _uiState.update { it.copy(name = value, showNameError = false) }
    }

    fun updateAlternativeNames(value: String) {
        _uiState.update { it.copy(alternativeNamesInput = value) }
    }

    fun updateTags(value: String) {
        _uiState.update { it.copy(tagsInput = value) }
    }

    fun selectPrimaryMuscle(muscle: MuscleGroup) {
        _uiState.update { state ->
            state.copy(
                primaryMuscle = muscle,
                secondaryMuscles = state.secondaryMuscles - muscle,
            )
        }
    }

    fun toggleSecondaryMuscle(muscle: MuscleGroup) {
        _uiState.update { state ->
            if (muscle == state.primaryMuscle) return@update state
            val updated = if (muscle in state.secondaryMuscles) {
                state.secondaryMuscles - muscle
            } else {
                state.secondaryMuscles + muscle
            }
            state.copy(secondaryMuscles = updated)
        }
    }

    fun selectMovementPattern(pattern: MovementPattern) {
        _uiState.update { it.copy(movementPattern = pattern) }
    }

    fun selectTrackingType(trackingType: ExerciseTrackingType) {
        _uiState.update { state ->
            val updatedPaceUnit = when (trackingType) {
                ExerciseTrackingType.DISTANCE_TIME -> state.paceUnit ?: PaceUnit.MIN_PER_KM
                ExerciseTrackingType.WEIGHT_DISTANCE -> state.paceUnit
                else -> null
            }
            state.copy(trackingType = trackingType, paceUnit = updatedPaceUnit)
        }
    }

    fun selectWeightEntryMode(mode: WeightEntryMode) {
        _uiState.update { it.copy(weightEntryMode = mode) }
    }

    fun selectPaceUnit(paceUnit: PaceUnit?) {
        _uiState.update { it.copy(paceUnit = paceUnit) }
    }

    fun selectDifficulty(difficulty: DifficultyLevel) {
        _uiState.update { it.copy(difficulty = difficulty) }
    }

    fun toggleEquipment(equipmentId: String) {
        _uiState.update { state ->
            val updated = if (equipmentId in state.selectedEquipmentIds) {
                state.selectedEquipmentIds - equipmentId
            } else {
                state.selectedEquipmentIds + equipmentId
            }
            state.copy(selectedEquipmentIds = updated)
        }
    }

    fun updateInstructions(value: String) {
        _uiState.update { it.copy(instructions = value) }
    }

    fun updateCommonMistakes(value: String) {
        _uiState.update { it.copy(commonMistakes = value) }
    }

    fun updateVariantsNotes(value: String) {
        _uiState.update { it.copy(variantsNotes = value) }
    }

    fun updateProgressionNotes(value: String) {
        _uiState.update { it.copy(progressionNotes = value) }
    }

    fun updateMediaLicense(value: String) {
        _uiState.update { it.copy(mediaLicense = value) }
    }

    fun importMedia(uri: Uri) {
        viewModelScope.launch {
            localMediaManager.importFromUri(uri).fold(
                onSuccess = { stored ->
                    val oldPath = _uiState.value.mediaPath
                    if (oldPath != null && oldPath != initialMediaPath) {
                        localMediaManager.deleteIfOwned(oldPath)
                    }
                    _uiState.update {
                        it.copy(
                            mediaPath = stored.relativePath,
                            mediaType = stored.mediaType,
                        )
                    }
                },
                onFailure = {
                    _events.emit(ExerciseEditEvent.MediaImportFailed)
                },
            )
        }
    }

    fun clearMedia() {
        val currentPath = _uiState.value.mediaPath
        if (currentPath != null && currentPath != initialMediaPath) {
            localMediaManager.deleteIfOwned(currentPath)
        }
        _uiState.update {
            it.copy(mediaPath = null, mediaType = MediaType.NONE, mediaLicense = "")
        }
    }

    fun save() {
        val state = _uiState.value
        val cleanName = state.name.trim()
        if (cleanName.isEmpty()) {
            _uiState.update { it.copy(showNameError = true) }
            return
        }

        viewModelScope.launch {
            if (initialMediaPath != null && initialMediaPath != state.mediaPath) {
                localMediaManager.deleteIfOwned(initialMediaPath)
            }

            val exercise = Exercise(
                id = editingId ?: UUID.randomUUID().toString(),
                name = cleanName,
                alternativeNames = splitCsv(state.alternativeNamesInput),
                primaryMuscle = state.primaryMuscle,
                secondaryMuscles = state.secondaryMuscles.map {
                    SecondaryMuscle(muscleGroup = it, weightFactor = 0.5)
                },
                movementPattern = state.movementPattern,
                trackingType = state.trackingType,
                weightEntryMode = state.weightEntryMode,
                paceUnit = state.paceUnit,
                difficulty = state.difficulty,
                equipmentRequirements = state.selectedEquipmentIds.map { id ->
                    ExerciseEquipmentRequirement(equipmentId = id, isRequired = true)
                },
                instructions = state.instructions.trim(),
                commonMistakes = state.commonMistakes.trim(),
                variantsNotes = state.variantsNotes.trim(),
                progressionNotes = state.progressionNotes.trim(),
                tags = splitCsv(state.tagsInput),
                mediaPath = state.mediaPath,
                mediaType = state.mediaType,
                mediaLicense = state.mediaLicense.trim(),
                isBuiltIn = state.isBuiltIn,
                isFavorite = state.isFavorite,
                pinnedNote = state.pinnedNote,
                isArchived = state.isArchived,
                updatedAt = Instant.now(),
            )
            exerciseRepository.upsert(exercise)
            _events.emit(ExerciseEditEvent.Saved)
        }
    }

    private fun splitCsv(raw: String): List<String> =
        raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
}
