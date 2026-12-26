package com.cadence.app.ui.screen.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.cadence.app.R
import com.cadence.app.core.format.UnitFormatter
import com.cadence.app.core.model.WeightUnit
import com.cadence.app.domain.usecase.PlateBreakdown
import com.cadence.app.domain.usecase.PlateCalculatorUseCase
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlateCalculatorDialog(
    breakdown: PlateBreakdown,
    weightUnit: WeightUnit,
    onSelectBarWeight: (Double) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "${stringResource(id = R.string.workout_plate_calc_title)} • " +
                    UnitFormatter.formatWeight(breakdown.achievedWeightKg, weightUnit),
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(
                        id = R.string.workout_plate_calc_bar,
                        UnitFormatter.formatWeight(breakdown.barbellWeightKg, weightUnit),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PlateCalculatorUseCase.BAR_WEIGHT_PRESETS_KG.forEach { presetKg ->
                        val label = when {
                            presetKg == 0.0 -> "0 kg"
                            abs(presetKg - 10.0) < 0.01 -> "10 kg (EZ)"
                            else -> "${UnitFormatter.formatDecimal(presetKg, 0)} kg"
                        }
                        FilterChip(
                            selected = abs(breakdown.barbellWeightKg - presetKg) < 0.01,
                            onClick = { onSelectBarWeight(presetKg) },
                            label = { Text(text = label, maxLines = 1, softWrap = false) },
                        )
                    }
                }
                if (breakdown.platesPerSide.isEmpty()) {
                    Text(
                        text = stringResource(id = R.string.workout_plate_calc_bar_only),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        text = stringResource(id = R.string.workout_plate_calc_per_side),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        breakdown.platesPerSide.forEach { item ->
                            AssistChip(
                                onClick = {},
                                label = {
                                    Text(
                                        text = "${item.countPerSide} × ${
                                            UnitFormatter.formatDecimal(item.weightKg, 2)
                                        } kg",
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                },
                            )
                        }
                    }
                }
                if (breakdown.remainderKg > 0.01) {
                    Text(
                        text = stringResource(
                            id = R.string.workout_plate_calc_remainder,
                            UnitFormatter.formatWeight(breakdown.remainderKg, weightUnit),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.action_close))
            }
        },
    )
}
