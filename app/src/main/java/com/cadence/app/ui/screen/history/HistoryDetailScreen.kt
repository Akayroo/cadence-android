package com.cadence.app.ui.screen.history

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cadence.app.R
import com.cadence.app.core.format.UnitFormatter
import com.cadence.app.core.model.PulleyRatio
import com.cadence.app.core.model.WeightUnit
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.SetLog
import com.cadence.app.ui.components.CadenceBadgePill
import com.cadence.app.ui.components.CadenceCard
import com.cadence.app.ui.components.CadencePrimaryCtaButton
import com.cadence.app.ui.components.CadenceSectionHeader
import com.cadence.app.ui.components.CadenceSingleLineOutlinedButton
import com.cadence.app.ui.components.CadenceStatTile
import com.cadence.app.ui.components.MuscleBreakdownSection
import com.cadence.app.ui.model.labelRes
import com.cadence.app.ui.theme.CadenceMonoSmall

@Composable
fun HistoryDetailScreen(
    onDeleted: () -> Unit,
    onRepeatStarted: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: HistoryDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.deletedEvent.collect { onDeleted() }
    }
    LaunchedEffect(Unit) {
        viewModel.repeatStartedEvent.collect { onRepeatStarted() }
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CadenceBadgePill(
                        text = stringResource(id = session.sessionType.labelRes()),
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = session.date.toString() + (session.sessionRpe?.let {
                            " • RPE ${UnitFormatter.formatDecimal(it, 1)}"
                        } ?: ""),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CadenceStatTile(
                        label = "Durée",
                        value = "${uiState.durationMinutes} min",
                        modifier = Modifier.weight(1f),
                    )
                    CadenceStatTile(
                        label = "Tonnage",
                        value = UnitFormatter.formatWeight(uiState.totalTonnageKg, uiState.weightUnit),
                        modifier = Modifier.weight(1f),
                    )
                    CadenceStatTile(
                        label = "Dépense est.",
                        value = "~${uiState.estimatedKcal} kcal",
                        modifier = Modifier.weight(1f),
                    )
                }

                if (uiState.muscleVolume.isNotEmpty()) {
                    CadenceCard(contentSpacing = 12.dp) {
                        CadenceSectionHeader(
                            title = "Répartition musculaire",
                            dotColor = MaterialTheme.colorScheme.primary,
                        )
                        MuscleBreakdownSection(
                            muscleVolumes = uiState.muscleVolume,
                            figureHeight = 260.dp,
                        )
                    }
                }

                CadencePrimaryCtaButton(
                    text = "Refaire cette séance",
                    icon = Icons.Filled.Replay,
                    onClick = viewModel::repeatSession,
                )
                CadenceSingleLineOutlinedButton(
                    text = "Partager le résumé",
                    onClick = {
                        val summary = buildSessionShareText(uiState)
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Cadence — ${session.name}")
                            putExtra(Intent.EXTRA_TEXT, summary)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Partager la séance"))
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                CadenceSectionHeader(
                    title = "Détail des exercices",
                    dotColor = MaterialTheme.colorScheme.secondary,
                )

                session.exerciseLogs.forEach { log ->
                    val exercise = uiState.exercisesById[log.exerciseId]
                    CadenceCard(contentSpacing = 6.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = exercise?.name ?: log.exerciseId,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (log.isSkipped) {
                                CadenceBadgePill(
                                    text = stringResource(id = R.string.workout_badge_skipped),
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                        }
                        val metaParts = buildList {
                            if (log.gripVariant.isNotBlank()) add(log.gripVariant)
                            when (log.pulleyRatio) {
                                PulleyRatio.SINGLE_1_TO_1 -> add("Poulie 1:1")
                                PulleyRatio.DOUBLE_2_TO_1 -> add("Poulie 2:1")
                                null -> Unit
                            }
                            log.weightEntryModeOverride?.let { mode ->
                                add(stringResource(id = mode.labelRes()))
                            }
                        }
                        if (metaParts.isNotEmpty()) {
                            Text(
                                text = metaParts.joinToString(" • "),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                        log.sets.filter { it.isCompleted }.forEach { setLog ->
                            Text(
                                text = formatHistorySetLine(setLog, exercise, uiState.weightUnit),
                                style = CadenceMonoSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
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
                        Text(
                            text = stringResource(id = R.string.exercise_edit_save),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    OutlinedButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = stringResource(id = R.string.action_delete),
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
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
    val hasSplit = setLog.repsRight != null || setLog.rirRight != null
    if (hasSplit) {
        val leftReps = setLog.reps?.let(UnitFormatter::formatReps) ?: "—"
        val rightReps = setLog.repsRight?.let(UnitFormatter::formatReps) ?: leftReps
        val leftRir = setLog.rir?.let { " (RIR $it)" }.orEmpty()
        val rightRir = setLog.rirRight?.let { " (RIR $it)" }.orEmpty()
        parts += "G: $leftReps$leftRir / D: $rightReps$rightRir"
    } else {
        if (setLog.reps != null) parts += "${UnitFormatter.formatReps(setLog.reps)} reps"
    }
    if (setLog.distanceMeters != null) parts += UnitFormatter.formatDistance(setLog.distanceMeters)
    if (setLog.durationSeconds != null) parts += UnitFormatter.formatDuration(setLog.durationSeconds)
    if (setLog.inclinePercent != null) parts += "Incl. ${UnitFormatter.formatDecimal(setLog.inclinePercent, 1)}%"
    if (setLog.avgSpeedKmh != null) parts += "${UnitFormatter.formatDecimal(setLog.avgSpeedKmh, 1)} km/h"
    if (setLog.machineCalories != null) parts += "${setLog.machineCalories} kcal"
    if (setLog.avgHeartRate != null) parts += "${setLog.avgHeartRate} bpm"
    if (exercise?.paceUnit != null && setLog.distanceMeters != null && setLog.durationSeconds != null) {
        UnitFormatter.formatPace(setLog.distanceMeters, setLog.durationSeconds, exercise.paceUnit)
            ?.let { parts += it }
    }
    if (!hasSplit && setLog.rir != null) parts += "RIR ${setLog.rir}"
    return parts.joinToString(" • ")
}

private fun buildSessionShareText(uiState: HistoryDetailUiState): String {
    val session = uiState.session ?: return ""
    val sb = StringBuilder()
    sb.appendLine("${session.name} — ${session.date}")
    sb.append("Durée : ${uiState.durationMinutes} min | ")
    sb.append("Tonnage : ${UnitFormatter.formatWeight(uiState.totalTonnageKg, uiState.weightUnit)} | ")
    sb.appendLine("Dépense est. : ~${uiState.estimatedKcal} kcal")
    sb.appendLine()
    session.exerciseLogs.filter { !it.isSkipped }.forEach { log ->
        val ex = uiState.exercisesById[log.exerciseId]
        sb.appendLine("• ${ex?.name ?: log.exerciseId}")
        log.sets.filter { it.isCompleted }.forEach { set ->
            sb.appendLine("   - ${formatHistorySetLine(set, ex, uiState.weightUnit)}")
        }
    }
    return sb.toString().trim()
}
