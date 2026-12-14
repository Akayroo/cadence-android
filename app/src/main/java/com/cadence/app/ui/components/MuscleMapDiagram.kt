package com.cadence.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.cadence.app.core.model.MuscleGroup

/**
 * Schematic front & back muscle highlight diagram for exercise detail cards.
 */
@Composable
fun MuscleMapDiagram(
    primaryMuscle: MuscleGroup,
    secondaryMuscles: List<MuscleGroup>,
    modifier: Modifier = Modifier,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.72f)
    val baseColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val silhouetteColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

    val secondarySet = secondaryMuscles.toSet()

    fun colorFor(vararg groups: MuscleGroup): Color {
        if (primaryMuscle == MuscleGroup.FULL_BODY) return primaryColor
        if (primaryMuscle == MuscleGroup.CARDIO && groups.any { it == MuscleGroup.QUADS || it == MuscleGroup.CALVES }) {
            return primaryColor
        }
        if (groups.any { it == primaryMuscle }) return primaryColor
        if (groups.any { it in secondarySet }) return secondaryColor
        return baseColor
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp),
                ) {
                    drawBodySilhouette(silhouetteColor)
                    // Front delts & side delts
                    drawPairedMuscle(
                        color = colorFor(MuscleGroup.FRONT_DELTS, MuscleGroup.SIDE_DELTS),
                        leftX = 0.25f,
                        topY = 0.20f,
                        width = 0.11f,
                        height = 0.09f,
                    )
                    // Chest
                    drawPairedMuscle(
                        color = colorFor(MuscleGroup.CHEST),
                        leftX = 0.37f,
                        topY = 0.22f,
                        width = 0.12f,
                        height = 0.10f,
                    )
                    // Biceps
                    drawPairedMuscle(
                        color = colorFor(MuscleGroup.BICEPS),
                        leftX = 0.22f,
                        topY = 0.30f,
                        width = 0.08f,
                        height = 0.12f,
                    )
                    // Forearms
                    drawPairedMuscle(
                        color = colorFor(MuscleGroup.FOREARMS),
                        leftX = 0.19f,
                        topY = 0.43f,
                        width = 0.07f,
                        height = 0.13f,
                    )
                    // Abs
                    drawSingleMuscle(
                        color = colorFor(MuscleGroup.ABS),
                        x = 0.43f,
                        y = 0.34f,
                        w = 0.14f,
                        h = 0.16f,
                    )
                    // Obliques
                    drawPairedMuscle(
                        color = colorFor(MuscleGroup.OBLIQUES),
                        leftX = 0.36f,
                        topY = 0.36f,
                        width = 0.06f,
                        height = 0.14f,
                    )
                    // Quads
                    drawPairedMuscle(
                        color = colorFor(MuscleGroup.QUADS),
                        leftX = 0.34f,
                        topY = 0.54f,
                        width = 0.12f,
                        height = 0.21f,
                    )
                    // Adductors
                    drawPairedMuscle(
                        color = colorFor(MuscleGroup.ADDUCTORS),
                        leftX = 0.44f,
                        topY = 0.56f,
                        width = 0.05f,
                        height = 0.15f,
                    )
                    // Calves (front/shin view hint)
                    drawPairedMuscle(
                        color = colorFor(MuscleGroup.CALVES),
                        leftX = 0.36f,
                        topY = 0.77f,
                        width = 0.08f,
                        height = 0.15f,
                    )
                }
                Text(
                    text = "Face",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp),
                ) {
                    drawBodySilhouette(silhouetteColor)
                    // Rear delts & side delts
                    drawPairedMuscle(
                        color = colorFor(MuscleGroup.REAR_DELTS, MuscleGroup.SIDE_DELTS),
                        leftX = 0.25f,
                        topY = 0.20f,
                        width = 0.11f,
                        height = 0.09f,
                    )
                    // Upper back / Traps
                    drawSingleMuscle(
                        color = colorFor(MuscleGroup.UPPER_BACK),
                        x = 0.38f,
                        y = 0.20f,
                        w = 0.24f,
                        h = 0.10f,
                    )
                    // Lats
                    drawPairedMuscle(
                        color = colorFor(MuscleGroup.LATS),
                        leftX = 0.35f,
                        topY = 0.30f,
                        width = 0.12f,
                        height = 0.13f,
                    )
                    // Lower back
                    drawSingleMuscle(
                        color = colorFor(MuscleGroup.LOWER_BACK),
                        x = 0.43f,
                        y = 0.41f,
                        w = 0.14f,
                        h = 0.10f,
                    )
                    // Triceps
                    drawPairedMuscle(
                        color = colorFor(MuscleGroup.TRICEPS),
                        leftX = 0.22f,
                        topY = 0.30f,
                        width = 0.08f,
                        height = 0.12f,
                    )
                    // Forearms (back)
                    drawPairedMuscle(
                        color = colorFor(MuscleGroup.FOREARMS),
                        leftX = 0.19f,
                        topY = 0.43f,
                        width = 0.07f,
                        height = 0.13f,
                    )
                    // Glutes
                    drawPairedMuscle(
                        color = colorFor(MuscleGroup.GLUTES),
                        leftX = 0.35f,
                        topY = 0.51f,
                        width = 0.13f,
                        height = 0.10f,
                    )
                    // Hamstrings
                    drawPairedMuscle(
                        color = colorFor(MuscleGroup.HAMSTRINGS),
                        leftX = 0.35f,
                        topY = 0.62f,
                        width = 0.11f,
                        height = 0.14f,
                    )
                    // Calves
                    drawPairedMuscle(
                        color = colorFor(MuscleGroup.CALVES),
                        leftX = 0.36f,
                        topY = 0.77f,
                        width = 0.09f,
                        height = 0.16f,
                    )
                }
                Text(
                    text = "Dos",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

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

private fun DrawScope.drawBodySilhouette(color: Color) {
    val w = size.width
    val h = size.height
    // Head
    drawOval(
        color = color,
        topLeft = Offset(w * 0.43f, h * 0.04f),
        size = Size(w * 0.14f, h * 0.12f),
    )
    // Neck
    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.46f, h * 0.15f),
        size = Size(w * 0.08f, h * 0.05f),
        cornerRadius = CornerRadius(4f, 4f),
    )
    // Torso outline
    drawRoundRect(
        color = color.copy(alpha = 0.25f),
        topLeft = Offset(w * 0.33f, h * 0.20f),
        size = Size(w * 0.34f, h * 0.32f),
        cornerRadius = CornerRadius(14f, 14f),
    )
}

private fun DrawScope.drawSingleMuscle(
    color: Color,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
) {
    drawRoundRect(
        color = color,
        topLeft = Offset(size.width * x, size.height * y),
        size = Size(size.width * w, size.height * h),
        cornerRadius = CornerRadius(10f, 10f),
    )
}

private fun DrawScope.drawPairedMuscle(
    color: Color,
    leftX: Float,
    topY: Float,
    width: Float,
    height: Float,
) {
    val rightX = 1f - leftX - width
    drawSingleMuscle(color, leftX, topY, width, height)
    drawSingleMuscle(color, rightX, topY, width, height)
}
