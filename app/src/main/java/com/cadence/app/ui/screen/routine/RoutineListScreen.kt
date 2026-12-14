package com.cadence.app.ui.screen.routine

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import com.cadence.app.domain.model.Routine
import com.cadence.app.ui.components.CadenceCard
import com.cadence.app.ui.components.CadenceSingleLineOutlinedButton
import com.cadence.app.ui.model.labelRes

@Composable
fun RoutineListScreen(
    onOpenDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RoutineListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val defaultName = stringResource(id = R.string.routine_default_new_name)
    val defaultDayName = stringResource(id = R.string.routine_default_day_name, 1)

    LaunchedEffect(Unit) {
        viewModel.createdRoutineId.collect { id ->
            onOpenDetail(id)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.createEmptyRoutine(defaultName, defaultDayName) },
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(id = R.string.routine_create),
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
            ) {
                FilterChip(
                    selected = uiState.includeArchived,
                    onClick = viewModel::toggleIncludeArchived,
                    label = { Text(text = stringResource(id = R.string.exercise_filter_show_archived)) },
                )
            }

            if (uiState.routines.isEmpty()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        CadenceCard {
                            Text(
                                text = stringResource(id = R.string.routine_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = stringResource(id = R.string.routine_empty_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    item {
                        RoutineTemplatesCard(onSelectTemplate = viewModel::createFromTemplate)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(uiState.routines, key = { it.id }) { routine ->
                        RoutineSummaryCard(
                            routine = routine,
                            onClick = { onOpenDetail(routine.id) },
                            onSetActive = { viewModel.setActive(routine.id) },
                            onDuplicate = { viewModel.duplicate(routine) },
                            onToggleArchive = { viewModel.toggleArchive(routine) },
                        )
                    }
                    item {
                        RoutineTemplatesCard(onSelectTemplate = viewModel::createFromTemplate)
                    }
                }
            }
        }
    }
}

@Composable
private fun RoutineTemplatesCard(
    onSelectTemplate: (RoutineTemplateKind) -> Unit,
) {
    CadenceCard {
        Text(
            text = "Modèles prêts à l’emploi",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = "Créez un programme complet et personnalisable en 1 tap.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        CadenceSingleLineOutlinedButton(
            text = "Full Body 3j (Hypertrophie)",
            onClick = { onSelectTemplate(RoutineTemplateKind.FULL_BODY_3D) },
        )
        CadenceSingleLineOutlinedButton(
            text = "Push / Pull / Legs",
            onClick = { onSelectTemplate(RoutineTemplateKind.PUSH_PULL_LEGS) },
        )
        CadenceSingleLineOutlinedButton(
            text = "Hybride Force + Course (4j)",
            onClick = { onSelectTemplate(RoutineTemplateKind.HYBRID_STRENGTH_RUN) },
        )
    }
}

@Composable
private fun RoutineSummaryCard(
    routine: Routine,
    onClick: () -> Unit,
    onSetActive: () -> Unit,
    onDuplicate: () -> Unit,
    onToggleArchive: () -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(text = routine.name, style = MaterialTheme.typography.titleMedium)
                    if (routine.isActive) {
                        Text(
                            text = stringResource(id = R.string.routine_badge_active),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    } else if (routine.isArchived) {
                        Text(
                            text = stringResource(id = R.string.exercise_badge_archived),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
                Text(
                    text = "${stringResource(id = routine.goal.labelRes())} • ${routine.weeklyFrequency}×/sem • ${routine.days.size} jour(s)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(imageVector = Icons.Filled.MoreVert, contentDescription = null)
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                ) {
                    if (!routine.isActive && !routine.isArchived) {
                        DropdownMenuItem(
                            text = { Text(text = stringResource(id = R.string.routine_action_set_active)) },
                            onClick = {
                                showMenu = false
                                onSetActive()
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(text = stringResource(id = R.string.routine_action_duplicate)) },
                        onClick = {
                            showMenu = false
                            onDuplicate()
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(
                                    id = if (routine.isArchived) {
                                        R.string.exercise_action_unarchive
                                    } else {
                                        R.string.exercise_action_archive
                                    },
                                ),
                            )
                        },
                        onClick = {
                            showMenu = false
                            onToggleArchive()
                        },
                    )
                }
            }
        }
    }
}
