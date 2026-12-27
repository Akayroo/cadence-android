package com.cadence.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.cadence.app.core.format.UnitFormatter
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.ui.model.labelRes
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Anatomical front & back muscle diagram rendered with Bezier silhouette and sculpted muscle paths.
 */
@Composable
fun MuscleMapDiagram(
    primaryMuscle: MuscleGroup,
    secondaryMuscles: List<MuscleGroup>,
    modifier: Modifier = Modifier,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.78f)
    val baseMuscleColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val silhouetteFill = MaterialTheme.colorScheme.surfaceContainer
    val outlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)

    val secondarySet = secondaryMuscles.toSet()

    fun colorFor(vararg groups: MuscleGroup): Color {
        if (primaryMuscle == MuscleGroup.FULL_BODY) return primaryColor
        if (primaryMuscle == MuscleGroup.CARDIO && groups.any { it == MuscleGroup.QUADS || it == MuscleGroup.CALVES }) {
            return primaryColor
        }
        if (groups.any { it == primaryMuscle }) return primaryColor
        if (groups.any { it in secondarySet }) return secondaryColor
        return baseMuscleColor
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BodyMuscleFigures(
            figureHeight = 210.dp,
            silhouetteFill = silhouetteFill,
            outlineColor = outlineColor,
            colorFor = { groups -> colorFor(*groups) },
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LegendDot(color = primaryColor, label = "Principal")
            LegendDot(color = secondaryColor, label = "Secondaires")
        }
    }
}

/**
 * Intensity heatmap coloring each muscle group based on effective set volume relative to session max.
 */
@Composable
fun MuscleIntensityMap(
    muscleVolumes: Map<MuscleGroup, Double>,
    modifier: Modifier = Modifier,
    figureHeight: Dp = 190.dp,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.78f)
    val baseMuscleColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val silhouetteFill = MaterialTheme.colorScheme.surfaceContainer
    val outlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)

    val maxVol = muscleVolumes.values.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
    val fullBodyVol = muscleVolumes[MuscleGroup.FULL_BODY] ?: 0.0
    val cardioVol = muscleVolumes[MuscleGroup.CARDIO] ?: 0.0

    fun colorFor(groups: Array<out MuscleGroup>): Color {
        val directVol = groups.maxOfOrNull { muscleVolumes[it] ?: 0.0 } ?: 0.0
        val cardioBoost = if (groups.any { it == MuscleGroup.QUADS || it == MuscleGroup.CALVES }) cardioVol else 0.0
        val vol = maxOf(directVol, fullBodyVol, cardioBoost)
        if (vol <= 0.0) return baseMuscleColor
        val fraction = (vol / maxVol).toFloat().coerceIn(0f, 1f)
        return lerp(secondaryColor.copy(alpha = 0.55f), primaryColor, fraction)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BodyMuscleFigures(
            figureHeight = figureHeight,
            silhouetteFill = silhouetteFill,
            outlineColor = outlineColor,
            colorFor = ::colorFor,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LegendDot(color = secondaryColor.copy(alpha = 0.55f), label = "Modéré")
            LegendDot(color = primaryColor, label = "Intense")
        }
    }
}

/**
 * Combined heatmap + ranked set/% breakdown for live workouts and post-workout summaries.
 */
@Composable
fun MuscleBreakdownSection(
    muscleVolumes: Map<MuscleGroup, Double>,
    modifier: Modifier = Modifier,
    figureHeight: Dp = 180.dp,
    maxListItems: Int = 8,
) {
    val entries = muscleVolumes
        .filter { it.value > 0.0 }
        .entries
        .sortedByDescending { it.value }

    if (entries.isEmpty()) {
        Text(
            text = "Validez au moins une série pour voir la répartition musculaire.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier,
        )
        return
    }

    val totalVolume = entries.sumOf { it.value }.coerceAtLeast(1e-6)
    val maxVolume = entries.first().value.coerceAtLeast(1e-6)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MuscleIntensityMap(
            muscleVolumes = muscleVolumes,
            figureHeight = figureHeight,
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            entries.take(maxListItems).forEach { (muscle, sets) ->
                val pct = ((sets / totalVolume) * 100.0).roundToInt()
                val progress = (sets / maxVolume).toFloat().coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(id = muscle.labelRes()),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = "${UnitFormatter.formatDecimal(sets, 1)} sér. • $pct %",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                    )
                }
            }
        }
    }
}

/**
 * Interactive clickable front/back anatomical map + muscle chips for selecting a muscle filter.
 */
@Composable
fun InteractiveMuscleSelectorMap(
    selectedMuscle: MuscleGroup?,
    onSelectMuscle: (MuscleGroup?) -> Unit,
    modifier: Modifier = Modifier,
    figureHeight: Dp = 185.dp,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val baseMuscleColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f)
    val silhouetteFill = MaterialTheme.colorScheme.surfaceContainer
    val outlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)

    fun colorFor(groups: Array<out MuscleGroup>): Color {
        if (selectedMuscle == null) return baseMuscleColor
        if (selectedMuscle == MuscleGroup.FULL_BODY) return primaryColor
        if (selectedMuscle == MuscleGroup.CARDIO && groups.any { it == MuscleGroup.QUADS || it == MuscleGroup.CALVES }) {
            return primaryColor
        }
        return if (groups.any { it == selectedMuscle }) primaryColor else baseMuscleColor
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "Touchez un muscle sur le corps pour afficher les exercices",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        BodyMuscleFigures(
            figureHeight = figureHeight,
            silhouetteFill = silhouetteFill,
            outlineColor = outlineColor,
            colorFor = ::colorFor,
            onTapFront = { offset, size ->
                if (size.width > 0 && size.height > 0) {
                    val hit = hitTestFrontMuscle(
                        nx = offset.x / size.width.toFloat(),
                        ny = offset.y / size.height.toFloat(),
                    )
                    if (hit != null) {
                        onSelectMuscle(if (hit == selectedMuscle) null else hit)
                    }
                }
            },
            onTapBack = { offset, size ->
                if (size.width > 0 && size.height > 0) {
                    val hit = hitTestBackMuscle(
                        nx = offset.x / size.width.toFloat(),
                        ny = offset.y / size.height.toFloat(),
                    )
                    if (hit != null) {
                        onSelectMuscle(if (hit == selectedMuscle) null else hit)
                    }
                }
            },
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            MuscleGroup.entries.forEach { muscle ->
                FilterChip(
                    selected = selectedMuscle == muscle,
                    onClick = { onSelectMuscle(if (selectedMuscle == muscle) null else muscle) },
                    label = {
                        Text(
                            text = stringResource(id = muscle.labelRes()),
                            maxLines = 1,
                            softWrap = false,
                        )
                    },
                )
            }
        }
    }
}

internal fun hitTestFrontMuscle(nx: Float, ny: Float): MuscleGroup? {
    val dx = abs(nx - 0.5f)
    return when {
        ny in 0.18f..0.285f && dx in 0.17f..0.30f -> MuscleGroup.FRONT_DELTS
        ny in 0.20f..0.315f && dx <= 0.18f -> MuscleGroup.CHEST
        ny in 0.285f..0.425f && dx in 0.21f..0.33f -> MuscleGroup.BICEPS
        ny in 0.425f..0.58f && dx in 0.23f..0.38f -> MuscleGroup.FOREARMS
        ny in 0.315f..0.50f && dx <= 0.085f -> MuscleGroup.ABS
        ny in 0.315f..0.50f && dx in 0.085f..0.175f -> MuscleGroup.OBLIQUES
        ny in 0.53f..0.70f && dx <= 0.065f -> MuscleGroup.ADDUCTORS
        ny in 0.52f..0.75f && dx in 0.065f..0.21f -> MuscleGroup.QUADS
        ny in 0.76f..0.94f && dx in 0.06f..0.20f -> MuscleGroup.CALVES
        else -> null
    }
}

internal fun hitTestBackMuscle(nx: Float, ny: Float): MuscleGroup? {
    val dx = abs(nx - 0.5f)
    return when {
        ny in 0.15f..0.305f && dx <= 0.155f -> MuscleGroup.UPPER_BACK
        ny in 0.18f..0.285f && dx in 0.155f..0.30f -> MuscleGroup.REAR_DELTS
        ny in 0.24f..0.42f && dx in 0.07f..0.20f -> MuscleGroup.LATS
        ny in 0.39f..0.505f && dx <= 0.09f -> MuscleGroup.LOWER_BACK
        ny in 0.285f..0.425f && dx in 0.21f..0.33f -> MuscleGroup.TRICEPS
        ny in 0.425f..0.58f && dx in 0.23f..0.38f -> MuscleGroup.FOREARMS
        ny in 0.49f..0.61f && dx <= 0.195f -> MuscleGroup.GLUTES
        ny in 0.61f..0.755f && dx <= 0.195f -> MuscleGroup.HAMSTRINGS
        ny in 0.76f..0.94f && dx in 0.06f..0.20f -> MuscleGroup.CALVES
        else -> null
    }
}

@Composable
private fun BodyMuscleFigures(
    figureHeight: Dp,
    silhouetteFill: Color,
    outlineColor: Color,
    colorFor: (Array<out MuscleGroup>) -> Color,
    onTapFront: ((Offset, IntSize) -> Unit)? = null,
    onTapBack: ((Offset, IntSize) -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BodyFigure(
            label = "Face",
            figureHeight = figureHeight,
            modifier = Modifier.weight(1f),
            onTap = onTapFront,
        ) {
            drawHumanSilhouette(silhouetteFill, outlineColor)

            // Shoulders (Front / Side Delts)
            drawMirroredPath(colorFor(arrayOf(MuscleGroup.FRONT_DELTS, MuscleGroup.SIDE_DELTS)), outlineColor) { w, h, m ->
                moveTo(m(0.32f) * w, 0.19f * h)
                cubicTo(m(0.24f) * w, 0.19f * h, m(0.22f) * w, 0.24f * h, m(0.24f) * w, 0.28f * h)
                quadraticTo(m(0.29f) * w, 0.28f * h, m(0.33f) * w, 0.24f * h)
                close()
            }

            // Chest (Pectorals)
            drawMirroredPath(colorFor(arrayOf(MuscleGroup.CHEST)), outlineColor) { w, h, m ->
                moveTo(m(0.49f) * w, 0.22f * h)
                cubicTo(m(0.43f) * w, 0.21f * h, m(0.35f) * w, 0.21f * h, m(0.33f) * w, 0.25f * h)
                cubicTo(m(0.33f) * w, 0.30f * h, m(0.41f) * w, 0.31f * h, m(0.49f) * w, 0.30f * h)
                close()
            }

            // Biceps
            drawMirroredPath(colorFor(arrayOf(MuscleGroup.BICEPS)), outlineColor) { w, h, m ->
                moveTo(m(0.24f) * w, 0.29f * h)
                cubicTo(m(0.20f) * w, 0.32f * h, m(0.20f) * w, 0.39f * h, m(0.23f) * w, 0.42f * h)
                cubicTo(m(0.27f) * w, 0.41f * h, m(0.28f) * w, 0.33f * h, m(0.27f) * w, 0.29f * h)
                close()
            }

            // Forearms
            drawMirroredPath(colorFor(arrayOf(MuscleGroup.FOREARMS)), outlineColor) { w, h, m ->
                moveTo(m(0.22f) * w, 0.43f * h)
                cubicTo(m(0.18f) * w, 0.46f * h, m(0.16f) * w, 0.52f * h, m(0.17f) * w, 0.56f * h)
                lineTo(m(0.21f) * w, 0.56f * h)
                cubicTo(m(0.23f) * w, 0.51f * h, m(0.25f) * w, 0.46f * h, m(0.24f) * w, 0.43f * h)
                close()
            }

            // Abs (6-pack segmented)
            val absColor = colorFor(arrayOf(MuscleGroup.ABS))
            listOf(0.32f to 0.365f, 0.375f to 0.42f, 0.43f to 0.49f).forEach { (y1, y2) ->
                drawMirroredPath(absColor, outlineColor) { w, h, m ->
                    moveTo(m(0.49f) * w, y1 * h)
                    lineTo(m(0.43f) * w, y1 * h)
                    quadraticTo(m(0.42f) * w, ((y1 + y2) / 2f) * h, m(0.435f) * w, y2 * h)
                    lineTo(m(0.49f) * w, y2 * h)
                    close()
                }
            }

            // Obliques
            drawMirroredPath(colorFor(arrayOf(MuscleGroup.OBLIQUES)), outlineColor) { w, h, m ->
                moveTo(m(0.35f) * w, 0.32f * h)
                cubicTo(m(0.34f) * w, 0.38f * h, m(0.35f) * w, 0.45f * h, m(0.38f) * w, 0.50f * h)
                lineTo(m(0.42f) * w, 0.49f * h)
                cubicTo(m(0.41f) * w, 0.42f * h, m(0.41f) * w, 0.36f * h, m(0.41f) * w, 0.32f * h)
                close()
            }

            // Quadriceps (sculpted teardrop)
            drawMirroredPath(colorFor(arrayOf(MuscleGroup.QUADS)), outlineColor) { w, h, m ->
                moveTo(m(0.35f) * w, 0.53f * h)
                cubicTo(m(0.31f) * w, 0.59f * h, m(0.32f) * w, 0.69f * h, m(0.36f) * w, 0.74f * h)
                lineTo(m(0.43f) * w, 0.74f * h)
                cubicTo(m(0.45f) * w, 0.67f * h, m(0.45f) * w, 0.59f * h, m(0.43f) * w, 0.54f * h)
                close()
            }

            // Adductors
            drawMirroredPath(colorFor(arrayOf(MuscleGroup.ADDUCTORS)), outlineColor) { w, h, m ->
                moveTo(m(0.44f) * w, 0.54f * h)
                lineTo(m(0.485f) * w, 0.55f * h)
                quadraticTo(m(0.47f) * w, 0.64f * h, m(0.445f) * w, 0.69f * h)
                close()
            }

            // Calves (front lateral)
            drawMirroredPath(colorFor(arrayOf(MuscleGroup.CALVES)), outlineColor) { w, h, m ->
                moveTo(m(0.35f) * w, 0.77f * h)
                cubicTo(m(0.32f) * w, 0.81f * h, m(0.33f) * w, 0.87f * h, m(0.36f) * w, 0.92f * h)
                lineTo(m(0.41f) * w, 0.92f * h)
                cubicTo(m(0.43f) * w, 0.87f * h, m(0.43f) * w, 0.81f * h, m(0.41f) * w, 0.77f * h)
                close()
            }
        }

        BodyFigure(
            label = "Dos",
            figureHeight = figureHeight,
            modifier = Modifier.weight(1f),
            onTap = onTapBack,
        ) {
            drawHumanSilhouette(silhouetteFill, outlineColor)

            // Rear Delts
            drawMirroredPath(colorFor(arrayOf(MuscleGroup.REAR_DELTS, MuscleGroup.SIDE_DELTS)), outlineColor) { w, h, m ->
                moveTo(m(0.32f) * w, 0.19f * h)
                cubicTo(m(0.24f) * w, 0.19f * h, m(0.22f) * w, 0.24f * h, m(0.24f) * w, 0.28f * h)
                quadraticTo(m(0.29f) * w, 0.28f * h, m(0.33f) * w, 0.24f * h)
                close()
            }

            // Traps & Upper Back
            drawPathFilledAndStroked(colorFor(arrayOf(MuscleGroup.UPPER_BACK)), outlineColor) { w, h ->
                moveTo(0.46f * w, 0.16f * h)
                lineTo(0.54f * w, 0.16f * h)
                lineTo(0.65f * w, 0.22f * h)
                quadraticTo(0.58f * w, 0.30f * h, 0.50f * w, 0.32f * h)
                quadraticTo(0.42f * w, 0.30f * h, 0.35f * w, 0.22f * h)
                close()
            }

            // Lats (V-taper)
            drawMirroredPath(colorFor(arrayOf(MuscleGroup.LATS)), outlineColor) { w, h, m ->
                moveTo(m(0.33f) * w, 0.25f * h)
                cubicTo(m(0.32f) * w, 0.31f * h, m(0.34f) * w, 0.38f * h, m(0.40f) * w, 0.42f * h)
                lineTo(m(0.48f) * w, 0.39f * h)
                quadraticTo(m(0.44f) * w, 0.31f * h, m(0.36f) * w, 0.24f * h)
                close()
            }

            // Lower Back
            drawPathFilledAndStroked(colorFor(arrayOf(MuscleGroup.LOWER_BACK)), outlineColor) { w, h ->
                moveTo(0.43f * w, 0.40f * h)
                lineTo(0.57f * w, 0.40f * h)
                quadraticTo(0.56f * w, 0.47f * h, 0.50f * w, 0.50f * h)
                quadraticTo(0.44f * w, 0.47f * h, 0.43f * w, 0.40f * h)
                close()
            }

            // Triceps (horseshoe)
            drawMirroredPath(colorFor(arrayOf(MuscleGroup.TRICEPS)), outlineColor) { w, h, m ->
                moveTo(m(0.24f) * w, 0.29f * h)
                cubicTo(m(0.20f) * w, 0.32f * h, m(0.20f) * w, 0.39f * h, m(0.23f) * w, 0.42f * h)
                cubicTo(m(0.27f) * w, 0.40f * h, m(0.28f) * w, 0.33f * h, m(0.27f) * w, 0.29f * h)
                close()
            }

            // Forearms (back)
            drawMirroredPath(colorFor(arrayOf(MuscleGroup.FOREARMS)), outlineColor) { w, h, m ->
                moveTo(m(0.22f) * w, 0.43f * h)
                cubicTo(m(0.18f) * w, 0.46f * h, m(0.16f) * w, 0.52f * h, m(0.17f) * w, 0.56f * h)
                lineTo(m(0.21f) * w, 0.56f * h)
                cubicTo(m(0.23f) * w, 0.51f * h, m(0.25f) * w, 0.46f * h, m(0.24f) * w, 0.43f * h)
                close()
            }

            // Glutes
            drawMirroredPath(colorFor(arrayOf(MuscleGroup.GLUTES)), outlineColor) { w, h, m ->
                moveTo(m(0.49f) * w, 0.50f * h)
                lineTo(m(0.36f) * w, 0.49f * h)
                cubicTo(m(0.32f) * w, 0.53f * h, m(0.33f) * w, 0.60f * h, m(0.39f) * w, 0.61f * h)
                quadraticTo(m(0.46f) * w, 0.61f * h, m(0.49f) * w, 0.57f * h)
                close()
            }

            // Hamstrings
            drawMirroredPath(colorFor(arrayOf(MuscleGroup.HAMSTRINGS)), outlineColor) { w, h, m ->
                moveTo(m(0.35f) * w, 0.61f * h)
                cubicTo(m(0.33f) * w, 0.66f * h, m(0.34f) * w, 0.72f * h, m(0.37f) * w, 0.75f * h)
                lineTo(m(0.44f) * w, 0.75f * h)
                cubicTo(m(0.46f) * w, 0.70f * h, m(0.46f) * w, 0.64f * h, m(0.44f) * w, 0.61f * h)
                close()
            }

            // Calves (gastrocnemius diamond)
            drawMirroredPath(colorFor(arrayOf(MuscleGroup.CALVES)), outlineColor) { w, h, m ->
                moveTo(m(0.36f) * w, 0.77f * h)
                cubicTo(m(0.32f) * w, 0.80f * h, m(0.33f) * w, 0.86f * h, m(0.365f) * w, 0.92f * h)
                lineTo(m(0.415f) * w, 0.92f * h)
                cubicTo(m(0.44f) * w, 0.86f * h, m(0.44f) * w, 0.80f * h, m(0.415f) * w, 0.77f * h)
                close()
            }
        }
    }
}

@Composable
private fun BodyFigure(
    label: String,
    figureHeight: Dp,
    modifier: Modifier = Modifier,
    onTap: ((Offset, IntSize) -> Unit)? = null,
    onDraw: DrawScope.() -> Unit,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val canvasModifier = Modifier
            .fillMaxWidth()
            .height(figureHeight)
            .let { base ->
                if (onTap != null) {
                    base.pointerInput(onTap) {
                        detectTapGestures { offset -> onTap(offset, size) }
                    }
                } else {
                    base
                }
            }
        Canvas(
            modifier = canvasModifier,
            onDraw = onDraw,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun DrawScope.drawHumanSilhouette(
    fillColor: Color,
    strokeColor: Color,
) {
    val w = size.width
    val h = size.height

    // Head
    drawOval(
        color = fillColor,
        topLeft = Offset(w * 0.43f, h * 0.03f),
        size = androidx.compose.ui.geometry.Size(w * 0.14f, h * 0.11f),
    )
    drawOval(
        color = strokeColor,
        topLeft = Offset(w * 0.43f, h * 0.03f),
        size = androidx.compose.ui.geometry.Size(w * 0.14f, h * 0.11f),
        style = Stroke(width = 1.5f),
    )

    // Full body contour (neck -> shoulders -> arms -> waist -> hips -> legs)
    val body = Path().apply {
        moveTo(0.46f * w, 0.135f * h)
        lineTo(0.45f * w, 0.17f * h)
        cubicTo(0.38f * w, 0.18f * h, 0.27f * w, 0.185f * h, 0.23f * w, 0.23f * h)
        cubicTo(0.20f * w, 0.31f * h, 0.18f * w, 0.45f * h, 0.15f * w, 0.58f * h)
        quadraticTo(0.16f * w, 0.61f * h, 0.19f * w, 0.60f * h)
        cubicTo(0.23f * w, 0.49f * h, 0.27f * w, 0.37f * h, 0.31f * w, 0.31f * h)
        cubicTo(0.32f * w, 0.39f * h, 0.34f * w, 0.46f * h, 0.32f * w, 0.55f * h)
        cubicTo(0.30f * w, 0.66f * h, 0.32f * w, 0.80f * h, 0.35f * w, 0.94f * h)
        lineTo(0.42f * w, 0.94f * h)
        cubicTo(0.44f * w, 0.80f * h, 0.46f * w, 0.68f * h, 0.49f * w, 0.56f * h)
        lineTo(0.51f * w, 0.56f * h)
        cubicTo(0.54f * w, 0.68f * h, 0.56f * w, 0.80f * h, 0.58f * w, 0.94f * h)
        lineTo(0.65f * w, 0.94f * h)
        cubicTo(0.68f * w, 0.80f * h, 0.70f * w, 0.66f * h, 0.68f * w, 0.55f * h)
        cubicTo(0.66f * w, 0.46f * h, 0.68f * w, 0.39f * h, 0.69f * w, 0.31f * h)
        cubicTo(0.73f * w, 0.37f * h, 0.77f * w, 0.49f * h, 0.81f * w, 0.60f * h)
        quadraticTo(0.84f * w, 0.61f * h, 0.85f * w, 0.58f * h)
        cubicTo(0.82f * w, 0.45f * h, 0.80f * w, 0.31f * h, 0.77f * w, 0.23f * h)
        cubicTo(0.73f * w, 0.185f * h, 0.62f * w, 0.18f * h, 0.55f * w, 0.17f * h)
        lineTo(0.54f * w, 0.135f * h)
        close()
    }
    drawPath(body, color = fillColor, style = Fill)
    drawPath(
        body,
        color = strokeColor,
        style = Stroke(width = 1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

private inline fun DrawScope.drawPathFilledAndStroked(
    fillColor: Color,
    strokeColor: Color,
    build: Path.(w: Float, h: Float) -> Unit,
) {
    val path = Path().apply { build(size.width, size.height) }
    drawPath(path, color = fillColor, style = Fill)
    drawPath(path, color = strokeColor, style = Stroke(width = 1.1f, join = StrokeJoin.Round))
}

private inline fun DrawScope.drawMirroredPath(
    fillColor: Color,
    strokeColor: Color,
    build: Path.(w: Float, h: Float, mirror: (Float) -> Float) -> Unit,
) {
    val left = Path().apply { build(size.width, size.height) { x -> x } }
    val right = Path().apply { build(size.width, size.height) { x -> 1f - x } }
    drawPath(left, color = fillColor, style = Fill)
    drawPath(left, color = strokeColor, style = Stroke(width = 1.0f, join = StrokeJoin.Round))
    drawPath(right, color = fillColor, style = Fill)
    drawPath(right, color = strokeColor, style = Stroke(width = 1.0f, join = StrokeJoin.Round))
}
