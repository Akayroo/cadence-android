package com.cadence.app.ui.screen.exercise

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadence.app.core.model.DifficultyLevel
import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.MovementPattern
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.data.mapper.toEntity
import com.cadence.app.data.local.dao.EquipmentDao
import com.cadence.app.data.serialization.ExerciseJsonSerializer
import com.cadence.app.domain.model.Equipment
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.ExerciseFilter
import com.cadence.app.domain.repository.EquipmentRepository
import com.cadence.app.domain.repository.ExerciseRepository
import com.cadence.app.domain.usecase.FilterExercisesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface ExerciseListEvent {
    data class ImportSuccess(val count: Int) : ExerciseListEvent
    data class ImportError(val reason: String) : ExerciseListEvent
    data object ExportSuccess : ExerciseListEvent
    data object ExportError : ExerciseListEvent
}

data class ExerciseListUiState(
    val filter: ExerciseFilter = ExerciseFilter(),
    val exercises: List<Exercise> = emptyList(),
    val equipmentList: List<Equipment> = emptyList(),
)

@HiltViewModel
class ExerciseListViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val exerciseRepository: ExerciseRepository,
    private val equipmentRepository: EquipmentRepository,
    private val equipmentDao: EquipmentDao,
    private val filterExercisesUseCase: FilterExercisesUseCase,
) : ViewModel() {

    private val serializer = ExerciseJsonSerializer()
    private val filterState = MutableStateFlow(ExerciseFilter())

    private val _events = MutableSharedFlow<ExerciseListEvent>()
    val events: SharedFlow<ExerciseListEvent> = _events.asSharedFlow()

    val uiState: StateFlow<ExerciseListUiState> = combine(
        exerciseRepository.observeAll(),
        equipmentRepository.observeAll(),
        filterState,
    ) { exercises, equipmentList, filter ->
        ExerciseListUiState(
            filter = filter,
            exercises = filterExercisesUseCase(exercises, equipmentList, filter),
            equipmentList = equipmentList,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExerciseListUiState(),
    )

    fun updateQuery(query: String) {
        filterState.update { it.copy(query = query) }
    }

    fun selectMuscleGroup(muscleGroup: MuscleGroup?) {
        filterState.update { it.copy(muscleGroup = muscleGroup) }
    }

    fun selectMovementPattern(pattern: MovementPattern?) {
        filterState.update { it.copy(movementPattern = pattern) }
    }

    fun selectTrackingType(trackingType: ExerciseTrackingType?) {
        filterState.update { it.copy(trackingType = trackingType) }
    }

    fun selectDifficulty(difficulty: DifficultyLevel?) {
        filterState.update { it.copy(difficulty = difficulty) }
    }

    fun toggleOnlyAvailableEquipment() {
        filterState.update { it.copy(onlyAvailableEquipment = !it.onlyAvailableEquipment) }
    }

    fun toggleFavoritesOnly() {
        filterState.update { it.copy(favoritesOnly = !it.favoritesOnly) }
    }

    fun toggleFavorite(exercise: Exercise) {
        viewModelScope.launch {
            exerciseRepository.setFavorite(exercise.id, !exercise.isFavorite)
        }
    }

    fun toggleIncludeArchived() {
        filterState.update { it.copy(includeArchived = !it.includeArchived) }
    }

    fun resetFilters() {
        filterState.value = ExerciseFilter()
    }

    fun importFromUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = context.contentResolver.openInputStream(uri)
                        ?.bufferedReader()
                        ?.use { it.readText() }
                        ?: error("Empty stream")
                    val decoded = serializer.decode(raw).getOrThrow()
                    val existingEquipIds = equipmentDao.getAllIds().toHashSet()
                    val newEquipment = decoded.equipment
                        .filter { it.id !in existingEquipIds }
                        .map { it.toEntity() }
                    if (newEquipment.isNotEmpty()) {
                        equipmentDao.upsertAll(newEquipment)
                    }
                    exerciseRepository.importExercises(
                        exercises = decoded.exercises,
                        overwriteExisting = false,
                    )
                }
            }
            result.fold(
                onSuccess = { count -> _events.emit(ExerciseListEvent.ImportSuccess(count)) },
                onFailure = { error ->
                    _events.emit(ExerciseListEvent.ImportError(error.message ?: "JSON invalide"))
                },
            )
        }
    }

    fun exportToUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val exercises = exerciseRepository.getAll()
                    val equipment = equipmentRepository.getAll()
                    val encoded = serializer.encode(exercises, equipment)
                    context.contentResolver.openOutputStream(uri)
                        ?.bufferedWriter()
                        ?.use { it.write(encoded) }
                        ?: error("Unable to open output stream")
                }
            }
            result.fold(
                onSuccess = { _events.emit(ExerciseListEvent.ExportSuccess) },
                onFailure = { _events.emit(ExerciseListEvent.ExportError) },
            )
        }
    }
}
