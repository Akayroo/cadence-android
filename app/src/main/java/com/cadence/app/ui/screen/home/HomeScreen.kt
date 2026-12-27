package com.cadence.app.ui.screen.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cadence.app.R
import com.cadence.app.core.format.UnitFormatter
import com.cadence.app.core.model.WeightUnit
import com.cadence.app.ui.components.CadenceBadgePill
import com.cadence.app.ui.components.CadenceCard
import com.cadence.app.ui.components.CadenceHeroCard
import com.cadence.app.ui.components.CadenceIconBadge
import com.cadence.app.ui.components.CadencePrimaryCtaButton
import com.cadence.app.ui.components.CadenceProgressBar
import com.cadence.app.ui.components.CadenceRingGauge
import com.cadence.app.ui.components.CadenceSectionHeader
import com.cadence.app.ui.components.CadenceSegmentedMeter
import com.cadence.app.ui.components.CadenceSingleLineOutlinedButton
import com.cadence.app.ui.components.CadenceStatTile
import com.cadence.app.ui.components.CadenceStepper
import com.cadence.app.ui.theme.CadenceCoral
import com.cadence.app.ui.theme.CadenceMonoSmall
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private const val DEFAULT_WEEKLY_TARGET = 4
private const val DAILY_WATER_TARGET_ML = 2500

@Composable
fun HomeScreen(
    onStartFreeWorkout: () -> Unit,
    onOpenNutrition: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val checkIn = uiState.todayCheckIn

    val formattedDate = remember {
        LocalDate.now()
            .format(DateTimeFormatter.ofPattern("EEEE d MMM", Locale.FRENCH))
            .uppercase(Locale.FRENCH)
    }

    LaunchedEffect(Unit) {
        viewModel.launchWorkoutEvent.collect {
            onStartFreeWorkout()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Editorial header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = formattedDate,
                    style = CadenceMonoSmall.copy(letterSpacing = 1.0.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(id = R.string.home_headline),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            CadenceBadgePill(
                text = when (uiState.weightUnit) {
                    WeightUnit.KG -> "KG"
                    WeightUnit.LBS -> "LBS"
                },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
            )
        }

        // Hero Cockpit Card: Weekly ring + next workout CTA
        CadenceHeroCard(accentColor = MaterialTheme.colorScheme.primary) {
            val target = uiState.activeRoutine?.weeklyFrequency?.takeIf { it > 0 } ?: DEFAULT_WEEKLY_TARGET
            val hasExplicitTarget = uiState.activeRoutine?.weeklyFrequency?.let { it > 0 } == true
            val weeklyProgress = (uiState.completedSessionsThisWeek.toFloat() / target).coerceIn(0f, 1f)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                CadenceRingGauge(
                    progress = weeklyProgress,
                    valueText = "${uiState.completedSessionsThisWeek}/$target",
                    subtitle = "semaine",
                    size = 96.dp,
                    accentColor = MaterialTheme.colorScheme.primary,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (hasExplicitTarget) "OBJECTIF HEBDO" else "ACTIVITÉ HEBDO",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.0.sp),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                    Text(
                        text = if (uiState.completedSessionsThisWeek <= 1) {
                            "${uiState.completedSessionsThisWeek} séance terminée"
                        } else {
                            "${uiState.completedSessionsThisWeek} séances terminées"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val statusText = when {
                        uiState.activeRoutine != null -> "Routine : ${uiState.activeRoutine!!.name}"
                        uiState.completedSessionsThisWeek >= target -> "Objectif atteint cette semaine"
                        else -> "Objectif suggéré : $target séances"
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (uiState.activeRoutine != null && uiState.suggestedDay != null) {
                val suggestedDay = uiState.suggestedDay!!
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(id = R.string.home_suggested_title).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.0.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = suggestedDay.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        CadenceBadgePill(
                            text = "${suggestedDay.exercises.size} exos",
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                    CadencePrimaryCtaButton(
                        text = stringResource(id = R.string.home_suggested_launch, suggestedDay.name),
                        icon = Icons.Filled.PlayArrow,
                        onClick = viewModel::startSuggestedRoutineDay,
                    )
                    CadenceSingleLineOutlinedButton(
                        text = stringResource(id = R.string.training_start_free_workout),
                        onClick = onStartFreeWorkout,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                CadencePrimaryCtaButton(
                    text = stringResource(id = R.string.training_start_free_workout),
                    icon = Icons.Filled.PlayArrow,
                    onClick = onStartFreeWorkout,
                )
            }
        }

        // Daily Check-in Card (Biometrics & Recovery)
        CadenceCard(contentSpacing = 14.dp) {
            CadenceSectionHeader(
                title = "Biométrie & récupération",
                dotColor = MaterialTheme.colorScheme.secondary,
            )

            // Sleep stepper row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    CadenceIconBadge(
                        icon = Icons.Outlined.Bedtime,
                        tint = MaterialTheme.colorScheme.secondary,
                        size = 38.dp,
                    )
                    Column {
                        Text(
                            text = stringResource(id = R.string.checkin_sleep_hours),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Cible : 8,0 h",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                CadenceStepper(
                    valueText = UnitFormatter.formatDecimal(checkIn?.sleepHours ?: 7.5, 1) + " h",
                    onDecrement = { viewModel.adjustSleepHours(-0.5) },
                    onIncrement = { viewModel.adjustSleepHours(0.5) },
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            CadenceSegmentedMeter(
                label = stringResource(id = R.string.checkin_energy),
                selected = checkIn?.energyLevel,
                onSelect = viewModel::setEnergyLevel,
                accentColor = MaterialTheme.colorScheme.primary,
            )
            CadenceSegmentedMeter(
                label = stringResource(id = R.string.checkin_stress),
                selected = checkIn?.stressLevel,
                onSelect = viewModel::setStressLevel,
                accentColor = MaterialTheme.colorScheme.tertiary,
            )
            CadenceSegmentedMeter(
                label = stringResource(id = R.string.checkin_soreness),
                selected = checkIn?.sorenessLevel,
                onSelect = viewModel::setSorenessLevel,
                accentColor = CadenceCoral,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // Hydration progress row
            val waterMl = checkIn?.waterMl ?: 0
            val waterProgress = (waterMl.toFloat() / DAILY_WATER_TARGET_ML).coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WaterDrop,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                        Column {
                            Text(
                                text = "Hydratation",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "$waterMl / $DAILY_WATER_TARGET_ML ml",
                                style = CadenceMonoSmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                    CadenceSingleLineOutlinedButton(
                        text = stringResource(id = R.string.checkin_water_add),
                        onClick = { viewModel.addWaterMl(250) },
                    )
                }
                CadenceProgressBar(
                    progress = waterProgress,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }

        // Optional Nutrition Summary Card
        if (uiState.showNutritionModule) {
            uiState.todayNutrition?.let { nutrition ->
                CadenceCard(contentSpacing = 12.dp) {
                    CadenceSectionHeader(
                        title = stringResource(id = R.string.home_nutrition_title),
                        dotColor = MaterialTheme.colorScheme.tertiary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val kcalValue = nutrition.remainingKcal?.let { "${it.roundToInt()}" }
                            ?: "${nutrition.consumed.kcal.roundToInt()}"
                        val kcalSub = nutrition.activeGoal?.let {
                            "${nutrition.consumed.kcal.roundToInt()} / ${it.targetKcal} kcal"
                        } ?: "kcal consommées"
                        CadenceStatTile(
                            label = if (nutrition.remainingKcal != null) "Calories rest." else "Calories",
                            value = kcalValue,
                            subtitle = kcalSub,
                            modifier = Modifier.weight(1f),
                        )
                        val protValue = nutrition.remainingProteinG?.let { "${it.roundToInt()} g" }
                            ?: "${nutrition.consumed.proteinG.roundToInt()} g"
                        val protSub = nutrition.activeGoal?.let {
                            "${nutrition.consumed.proteinG.roundToInt()} / ${it.targetProteinG} g"
                        } ?: "protéines"
                        CadenceStatTile(
                            label = if (nutrition.remainingProteinG != null) "Protéines rest." else stringResource(id = R.string.nutrition_protein_label),
                            value = protValue,
                            subtitle = protSub,
                            valueColor = MaterialTheme.colorScheme.secondary,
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
                                color = MaterialTheme.colorScheme.primary,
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
    }
}
