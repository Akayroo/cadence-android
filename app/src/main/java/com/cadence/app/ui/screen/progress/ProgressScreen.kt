package com.cadence.app.ui.screen.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cadence.app.R
import com.cadence.app.core.format.UnitFormatter
import com.cadence.app.core.model.OneRmFormula
import com.cadence.app.core.model.RecordType
import com.cadence.app.core.model.WeightUnit
import com.cadence.app.domain.model.BodyMetric
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.PersonalRecord
import com.cadence.app.domain.usecase.EnduranceRecordsSummary
import com.cadence.app.domain.usecase.TrainingLoadStatus
import com.cadence.app.domain.usecase.TrainingLoadSummary
import com.cadence.app.ui.components.CadenceCard
import com.cadence.app.ui.components.CadenceProgressBar
import com.cadence.app.ui.components.CadenceStatTile
import com.cadence.app.ui.model.labelRes
import java.time.LocalDate
import kotlin.math.roundToInt
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottom
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStart
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.lineSeries

@Composable
fun ProgressScreen(
    modifier: Modifier = Modifier,
    viewModel: ProgressViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(text = stringResource(id = R.string.progress_tab_exercises)) },
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(text = stringResource(id = R.string.progress_tab_volume)) },
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text(text = stringResource(id = R.string.progress_tab_body)) },
            )
        }

        when (selectedTab) {
            0 -> ExercisesProgressTab(
                uiState = uiState,
                onSelectExercise = viewModel::selectExercise,
                onSelectFormula = viewModel::selectFormula,
            )

            1 -> WeeklyVolumeTab(uiState = uiState)

            2 -> BodyMetricsTab(
                uiState = uiState,
                onAddBodyMetric = viewModel::addBodyMetric,
                onDeleteBodyMetric = viewModel::deleteBodyMetric,
            )
        }
    }
}

@Composable
private fun ExercisesProgressTab(
    uiState: ProgressUiState,
    onSelectExercise: (String) -> Unit,
    onSelectFormula: (OneRmFormula) -> Unit,
) {
    var showExerciseMenu by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (uiState.stagnationAlerts.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                            )
                            Text(
                                text = stringResource(id = R.string.progress_stagnation_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                        uiState.stagnationAlerts.forEach { alert ->
                            Text(
                                text = stringResource(
                                    id = R.string.progress_stagnation_item,
                                    alert.exerciseName,
                                    alert.sessionsAnalyzed,
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { showExerciseMenu = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = uiState.selectedExercise?.name
                                ?: stringResource(id = R.string.progress_select_exercise),
                        )
                    }
                    DropdownMenu(
                        expanded = showExerciseMenu,
                        onDismissRequest = { showExerciseMenu = false },
                    ) {
                        uiState.exercisesWithData.forEach { exercise ->
                            DropdownMenuItem(
                                text = { Text(text = exercise.name) },
                                onClick = {
                                    showExerciseMenu = false
                                    onSelectExercise(exercise.id)
                                },
                            )
                        }
                    }
                }

                FilterChip(
                    selected = uiState.selectedFormula == OneRmFormula.EPLEY,
                    onClick = { onSelectFormula(OneRmFormula.EPLEY) },
                    label = { Text(text = stringResource(id = R.string.progress_formula_epley)) },
                )
                FilterChip(
                    selected = uiState.selectedFormula == OneRmFormula.BRZYCKI,
                    onClick = { onSelectFormula(OneRmFormula.BRZYCKI) },
                    label = { Text(text = stringResource(id = R.string.progress_formula_brzycki)) },
                )
            }
        }

        item {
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
                        text = stringResource(id = R.string.progress_prs_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (uiState.selectedExerciseRecords.isEmpty()) {
                        Text(
                            text = stringResource(id = R.string.progress_no_prs),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        uiState.selectedExerciseRecords.forEach { pr ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(id = pr.recordType.labelRes()),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = "${formatPrValue(pr, uiState.selectedExercise, uiState.weightUnit)} (${pr.date})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }

        val e1RmValues = uiState.selectedExerciseStats.mapNotNull { it.bestE1RmKg }
        item {
            ChartCard(
                title = stringResource(id = R.string.progress_chart_e1rm),
                seriesData = e1RmValues,
            )
        }

        val tonnageValues = uiState.selectedExerciseStats
            .map { it.totalTonnageKg }
            .filter { it > 0.0 }
        item {
            ChartCard(
                title = stringResource(id = R.string.progress_chart_tonnage),
                seriesData = tonnageValues,
            )
        }

        items(uiState.selectedExerciseStats.reversed(), key = { it.sessionId }) { stats ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(text = stats.date.toString(), style = MaterialTheme.typography.labelLarge)
                    val summaryParts = mutableListOf<String>()
                    stats.bestWeightKg?.let {
                        summaryParts += UnitFormatter.formatWeight(it, uiState.weightUnit)
                    }
                    stats.bestE1RmKg?.let {
                        summaryParts += "e1RM ${UnitFormatter.formatWeight(it, uiState.weightUnit)}"
                    }
                    if (stats.totalTonnageKg > 0.0) {
                        summaryParts += "Vol ${UnitFormatter.formatWeight(stats.totalTonnageKg, uiState.weightUnit)}"
                    }
                    if (stats.totalDistanceMeters > 0.0) {
                        summaryParts += UnitFormatter.formatDistance(stats.totalDistanceMeters)
                    }
                    if (stats.totalDurationSeconds > 0) {
                        summaryParts += UnitFormatter.formatDuration(stats.totalDurationSeconds)
                    }
                    Text(
                        text = summaryParts.joinToString(" • "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyVolumeTab(uiState: ProgressUiState) {
    val maxVolume = (uiState.weeklyMuscleVolume.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(10.0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        uiState.trainingLoad?.let { load ->
            item {
                TrainingLoadCard(load = load)
            }
        }

        uiState.weeklyRecap?.let { recap ->
            item {
                WeeklyRecapCard(recap = recap, weightUnit = uiState.weightUnit)
            }
        }

        if (uiState.activityHeatmap.isNotEmpty()) {
            item {
                ActivityHeatmapCard(days = uiState.activityHeatmap)
            }
        }

        val endurance = uiState.enduranceRecords
        if (endurance != null && endurance.cardioSessionsCount > 0) {
            item {
                EnduranceRecordsCard(records = endurance)
            }
        }

        item {
            Text(
                text = stringResource(id = R.string.progress_weekly_volume_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(id = R.string.progress_weekly_volume_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (uiState.weeklyMuscleVolume.isEmpty()) {
            item {
                Text(
                    text = stringResource(id = R.string.progress_weekly_volume_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(uiState.weeklyMuscleVolume, key = { it.first.name }) { (muscle, sets) ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(id = muscle.labelRes()),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "${UnitFormatter.formatDecimal(sets, 1)} séries",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (sets / maxVolume).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BodyMetricsTab(
    uiState: ProgressUiState,
    onAddBodyMetric: (String, String, String, String, String, String) -> Unit,
    onDeleteBodyMetric: (String) -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val latestTrend = uiState.weightTrendPoints.lastOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Button(
                onClick = { showAddDialog = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(id = R.string.progress_body_add))
            }
        }

        if (latestTrend != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MetricRow(
                            label = stringResource(id = R.string.progress_body_latest_weight),
                            value = UnitFormatter.formatWeight(latestTrend.rawWeightKg, uiState.weightUnit),
                        )
                        MetricRow(
                            label = stringResource(id = R.string.progress_body_ewma),
                            value = UnitFormatter.formatWeight(latestTrend.ewmaKg, uiState.weightUnit),
                        )
                        MetricRow(
                            label = stringResource(id = R.string.progress_body_avg7),
                            value = UnitFormatter.formatWeight(latestTrend.movingAvg7dKg, uiState.weightUnit),
                        )
                        MetricRow(
                            label = stringResource(id = R.string.progress_body_avg14),
                            value = UnitFormatter.formatWeight(latestTrend.movingAvg14dKg, uiState.weightUnit),
                        )
                    }
                }
            }
        }

        item {
            DualWeightChartCard(
                title = stringResource(id = R.string.progress_body_chart_title),
                rawSeries = uiState.weightTrendPoints.map { it.rawWeightKg },
                ewmaSeries = uiState.weightTrendPoints.map { it.ewmaKg },
            )
        }

        if (uiState.dailyKcalHistory.isNotEmpty()) {
            item {
                val avgKcal = uiState.dailyKcalHistory.map { it.second }.average().toInt()
                ChartCard(
                    title = "Apport calorique (30j · moy. $avgKcal kcal)",
                    seriesData = uiState.dailyKcalHistory.map { it.second },
                )
            }
        }

        if (uiState.bodyMetrics.isEmpty()) {
            item {
                Text(
                    text = stringResource(id = R.string.progress_body_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(uiState.bodyMetrics, key = { it.id }) { metric ->
                BodyMetricCard(
                    metric = metric,
                    weightUnit = uiState.weightUnit,
                    onDelete = { onDeleteBodyMetric(metric.id) },
                )
            }
        }
    }

    if (showAddDialog) {
        AddBodyMetricDialog(
            weightUnit = uiState.weightUnit,
            onDismiss = { showAddDialog = false },
            onSave = { w, waist, arm, chest, thigh, calf ->
                showAddDialog = false
                onAddBodyMetric(w, waist, arm, chest, thigh, calf)
            },
        )
    }
}

@Composable
private fun ChartCard(
    title: String,
    seriesData: List<Double>,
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
            if (seriesData.size < 2) {
                Text(
                    text = stringResource(id = R.string.progress_no_chart_data),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val modelProducer = remember { CartesianChartModelProducer() }
                LaunchedEffect(seriesData) {
                    modelProducer.runTransaction {
                        lineSeries {
                            series(seriesData)
                        }
                    }
                }
                CartesianChartHost(
                    chart = rememberCartesianChart(
                        rememberLineCartesianLayer(),
                        startAxis = VerticalAxis.rememberStart(),
                        bottomAxis = HorizontalAxis.rememberBottom(),
                    ),
                    modelProducer = modelProducer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                )
            }
        }
    }
}

@Composable
private fun DualWeightChartCard(
    title: String,
    rawSeries: List<Double>,
    ewmaSeries: List<Double>,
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
            if (rawSeries.size < 2) {
                Text(
                    text = stringResource(id = R.string.progress_no_chart_data),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val modelProducer = remember { CartesianChartModelProducer() }
                LaunchedEffect(rawSeries, ewmaSeries) {
                    modelProducer.runTransaction {
                        lineSeries {
                            series(rawSeries)
                            series(ewmaSeries)
                        }
                    }
                }
                CartesianChartHost(
                    chart = rememberCartesianChart(
                        rememberLineCartesianLayer(),
                        startAxis = VerticalAxis.rememberStart(),
                        bottomAxis = HorizontalAxis.rememberBottom(),
                    ),
                    modelProducer = modelProducer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                )
            }
        }
    }
}

@Composable
private fun TrainingLoadCard(load: TrainingLoadSummary) {
    val statusColor = when (load.status) {
        TrainingLoadStatus.OPTIMAL -> MaterialTheme.colorScheme.primary
        TrainingLoadStatus.HIGH_FATIGUE -> MaterialTheme.colorScheme.error
        TrainingLoadStatus.UNDER_LOAD -> MaterialTheme.colorScheme.secondary
        TrainingLoadStatus.INSUFFICIENT_DATA -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    CadenceCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Charge & Récupération",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "${load.readinessScore}/100",
                style = MaterialTheme.typography.titleMedium,
                color = statusColor,
            )
        }
        CadenceProgressBar(
            progress = load.readinessScore / 100f,
            color = statusColor,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Charge 7j : ${load.acuteLoad7d.toInt()} u.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = load.acwr?.let { "ACWR : ${UnitFormatter.formatDecimal(it, 2)}" } ?: "ACWR : —",
                style = MaterialTheme.typography.labelLarge,
                color = statusColor,
            )
        }
        Text(
            text = load.summaryText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun WeeklyRecapCard(
    recap: WeeklyRecapSummary,
    weightUnit: WeightUnit,
) {
    val sessionsDiff = recap.thisWeekSessions - recap.prevWeekSessions
    val sessionsSub = when {
        sessionsDiff > 0 -> "+$sessionsDiff vs sem. préc."
        sessionsDiff < 0 -> "$sessionsDiff vs sem. préc."
        else -> "= sem. préc."
    }
    val tonnageDiffKg = recap.thisWeekTonnageKg - recap.prevWeekTonnageKg
    val tonnageDiffRounded = (if (weightUnit == WeightUnit.LBS) {
        UnitFormatter.kgToLbs(tonnageDiffKg)
    } else {
        tonnageDiffKg
    }).roundToInt()
    val unitSuffix = if (weightUnit == WeightUnit.LBS) "lb" else "kg"
    val tonnageSub = when {
        tonnageDiffRounded > 0 -> "+$tonnageDiffRounded $unitSuffix"
        tonnageDiffRounded < 0 -> "$tonnageDiffRounded $unitSuffix"
        else -> "= sem. préc."
    }

    CadenceCard {
        Text(
            text = "Récapitulatif hebdomadaire",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CadenceStatTile(
                label = "Séances",
                value = "${recap.thisWeekSessions}",
                subtitle = sessionsSub,
                modifier = Modifier.weight(1f),
            )
            CadenceStatTile(
                label = "Tonnage",
                value = UnitFormatter.formatWeight(recap.thisWeekTonnageKg, weightUnit),
                subtitle = tonnageSub,
                modifier = Modifier.weight(1f),
            )
            CadenceStatTile(
                label = "Séries",
                value = "${recap.thisWeekSets}",
                subtitle = "validées",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ActivityHeatmapCard(
    days: List<Pair<LocalDate, ActivityDayKind>>,
) {
    val weeks = days.chunked(7)
    val strengthColor = MaterialTheme.colorScheme.primary
    val cardioColor = MaterialTheme.colorScheme.secondary
    val hybridColor = MaterialTheme.colorScheme.tertiary
    val emptyColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val dayLabels = listOf("L", "M", "M", "J", "V", "S", "D")

    CadenceCard {
        Text(
            text = "Régularité (12 semaines)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (dayIndex in 0 until 7) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.width(14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = dayLabels[dayIndex],
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    weeks.forEach { week ->
                        val kind = week.getOrNull(dayIndex)?.second ?: ActivityDayKind.NONE
                        val cellColor = when (kind) {
                            ActivityDayKind.STRENGTH -> strengthColor
                            ActivityDayKind.CARDIO -> cardioColor
                            ActivityDayKind.HYBRID -> hybridColor
                            ActivityDayKind.NONE -> emptyColor
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(3.dp))
                                .background(cellColor),
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HeatmapLegendDot(color = strengthColor, label = "Muscu")
            HeatmapLegendDot(color = cardioColor, label = "Cardio")
            HeatmapLegendDot(color = hybridColor, label = "Hybride")
        }
    }
}

@Composable
private fun HeatmapLegendDot(color: Color, label: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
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

@Composable
private fun EnduranceRecordsCard(records: EnduranceRecordsSummary) {
    CadenceCard {
        Text(
            text = "Records Endurance",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CadenceStatTile(
                label = "Volume 30j",
                value = "${UnitFormatter.formatDecimal(records.totalDistanceKm30d, 1)} km",
                subtitle = "${records.cardioSessionsCount} sortie(s)",
                modifier = Modifier.weight(1f),
            )
            CadenceStatTile(
                label = "Plus longue",
                value = records.longestDistanceKm?.let { "${UnitFormatter.formatDecimal(it, 1)} km" } ?: "—",
                modifier = Modifier.weight(1f),
            )
            CadenceStatTile(
                label = "Allure max",
                value = records.bestPaceSecPerKm?.let { "${UnitFormatter.formatDuration(it)}/km" } ?: "—",
                modifier = Modifier.weight(1f),
            )
        }
        if (records.best5kSeconds != null || records.best10kSeconds != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CadenceStatTile(
                    label = "5 km est.",
                    value = records.best5kSeconds?.let { UnitFormatter.formatDuration(it) } ?: "—",
                    modifier = Modifier.weight(1f),
                )
                CadenceStatTile(
                    label = "10 km est.",
                    value = records.best10kSeconds?.let { UnitFormatter.formatDuration(it) } ?: "—",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun MetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun BodyMetricCard(
    metric: BodyMetric,
    weightUnit: WeightUnit,
    onDelete: () -> Unit,
) {
    val parts = mutableListOf<String>()
    metric.weightKg?.let { parts += UnitFormatter.formatWeight(it, weightUnit) }
    metric.waistCm?.let { parts += "Taille ${UnitFormatter.formatDecimal(it, 1)} cm" }
    metric.armCm?.let { parts += "Bras ${UnitFormatter.formatDecimal(it, 1)} cm" }
    metric.chestCm?.let { parts += "Poitrine ${UnitFormatter.formatDecimal(it, 1)} cm" }
    metric.thighCm?.let { parts += "Cuisse ${UnitFormatter.formatDecimal(it, 1)} cm" }
    metric.calfCm?.let { parts += "Mollet ${UnitFormatter.formatDecimal(it, 1)} cm" }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = metric.date.toString(), style = MaterialTheme.typography.labelLarge)
                Text(
                    text = parts.joinToString(" • "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(imageVector = Icons.Filled.DeleteOutline, contentDescription = null)
            }
        }
    }
}

@Composable
private fun AddBodyMetricDialog(
    weightUnit: WeightUnit,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit,
) {
    var weight by remember { mutableStateOf("") }
    var waist by remember { mutableStateOf("") }
    var arm by remember { mutableStateOf("") }
    var chest by remember { mutableStateOf("") }
    var thigh by remember { mutableStateOf("") }
    var calf by remember { mutableStateOf("") }

    val unitSuffix = when (weightUnit) {
        WeightUnit.KG -> stringResource(id = R.string.settings_unit_kg)
        WeightUnit.LBS -> stringResource(id = R.string.settings_unit_lbs)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.progress_body_add)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DecimalInput(
                    value = weight,
                    onValueChange = { weight = it },
                    label = stringResource(id = R.string.progress_body_weight_label, unitSuffix),
                )
                DecimalInput(
                    value = waist,
                    onValueChange = { waist = it },
                    label = stringResource(id = R.string.progress_body_waist_label),
                )
                DecimalInput(
                    value = arm,
                    onValueChange = { arm = it },
                    label = stringResource(id = R.string.progress_body_arm_label),
                )
                DecimalInput(
                    value = chest,
                    onValueChange = { chest = it },
                    label = stringResource(id = R.string.progress_body_chest_label),
                )
                DecimalInput(
                    value = thigh,
                    onValueChange = { thigh = it },
                    label = stringResource(id = R.string.progress_body_thigh_label),
                )
                DecimalInput(
                    value = calf,
                    onValueChange = { calf = it },
                    label = stringResource(id = R.string.progress_body_calf_label),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(weight, waist, arm, chest, thigh, calf) }) {
                Text(text = stringResource(id = R.string.exercise_edit_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun DecimalInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(text = label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

private fun formatPrValue(
    pr: PersonalRecord,
    exercise: Exercise?,
    weightUnit: WeightUnit,
): String = when (pr.recordType) {
    RecordType.ESTIMATED_1RM,
    RecordType.BEST_SET_WEIGHT,
    RecordType.BEST_VOLUME -> UnitFormatter.formatWeight(pr.value, weightUnit)

    RecordType.MAX_REPS -> "${pr.value.toInt()} reps"
    RecordType.BEST_TIME -> UnitFormatter.formatDuration(pr.value.toInt())
    RecordType.BEST_DISTANCE -> UnitFormatter.formatDistance(pr.value)
    RecordType.BEST_PACE -> {
        val paceUnit = exercise?.paceUnit
        if (paceUnit != null && pr.value > 0.0) {
            UnitFormatter.formatPace(1000.0, (1000.0 / pr.value).toInt(), paceUnit) ?: "${pr.value} m/s"
        } else {
            "${UnitFormatter.formatDecimal(pr.value, 2)} m/s"
        }
    }
}
