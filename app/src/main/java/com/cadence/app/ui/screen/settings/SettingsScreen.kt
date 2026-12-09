package com.cadence.app.ui.screen.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cadence.app.BuildConfig
import com.cadence.app.R
import com.cadence.app.core.format.UnitFormatter
import com.cadence.app.core.model.ThemeMode
import com.cadence.app.core.model.WeightUnit
import kotlin.math.abs

private val WEIGHT_STEP_OPTIONS_KG = listOf(1.25, 2.5, 5.0)

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SettingsSectionCard(title = stringResource(id = R.string.settings_section_appearance)) {
            Text(
                text = stringResource(id = R.string.settings_theme_label),
                style = MaterialTheme.typography.labelLarge,
            )
            val themeModes = ThemeMode.entries
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                themeModes.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = preferences.themeMode == mode,
                        onClick = { viewModel.setThemeMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = themeModes.size,
                        ),
                    ) {
                        Text(
                            text = when (mode) {
                                ThemeMode.DARK -> stringResource(id = R.string.settings_theme_dark)
                                ThemeMode.LIGHT -> stringResource(id = R.string.settings_theme_light)
                                ThemeMode.SYSTEM -> stringResource(id = R.string.settings_theme_system)
                            },
                        )
                    }
                }
            }
        }

        SettingsSectionCard(title = stringResource(id = R.string.settings_section_workout)) {
            Text(
                text = stringResource(id = R.string.settings_weight_unit_label),
                style = MaterialTheme.typography.labelLarge,
            )
            val weightUnits = WeightUnit.entries
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                weightUnits.forEachIndexed { index, unit ->
                    SegmentedButton(
                        selected = preferences.weightUnit == unit,
                        onClick = { viewModel.setWeightUnit(unit) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = weightUnits.size,
                        ),
                    ) {
                        Text(
                            text = when (unit) {
                                WeightUnit.KG -> stringResource(id = R.string.settings_unit_kg)
                                WeightUnit.LBS -> stringResource(id = R.string.settings_unit_lbs)
                            },
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = stringResource(id = R.string.settings_weight_step_label),
                style = MaterialTheme.typography.labelLarge,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WEIGHT_STEP_OPTIONS_KG.forEach { stepKg ->
                    val isSelected = abs(preferences.weightStepKg - stepKg) < 0.01
                    val label = when (preferences.weightUnit) {
                        WeightUnit.KG -> stringResource(
                            id = R.string.settings_weight_step_value_kg,
                            UnitFormatter.formatDecimal(stepKg, maxDecimals = 2),
                        )

                        WeightUnit.LBS -> stringResource(
                            id = R.string.settings_weight_step_value_lbs,
                            UnitFormatter.formatDecimal(UnitFormatter.kgToLbs(stepKg), maxDecimals = 1),
                        )
                    }
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.setWeightStepKg(stepKg) },
                        label = { Text(text = label) },
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.settings_keep_screen_on_title),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = stringResource(id = R.string.settings_keep_screen_on_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = preferences.keepScreenOnDuringWorkout,
                    onCheckedChange = viewModel::setKeepScreenOnDuringWorkout,
                )
            }
        }

        SettingsSectionCard(title = stringResource(id = R.string.settings_section_about)) {
            Text(
                text = stringResource(id = R.string.settings_privacy_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(id = R.string.settings_version_label),
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    text = BuildConfig.VERSION_NAME,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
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
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
