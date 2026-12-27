package com.cadence.app.ui.screen.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cadence.app.BuildConfig
import com.cadence.app.R
import com.cadence.app.ai.AiMode
import com.cadence.app.core.format.UnitFormatter
import com.cadence.app.core.model.ThemeMode
import com.cadence.app.core.model.WeightUnit
import com.cadence.app.data.preferences.UserPreferences
import com.cadence.app.ui.components.CadenceCard
import com.cadence.app.ui.components.CadenceSectionHeader
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val WEIGHT_STEP_OPTIONS_KG = listOf(1.25, 2.5, 5.0)
private val REST_SECONDS_OPTIONS = listOf(60, 90, 120, 180)
private val BARBELL_OPTIONS_KG = listOf(15.0, 20.0)
private val REMINDER_TIME_OPTIONS = listOf(7 to 30, 12 to 0, 18 to 0, 19 to 30)
private val SETTINGS_BACKUP_DATE_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onOpenBackup: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val aiTestStatus by viewModel.aiTestStatus.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.setWorkoutReminder(
                enabled = true,
                hour = preferences.workoutReminderHour,
                minute = preferences.workoutReminderMinute,
            )
        }
    }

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
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Afficher le module Nutrition",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = "Désactivez pour un mode 100 % sport (onglet et carte Accueil masqués)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = preferences.showNutritionModule,
                    onCheckedChange = viewModel::setShowNutritionModule,
                )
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
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = stringResource(id = R.string.settings_weight_step_label),
                style = MaterialTheme.typography.labelLarge,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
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
                        label = { Text(text = label, maxLines = 1, softWrap = false) },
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

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = stringResource(id = R.string.settings_rest_default_label),
                style = MaterialTheme.typography.labelLarge,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                REST_SECONDS_OPTIONS.forEach { seconds ->
                    FilterChip(
                        selected = preferences.defaultRestSeconds == seconds,
                        onClick = { viewModel.setDefaultRestSeconds(seconds) },
                        label = { Text(text = UnitFormatter.formatDuration(seconds), maxLines = 1, softWrap = false) },
                    )
                }
            }

            Text(
                text = "Séries par défaut (nouvel exo)",
                style = MaterialTheme.typography.labelLarge,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                (1..5).forEach { count ->
                    FilterChip(
                        selected = preferences.defaultSetsPerExercise == count,
                        onClick = { viewModel.setDefaultSetsPerExercise(count) },
                        label = { Text(text = count.toString(), maxLines = 1, softWrap = false) },
                    )
                }
            }

            Text(
                text = stringResource(id = R.string.settings_barbell_weight_label),
                style = MaterialTheme.typography.labelLarge,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                BARBELL_OPTIONS_KG.forEach { barKg ->
                    FilterChip(
                        selected = abs(preferences.barbellWeightKg - barKg) < 0.01,
                        onClick = { viewModel.setBarbellWeightKg(barKg) },
                        label = {
                            Text(
                                text = UnitFormatter.formatWeight(barKg, preferences.weightUnit),
                                maxLines = 1,
                                softWrap = false,
                            )
                        },
                    )
                }
            }

            Text(
                text = stringResource(id = R.string.settings_plates_label),
                style = MaterialTheme.typography.labelLarge,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                UserPreferences.ALL_PLATE_OPTIONS_KG.forEach { plateKg ->
                    val selected = preferences.availablePlatesKg.any { abs(it - plateKg) < 0.01 }
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.togglePlateKg(plateKg) },
                        label = {
                            Text(text = UnitFormatter.formatWeight(plateKg, preferences.weightUnit))
                        },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(id = R.string.settings_timer_sound_title),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Switch(
                    checked = preferences.restTimerSoundEnabled,
                    onCheckedChange = viewModel::setRestTimerSoundEnabled,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(id = R.string.settings_timer_vibration_title),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Switch(
                    checked = preferences.restTimerVibrationEnabled,
                    onCheckedChange = viewModel::setRestTimerVibrationEnabled,
                )
            }
        }

        SettingsSectionCard(title = stringResource(id = R.string.settings_section_reminders)) {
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
                        text = stringResource(id = R.string.settings_reminder_enable_title),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = stringResource(id = R.string.settings_reminder_enable_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = preferences.workoutReminderEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.setWorkoutReminder(
                                enabled = enabled,
                                hour = preferences.workoutReminderHour,
                                minute = preferences.workoutReminderMinute,
                            )
                        }
                    },
                )
            }

            if (preferences.workoutReminderEnabled) {
                Text(
                    text = stringResource(id = R.string.settings_reminder_time_label),
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    REMINDER_TIME_OPTIONS.forEach { (hour, minute) ->
                        val selected = preferences.workoutReminderHour == hour &&
                            preferences.workoutReminderMinute == minute
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.setWorkoutReminder(true, hour, minute) },
                            label = {
                                Text(text = String.format(Locale.US, "%02d:%02d", hour, minute))
                            },
                        )
                    }
                }
            }
        }

        SettingsSectionCard(title = stringResource(id = R.string.settings_section_backup)) {
            Text(
                text = stringResource(id = R.string.settings_backup_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val lastBackupText = preferences.lastBackupAtMillis?.let { millis ->
                val formatted = SETTINGS_BACKUP_DATE_FORMAT.format(
                    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()),
                )
                stringResource(id = R.string.settings_backup_last_date, formatted)
            } ?: stringResource(id = R.string.settings_backup_never)
            Text(
                text = lastBackupText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Button(
                onClick = onOpenBackup,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(id = R.string.settings_backup_open_button))
            }
        }

        SettingsSectionCard(title = stringResource(id = R.string.settings_section_ai)) {
            Text(
                text = stringResource(id = R.string.settings_ai_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            var selectedAiMode by remember { mutableStateOf(preferences.aiMode) }
            var cloudKey by remember { mutableStateOf(preferences.aiCloudApiKey) }
            var cloudModel by remember { mutableStateOf(preferences.aiCloudModel) }
            var localUrl by remember { mutableStateOf(preferences.aiLocalServerUrl) }
            var localModel by remember { mutableStateOf(preferences.aiLocalModel) }

            LaunchedEffect(preferences.aiMode, preferences.aiCloudApiKey, preferences.aiLocalServerUrl) {
                selectedAiMode = preferences.aiMode
                cloudKey = preferences.aiCloudApiKey
                cloudModel = preferences.aiCloudModel
                localUrl = preferences.aiLocalServerUrl
                localModel = preferences.aiLocalModel
            }

            val aiModes = AiMode.entries
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                aiModes.forEach { mode ->
                    FilterChip(
                        selected = selectedAiMode == mode,
                        onClick = {
                            selectedAiMode = mode
                            viewModel.saveAiConfig(mode, cloudKey, cloudModel, localUrl, localModel)
                        },
                        label = {
                            Text(
                                text = when (mode) {
                                    AiMode.DISABLED -> stringResource(id = R.string.settings_ai_disabled)
                                    AiMode.CLOUD_API -> stringResource(id = R.string.settings_ai_cloud)
                                    AiMode.REMOTE_LOCAL -> stringResource(id = R.string.settings_ai_local)
                                },
                                maxLines = 1,
                                softWrap = false,
                            )
                        },
                    )
                }
            }

            if (selectedAiMode == AiMode.CLOUD_API) {
                OutlinedTextField(
                    value = cloudKey,
                    onValueChange = { cloudKey = it },
                    label = { Text(text = stringResource(id = R.string.settings_ai_cloud_key_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = cloudModel,
                    onValueChange = { cloudModel = it },
                    label = { Text(text = stringResource(id = R.string.settings_ai_model_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else if (selectedAiMode == AiMode.REMOTE_LOCAL) {
                OutlinedTextField(
                    value = localUrl,
                    onValueChange = { localUrl = it },
                    label = { Text(text = stringResource(id = R.string.settings_ai_local_url_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = localModel,
                    onValueChange = { localModel = it },
                    label = { Text(text = stringResource(id = R.string.settings_ai_model_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (selectedAiMode != AiMode.DISABLED) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            viewModel.saveAiConfig(
                                selectedAiMode,
                                cloudKey,
                                cloudModel,
                                localUrl,
                                localModel,
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(id = R.string.settings_ai_save_button))
                    }
                    OutlinedButton(
                        onClick = viewModel::testAiWeeklySummary,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(id = R.string.settings_ai_test_button))
                    }
                }
            }

            aiTestStatus?.let { status ->
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        SettingsSectionCard(title = stringResource(id = R.string.settings_section_updates)) {
            var githubToken by remember { mutableStateOf(preferences.githubUpdateToken) }
            LaunchedEffect(preferences.githubUpdateToken) {
                githubToken = preferences.githubUpdateToken
            }
            OutlinedTextField(
                value = githubToken,
                onValueChange = { githubToken = it },
                label = { Text(text = stringResource(id = R.string.settings_update_token_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(
                onClick = { viewModel.checkForUpdate(githubToken) },
                enabled = !updateState.isChecking && !updateState.isDownloading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(id = R.string.settings_update_check_button),
                    maxLines = 1,
                    softWrap = false,
                )
            }
            if (updateState.isChecking) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            if (updateState.isDownloading) {
                LinearProgressIndicator(
                    progress = { (updateState.downloadProgressPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            updateState.statusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            val info = updateState.updateInfo
            if (info != null && info.isUpdateAvailable) {
                Button(
                    onClick = { viewModel.downloadAndInstallUpdate(githubToken) },
                    enabled = !updateState.isDownloading,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(
                            id = R.string.settings_update_install_button,
                            info.tagName,
                        ),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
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
    CadenceCard(contentSpacing = 12.dp) {
        CadenceSectionHeader(
            title = title,
            dotColor = MaterialTheme.colorScheme.primary,
        )
        content()
    }
}
