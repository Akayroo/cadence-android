package com.cadence.app.ui.screen.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cadence.app.R
import com.cadence.app.core.format.UnitFormatter
import com.cadence.app.core.model.WeightUnit
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.SetLog

@Composable
fun HistoryDetailScreen(
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HistoryDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.deletedEvent.collect { onDeleted() }
    }

    when {
        uiState.isLoading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        uiState.session == null -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = stringResource(id = R.string.history_empty_title))
            }
        }

        else -> {
            val session = uiState.session!!
            var notesDraft by remember(session.id, session.notes) { mutableStateOf(session.notes) }

            Column(
                modifier = modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(text = session.name, style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = session.date.toString() + (session.sessionRpe?.let {
                        " • RPE ${UnitFormatter.formatDecimal(it, 1)}"
                    } ?: ""),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                session.exerciseLogs.forEach { log ->
                    val exercise = uiState.exercisesById[log.exerciseId]
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = exercise?.name ?: log.exerciseId,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                if (log.isSkipped) {
                                    Text(
                                        text = stringResource(id = R.string.workout_badge_skipped),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.tertiary,
                                    )
                                }
                            }
                            log.sets.filter { it.isCompleted }.forEach { setLog ->
                                Text(
                                    text = formatHistorySetLine(setLog, exercise, uiState.weightUnit),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notesDraft,
                    onValueChange = { notesDraft = it },
                    label = { Text(text = stringResource(id = R.string.workout_finish_notes_label)) },
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { viewModel.updateNotes(notesDraft) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = stringResource(id = R.string.exercise_edit_save))
                    }
                    OutlinedButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = stringResource(id = R.string.action_delete),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            if (showDeleteDialog) {
                AlertDialog(
                    onDismissRequest = { showDeleteDialog = false },
                    title = { Text(text = stringResource(id = R.string.history_delete_confirm_title)) },
                    text = { Text(text = stringResource(id = R.string.history_delete_confirm_body)) },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                showDeleteDialog = false
                                viewModel.deleteSession()
                            },
                        ) {
                            Text(
                                text = stringResource(id = R.string.action_delete),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteDialog = false }) {
                            Text(text = stringResource(id = R.string.action_cancel))
                        }
                    },
                )
            }
        }
    }
}

private fun formatHistorySetLine(
    setLog: SetLog,
    exercise: Exercise?,
    weightUnit: WeightUnit,
): String {
    val parts = mutableListOf("#${setLog.setNumber}")
    if (setLog.weightKg != null) parts += UnitFormatter.formatWeight(setLog.weightKg, weightUnit)
    if (setLog.reps != null) parts += "${setLog.reps} reps"
    if (setLog.distanceMeters != null) parts += UnitFormatter.formatDistance(setLog.distanceMeters)
    if (setLog.durationSeconds != null) parts += UnitFormatter.formatDuration(setLog.durationSeconds)
    if (exercise?.paceUnit != null && setLog.distanceMeters != null && setLog.durationSeconds != null) {
        UnitFormatter.formatPace(setLog.distanceMeters, setLog.durationSeconds, exercise.paceUnit)
            ?.let { parts += it }
    }
    if (setLog.rir != null) parts += "RIR ${setLog.rir}"
    return parts.joinToString(" • ")
}
