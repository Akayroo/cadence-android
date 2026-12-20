package com.cadence.app.ui.screen.garmin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cadence.app.R
import com.cadence.app.data.garmin.HealthConnectAvailability

@Composable
fun GarminSyncScreen(
    pendingSharedUri: Uri? = null,
    onConsumePendingUri: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: GarminSyncViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importFileFromUri(uri)
        }
    }

    val healthConnectPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract(),
    ) {
        viewModel.refreshHealthConnectStatus()
    }

    LaunchedEffect(pendingSharedUri) {
        if (pendingSharedUri != null) {
            viewModel.importFileFromUri(pendingSharedUri)
            onConsumePendingUri()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            val msg = when (event) {
                is GarminSyncEvent.ActivityImported ->
                    context.getString(R.string.garmin_import_success, event.title)

                GarminSyncEvent.DuplicateSkipped ->
                    context.getString(R.string.garmin_import_duplicate)

                is GarminSyncEvent.ImportError ->
                    context.getString(R.string.garmin_import_error, event.reason)

                is GarminSyncEvent.HealthConnectSynced -> {
                    val s = event.summary
                    context.getString(
                        R.string.garmin_sync_summary,
                        s.importedActivities,
                        s.skippedDuplicates,
                        s.updatedCheckIns,
                        s.importedWeights,
                    )
                }
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (uiState.isSyncing) {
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
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.garmin_file_section_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(id = R.string.garmin_file_section_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = { filePickerLauncher.launch(arrayOf("*/*")) },
                        enabled = !uiState.isSyncing,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(id = R.string.garmin_file_pick_button))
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
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.garmin_hc_section_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(id = R.string.garmin_hc_section_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    val statusText = when (uiState.healthConnectAvailability) {
                        HealthConnectAvailability.AVAILABLE -> {
                            if (uiState.hasHealthConnectPermissions) {
                                stringResource(id = R.string.garmin_hc_status_granted)
                            } else {
                                stringResource(id = R.string.garmin_hc_status_missing_perm)
                            }
                        }

                        HealthConnectAvailability.NOT_INSTALLED ->
                            stringResource(id = R.string.garmin_hc_status_not_installed)

                        HealthConnectAvailability.NOT_SUPPORTED ->
                            stringResource(id = R.string.garmin_hc_status_unsupported)
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelLarge,
                    )

                    if (uiState.healthConnectAvailability == HealthConnectAvailability.AVAILABLE) {
                        if (!uiState.hasHealthConnectPermissions) {
                            OutlinedButton(
                                onClick = {
                                    healthConnectPermissionLauncher.launch(viewModel.requiredPermissions)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = stringResource(id = R.string.garmin_hc_grant_button))
                            }
                        } else {
                            Button(
                                onClick = viewModel::syncHealthConnect,
                                enabled = !uiState.isSyncing,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = stringResource(id = R.string.garmin_hc_sync_button))
                            }
                        }
                    }
                }
            }
        }
    }

    uiState.pendingMatch?.let { pending ->
        AlertDialog(
            onDismissRequest = viewModel::dismissMatch,
            title = { Text(text = stringResource(id = R.string.garmin_match_title)) },
            text = {
                Text(
                    text = stringResource(
                        id = R.string.garmin_match_body,
                        pending.candidateSession.name,
                        pending.candidateSession.date.toString(),
                        pending.activity.title,
                    ),
                )
            },
            confirmButton = {
                Button(onClick = { viewModel.confirmMatch(attachToCandidate = true) }) {
                    Text(text = stringResource(id = R.string.garmin_match_attach))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.confirmMatch(attachToCandidate = false) }) {
                    Text(text = stringResource(id = R.string.garmin_match_create_new))
                }
            },
        )
    }
}
