package com.cadence.app.ui.screen.nutrition

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadence.app.domain.repository.BodyMetricRepository
import com.cadence.app.domain.repository.NutritionRepository
import com.cadence.app.domain.repository.WorkoutRepository
import com.cadence.app.domain.usecase.AdaptiveTdeeCalculator
import com.cadence.app.domain.usecase.AdaptiveTdeeEstimate
import com.cadence.app.domain.usecase.CompositeAlert
import com.cadence.app.domain.usecase.NutritionTrendWindow
import com.cadence.app.domain.usecase.TdeeConfidence
import com.cadence.app.domain.usecase.TrainingDayNutritionContext
import com.cadence.app.domain.usecase.TrainingNutritionAnalyzer
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class NutritionInsightsUiState(
    val todayContext: TrainingDayNutritionContext? = null,
    val tdeeEstimate: AdaptiveTdeeEstimate = AdaptiveTdeeEstimate(
        estimatedTdeeKcal = null,
        averageIntakeKcal = null,
        ewmaStartKg = null,
        ewmaEndKg = null,
        loggedFoodDaysCount = 0,
        weighInDaysCount = 0,
        windowDays = 21,
        confidence = TdeeConfidence.INSUFFICIENT_DATA,
        explanation = "",
    ),
    val trends: List<NutritionTrendWindow> = emptyList(),
    val alerts: List<CompositeAlert> = emptyList(),
)

@HiltViewModel
class NutritionInsightsViewModel @Inject constructor(
    private val nutritionRepository: NutritionRepository,
    private val workoutRepository: WorkoutRepository,
    private val bodyMetricRepository: BodyMetricRepository,
    private val adaptiveTdeeCalculator: AdaptiveTdeeCalculator,
    private val trainingNutritionAnalyzer: TrainingNutritionAnalyzer,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NutritionInsightsUiState())
    val uiState: StateFlow<NutritionInsightsUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val today = LocalDate.now()
            val meals = nutritionRepository.getMealsInRange(today.minusDays(89), today)
            val sessions = workoutRepository.observeCompletedSessions().first()
            val metrics = bodyMetricRepository.observeAllDesc().first()
            val goal = nutritionRepository.observeActiveGoal().first()

            val todayContext = trainingNutritionAnalyzer.classifyTrainingDay(
                date = today,
                sessions = sessions,
                meals = meals,
                goal = goal,
            )
            val tdee = adaptiveTdeeCalculator.calculate(
                meals = meals,
                bodyMetrics = metrics,
                referenceDate = today,
                windowDays = 21,
            )
            val trends = listOf(7, 14, 30, 90).map { days ->
                trainingNutritionAnalyzer.computeTrendWindow(
                    windowDays = days,
                    meals = meals,
                    sessions = sessions,
                    bodyMetrics = metrics,
                    referenceDate = today,
                )
            }
            val alerts = trainingNutritionAnalyzer.evaluateCompositeAlerts(
                meals = meals,
                sessions = sessions,
                bodyMetrics = metrics,
                goal = goal,
                referenceDate = today,
            )

            _uiState.value = NutritionInsightsUiState(
                todayContext = todayContext,
                tdeeEstimate = tdee,
                trends = trends,
                alerts = alerts,
            )
        }
    }
}
