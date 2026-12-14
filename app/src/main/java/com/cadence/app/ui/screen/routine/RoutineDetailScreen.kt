package com.cadence.app.ui.screen.routine

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cadence.app.R
import com.cadence.app.core.format.UnitFormatter
import com.cadence.app.ui.components.CadenceStepper
import com.cadence.app.core.model.RoutineGoal
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.RoutineDay
import com.cadence.app.ui.model.labelRes

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun RoutineDetailScreen(
    onWorkoutStarted: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RoutineDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var pickerDayId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.startWorkoutEvent.collect { onWorkoutStarted() }
    }

    when {
        uiState.isLoading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        uiState.routine == null -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = stringResource(id = R.string.routine_empty_title))
            }
        }

        else -> {
            val routine = uiState.routine!!
            var nameDraft by remember(routine.id, routine.name) { mutableStateOf(routine.name) }

            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = nameDraft,
                                onValueChange = {
                                    nameDraft = it
                                    viewModel.updateRoutineMeta(
                                        name = it,
                                        goal = routine.goal,
                                        weeklyFrequency = routine.weeklyFrequency,
                                        estimatedDurationMinutes = routine.estimatedDurationMinutes,
                                    )
                                },
                                label = { Text(text = stringResource(id = R.string.routine_name_label)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Text(
                                text = stringResource(id = R.string.routine_goal_label),
                                style = MaterialTheme.typography.labelLarge,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                RoutineGoal.entries.forEach { goal ->
                                    FilterChip(
                                        selected = routine.goal == goal,
                                        onClick = {
                                            viewModel.updateRoutineMeta(
                                                name = nameDraft,
                                                goal = goal,
                                                weeklyFrequency = routine.weeklyFrequency,
                                                estimatedDurationMinutes = routine.estimatedDurationMinutes,
                                            )
                                        },
                                        label = { Text(text = stringResource(id = goal.labelRes())) },
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(
                                        id = R.string.routine_frequency_label,
                                        routine.weeklyFrequency,
                                    ),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.updateRoutineMeta(
                                                nameDraft,
                                                routine.goal,
                                                routine.weeklyFrequency - 1,
                                                routine.estimatedDurationMinutes,
                                            )
                                        },
                                    ) { Text("−") }
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.updateRoutineMeta(
                                                nameDraft,
                                                routine.goal,
                                                routine.weeklyFrequency + 1,
                                                routine.estimatedDurationMinutes,
                                            )
                                        },
                                    ) { Text("+") }
                                }
                            }
                        }
                    }
                }

                items(routine.days, key = { it.id }) { day ->
                    RoutineDayCard(
                        day = day,
                        exercisesById = uiState.exercisesById,
                        onStartDay = { viewModel.startWorkoutFromDay(day) },
                        onRenameDay = { newName -> viewModel.renameDay(day.id, newName) },
                        onRemoveDay = { viewModel.removeDay(day.id) },
                        onAddExercise = { pickerDayId = day.id },
                        onAdjustSets = { exId, delta -> viewModel.adjustExerciseSets(day.id, exId, delta) },
                        onRemoveExercise = { exId -> viewModel.removeExerciseFromDay(day.id, exId) },
                    )
                }

                item {
                    val nextDayNum = routine.days.size + 1
                    val nextDayDefaultName = stringResource(id = R.string.routine_default_day_name, nextDayNum)
                    OutlinedButton(
                        onClick = { viewModel.addDay(nextDayDefaultName) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(id = R.string.routine_add_day))
                    }
                }
            }
        }
    }

    pickerDayId?.let { dayId ->
        var query by remember { mutableStateOf("") }
        val filtered = remember(query, uiState.allActiveExercises) {
            viewModel.filterPickerExercises(query)
        }
        Dialog(
            onDismissRequest = { pickerDayId = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(0.95f),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(id = R.string.workout_picker_title),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        IconButton(onClick = { pickerDayId = null }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(id = R.string.action_close),
                            )
                        }
                    }
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(text = stringResource(id = R.string.exercise_search_placeholder)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(filtered, key = { it.id }) { exercise ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        pickerDayId = null
                                        viewModel.addExerciseToDay(dayId, exercise.id)
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                ),
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(text = exercise.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = stringResource(id = exercise.primaryMuscle.labelRes()),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoutineDayCard(
    day: RoutineDay,
    exercisesById: Map<String, Exercise>,
    onStartDay: () -> Unit,
    onRenameDay: (String) -> Unit,
    onRemoveDay: () -> Unit,
    onAddExercise: () -> Unit,
    onAdjustSets: (String, Int) -> Unit,
    onRemoveExercise: (String) -> Unit,
) {
    var nameDraft by remember(day.id, day.name) { mutableStateOf(day.name) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = {
                        nameDraft = it
                        onRenameDay(it)
                    },
                    label = { Text(text = stringResource(id = R.string.routine_day_name_label)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = onStartDay,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
                    Text(
                        text = stringResource(id = R.string.routine_day_start),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
                IconButton(onClick = onRemoveDay) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = stringResource(id = R.string.action_delete),
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            day.exercises.forEach { routineEx ->
                val exercise = exercisesById[routineEx.exerciseId]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = exercise?.name ?: routineEx.exerciseId,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = stringResource(id = R.string.routine_exercise_sets_label, routineEx.targetSets) +
                                " • " + stringResource(
                                    id = R.string.routine_exercise_rest_label,
                                    UnitFormatter.formatDuration(routineEx.restSeconds),
                                ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    CadenceStepper(
                        valueText = "${routineEx.targetSets}",
                        onDecrement = { onAdjustSets(routineEx.id, -1) },
                        onIncrement = { onAdjustSets(routineEx.id, 1) },
                    )
                    IconButton(onClick = { onRemoveExercise(routineEx.id) }) {
                        Icon(imageVector = Icons.Filled.DeleteOutline, contentDescription = null)
                    }
                }
            }

            OutlinedButton(
                onClick = onAddExercise,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(id = R.string.routine_day_add_exercise))
            }
        }
    }
}
