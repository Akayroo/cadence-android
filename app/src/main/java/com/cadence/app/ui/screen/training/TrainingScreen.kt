package com.cadence.app.ui.screen.training

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cadence.app.R

@Composable
fun TrainingScreen(
    onStartOrResumeWorkout: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenExercises: () -> Unit,
    onOpenEquipment: () -> Unit,
    onOpenGarmin: () -> Unit,
    onOpenGenerator: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TrainingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(id = R.string.training_headline),
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = stringResource(id = R.string.training_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Button(
            onClick = onStartOrResumeWorkout,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
            Text(
                text = if (uiState.activeSessionName != null) {
                    stringResource(id = R.string.training_resume_workout, uiState.activeSessionName!!)
                } else {
                    stringResource(id = R.string.training_start_free_workout)
                },
                modifier = Modifier.padding(start = 8.dp),
            )
        }

        TrainingHubCard(
            icon = Icons.AutoMirrored.Filled.EventNote,
            title = stringResource(id = R.string.training_card_routines_title),
            subtitle = if (uiState.activeRoutineName != null) {
                stringResource(
                    id = R.string.training_card_routines_subtitle_active,
                    uiState.activeRoutineName!!,
                    uiState.routineCount,
                )
            } else {
                stringResource(
                    id = R.string.training_card_routines_subtitle_none,
                    uiState.routineCount,
                )
            },
            onClick = onOpenRoutines,
        )

        TrainingHubCard(
            icon = Icons.Filled.History,
            title = stringResource(id = R.string.training_card_history_title),
            subtitle = stringResource(
                id = R.string.training_card_history_subtitle,
                uiState.completedSessionCount,
            ),
            onClick = onOpenHistory,
        )

        TrainingHubCard(
            icon = Icons.AutoMirrored.Filled.MenuBook,
            title = stringResource(id = R.string.training_card_exercises_title),
            subtitle = stringResource(
                id = R.string.training_card_exercises_subtitle,
                uiState.activeExerciseCount,
            ),
            onClick = onOpenExercises,
        )

        TrainingHubCard(
            icon = Icons.Filled.Build,
            title = stringResource(id = R.string.training_card_equipment_title),
            subtitle = stringResource(
                id = R.string.training_card_equipment_subtitle,
                uiState.availableEquipmentCount,
                uiState.totalEquipmentCount,
            ),
            onClick = onOpenEquipment,
        )

        TrainingHubCard(
            icon = Icons.Filled.Watch,
            title = stringResource(id = R.string.training_card_garmin_title),
            subtitle = stringResource(id = R.string.training_card_garmin_subtitle),
            onClick = onOpenGarmin,
        )

        TrainingHubCard(
            icon = Icons.Filled.Tune,
            title = stringResource(id = R.string.training_card_generator_title),
            subtitle = stringResource(id = R.string.training_card_generator_subtitle),
            onClick = onOpenGenerator,
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        ) {
            Text(
                text = stringResource(id = R.string.training_placeholder_body),
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TrainingHubCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
