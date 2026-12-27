package com.cadence.app.ui.screen.training

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cadence.app.R
import com.cadence.app.ui.components.CadenceBadgePill
import com.cadence.app.ui.components.CadenceCard
import com.cadence.app.ui.components.CadenceHeroCard
import com.cadence.app.ui.components.CadenceIconBadge
import com.cadence.app.ui.components.CadencePrimaryCtaButton
import com.cadence.app.ui.components.CadenceSectionHeader
import com.cadence.app.ui.theme.CadenceMonoSmall
import com.cadence.app.ui.theme.CadenceSky
import com.cadence.app.ui.theme.CadenceTeal
import com.cadence.app.ui.theme.CadenceViolet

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
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Hero Start / Resume Card
        CadenceHeroCard(accentColor = MaterialTheme.colorScheme.primary) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = if (uiState.activeSessionName != null) {
                            "Séance en cours"
                        } else {
                            "Prêt à t'entraîner"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = uiState.activeSessionName
                            ?: stringResource(id = R.string.training_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (uiState.activeSessionName != null) {
                    CadenceBadgePill(
                        text = "LIVE",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            CadencePrimaryCtaButton(
                text = if (uiState.activeSessionName != null) {
                    stringResource(id = R.string.training_resume_workout, uiState.activeSessionName!!)
                } else {
                    stringResource(id = R.string.training_start_free_workout)
                },
                icon = Icons.Filled.PlayArrow,
                onClick = onStartOrResumeWorkout,
            )
        }

        CadenceSectionHeader(
            title = "Outils & modules",
            dotColor = MaterialTheme.colorScheme.secondary,
        )

        // 2-column Bento Grid (3 rows x 2 tiles)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TrainingBentoTile(
                    icon = Icons.AutoMirrored.Filled.EventNote,
                    tint = MaterialTheme.colorScheme.primary,
                    title = "Routines",
                    subtitle = if (uiState.activeRoutineName != null) {
                        uiState.activeRoutineName!!
                    } else {
                        "${uiState.routineCount} programme(s)"
                    },
                    onClick = onOpenRoutines,
                    modifier = Modifier.weight(1f),
                )
                TrainingBentoTile(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    tint = MaterialTheme.colorScheme.secondary,
                    title = "Exercices",
                    subtitle = "${uiState.activeExerciseCount} exercices",
                    onClick = onOpenExercises,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TrainingBentoTile(
                    icon = Icons.Filled.History,
                    tint = MaterialTheme.colorScheme.tertiary,
                    title = "Historique",
                    subtitle = "${uiState.completedSessionCount} séance(s)",
                    onClick = onOpenHistory,
                    modifier = Modifier.weight(1f),
                )
                TrainingBentoTile(
                    icon = Icons.Filled.Tune,
                    tint = CadenceViolet,
                    title = "Générateur",
                    subtitle = "Plan intelligent",
                    onClick = onOpenGenerator,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TrainingBentoTile(
                    icon = Icons.Filled.Build,
                    tint = CadenceTeal,
                    title = "Matériel",
                    subtitle = "${uiState.availableEquipmentCount}/${uiState.totalEquipmentCount} dispo",
                    onClick = onOpenEquipment,
                    modifier = Modifier.weight(1f),
                )
                TrainingBentoTile(
                    icon = Icons.Filled.Watch,
                    tint = CadenceSky,
                    title = "Garmin",
                    subtitle = "Import FIT / CSV",
                    onClick = onOpenGarmin,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun TrainingBentoTile(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CadenceCard(
        modifier = modifier.height(126.dp),
        accentBorderTint = tint.copy(alpha = 0.45f),
        contentPadding = PaddingValues(14.dp),
        contentSpacing = 0.dp,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            CadenceIconBadge(
                icon = icon,
                tint = tint,
                size = 40.dp,
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
