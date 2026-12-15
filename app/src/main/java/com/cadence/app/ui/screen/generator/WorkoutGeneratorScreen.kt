package com.cadence.app.ui.screen.generator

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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cadence.app.R
import com.cadence.app.core.format.UnitFormatter
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.RoutineGoal
import com.cadence.app.domain.model.GenerationMode

private val DURATION_OPTIONS = listOf(30, 45, 60, 75)
private val FREQUENCY_OPTIONS = listOf(2, 3, 4, 5)
private val FATIGUE_OPTIONS = listOf(1, 2, 3, 4, 5)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutGeneratorScreen(
    onWorkoutStarted: () -> Unit,
    onRoutineSaved: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkoutGeneratorViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                GeneratorEvent.WorkoutStarted -> onWorkoutStarted()
                is GeneratorEvent.RoutineSaved -> onRoutineSaved(event.routineId)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (uiState.isGenerating) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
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
                val modes = GenerationMode.entries
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    modes.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = uiState.mode == mode,
                            onClick = { viewModel.setMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = modes.size,
                            ),
                        ) {
                            Text(
                                text = when (mode) {
                                    GenerationMode.SINGLE_SESSION ->
                                        stringResource(id = R.string.generator_mode_single)
                                    GenerationMode.WEEKLY_PROGRAM ->
                                        stringResource(id = R.string.generator_mode_weekly)
                                },
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(id = R.string.generator_goal_label),
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RoutineGoal.entries.forEach { goal ->
                        FilterChip(
                            selected = uiState.goal == goal,
                            onClick = { viewModel.setGoal(goal) },
                            label = { Text(text = goalLabel(goal)) },
                        )
                    }
                }

                Text(
                    text = stringResource(id = R.string.generator_duration_label),
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    DURATION_OPTIONS.forEach { minutes ->
                        FilterChip(
                            selected = uiState.availableMinutes == minutes,
                            onClick = { viewModel.setDuration(minutes) },
                            label = { Text(text = "$minutes min", maxLines = 1, softWrap = false) },
                        )
                    }
                }

                if (uiState.mode == GenerationMode.WEEKLY_PROGRAM) {
                    Text(
                        text = stringResource(id = R.string.generator_frequency_label),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        FREQUENCY_OPTIONS.forEach { freq ->
                            FilterChip(
                                selected = uiState.sessionsPerWeek == freq,
                                onClick = { viewModel.setFrequency(freq) },
                                label = { Text(text = "$freq j/sem", maxLines = 1, softWrap = false) },
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(id = R.string.generator_fatigue_label),
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FATIGUE_OPTIONS.forEach { level ->
                        FilterChip(
                            selected = uiState.fatigueLevel == level,
                            onClick = { viewModel.setFatigue(level) },
                            label = { Text(text = "$level", maxLines = 1, softWrap = false) },
                        )
                    }
                }

                if (uiState.mode == GenerationMode.SINGLE_SESSION) {
                    Text(
                        text = stringResource(id = R.string.generator_muscles_label),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    val presets = listOf(
                        stringResource(id = R.string.generator_muscle_upper) to setOf(
                            MuscleGroup.CHEST,
                            MuscleGroup.UPPER_BACK,
                            MuscleGroup.LATS,
                            MuscleGroup.FRONT_DELTS,
                            MuscleGroup.SIDE_DELTS,
                            MuscleGroup.BICEPS,
                            MuscleGroup.TRICEPS,
                        ),
                        stringResource(id = R.string.generator_muscle_lower) to setOf(
                            MuscleGroup.QUADS,
                            MuscleGroup.HAMSTRINGS,
                            MuscleGroup.GLUTES,
                            MuscleGroup.CALVES,
                        ),
                        stringResource(id = R.string.generator_muscle_chest) to setOf(MuscleGroup.CHEST),
                        stringResource(id = R.string.generator_muscle_back) to setOf(
                            MuscleGroup.UPPER_BACK,
                            MuscleGroup.LATS,
                            MuscleGroup.LOWER_BACK,
                        ),
                        stringResource(id = R.string.generator_muscle_shoulders) to setOf(
                            MuscleGroup.FRONT_DELTS,
                            MuscleGroup.SIDE_DELTS,
                            MuscleGroup.REAR_DELTS,
                        ),
                        stringResource(id = R.string.generator_muscle_arms) to setOf(
                            MuscleGroup.BICEPS,
                            MuscleGroup.TRICEPS,
                        ),
                        stringResource(id = R.string.generator_muscle_core) to setOf(
                            MuscleGroup.ABS,
                            MuscleGroup.OBLIQUES,
                        ),
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        presets.forEach { (label, muscles) ->
                            val selected = muscles.all { it in uiState.targetMuscles }
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.toggleMusclePreset(muscles) },
                                label = { Text(text = label) },
                            )
                        }
                    }
                }

                Button(
                    onClick = viewModel::generate,
                    enabled = !uiState.isGenerating,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.generator_generate_button))
                }
            }
        }

        uiState.generatedProgram?.let { program ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.generator_decisions_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    program.decisions.forEach { reason ->
                        Text(
                            text = "• ${reason.title} : ${reason.detail}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            program.days.forEach { day ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = day.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(
                                id = R.string.generator_estimated_duration,
                                day.estimatedDurationMinutes,
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        if (day.items.isEmpty()) {
                            Text(
                                text = stringResource(id = R.string.generator_empty_result),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        } else {
                            day.items.forEachIndexed { idx, item ->
                                if (idx > 0) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${idx + 1}. ${item.exercise.name}",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    val repsOrTime = if (item.durationSeconds != null) {
                                        "${item.sets} × ${item.durationSeconds}s"
                                    } else {
                                        "${item.sets} × ${item.repsMin}-${item.repsMax} reps"
                                    }
                                    val weightSuffix = item.suggestedWeightKg?.let {
                                        " · ${UnitFormatter.formatDecimal(it, 1)} kg"
                                    }.orEmpty()
                                    Text(
                                        text = "$repsOrTime$weightSuffix · RIR ${item.targetRir} · Repos ${UnitFormatter.formatDuration(item.restSeconds)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = item.rationale,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = { viewModel.startWorkout(day) },
                                    enabled = !uiState.isGenerating,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = stringResource(
                                            id = R.string.generator_start_workout_button,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (program.days.any { it.items.isNotEmpty() }) {
                OutlinedButton(
                    onClick = viewModel::saveAsRoutine,
                    enabled = !uiState.isGenerating,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.generator_save_routine_button))
                }
            }
        }
    }
}

@Composable
private fun goalLabel(goal: RoutineGoal): String = when (goal) {
    RoutineGoal.STRENGTH -> stringResource(id = R.string.routine_goal_strength)
    RoutineGoal.HYPERTROPHY -> stringResource(id = R.string.routine_goal_hypertrophy)
    RoutineGoal.ENDURANCE -> stringResource(id = R.string.routine_goal_endurance)
    RoutineGoal.MAINTENANCE -> stringResource(id = R.string.routine_goal_maintenance)
    RoutineGoal.LIGHT_REHAB -> stringResource(id = R.string.routine_goal_light_rehab)
}
