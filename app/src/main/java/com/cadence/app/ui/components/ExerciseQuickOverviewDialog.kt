package com.cadence.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cadence.app.R
import com.cadence.app.domain.model.Equipment
import com.cadence.app.domain.model.Exercise
import com.cadence.app.ui.model.labelRes

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseQuickOverviewDialog(
    exercise: Exercise,
    equipmentById: Map<String, Equipment>,
    onDismiss: () -> Unit,
    onSelect: (() -> Unit)? = null,
) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = exercise.name,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MuscleMapDiagram(
                    primaryMuscle = exercise.primaryMuscle,
                    secondaryMuscles = exercise.secondaryMuscles.map { it.muscleGroup },
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CadenceBadgePill(
                        text = stringResource(id = exercise.primaryMuscle.labelRes()),
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    CadenceBadgePill(
                        text = stringResource(id = exercise.difficulty.labelRes()),
                    )
                    CadenceBadgePill(
                        text = stringResource(id = exercise.weightEntryMode.labelRes()),
                    )
                }

                OutlinedButton(
                    onClick = { openExerciseYoutubeDemo(context, exercise.name) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayCircleOutline,
                        contentDescription = null,
                    )
                    Text(
                        text = " Voir une démo vidéo (YouTube)",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (exercise.secondaryMuscles.isNotEmpty()) {
                    val secondaryLabels = exercise.secondaryMuscles.joinToString(", ") {
                        context.getString(it.muscleGroup.labelRes())
                    }
                    Text(
                        text = "Secondaires : $secondaryLabels",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (exercise.equipmentRequirements.isNotEmpty()) {
                    val equipLabels = exercise.equipmentRequirements.joinToString(", ") { req ->
                        equipmentById[req.equipmentId]?.name ?: req.equipmentId
                    }
                    Text(
                        text = "Matériel : $equipLabels",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (exercise.instructions.isNotBlank()) {
                    Text(
                        text = stringResource(id = R.string.exercise_detail_instructions),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = exercise.instructions,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                if (exercise.commonMistakes.isNotBlank()) {
                    Text(
                        text = stringResource(id = R.string.exercise_detail_mistakes),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                    Text(
                        text = exercise.commonMistakes,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = {
            if (onSelect != null) {
                Button(onClick = onSelect) {
                    Text(text = "Sélectionner", maxLines = 1, softWrap = false)
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(id = R.string.action_close))
                }
            }
        },
        dismissButton = if (onSelect != null) {
            {
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(id = R.string.action_close))
                }
            }
        } else {
            null
        },
    )
}

fun openExerciseYoutubeDemo(context: android.content.Context, exerciseName: String) {
    val query = Uri.encode("$exerciseName exercice musculation technique")
    val url = Uri.parse("https://www.youtube.com/results?search_query=$query")
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, url))
    }
}
