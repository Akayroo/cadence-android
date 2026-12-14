package com.cadence.app.ui.screen.exercise

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.cadence.app.data.media.LocalMediaManager
import com.cadence.app.domain.model.Equipment
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.repository.EquipmentRepository
import com.cadence.app.domain.repository.ExerciseRepository
import com.cadence.app.ui.navigation.CadenceDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ExerciseDetailUiState(
    val isLoading: Boolean = true,
    val exercise: Exercise? = null,
    val equipmentById: Map<String, Equipment> = emptyMap(),
    val mediaFile: File? = null,
)

@HiltViewModel
class ExerciseDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val exerciseRepository: ExerciseRepository,
    equipmentRepository: EquipmentRepository,
    private val localMediaManager: LocalMediaManager,
) : ViewModel() {

    private val route: CadenceDestination.ExerciseDetailRoute = savedStateHandle.toRoute()

    val uiState: StateFlow<ExerciseDetailUiState> = combine(
        exerciseRepository.observeById(route.exerciseId),
        equipmentRepository.observeAll(),
    ) { exercise, equipmentList ->
        ExerciseDetailUiState(
            isLoading = false,
            exercise = exercise,
            equipmentById = equipmentList.associateBy { it.id },
            mediaFile = localMediaManager.resolveFile(exercise?.mediaPath),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExerciseDetailUiState(),
    )

    fun toggleArchive() {
        val current = uiState.value.exercise ?: return
        viewModelScope.launch {
            exerciseRepository.setArchived(current.id, !current.isArchived)
        }
    }
}
