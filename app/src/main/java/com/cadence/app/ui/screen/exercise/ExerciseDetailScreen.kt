package com.cadence.app.ui.screen.exercise

import android.net.Uri
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import com.cadence.app.ui.components.openExerciseYoutubeDemo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import com.cadence.app.R
import com.cadence.app.core.model.MediaType
import com.cadence.app.domain.model.Equipment
import com.cadence.app.domain.model.Exercise
import com.cadence.app.ui.components.MuscleMapDiagram
import com.cadence.app.ui.model.labelRes
import java.io.File

@Composable
fun ExerciseDetailScreen(
    onEditExercise: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ExerciseDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when {
        uiState.isLoading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        uiState.exercise == null -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = stringResource(id = R.string.exercise_detail_not_found))
            }
        }

        else -> {
            val exercise = uiState.exercise!!
            ExerciseDetailContent(
                exercise = exercise,
                equipmentById = uiState.equipmentById,
                mediaFile = uiState.mediaFile,
                onEdit = { onEditExercise(exercise.id) },
                onToggleArchive = viewModel::toggleArchive,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun ExerciseDetailContent(
    exercise: Exercise,
    equipmentById: Map<String, Equipment>,
    mediaFile: File?,
    onEdit: () -> Unit,
    onToggleArchive: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = exercise.name,
            style = MaterialTheme.typography.headlineMedium,
        )
        if (exercise.alternativeNames.isNotEmpty()) {
            Text(
                text = exercise.alternativeNames.joinToString(" • "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (mediaFile != null && exercise.mediaType != MediaType.NONE) {
            ExerciseMediaSection(
                mediaFile = mediaFile,
                mediaType = exercise.mediaType,
                mediaLicense = exercise.mediaLicense,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onEdit,
                modifier = Modifier.weight(1f),
            ) {
                Text(text = stringResource(id = R.string.exercise_action_edit))
            }
            OutlinedButton(
                onClick = onToggleArchive,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(
                        id = if (exercise.isArchived) {
                            R.string.exercise_action_unarchive
                        } else {
                            R.string.exercise_action_archive
                        },
                    ),
                )
            }
        }

        val context = LocalContext.current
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
            )
        }

        DetailCard(title = stringResource(id = R.string.exercise_detail_primary_muscle)) {
            MuscleMapDiagram(
                primaryMuscle = exercise.primaryMuscle,
                secondaryMuscles = exercise.secondaryMuscles.map { it.muscleGroup },
            )
            DetailRow(
                label = stringResource(id = R.string.exercise_detail_primary_muscle),
                value = stringResource(id = exercise.primaryMuscle.labelRes()),
            )
            if (exercise.secondaryMuscles.isNotEmpty()) {
                val secondaryLabels = exercise.secondaryMuscles.map {
                    stringResource(id = it.muscleGroup.labelRes())
                }
                DetailRow(
                    label = stringResource(id = R.string.exercise_detail_secondary_muscles),
                    value = secondaryLabels.joinToString(", "),
                )
            }
            DetailRow(
                label = stringResource(id = R.string.exercise_detail_movement),
                value = stringResource(id = exercise.movementPattern.labelRes()),
            )
            DetailRow(
                label = stringResource(id = R.string.exercise_detail_tracking),
                value = stringResource(id = exercise.trackingType.labelRes()),
            )
            DetailRow(
                label = stringResource(id = R.string.exercise_detail_weight_mode),
                value = stringResource(id = exercise.weightEntryMode.labelRes()),
            )
            if (exercise.paceUnit != null) {
                DetailRow(
                    label = stringResource(id = R.string.exercise_detail_pace_unit),
                    value = stringResource(id = exercise.paceUnit.labelRes()),
                )
            }
            DetailRow(
                label = stringResource(id = R.string.exercise_detail_difficulty),
                value = stringResource(id = exercise.difficulty.labelRes()),
            )
        }

        DetailCard(title = stringResource(id = R.string.exercise_detail_equipment)) {
            if (exercise.equipmentRequirements.isEmpty()) {
                Text(
                    text = stringResource(id = R.string.exercise_detail_no_equipment),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val standalone = exercise.equipmentRequirements.filter { it.alternativeGroup == null }
                standalone.forEach { req ->
                    val name = equipmentById[req.equipmentId]?.name ?: req.equipmentId
                    Text(text = "• $name", style = MaterialTheme.typography.bodyMedium)
                }
                val groups = exercise.equipmentRequirements
                    .filter { it.alternativeGroup != null }
                    .groupBy { it.alternativeGroup!! }
                groups.forEach { (groupId, reqs) ->
                    val names = reqs.joinToString(" / ") { req ->
                        equipmentById[req.equipmentId]?.name ?: req.equipmentId
                    }
                    Text(
                        text = "• ${stringResource(id = R.string.exercise_detail_equipment_alt_group, groupId)} : $names",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        if (exercise.instructions.isNotBlank()) {
            DetailCard(title = stringResource(id = R.string.exercise_detail_instructions)) {
                Text(text = exercise.instructions, style = MaterialTheme.typography.bodyMedium)
            }
        }

        if (exercise.commonMistakes.isNotBlank()) {
            DetailCard(title = stringResource(id = R.string.exercise_detail_mistakes)) {
                Text(text = exercise.commonMistakes, style = MaterialTheme.typography.bodyMedium)
            }
        }

        if (exercise.variantsNotes.isNotBlank()) {
            DetailCard(title = stringResource(id = R.string.exercise_detail_variants)) {
                Text(text = exercise.variantsNotes, style = MaterialTheme.typography.bodyMedium)
            }
        }

        if (exercise.progressionNotes.isNotBlank()) {
            DetailCard(title = stringResource(id = R.string.exercise_detail_progression)) {
                Text(text = exercise.progressionNotes, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun ExerciseMediaSection(
    mediaFile: File,
    mediaType: MediaType,
    mediaLicense: String,
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        when (mediaType) {
            MediaType.IMAGE, MediaType.GIF -> {
                val imageLoader = remember(context) {
                    ImageLoader.Builder(context)
                        .components {
                            if (Build.VERSION.SDK_INT >= 28) {
                                add(ImageDecoderDecoder.Factory())
                            } else {
                                add(GifDecoder.Factory())
                            }
                        }
                        .build()
                }
                AsyncImage(
                    model = mediaFile,
                    imageLoader = imageLoader,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                )
            }

            MediaType.VIDEO -> {
                val exoPlayer = remember(mediaFile) {
                    ExoPlayer.Builder(context).build().apply {
                        setMediaItem(MediaItem.fromUri(Uri.fromFile(mediaFile)))
                        prepare()
                    }
                }
                DisposableEffect(exoPlayer) {
                    onDispose { exoPlayer.release() }
                }
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = true
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                )
            }

            MediaType.NONE -> Unit
        }
        if (mediaLicense.isNotBlank()) {
            Text(
                text = stringResource(id = R.string.exercise_detail_media_license, mediaLicense),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DetailCard(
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
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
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

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
