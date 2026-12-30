package com.cadence.app.ui.screen.exercise

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import com.cadence.app.core.model.DifficultyLevel
import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.MovementPattern
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.domain.model.Exercise
import com.cadence.app.ui.components.CadenceBadgePill
import com.cadence.app.ui.components.CadenceCard
import com.cadence.app.ui.components.InteractiveMuscleSelectorMap
import com.cadence.app.ui.model.labelRes
import com.cadence.app.ui.theme.CadenceCoral
import com.cadence.app.ui.theme.CadenceTeal
import com.cadence.app.ui.theme.CadenceViolet

@Composable
fun ExerciseListScreen(
    onOpenDetail: (String) -> Unit,
    onCreateExercise: () -> Unit,
    onOpenEquipment: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ExerciseListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importFromUri(uri)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportToUri(uri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            val message = when (event) {
                is ExerciseListEvent.ImportSuccess ->
                    context.getString(R.string.exercise_import_success, event.count)

                is ExerciseListEvent.ImportError ->
                    context.getString(R.string.exercise_import_error, event.reason)

                ExerciseListEvent.ExportSuccess ->
                    context.getString(R.string.exercise_export_success)

                ExerciseListEvent.ExportError ->
                    context.getString(R.string.exercise_export_error)
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    var showOverflowMenu by remember { mutableStateOf(false) }
    var showMuscleMap by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = onCreateExercise) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(id = R.string.exercise_add),
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = uiState.filter.query,
                    onValueChange = viewModel::updateQuery,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    placeholder = {
                        Text(
                            text = stringResource(id = R.string.exercise_search_placeholder),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (uiState.filter.query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateQuery("") }) {
                                Icon(imageVector = Icons.Filled.Close, contentDescription = null)
                            }
                        }
                    },
                    singleLine = true,
                )

                Box {
                    IconButton(onClick = { showOverflowMenu = true }) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = stringResource(id = R.string.exercise_more_options),
                        )
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(text = stringResource(id = R.string.nav_equipment)) },
                            onClick = {
                                showOverflowMenu = false
                                onOpenEquipment()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(text = stringResource(id = R.string.exercise_import_json)) },
                            onClick = {
                                showOverflowMenu = false
                                importLauncher.launch(arrayOf("application/json", "text/plain"))
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(text = stringResource(id = R.string.exercise_export_json)) },
                            onClick = {
                                showOverflowMenu = false
                                exportLauncher.launch("cadence_exercises.json")
                            },
                        )
                    }
                }
            }

            ExerciseFilterBar(
                uiState = uiState,
                showMuscleMap = showMuscleMap,
                onToggleMuscleMap = { showMuscleMap = !showMuscleMap },
                onSelectMuscle = viewModel::selectMuscleGroup,
                onSelectPattern = viewModel::selectMovementPattern,
                onSelectTracking = viewModel::selectTrackingType,
                onSelectDifficulty = viewModel::selectDifficulty,
                onToggleAvailableEquipment = viewModel::toggleOnlyAvailableEquipment,
                onToggleFavoritesOnly = viewModel::toggleFavoritesOnly,
                onToggleIncludeArchived = viewModel::toggleIncludeArchived,
            )

            AnimatedVisibility(visible = showMuscleMap) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                ) {
                    InteractiveMuscleSelectorMap(
                        selectedMuscle = uiState.filter.muscleGroup,
                        onSelectMuscle = { muscle ->
                            viewModel.selectMuscleGroup(muscle)
                        },
                        figureHeight = 250.dp,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(
                        id = R.string.exercise_count_result,
                        uiState.exercises.size,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val hasActiveFilter = uiState.filter.muscleGroup != null ||
                    uiState.filter.movementPattern != null ||
                    uiState.filter.trackingType != null ||
                    uiState.filter.difficulty != null ||
                    uiState.filter.onlyAvailableEquipment ||
                    uiState.filter.favoritesOnly ||
                    uiState.filter.includeArchived ||
                    uiState.filter.query.isNotEmpty()
                if (hasActiveFilter) {
                    TextButton(onClick = viewModel::resetFilters) {
                        Text(text = stringResource(id = R.string.exercise_filter_reset))
                    }
                }
            }

            if (uiState.exercises.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.exercise_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(id = R.string.exercise_empty_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(uiState.exercises, key = { it.id }) { exercise ->
                        ExerciseSummaryCard(
                            exercise = exercise,
                            onClick = { onOpenDetail(exercise.id) },
                            onToggleFavorite = { viewModel.toggleFavorite(exercise) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseFilterBar(
    uiState: ExerciseListUiState,
    showMuscleMap: Boolean,
    onToggleMuscleMap: () -> Unit,
    onSelectMuscle: (MuscleGroup?) -> Unit,
    onSelectPattern: (MovementPattern?) -> Unit,
    onSelectTracking: (ExerciseTrackingType?) -> Unit,
    onSelectDifficulty: (DifficultyLevel?) -> Unit,
    onToggleAvailableEquipment: () -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onToggleIncludeArchived: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = showMuscleMap,
            onClick = onToggleMuscleMap,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.AccessibilityNew,
                    contentDescription = null,
                )
            },
            label = { Text(text = "Carte", maxLines = 1, softWrap = false) },
        )

        FilterChip(
            selected = uiState.filter.favoritesOnly,
            onClick = onToggleFavoritesOnly,
            leadingIcon = {
                Icon(
                    imageVector = if (uiState.filter.favoritesOnly) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = null,
                )
            },
            label = { Text(text = "Favoris") },
        )

        FilterChip(
            selected = uiState.filter.onlyAvailableEquipment,
            onClick = onToggleAvailableEquipment,
            label = { Text(text = stringResource(id = R.string.exercise_filter_available_equipment)) },
        )

        EnumDropdownFilterChip(
            selected = uiState.filter.muscleGroup,
            defaultLabel = stringResource(id = R.string.exercise_filter_all_muscles),
            entries = MuscleGroup.entries,
            labelFor = { stringResource(id = it.labelRes()) },
            onSelect = onSelectMuscle,
        )

        EnumDropdownFilterChip(
            selected = uiState.filter.movementPattern,
            defaultLabel = stringResource(id = R.string.exercise_filter_all_patterns),
            entries = MovementPattern.entries,
            labelFor = { stringResource(id = it.labelRes()) },
            onSelect = onSelectPattern,
        )

        EnumDropdownFilterChip(
            selected = uiState.filter.trackingType,
            defaultLabel = stringResource(id = R.string.exercise_filter_all_tracking),
            entries = ExerciseTrackingType.entries,
            labelFor = { stringResource(id = it.labelRes()) },
            onSelect = onSelectTracking,
        )

        EnumDropdownFilterChip(
            selected = uiState.filter.difficulty,
            defaultLabel = stringResource(id = R.string.exercise_filter_all_difficulties),
            entries = DifficultyLevel.entries,
            labelFor = { stringResource(id = it.labelRes()) },
            onSelect = onSelectDifficulty,
        )

        FilterChip(
            selected = uiState.filter.includeArchived,
            onClick = onToggleIncludeArchived,
            label = { Text(text = stringResource(id = R.string.exercise_filter_show_archived)) },
        )
    }
}

@Composable
private fun <T> EnumDropdownFilterChip(
    selected: T?,
    defaultLabel: String,
    entries: List<T>,
    labelFor: @Composable (T) -> String,
    onSelect: (T?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        FilterChip(
            selected = selected != null,
            onClick = { expanded = true },
            label = {
                Text(
                    text = if (selected != null) labelFor(selected) else defaultLabel,
                    maxLines = 1,
                    softWrap = false,
                )
            },
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                text = { Text(text = defaultLabel) },
                onClick = {
                    expanded = false
                    onSelect(null)
                },
            )
            entries.forEach { item ->
                DropdownMenuItem(
                    text = { Text(text = labelFor(item)) },
                    onClick = {
                        expanded = false
                        onSelect(item)
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseSummaryCard(
    exercise: Exercise,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val muscleTint = when (exercise.primaryMuscle) {
        MuscleGroup.CHEST, MuscleGroup.FRONT_DELTS, MuscleGroup.SIDE_DELTS, MuscleGroup.REAR_DELTS -> MaterialTheme.colorScheme.primary
        MuscleGroup.UPPER_BACK, MuscleGroup.LATS, MuscleGroup.LOWER_BACK -> MaterialTheme.colorScheme.secondary
        MuscleGroup.QUADS, MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES, MuscleGroup.CALVES, MuscleGroup.ADDUCTORS -> MaterialTheme.colorScheme.tertiary
        MuscleGroup.BICEPS, MuscleGroup.TRICEPS, MuscleGroup.FOREARMS -> CadenceViolet
        MuscleGroup.ABS, MuscleGroup.OBLIQUES, MuscleGroup.FULL_BODY -> CadenceTeal
        MuscleGroup.CARDIO -> CadenceCoral
    }

    CadenceCard(
        accentBorderTint = if (exercise.isFavorite) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else null,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        contentSpacing = 0.dp,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(width = 4.dp, height = 42.dp)
                    .clip(CircleShape)
                    .background(muscleTint),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (exercise.isArchived) {
                        CadenceBadgePill(
                            text = stringResource(id = R.string.exercise_badge_archived),
                            containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f),
                            contentColor = MaterialTheme.colorScheme.tertiary,
                        )
                    } else if (!exercise.isBuiltIn) {
                        CadenceBadgePill(
                            text = stringResource(id = R.string.exercise_badge_custom),
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            contentColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    CadenceBadgePill(
                        text = stringResource(id = exercise.primaryMuscle.labelRes()),
                        containerColor = muscleTint.copy(alpha = 0.14f),
                        contentColor = muscleTint,
                    )
                    CadenceBadgePill(
                        text = stringResource(id = exercise.trackingType.labelRes()),
                    )
                    CadenceBadgePill(
                        text = stringResource(id = exercise.difficulty.labelRes()),
                    )
                }
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (exercise.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = "Favori",
                    tint = if (exercise.isFavorite) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
        }
    }
}
