package com.cadence.app.ui.screen.history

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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cadence.app.R
import com.cadence.app.core.format.UnitFormatter
import com.cadence.app.domain.model.WorkoutSession
import com.cadence.app.ui.components.CadenceBadgePill
import com.cadence.app.ui.components.CadenceCard
import com.cadence.app.ui.components.CadenceIconBadge
import com.cadence.app.ui.model.labelRes
import com.cadence.app.ui.theme.CadenceMonoSmall
import java.time.format.DateTimeFormatter
import java.util.Locale

private val HISTORY_DATE_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.FRENCH)

@Composable
fun HistoryScreen(
    onOpenDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()

    if (sessions.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CadenceIconBadge(
                    icon = Icons.Filled.History,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    size = 52.dp,
                )
                Text(
                    text = stringResource(id = R.string.history_empty_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(id = R.string.history_empty_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(sessions, key = { it.id }) { session ->
                HistorySessionCard(
                    session = session,
                    onClick = { onOpenDetail(session.id) },
                )
            }
        }
    }
}

@Composable
private fun HistorySessionCard(
    session: WorkoutSession,
    onClick: () -> Unit,
) {
    val activeExerciseCount = session.exerciseLogs.count { !it.isSkipped }
    val completedSetsCount = session.exerciseLogs
        .filter { !it.isSkipped }
        .sumOf { log -> log.sets.count { it.isCompleted } }

    CadenceCard(
        contentPadding = PaddingValues(14.dp),
        contentSpacing = 8.dp,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = session.date.format(HISTORY_DATE_FORMAT).uppercase(Locale.FRENCH),
                style = CadenceMonoSmall.copy(letterSpacing = 0.8.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            CadenceBadgePill(
                text = stringResource(id = session.sessionType.labelRes()),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                contentColor = MaterialTheme.colorScheme.primary,
            )
        }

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
                    text = session.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val exoLabel = if (activeExerciseCount <= 1) "exo" else "exos"
                    val setLabel = if (completedSetsCount <= 1) "série" else "séries"
                    Text(
                        text = "$activeExerciseCount $exoLabel • $completedSetsCount $setLabel",
                        style = CadenceMonoSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (session.sessionRpe != null) {
                        Text(
                            text = "RPE ${UnitFormatter.formatDecimal(session.sessionRpe, 1)}",
                            style = CadenceMonoSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
        }
    }
}
