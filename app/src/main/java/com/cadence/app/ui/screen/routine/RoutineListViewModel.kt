package com.cadence.app.ui.screen.routine

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadence.app.core.model.RoutineGoal
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.Routine
import com.cadence.app.domain.model.RoutineDay
import com.cadence.app.domain.model.RoutineExercise
import com.cadence.app.domain.repository.ExerciseRepository
import com.cadence.app.domain.repository.RoutineRepository
import com.cadence.app.domain.usecase.DuplicateRoutineUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class RoutineTemplateKind {
    FULL_BODY_3D,
    PUSH_PULL_LEGS,
    HYBRID_STRENGTH_RUN,
}

data class RoutineListUiState(
    val routines: List<Routine> = emptyList(),
    val includeArchived: Boolean = false,
)

@HiltViewModel
class RoutineListViewModel @Inject constructor(
    private val routineRepository: RoutineRepository,
    private val exerciseRepository: ExerciseRepository,
    private val duplicateRoutineUseCase: DuplicateRoutineUseCase,
) : ViewModel() {

    private val includeArchivedState = MutableStateFlow(false)

    private val _createdRoutineId = MutableSharedFlow<String>()
    val createdRoutineId: SharedFlow<String> = _createdRoutineId.asSharedFlow()

    val uiState: StateFlow<RoutineListUiState> = combine(
        routineRepository.observeAll(),
        includeArchivedState,
    ) { allRoutines, includeArchived ->
        val filtered = if (includeArchived) {
            allRoutines
        } else {
            allRoutines.filter { !it.isArchived }
        }
        RoutineListUiState(
            routines = filtered,
            includeArchived = includeArchived,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RoutineListUiState(),
    )

    fun toggleIncludeArchived() {
        includeArchivedState.value = !includeArchivedState.value
    }

    fun createEmptyRoutine(defaultName: String, defaultDayName: String) {
        viewModelScope.launch {
            val routineId = UUID.randomUUID().toString()
            val dayId = UUID.randomUUID().toString()
            val newRoutine = Routine(
                id = routineId,
                name = defaultName,
                goal = RoutineGoal.HYPERTROPHY,
                weeklyFrequency = 3,
                estimatedDurationMinutes = 60,
                isActive = uiState.value.routines.none { it.isActive },
                updatedAt = Instant.now(),
                days = listOf(
                    RoutineDay(
                        id = dayId,
                        routineId = routineId,
                        name = defaultDayName,
                        orderIndex = 0,
                    ),
                ),
            )
            routineRepository.saveRoutine(newRoutine)
            _createdRoutineId.emit(routineId)
        }
    }

    fun setActive(routineId: String) {
        viewModelScope.launch {
            routineRepository.setActiveRoutine(routineId)
        }
    }

    fun duplicate(routine: Routine) {
        viewModelScope.launch {
            val copy = duplicateRoutineUseCase(routine)
            routineRepository.saveRoutine(copy)
        }
    }

    fun toggleArchive(routine: Routine) {
        viewModelScope.launch {
            routineRepository.setArchived(routine.id, !routine.isArchived)
        }
    }

    fun createFromTemplate(kind: RoutineTemplateKind) {
        viewModelScope.launch {
            val exercises = exerciseRepository.observeAll().first().filter { !it.isArchived }
            if (exercises.isEmpty()) return@launch
            val routineId = UUID.randomUUID().toString()
            val makeActive = uiState.value.routines.none { it.isActive }
            val now = Instant.now()

            fun findExercise(vararg queries: String): Exercise? {
                for (q in queries) {
                    val match = exercises.firstOrNull { ex ->
                        ex.name.contains(q, ignoreCase = true) ||
                            ex.alternativeNames.any { it.contains(q, ignoreCase = true) }
                    }
                    if (match != null) return match
                }
                return null
            }

            fun day(
                index: Int,
                name: String,
                specs: List<Triple<Array<String>, Int, Pair<Int, Int>>>,
                restSec: Int = 120,
            ): RoutineDay {
                val dayId = UUID.randomUUID().toString()
                val items = specs.mapNotNull { (queries, sets, reps) ->
                    val ex = findExercise(*queries) ?: return@mapNotNull null
                    RoutineExercise(
                        id = UUID.randomUUID().toString(),
                        routineDayId = dayId,
                        exerciseId = ex.id,
                        orderIndex = 0,
                        targetSets = sets,
                        targetRepsMin = reps.first,
                        targetRepsMax = reps.second,
                        restSeconds = restSec,
                    )
                }.mapIndexed { idx, ex -> ex.copy(orderIndex = idx) }
                return RoutineDay(
                    id = dayId,
                    routineId = routineId,
                    name = name,
                    orderIndex = index,
                    exercises = items,
                )
            }

            val routine = when (kind) {
                RoutineTemplateKind.FULL_BODY_3D -> Routine(
                    id = routineId,
                    name = "Full Body 3j",
                    goal = RoutineGoal.HYPERTROPHY,
                    weeklyFrequency = 3,
                    estimatedDurationMinutes = 60,
                    notes = "Programme équilibré 3 jours/semaine : polyarticulaires + isolation.",
                    isActive = makeActive,
                    updatedAt = now,
                    days = listOf(
                        day(
                            0,
                            "Séance A",
                            listOf(
                                Triple(arrayOf("Squat barre", "Squat"), 4, 6 to 8),
                                Triple(arrayOf("Développé couché barre", "Développé couché"), 4, 6 to 10),
                                Triple(arrayOf("Rowing barre", "Rowing"), 4, 8 to 10),
                                Triple(arrayOf("Élévations latérales"), 3, 12 to 15),
                                Triple(arrayOf("Gainage planche", "Planche"), 3, 30 to 60),
                            ),
                        ),
                        day(
                            1,
                            "Séance B",
                            listOf(
                                Triple(arrayOf("Soulevé de terre roumain", "Soulevé de terre"), 3, 6 to 10),
                                Triple(arrayOf("Développé militaire", "Développé épaules"), 4, 6 to 10),
                                Triple(arrayOf("Tractions", "Tirage vertical"), 4, 6 to 12),
                                Triple(arrayOf("Fentes", "Presse à cuisses"), 3, 10 to 12),
                                Triple(arrayOf("Curl biceps"), 3, 10 to 15),
                            ),
                        ),
                    ),
                )
                RoutineTemplateKind.PUSH_PULL_LEGS -> Routine(
                    id = routineId,
                    name = "Push / Pull / Legs",
                    goal = RoutineGoal.HYPERTROPHY,
                    weeklyFrequency = 3,
                    estimatedDurationMinutes = 60,
                    notes = "Split classique 3 à 6 jours selon récupération.",
                    isActive = makeActive,
                    updatedAt = now,
                    days = listOf(
                        day(
                            0,
                            "Push (Poussée)",
                            listOf(
                                Triple(arrayOf("Développé couché barre", "Développé couché"), 4, 6 to 10),
                                Triple(arrayOf("Développé incliné"), 3, 8 to 12),
                                Triple(arrayOf("Développé militaire", "Développé épaules"), 3, 8 to 12),
                                Triple(arrayOf("Élévations latérales"), 3, 12 to 15),
                                Triple(arrayOf("Barre au front", "Extension triceps"), 3, 10 to 15),
                            ),
                        ),
                        day(
                            1,
                            "Pull (Tirage)",
                            listOf(
                                Triple(arrayOf("Tractions", "Tirage vertical"), 4, 6 to 10),
                                Triple(arrayOf("Rowing barre", "Rowing haltère"), 4, 8 to 12),
                                Triple(arrayOf("Tirage horizontal", "Tirage poulie"), 3, 10 to 12),
                                Triple(arrayOf("Face pull", "Oiseau"), 3, 12 to 15),
                                Triple(arrayOf("Curl biceps"), 3, 10 to 15),
                            ),
                        ),
                        day(
                            2,
                            "Legs (Jambes)",
                            listOf(
                                Triple(arrayOf("Squat barre", "Squat"), 4, 6 to 10),
                                Triple(arrayOf("Soulevé de terre roumain"), 3, 8 to 10),
                                Triple(arrayOf("Presse à cuisses", "Fentes"), 3, 10 to 12),
                                Triple(arrayOf("Leg curl", "Leg extension"), 3, 12 to 15),
                                Triple(arrayOf("Mollets"), 3, 12 to 20),
                            ),
                        ),
                    ),
                )
                RoutineTemplateKind.HYBRID_STRENGTH_RUN -> Routine(
                    id = routineId,
                    name = "Hybride Force + Course",
                    goal = RoutineGoal.ENDURANCE,
                    weeklyFrequency = 4,
                    estimatedDurationMinutes = 55,
                    notes = "2 séances musculation (Haut/Bas) + 2 sorties course à pied.",
                    isActive = makeActive,
                    updatedAt = now,
                    days = listOf(
                        day(
                            0,
                            "Haut du corps",
                            listOf(
                                Triple(arrayOf("Développé couché"), 4, 6 to 10),
                                Triple(arrayOf("Tractions", "Tirage vertical"), 4, 6 to 10),
                                Triple(arrayOf("Développé militaire"), 3, 8 to 12),
                                Triple(arrayOf("Rowing"), 3, 8 to 12),
                            ),
                        ),
                        day(
                            1,
                            "Course — Endurance fondamentale",
                            listOf(
                                Triple(arrayOf("Endurance fondamentale"), 1, 1 to 1),
                            ),
                            restSec = 60,
                        ),
                        day(
                            2,
                            "Bas du corps & Gainage",
                            listOf(
                                Triple(arrayOf("Squat"), 4, 6 to 10),
                                Triple(arrayOf("Soulevé de terre roumain"), 3, 8 to 10),
                                Triple(arrayOf("Fentes"), 3, 10 to 12),
                                Triple(arrayOf("Gainage planche", "Planche"), 3, 45 to 60),
                            ),
                        ),
                        day(
                            3,
                            "Course — Fractionné 30/30",
                            listOf(
                                Triple(arrayOf("Fractionné"), 1, 1 to 1),
                            ),
                            restSec = 60,
                        ),
                    ),
                )
            }

            routineRepository.saveRoutine(routine)
            _createdRoutineId.emit(routineId)
        }
    }
}
