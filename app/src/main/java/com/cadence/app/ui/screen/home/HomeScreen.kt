package com.cadence.app.ui.screen.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cadence.app.R
import com.cadence.app.core.format.UnitFormatter
import com.cadence.app.core.model.WeightUnit
import com.cadence.app.ui.components.CadenceCard
import com.cadence.app.ui.components.CadenceProgressBar
import com.cadence.app.ui.components.CadenceSingleLineOutlinedButton
import com.cadence.app.ui.components.CadenceStatTile
import com.cadence.app.ui.components.CadenceStepper
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    onStartFreeWorkout: () -> Unit,
    onOpenNutrition: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val checkIn = uiState.todayCheckIn

    LaunchedEffect(Unit) {
        viewModel.launchWorkoutEvent.collect {
            onStartFreeWorkout()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(id = R.string.home_headline),
            style = MaterialTheme.typography.headlineMedium,
        )

        if (uiState.showNutritionModule) {
            uiState.todayNutrition?.let { nutrition ->
            CadenceCard {
                Text(
                    text = stringResource(id = R.string.home_nutrition_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val kcalValue = nutrition.remainingKcal?.let { "${it.roundToInt()} kcal" }
                        ?: "${nutrition.consumed.kcal.roundToInt()} kcal"
                    val kcalSub = nutrition.activeGoal?.let {
                        "${nutrition.consumed.kcal.roundToInt()} / ${it.targetKcal}"
                    } ?: "consommées"
                    CadenceStatTile(
                        label = "Calories",
                        value = kcalValue,
                        subtitle = kcalSub,
                        modifier = Modifier.weight(1f),
                    )
                    val protValue = nutrition.remainingProteinG?.let { "${it.roundToInt()} g" }
                        ?: "${nutrition.consumed.proteinG.roundToInt()} g"
                    val protSub = nutrition.activeGoal?.let {
                        "${nutrition.consumed.proteinG.roundToInt()} / ${it.targetProteinG} g"
                    } ?: "consommées"
                    CadenceStatTile(
                        label = stringResource(id = R.string.nutrition_protein_label),
                        value = protValue,
                        subtitle = protSub,
                        modifier = Modifier.weight(1f),
                    )
                }
                nutrition.activeGoal?.let { goal ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val kcalProgress = if (goal.targetKcal > 0) {
                            (nutrition.consumed.kcal / goal.targetKcal.toDouble()).toFloat()
                        } else 0f
                        val protProgress = if (goal.targetProteinG > 0) {
                            (nutrition.consumed.proteinG / goal.targetProteinG.toDouble()).toFloat()
                        } else 0f
                        CadenceProgressBar(
                            progress = kcalProgress,
                            modifier = Modifier.weight(1f),
                        )
                        CadenceProgressBar(
                            progress = protProgress,
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
                CadenceSingleLineOutlinedButton(
                    text = stringResource(id = R.string.home_nutrition_open),
                    onClick = onOpenNutrition,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        }

        if (uiState.activeRoutine != null && uiState.suggestedDay != null) {
            val routine = uiState.activeRoutine!!
            val suggestedDay = uiState.suggestedDay!!
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.home_suggested_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "${routine.name} — ${suggestedDay.name}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Button(
                        onClick = viewModel::startSuggestedRoutineDay,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
                        Text(
                            text = stringResource(id = R.string.home_suggested_launch, suggestedDay.name),
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                    OutlinedButton(
                        onClick = onStartFreeWorkout,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(id = R.string.training_start_free_workout))
                    }
                }
            }
        } else {
            Button(
                onClick = onStartFreeWorkout,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
                Text(
                    text = stringResource(id = R.string.training_start_free_workout),
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.home_weekly_progress_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                val target = uiState.activeRoutine?.weeklyFrequency
                if (target != null && target > 0) {
                    Text(
                        text = stringResource(
                            id = R.string.home_weekly_progress_value,
                            uiState.completedSessionsThisWeek,
                            target,
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    LinearProgressIndicator(
                        progress = { (uiState.completedSessionsThisWeek.toFloat() / target).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Text(
                        text = stringResource(
                            id = R.string.home_weekly_progress_no_target,
                            uiState.completedSessionsThisWeek,
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.checkin_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(id = R.string.checkin_sleep_hours),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    CadenceStepper(
                        valueText = UnitFormatter.formatDecimal(checkIn?.sleepHours ?: 7.5, 1) + " h",
                        onDecrement = { viewModel.adjustSleepHours(-0.5) },
                        onIncrement = { viewModel.adjustSleepHours(0.5) },
                    )
                }

                RatingRow(
                    label = stringResource(id = R.string.checkin_energy),
                    selected = checkIn?.energyLevel,
                    onSelect = viewModel::setEnergyLevel,
                )
                RatingRow(
                    label = stringResource(id = R.string.checkin_stress),
                    selected = checkIn?.stressLevel,
                    onSelect = viewModel::setStressLevel,
                )
                RatingRow(
                    label = stringResource(id = R.string.checkin_soreness),
                    selected = checkIn?.sorenessLevel,
                    onSelect = viewModel::setSorenessLevel,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(id = R.string.checkin_water, checkIn?.waterMl ?: 0),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    CadenceSingleLineOutlinedButton(
                        text = stringResource(id = R.string.checkin_water_add),
                        onClick = { viewModel.addWaterMl(250) },
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(id = R.string.home_active_unit_label),
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    text = when (uiState.weightUnit) {
                        WeightUnit.KG -> stringResource(id = R.string.settings_unit_kg)
                        WeightUnit.LBS -> stringResource(id = R.string.settings_unit_lbs)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RatingRow(
    label: String,
    selected: Int?,
    onSelect: (Int) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            (1..5).forEach { value ->
                FilterChip(
                    selected = selected == value,
                    onClick = { onSelect(value) },
                    label = { Text(text = value.toString(), maxLines = 1, softWrap = false) },
                )
            }
        }
    }
}
