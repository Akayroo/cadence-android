package com.cadence.app.ui.screen.exercise

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cadence.app.R
import com.cadence.app.core.model.DifficultyLevel
import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.MediaType
import com.cadence.app.core.model.MovementPattern
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.PaceUnit
import com.cadence.app.core.model.WeightEntryMode
import com.cadence.app.ui.model.labelRes

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseEditScreen(
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ExerciseEditViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importMedia(uri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                ExerciseEditEvent.Saved -> onSaved()
                ExerciseEditEvent.MediaImportFailed -> {
                    snackbarHostState.showSnackbar(
                        context.getString(R.string.exercise_edit_media_error),
                    )
                }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            OutlinedTextField(
                value = uiState.name,
                onValueChange = viewModel::updateName,
                label = { Text(text = stringResource(id = R.string.exercise_edit_name_label)) },
                isError = uiState.showNameError,
                supportingText = if (uiState.showNameError) {
                    { Text(text = stringResource(id = R.string.exercise_edit_name_error)) }
                } else {
                    null
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = uiState.alternativeNamesInput,
                onValueChange = viewModel::updateAlternativeNames,
                label = { Text(text = stringResource(id = R.string.exercise_edit_alt_names_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            SectionLabel(text = stringResource(id = R.string.exercise_detail_primary_muscle))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                MuscleGroup.entries.forEach { muscle ->
                    FilterChip(
                        selected = uiState.primaryMuscle == muscle,
                        onClick = { viewModel.selectPrimaryMuscle(muscle) },
                        label = { Text(text = stringResource(id = muscle.labelRes())) },
                    )
                }
            }

            SectionLabel(text = stringResource(id = R.string.exercise_detail_secondary_muscles))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                MuscleGroup.entries
                    .filter { it != uiState.primaryMuscle }
                    .forEach { muscle ->
                        FilterChip(
                            selected = muscle in uiState.secondaryMuscles,
                            onClick = { viewModel.toggleSecondaryMuscle(muscle) },
                            label = { Text(text = stringResource(id = muscle.labelRes())) },
                        )
                    }
            }

            SectionLabel(text = stringResource(id = R.string.exercise_detail_movement))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                MovementPattern.entries.forEach { pattern ->
                    FilterChip(
                        selected = uiState.movementPattern == pattern,
                        onClick = { viewModel.selectMovementPattern(pattern) },
                        label = { Text(text = stringResource(id = pattern.labelRes())) },
                    )
                }
            }

            SectionLabel(text = stringResource(id = R.string.exercise_detail_tracking))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ExerciseTrackingType.entries.forEach { type ->
                    FilterChip(
                        selected = uiState.trackingType == type,
                        onClick = { viewModel.selectTrackingType(type) },
                        label = { Text(text = stringResource(id = type.labelRes())) },
                    )
                }
            }

            SectionLabel(text = stringResource(id = R.string.exercise_detail_weight_mode))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                WeightEntryMode.entries.forEach { mode ->
                    FilterChip(
                        selected = uiState.weightEntryMode == mode,
                        onClick = { viewModel.selectWeightEntryMode(mode) },
                        label = { Text(text = stringResource(id = mode.labelRes())) },
                    )
                }
            }

            if (uiState.trackingType == ExerciseTrackingType.DISTANCE_TIME ||
                uiState.trackingType == ExerciseTrackingType.WEIGHT_DISTANCE
            ) {
                SectionLabel(text = stringResource(id = R.string.exercise_detail_pace_unit))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PaceUnit.entries.forEach { unit ->
                        FilterChip(
                            selected = uiState.paceUnit == unit,
                            onClick = {
                                viewModel.selectPaceUnit(if (uiState.paceUnit == unit) null else unit)
                            },
                            label = { Text(text = stringResource(id = unit.labelRes())) },
                        )
                    }
                }
            }

            SectionLabel(text = stringResource(id = R.string.exercise_detail_difficulty))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                DifficultyLevel.entries.forEach { level ->
                    FilterChip(
                        selected = uiState.difficulty == level,
                        onClick = { viewModel.selectDifficulty(level) },
                        label = { Text(text = stringResource(id = level.labelRes())) },
                    )
                }
            }

            SectionLabel(text = stringResource(id = R.string.exercise_detail_equipment))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                uiState.availableEquipment.forEach { equipment ->
                    FilterChip(
                        selected = equipment.id in uiState.selectedEquipmentIds,
                        onClick = { viewModel.toggleEquipment(equipment.id) },
                        label = { Text(text = equipment.name) },
                    )
                }
            }

            OutlinedTextField(
                value = uiState.instructions,
                onValueChange = viewModel::updateInstructions,
                label = { Text(text = stringResource(id = R.string.exercise_edit_instructions_label)) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = uiState.commonMistakes,
                onValueChange = viewModel::updateCommonMistakes,
                label = { Text(text = stringResource(id = R.string.exercise_edit_mistakes_label)) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = uiState.variantsNotes,
                onValueChange = viewModel::updateVariantsNotes,
                label = { Text(text = stringResource(id = R.string.exercise_edit_variants_label)) },
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = uiState.progressionNotes,
                onValueChange = viewModel::updateProgressionNotes,
                label = { Text(text = stringResource(id = R.string.exercise_edit_progression_label)) },
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = uiState.tagsInput,
                onValueChange = viewModel::updateTags,
                label = { Text(text = stringResource(id = R.string.exercise_edit_tags_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            SectionLabel(text = stringResource(id = R.string.exercise_edit_media_section))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        mediaPickerLauncher.launch(arrayOf("image/*", "video/*"))
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(text = stringResource(id = R.string.exercise_edit_pick_media))
                }
                if (uiState.mediaType != MediaType.NONE) {
                    OutlinedButton(onClick = viewModel::clearMedia) {
                        Text(text = stringResource(id = R.string.exercise_edit_clear_media))
                    }
                }
            }
            if (uiState.mediaType != MediaType.NONE) {
                OutlinedTextField(
                    value = uiState.mediaLicense,
                    onValueChange = viewModel::updateMediaLicense,
                    label = { Text(text = stringResource(id = R.string.exercise_edit_media_license_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Button(
                onClick = viewModel::save,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(id = R.string.exercise_edit_save))
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
}
