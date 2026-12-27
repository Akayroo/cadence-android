package com.cadence.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cadence.app.R
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.domain.model.Equipment
import com.cadence.app.domain.model.Exercise
import com.cadence.app.ui.model.labelRes

@Composable
fun ExercisePickerDialog(
    title: String,
    equipmentById: Map<String, Equipment>,
    showAvailableEquipmentFilter: Boolean = false,
    filterProvider: (
        query: String,
        muscleGroup: MuscleGroup?,
        onlyAvailableEquipment: Boolean,
        favoritesOnly: Boolean,
    ) -> List<Exercise>,
    onSelect: (Exercise) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var selectedMuscle by remember { mutableStateOf<MuscleGroup?>(null) }
    var onlyAvailable by remember { mutableStateOf(false) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var showMuscleMap by remember { mutableStateOf(true) }
    var previewExercise by remember { mutableStateOf<Exercise?>(null) }

    val mapVisible = showMuscleMap && query.isBlank()
    val filtered = remember(query, selectedMuscle, onlyAvailable, favoritesOnly) {
        filterProvider(query, selectedMuscle, onlyAvailable, favoritesOnly)
    }

    Dialog(
        onDismissRequest = onDismiss,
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
                    Text(text = title, style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) {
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
                    leadingIcon = {
                        Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(imageVector = Icons.Filled.Close, contentDescription = null)
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = showMuscleMap,
                        onClick = { showMuscleMap = !showMuscleMap },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.AccessibilityNew,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        label = { Text(text = "Carte musculaire", maxLines = 1, softWrap = false) },
                    )
                    selectedMuscle?.let { muscle ->
                        FilterChip(
                            selected = true,
                            onClick = { selectedMuscle = null },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(id = muscle.labelRes()),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            },
                        )
                    }
                    FilterChip(
                        selected = favoritesOnly,
                        onClick = { favoritesOnly = !favoritesOnly },
                        leadingIcon = {
                            Icon(
                                imageVector = if (favoritesOnly) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        label = { Text(text = "Favoris", maxLines = 1, softWrap = false) },
                    )
                    if (showAvailableEquipmentFilter) {
                        FilterChip(
                            selected = onlyAvailable,
                            onClick = { onlyAvailable = !onlyAvailable },
                            label = {
                                Text(
                                    text = stringResource(id = R.string.exercise_filter_available_equipment),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            },
                        )
                    }
                }

                AnimatedVisibility(visible = mapVisible) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                    ) {
                        InteractiveMuscleSelectorMap(
                            selectedMuscle = selectedMuscle,
                            onSelectMuscle = { muscle ->
                                selectedMuscle = muscle
                                if (muscle != null) {
                                    showMuscleMap = false
                                }
                            },
                            figureHeight = 165.dp,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                val countLabel = selectedMuscle?.let { muscle ->
                    "${stringResource(id = muscle.labelRes())} • ${filtered.size} exercice(s)"
                } ?: "${filtered.size} exercice(s)"
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                    onClick = { onSelect(exercise) },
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
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        if (exercise.isFavorite) {
                                            Icon(
                                                imageVector = Icons.Filled.Star,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        Text(
                                            text = exercise.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = stringResource(id = exercise.primaryMuscle.labelRes()) +
                                                " • " + stringResource(id = exercise.trackingType.labelRes()),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        if (selectedMuscle != null) {
                                            val isPrimary = exercise.primaryMuscle == selectedMuscle
                                            CadenceBadgePill(
                                                text = if (isPrimary) "Principal" else "Secondaire",
                                                containerColor = if (isPrimary) {
                                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                                },
                                                contentColor = if (isPrimary) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                            )
                                        }
                                    }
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
                onSelect(exercise)
            },
        )
    }
}
