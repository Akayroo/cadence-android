package com.cadence.app.ui.screen.routine

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cadence.app.R
import com.cadence.app.core.format.UnitFormatter
import com.cadence.app.ui.components.CadenceStepper
import com.cadence.app.ui.components.ExerciseQuickOverviewDialog
import com.cadence.app.core.model.RoutineGoal
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.RoutineDay
import com.cadence.app.domain.model.RoutineExercise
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
    var editingExercise by remember { mutableStateOf<Pair<String, RoutineExercise>?>(null) }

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
            var nameDraft by remember(routine.id) { mutableStateOf(routine.name) }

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
                                    text = "Séances par semaine",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                CadenceStepper(
                                    valueText = "${routine.weeklyFrequency}",
                                    onDecrement = {
                                        viewModel.updateRoutineMeta(
                                            nameDraft,
                                            routine.goal,
                                            (routine.weeklyFrequency - 1).coerceAtLeast(1),
                                            routine.estimatedDurationMinutes,
                                        )
                                    },
                                    onIncrement = {
                                        viewModel.updateRoutineMeta(
                                            nameDraft,
                                            routine.goal,
                                            (routine.weeklyFrequency + 1).coerceAtMost(7),
                                            routine.estimatedDurationMinutes,
                                        )
                                    },
                                )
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
                        onEditExercise = { routineEx -> editingExercise = day.id to routineEx },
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
        var previewExercise by remember { mutableStateOf<Exercise?>(null) }
        val equipmentById = remember(uiState.equipmentList) {
            uiState.equipmentList.associateBy { it.id }
        }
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
                            @OptIn(ExperimentalFoundationApi::class)
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = {
                                            pickerDayId = null
                                            viewModel.addExerciseToDay(dayId, exercise.id)
                                        },
                                        onLongClick = { previewExercise = exercise },
                                    ),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = exercise.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = stringResource(id = exercise.primaryMuscle.labelRes()),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { previewExercise = exercise }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Info,
                                            contentDescription = "Aperçu",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        previewExercise?.let { exercise ->
            ExerciseQuickOverviewDialog(
                exercise = exercise,
                equipmentById = equipmentById,
                onDismiss = { previewExercise = null },
                onSelect = {
                    previewExercise = null
                    pickerDayId = null
                    viewModel.addExerciseToDay(dayId, exercise.id)
                },
            )
        }
    }

    editingExercise?.let { (dayId, routineEx) ->
        val exerciseName = uiState.exercisesById[routineEx.exerciseId]?.name ?: routineEx.exerciseId
        EditRoutineExerciseDialog(
            exerciseName = exerciseName,
            routineEx = routineEx,
            onDismiss = { editingExercise = null },
            onMoveUp = {
                viewModel.moveExerciseInDay(dayId, routineEx.id, -1)
                editingExercise = null
            },
            onMoveDown = {
                viewModel.moveExerciseInDay(dayId, routineEx.id, 1)
                editingExercise = null
            },
            onSave = { sets, minReps, maxReps, weightKg, restSec, notes ->
                viewModel.updateExerciseTargets(
                    dayId = dayId,
                    routineExerciseId = routineEx.id,
                    targetSets = sets,
                    repsMin = minReps,
                    repsMax = maxReps,
                    weightKg = weightKg,
                    restSeconds = restSec,
                    notes = notes,
                )
                editingExercise = null
            },
        )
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
    onEditExercise: (RoutineExercise) -> Unit,
    onAdjustSets: (String, Int) -> Unit,
    onRemoveExercise: (String) -> Unit,
) {
    var nameDraft by remember(day.id) { mutableStateOf(day.name) }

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
                    onRenameDay(it)
                },
                label = { Text(text = stringResource(id = R.string.routine_day_name_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Button(
                    onClick = onStartDay,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
                    Text(
                        text = stringResource(id = R.string.routine_day_start),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 6.dp),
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

            day.exercises.sortedBy { it.orderIndex }.forEach { routineEx ->
                val exercise = exercisesById[routineEx.exerciseId]
                val repsLabel = when {
                    routineEx.targetRepsMin != null && routineEx.targetRepsMax != null ->
                        if (routineEx.targetRepsMin == routineEx.targetRepsMax) {
                            "${routineEx.targetRepsMin} reps"
                        } else {
                            "${routineEx.targetRepsMin}–${routineEx.targetRepsMax} reps"
                        }
                    routineEx.targetRepsMin != null -> "${routineEx.targetRepsMin}+ reps"
                    else -> null
                }
                val subtitleParts = buildList {
                    add(stringResource(id = R.string.routine_exercise_sets_label, routineEx.targetSets))
                    if (repsLabel != null) add(repsLabel)
                    if (routineEx.targetWeightKg != null) add("${UnitFormatter.formatDecimal(routineEx.targetWeightKg, 1)} kg")
                    add("Repos ${UnitFormatter.formatDuration(routineEx.restSeconds)}")
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEditExercise(routineEx) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = exercise?.name ?: routineEx.exerciseId,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = subtitleParts.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditRoutineExerciseDialog(
    exerciseName: String,
    routineEx: RoutineExercise,
    onDismiss: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onSave: (Int, Int?, Int?, Double?, Int, String) -> Unit,
) {
    var sets by remember { mutableStateOf(routineEx.targetSets) }
    var repsMinText by remember { mutableStateOf(routineEx.targetRepsMin?.toString().orEmpty()) }
    var repsMaxText by remember { mutableStateOf(routineEx.targetRepsMax?.toString().orEmpty()) }
    var weightText by remember { mutableStateOf(routineEx.targetWeightKg?.let { UnitFormatter.formatDecimal(it, 1) }.orEmpty()) }
    var restSeconds by remember { mutableStateOf(routineEx.restSeconds) }
    var notes by remember { mutableStateOf(routineEx.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = exerciseName,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = "Séries cibles", style = MaterialTheme.typography.bodyMedium)
                    CadenceStepper(
                        valueText = "$sets",
                        onDecrement = { sets = (sets - 1).coerceAtLeast(1) },
                        onIncrement = { sets = (sets + 1).coerceAtMost(20) },
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = repsMinText,
                        onValueChange = { repsMinText = it },
                        label = { Text(text = "Reps min", maxLines = 1) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = repsMaxText,
                        onValueChange = { repsMaxText = it },
                        label = { Text(text = "Reps max", maxLines = 1) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text(text = "Charge cible (kg, optionnel)", maxLines = 1) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "Temps de repos : ${UnitFormatter.formatDuration(restSeconds)}",
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(60, 90, 120, 180).forEach { sec ->
                        FilterChip(
                            selected = restSeconds == sec,
                            onClick = { restSeconds = sec },
                            label = { Text(text = UnitFormatter.formatDuration(sec)) },
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(text = "Notes", maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(onClick = onMoveUp, modifier = Modifier.weight(1f)) {
                        Text(text = "Monter", maxLines = 1)
                    }
                    OutlinedButton(onClick = onMoveDown, modifier = Modifier.weight(1f)) {
                        Text(text = "Descendre", maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val minR = repsMinText.trim().toIntOrNull()
                    val maxR = repsMaxText.trim().toIntOrNull()
                    val w = weightText.replace(',', '.').trim().toDoubleOrNull()
                    onSave(sets, minR, maxR, w, restSeconds, notes)
                },
            ) {
                Text(text = stringResource(id = R.string.exercise_edit_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.action_cancel))
            }
        },
    )
}
