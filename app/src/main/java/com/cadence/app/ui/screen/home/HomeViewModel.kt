package com.cadence.app.ui.screen.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadence.app.core.model.WeightUnit
import com.cadence.app.data.preferences.UserPreferencesRepository
import com.cadence.app.domain.model.DailyCheckIn
import com.cadence.app.domain.model.DailyNutritionSummary
import com.cadence.app.domain.model.Meal
import com.cadence.app.domain.model.NutritionGoal
import com.cadence.app.domain.model.Routine
import com.cadence.app.domain.model.RoutineDay
import com.cadence.app.domain.repository.DailyCheckInRepository
import com.cadence.app.domain.repository.NutritionRepository
import com.cadence.app.domain.repository.RoutineRepository
import com.cadence.app.domain.repository.WorkoutRepository
import com.cadence.app.domain.usecase.NutritionCalculator
import com.cadence.app.domain.usecase.SuggestNextRoutineDayUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val weightUnit: WeightUnit = WeightUnit.KG,
    val todayCheckIn: DailyCheckIn? = null,
    val activeRoutine: Routine? = null,
    val suggestedDay: RoutineDay? = null,
    val completedSessionsThisWeek: Int = 0,
    val todayNutrition: DailyNutritionSummary? = null,
    val showNutritionModule: Boolean = true,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    preferencesRepository: UserPreferencesRepository,
    private val dailyCheckInRepository: DailyCheckInRepository,
    routineRepository: RoutineRepository,
    private val workoutRepository: WorkoutRepository,
    private val suggestNextRoutineDayUseCase: SuggestNextRoutineDayUseCase,
    nutritionRepository: NutritionRepository,
    private val nutritionCalculator: NutritionCalculator,
) : ViewModel() {

    private val today: LocalDate = LocalDate.now()
    private val startOfWeek: LocalDate = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    private val _launchWorkoutEvent = MutableSharedFlow<Unit>()
    val launchWorkoutEvent: SharedFlow<Unit> = _launchWorkoutEvent.asSharedFlow()

    val uiState: StateFlow<HomeUiState> = combine(
        preferencesRepository.userPreferences,
        dailyCheckInRepository.observeByDate(today),
        routineRepository.observeActiveRoutine(),
        workoutRepository.observeCompletedSessions(),
        nutritionRepository.observeMealsByDate(today),
        nutritionRepository.observeActiveGoal(),
    ) { values ->
        val prefs = values[0] as com.cadence.app.data.preferences.UserPreferences
        val checkIn = values[1] as DailyCheckIn?
        val activeRoutine = values[2] as Routine?
        @Suppress("UNCHECKED_CAST")
        val completedSessions = values[3] as List<com.cadence.app.domain.model.WorkoutSession>
        @Suppress("UNCHECKED_CAST")
        val meals = values[4] as List<Meal>
        val goal = values[5] as NutritionGoal?

        val thisWeekCount = completedSessions.count { !it.date.isBefore(startOfWeek) && !it.date.isAfter(today) }
        val nutritionSummary = nutritionCalculator.calculateDailySummary(
            date = today,
            meals = meals,
            waterMl = checkIn?.waterMl ?: 0,
            goal = goal,
        )
        HomeUiState(
            weightUnit = prefs.weightUnit,
            todayCheckIn = checkIn,
            activeRoutine = activeRoutine,
            suggestedDay = suggestNextRoutineDayUseCase(activeRoutine, completedSessions, today),
            completedSessionsThisWeek = thisWeekCount,
            todayNutrition = nutritionSummary,
            showNutritionModule = prefs.showNutritionModule,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    fun startSuggestedRoutineDay() {
        val routine = uiState.value.activeRoutine ?: return
        val day = uiState.value.suggestedDay ?: return
        viewModelScope.launch {
            workoutRepository.startSessionFromRoutineDay(routine, day)
            _launchWorkoutEvent.emit(Unit)
        }
    }

    fun adjustSleepHours(delta: Double) {
        updateTodayCheckIn { current ->
            val next = ((current.sleepHours ?: 7.5) + delta).coerceIn(0.0, 16.0)
            current.copy(sleepHours = next)
        }
    }

    fun setEnergyLevel(level: Int) {
        updateTodayCheckIn { it.copy(energyLevel = level) }
    }

    fun setStressLevel(level: Int) {
        updateTodayCheckIn { it.copy(stressLevel = level) }
    }

    fun setSorenessLevel(level: Int) {
        updateTodayCheckIn { it.copy(sorenessLevel = level) }
    }

    fun addWaterMl(deltaMl: Int) {
        updateTodayCheckIn { it.copy(waterMl = (it.waterMl + deltaMl).coerceAtLeast(0)) }
    }

    private fun updateTodayCheckIn(transform: (DailyCheckIn) -> DailyCheckIn) {
        viewModelScope.launch {
            val existing = dailyCheckInRepository.getByDate(today)
                ?: DailyCheckIn(
                    id = UUID.randomUUID().toString(),
                    date = today,
                    updatedAt = Instant.now(),
                )
            val updated = transform(existing).copy(updatedAt = Instant.now())
            dailyCheckInRepository.upsert(updated)
        }
    }
}
