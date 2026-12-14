package com.cadence.app.ui.screen.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cadence.app.R
import com.cadence.app.data.serialization.BackupImportMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun BackupScreen(
    modifier: Modifier = Modifier,
    viewModel: BackupViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) viewModel.exportJsonToUri(uri)
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.inspectImportUri(uri)
    }

    val pickSafFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) viewModel.onSafFolderSelected(uri)
    }

    val exportSetsCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) viewModel.exportWorkoutSetsCsvToUri(uri)
    }

    val exportMetricsCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) viewModel.exportBodyMetricsCsvToUri(uri)
    }

    val exportFoodsCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) viewModel.exportFoodsCsvToUri(uri)
    }

    val exportNutritionDailyCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) viewModel.exportNutritionDailyCsvToUri(uri)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (uiState.isBusy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        uiState.statusMessage?.let { msg ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = viewModel::clearStatusMessage) {
                        Text(text = stringResource(id = R.string.action_close))
                    }
                }
            }
        }

        BackupCard(title = stringResource(id = R.string.backup_summary_title)) {
            Text(
                text = stringResource(
                    id = R.string.backup_summary_counts,
                    uiState.stats.workoutSessionCount,
                    uiState.stats.routineCount,
                    uiState.stats.exerciseCount,
                    uiState.stats.bodyMetricCount,
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            val lastBackupText = uiState.preferences.lastBackupAtMillis?.let { millis ->
                val formatted = BACKUP_DATE_FORMAT.format(
                    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()),
                )
                stringResource(id = R.string.settings_backup_last_date, formatted)
            } ?: stringResource(id = R.string.settings_backup_never)
            Text(
                text = lastBackupText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        BackupCard(title = stringResource(id = R.string.backup_json_title)) {
            Text(
                text = stringResource(id = R.string.backup_json_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        exportJsonLauncher.launch("cadence_backup_${LocalDate.now()}.json")
                    },
                    enabled = !uiState.isBusy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.backup_export_json_button))
                }
                OutlinedButton(
                    onClick = {
                        importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    enabled = !uiState.isBusy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.backup_import_json_button))
                }
            }
        }

        BackupCard(title = stringResource(id = R.string.backup_saf_folder_title)) {
            val hasFolder = uiState.preferences.autoBackupFolderUri != null
            Text(
                text = if (hasFolder) {
                    stringResource(id = R.string.backup_saf_folder_configured)
                } else {
                    stringResource(id = R.string.backup_saf_folder_none)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (hasFolder) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { pickSafFolderLauncher.launch(null) },
                    enabled = !uiState.isBusy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.backup_saf_pick_folder_button))
                }
                Button(
                    onClick = viewModel::quickBackupToFolder,
                    enabled = hasFolder && !uiState.isBusy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.backup_quick_save_button))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.backup_auto_after_workout_title),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = stringResource(id = R.string.backup_auto_after_workout_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = uiState.preferences.autoBackupAfterWorkout,
                    enabled = hasFolder,
                    onCheckedChange = viewModel::setAutoBackupAfterWorkout,
                )
            }
        }

        BackupCard(title = stringResource(id = R.string.backup_csv_title)) {
            Text(
                text = stringResource(id = R.string.backup_csv_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = { exportSetsCsvLauncher.launch("workout_sets.csv") },
                enabled = !uiState.isBusy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(id = R.string.backup_csv_sets_button))
            }
            OutlinedButton(
                onClick = { exportMetricsCsvLauncher.launch("body_metrics.csv") },
                enabled = !uiState.isBusy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(id = R.string.backup_csv_metrics_button))
            }
            OutlinedButton(
                onClick = { exportFoodsCsvLauncher.launch("foods.csv") },
                enabled = !uiState.isBusy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(id = R.string.backup_csv_foods_button))
            }
            OutlinedButton(
                onClick = { exportNutritionDailyCsvLauncher.launch("nutrition_daily.csv") },
                enabled = !uiState.isBusy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(id = R.string.backup_csv_nutrition_daily_button))
            }
        }
    }

    uiState.pendingImport?.let { pending ->
        val s = pending.summary
        AlertDialog(
            onDismissRequest = viewModel::dismissImportPreview,
            title = { Text(text = stringResource(id = R.string.backup_preview_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(
                            id = R.string.backup_preview_meta,
                            s.exportSchemaVersion,
                            s.exportedAt.take(16).replace('T', ' '),
                            s.appVersion.ifBlank { "?" },
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(
                            id = R.string.backup_preview_counts,
                            s.workoutSessionCount,
                            s.setCount,
                            s.routineCount,
                            s.exerciseCount,
                            s.equipmentCount,
                            s.bodyMetricCount,
                            s.personalRecordCount,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = stringResource(id = R.string.backup_preview_warning_replace),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.confirmImport(BackupImportMode.MERGE_BY_UUID) }) {
                    Text(text = stringResource(id = R.string.backup_import_merge_button))
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = viewModel::dismissImportPreview) {
                        Text(text = stringResource(id = R.string.action_cancel))
                    }
                    OutlinedButton(onClick = { viewModel.confirmImport(BackupImportMode.REPLACE_ALL) }) {
                        Text(text = stringResource(id = R.string.backup_import_replace_button))
                    }
                }
            },
        )
    }
}

@Composable
private fun BackupCard(
    title: String,
    content: @Composable () -> Unit,
) {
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
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}

private val BACKUP_DATE_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
