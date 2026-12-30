package com.cadence.app.ui.screen.workout

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cadence.app.R
import com.cadence.app.core.format.UnitFormatter
import com.cadence.app.core.model.EquipmentCategory
import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.PulleyRatio
import com.cadence.app.core.model.SessionType
import com.cadence.app.core.model.SetType
import com.cadence.app.core.model.WeightEntryMode
import com.cadence.app.core.model.WeightUnit
import com.cadence.app.domain.model.Equipment
import com.cadence.app.domain.model.Exercise
import com.cadence.app.domain.model.ExerciseLog
import com.cadence.app.domain.model.PreviousExercisePerformance
import com.cadence.app.domain.model.SetLog
import com.cadence.app.domain.model.WorkoutSession
import com.cadence.app.domain.timer.RestTimerState
import com.cadence.app.domain.usecase.ExerciseSetupHelper
import com.cadence.app.domain.usecase.PlateCalculatorUseCase
import com.cadence.app.ui.components.CadenceBadgePill
import com.cadence.app.ui.components.CadenceProgressBar
import com.cadence.app.ui.components.ExercisePickerDialog
import com.cadence.app.ui.components.ExerciseQuickOverviewDialog
import com.cadence.app.ui.components.MuscleBreakdownSection
import com.cadence.app.ui.model.labelRes
import com.cadence.app.ui.theme.CadenceMonoLarge
import com.cadence.app.ui.theme.CadenceMonoMedium
import com.cadence.app.ui.theme.CadenceMonoSmall
import com.cadence.app.ui.theme.cadenceSpecularBorder
import com.cadence.app.ui.theme.isCadenceDarkTheme
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.delay

private val GRIP_PRESETS = listOf(
    "Prise neutre",
    "Prise large",
    "Prise serrée",
    "Supination",
    "Pronation",
    "Corde",
    "Barre droite",
    "Barre EZ",
    "Barre V",
    "Poignée D",
    "Sangle",
)

private val FINISH_SESSION_TYPES = listOf(
    SessionType.HYPERTROPHY,
    SessionType.STRENGTH,
    SessionType.HYBRID,
    SessionType.RUNNING,
    SessionType.SWIMMING,
    SessionType.CYCLING,
    SessionType.ENDURANCE,
    SessionType.RECOVERY,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveWorkoutScreen(
    onFinished: (completedSessionId: String?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ActiveWorkoutViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val defaultSessionName = stringResource(id = R.string.workout_default_name)

    var showExercisePicker by remember { mutableStateOf(false) }
    var showMuscleSheet by remember { mutableStateOf(false) }
    var swapTargetLog by remember { mutableStateOf<ExerciseLog?>(null) }
    var pinnedNoteTargetExercise by remember { mutableStateOf<Exercise?>(null) }
    var overviewExercise by remember { mutableStateOf<Exercise?>(null) }
    var showFinishDialog by remember { mutableStateOf(false) }
    var pendingRoutineUpdateSession by remember { mutableStateOf<WorkoutSession?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { }

    LaunchedEffect(Unit) {
        viewModel.ensureSessionStarted(defaultSessionName)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ActiveWorkoutEvent.SessionFinished -> onFinished(event.completedSessionId)
                is ActiveWorkoutEvent.AskRoutineUpdate -> {
                    pendingRoutineUpdateSession = event.completedSession
                }
            }
        }
    }

    val keepScreenOn = uiState.preferences.keepScreenOnDuringWorkout
    DisposableEffect(keepScreenOn) {
        val window = (context as? Activity)?.window
        if (keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            uiState.session?.let { session ->
                ActiveWorkoutLiveStatsBar(
                    startedAt = session.startedAt,
                    completedSetsCount = uiState.completedSetsCount,
                    liveTonnageKg = uiState.liveTonnageKg,
                    workedMusclesCount = uiState.liveMuscleVolume.count { it.value > 0.0 },
                    weightUnit = uiState.preferences.weightUnit,
                    onOpenMuscleSheet = { showMuscleSheet = true },
                )
            }
        },
        bottomBar = {
            ActiveWorkoutBottomBar(
                timerState = uiState.timerState,
                defaultRestSeconds = uiState.preferences.defaultRestSeconds,
                onStartManualTimer = viewModel::startManualTimer,
                onAdd30s = { viewModel.addTimerSeconds(30) },
                onSkipTimer = viewModel::skipTimer,
                onAddExercise = { showExercisePicker = true },
                onFinish = { showFinishDialog = true },
            )
        },
    ) { innerPadding ->
        val logs = uiState.session?.exerciseLogs.orEmpty()
        if (logs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.workout_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(id = R.string.workout_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(logs, key = { it.id }) { log ->
                    val exercise = uiState.exercisesById[log.exerciseId]
                    val isCollapsed = log.id in uiState.collapsedLogIds
                    ExerciseLogCard(
                        log = log,
                        exercise = exercise,
                        equipmentById = uiState.equipmentById,
                        previousPerf = uiState.previousPerformances[log.exerciseId],
                        isCollapsed = isCollapsed,
                        isLivePr = log.exerciseId in uiState.livePrExerciseIds,
                        weightUnit = uiState.preferences.weightUnit,
                        weightStepKg = uiState.preferences.weightStepKg,
                        onToggleCollapse = { viewModel.toggleCollapse(log.id) },
                        onToggleSkip = { viewModel.toggleSkipExercise(log) },
                        onOpenOverview = { exercise?.let { overviewExercise = it } },
                        onSwapSimilar = { swapTargetLog = log },
                        onEditPinnedNote = { exercise?.let { pinnedNoteTargetExercise = it } },
                        onUpdateSetup = { modeOverride, pulleyRatio, grip ->
                            viewModel.updateLogSetup(log, modeOverride, pulleyRatio, grip)
                        },
                        onToggleSuperset = { viewModel.toggleSupersetWithNext(log) },
                        onMoveUp = { viewModel.moveExercise(log.id, -1) },
                        onMoveDown = { viewModel.moveExercise(log.id, 1) },
                        onAddWarmup = { viewModel.generateWarmupSets(log) },
                        onRemove = { viewModel.removeExerciseLog(log.id) },
                        onAddOrCopySet = { viewModel.addOrCopySet(log) },
                        onAdjustWeight = viewModel::adjustWeight,
                        onAdjustReps = viewModel::adjustReps,
                        onAdjustRepsRight = viewModel::adjustRepsRight,
                        onToggleSplitSides = viewModel::toggleSetSplitSides,
                        onSetRir = viewModel::setRir,
                        onSetRirRight = viewModel::setRirRight,
                        onSetType = viewModel::setSetType,
                        onDeleteSet = { setId -> viewModel.deleteSet(setId) },
                        onToggleCompleted = { setLog ->
                            viewModel.toggleSetCompleted(setLog, exercise?.name.orEmpty())
                        },
                        onOpenKeypad = viewModel::openKeypad,
                        onOpenPlateCalc = { w -> viewModel.openPlateCalculator(w, exercise) },
                    )
                }
            }
        }
    }

    overviewExercise?.let { exercise ->
        ExerciseQuickOverviewDialog(
            exercise = exercise,
            equipmentById = uiState.equipmentById,
            onDismiss = { overviewExercise = null },
        )
    }

    pinnedNoteTargetExercise?.let { targetEx ->
        var noteDraft by remember(targetEx.id) { mutableStateOf(targetEx.pinnedNote) }
        AlertDialog(
            onDismissRequest = { pinnedNoteTargetExercise = null },
            title = {
                Text(
                    text = targetEx.name,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            text = {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    label = { Text(text = "Note épinglée (banc, siège, prise…)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.updateExercisePinnedNote(targetEx.id, noteDraft)
                        pinnedNoteTargetExercise = null
                    },
                ) {
                    Text(text = stringResource(id = R.string.exercise_edit_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { pinnedNoteTargetExercise = null }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        )
    }

    uiState.activeKeypadTarget?.let { target ->
        CompactNumericKeypadSheet(
            target = target,
            onDismiss = viewModel::dismissKeypad,
            onCommit = viewModel::commitKeypadValue,
            onCommitRir = viewModel::commitKeypadRir,
        )
    }

    uiState.plateBreakdown?.let { breakdown ->
        PlateCalculatorDialog(
            breakdown = breakdown,
            weightUnit = uiState.preferences.weightUnit,
            onSelectBarWeight = viewModel::updatePlateCalculatorBarWeight,
            onDismiss = viewModel::dismissPlateCalculator,
        )
    }

    if (showMuscleSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showMuscleSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.92f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "Répartition musculaire (en direct)",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                MuscleBreakdownSection(
                    muscleVolumes = uiState.liveMuscleVolume,
                    figureHeight = 320.dp,
                    maxListItems = 16,
                )
            }
        }
    }

    if (showExercisePicker) {
        ExercisePickerDialog(
            title = stringResource(id = R.string.workout_picker_title),
            equipmentById = uiState.equipmentById,
            showAvailableEquipmentFilter = true,
            filterProvider = viewModel::filterPickerExercises,
            onSelect = { exercise ->
                showExercisePicker = false
                viewModel.addExercise(exercise.id)
            },
            onDismiss = { showExercisePicker = false },
        )
    }

    swapTargetLog?.let { targetLog ->
        val targetExercise = uiState.exercisesById[targetLog.exerciseId]
        val suggestions = remember(targetLog.id, uiState.allActiveExercises) {
            if (targetExercise != null) {
                viewModel.getSimilarExercises(targetExercise)
            } else {
                emptyList()
            }
        }
        SwapSimilarBottomSheet(
            suggestions = suggestions,
            equipmentById = uiState.equipmentById,
            onSelect = { replacement ->
                swapTargetLog = null
                viewModel.replaceExercise(targetLog.id, replacement.id)
            },
            onDismiss = { swapTargetLog = null },
        )
    }

    if (showFinishDialog) {
        FinishWorkoutDialog(
            initialSessionType = uiState.inferredSessionType,
            liveMuscleVolume = uiState.liveMuscleVolume,
            onDismiss = { showFinishDialog = false },
            onConfirm = { rpe, fatigue, notes, sessionType ->
                showFinishDialog = false
                viewModel.finishSession(rpe, fatigue, notes, sessionType)
            },
            onCancelSession = {
                showFinishDialog = false
                viewModel.cancelSession()
            },
        )
    }

    pendingRoutineUpdateSession?.let { completedSession ->
        AlertDialog(
            onDismissRequest = {
                pendingRoutineUpdateSession = null
                viewModel.dismissRoutineUpdate(completedSession.id)
            },
            title = { Text(text = stringResource(id = R.string.routine_update_prompt_title)) },
            text = { Text(text = stringResource(id = R.string.routine_update_prompt_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        pendingRoutineUpdateSession = null
                        viewModel.confirmRoutineUpdate(completedSession)
                    },
                ) {
                    Text(text = stringResource(id = R.string.routine_update_prompt_yes))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingRoutineUpdateSession = null
                        viewModel.dismissRoutineUpdate(completedSession.id)
                    },
                ) {
                    Text(text = stringResource(id = R.string.routine_update_prompt_no))
                }
            },
        )
    }
}

@Composable
private fun ActiveWorkoutLiveStatsBar(
    startedAt: Instant,
    completedSetsCount: Int,
    liveTonnageKg: Double,
    workedMusclesCount: Int,
    weightUnit: WeightUnit,
    onOpenMuscleSheet: () -> Unit,
) {
    var elapsedSeconds by remember(startedAt) {
        mutableLongStateOf(Duration.between(startedAt, Instant.now()).seconds.coerceAtLeast(0L))
    }
    LaunchedEffect(startedAt) {
        while (true) {
            elapsedSeconds = Duration.between(startedAt, Instant.now()).seconds.coerceAtLeast(0L)
            delay(1_000L)
        }
    }

    val hours = elapsedSeconds / 3600L
    val minutes = (elapsedSeconds % 3600L) / 60L
    val seconds = elapsedSeconds % 60L
    val chronoText = if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }

    val isDark = isCadenceDarkTheme()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = chronoText,
                    style = CadenceMonoMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            val pillColor = if (workedMusclesCount > 0) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            }
            val pillBorder = if (workedMusclesCount > 0) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(pillColor)
                    .border(1.dp, pillBorder, RoundedCornerShape(50))
                    .clickable(onClick = onOpenMuscleSheet)
                    .padding(horizontal = 11.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccessibilityNew,
                    contentDescription = null,
                    tint = if (workedMusclesCount > 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = if (workedMusclesCount > 0) "Muscles ($workedMusclesCount)" else "Muscles",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (workedMusclesCount > 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Text(
                text = "$completedSetsCount sér. • ${UnitFormatter.formatWeight(liveTonnageKg, weightUnit)}",
                style = CadenceMonoSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
            )
        }
        HorizontalDivider(
            color = if (isDark) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.08f)
            else MaterialTheme.colorScheme.outlineVariant,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseLogCard(
    log: ExerciseLog,
    exercise: Exercise?,
    equipmentById: Map<String, Equipment>,
    previousPerf: PreviousExercisePerformance?,
    isCollapsed: Boolean,
    isLivePr: Boolean,
    weightUnit: WeightUnit,
    weightStepKg: Double,
    onToggleCollapse: () -> Unit,
    onToggleSkip: () -> Unit,
    onOpenOverview: () -> Unit,
    onSwapSimilar: () -> Unit,
    onEditPinnedNote: () -> Unit,
    onUpdateSetup: (WeightEntryMode?, PulleyRatio?, String) -> Unit,
    onToggleSuperset: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onAddWarmup: () -> Unit,
    onRemove: () -> Unit,
    onAddOrCopySet: () -> Unit,
    onAdjustWeight: (SetLog, Double) -> Unit,
    onAdjustReps: (SetLog, Double) -> Unit,
    onAdjustRepsRight: (SetLog, Double) -> Unit,
    onToggleSplitSides: (SetLog) -> Unit,
    onSetRir: (SetLog, Int?) -> Unit,
    onSetRirRight: (SetLog, Int?) -> Unit,
    onSetType: (SetLog, SetType) -> Unit,
    onDeleteSet: (String) -> Unit,
    onToggleCompleted: (SetLog) -> Unit,
    onOpenKeypad: (SetLog, KeypadField, String) -> Unit,
    onOpenPlateCalc: (Double) -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }
    var showModeMenu by remember { mutableStateOf(false) }
    var showGripMenu by remember { mutableStateOf(false) }

    val effectiveMode = log.weightEntryModeOverride ?: exercise?.weightEntryMode ?: WeightEntryMode.TOTAL_LOAD
    val isCardioBlock = ExerciseSetupHelper.isCardioBlockExercise(exercise)
    val isCableExercise = remember(exercise, equipmentById) {
        ExerciseSetupHelper.isCableExercise(exercise, equipmentById)
    }
    val gripConfig = remember(exercise, equipmentById) {
        ExerciseSetupHelper.gripOptionsFor(exercise, equipmentById)
    }
    val supportsPlates = remember(exercise, equipmentById) {
        PlateCalculatorUseCase.supportsPlateCalculator(exercise, equipmentById)
    }
    val trackingType = exercise?.trackingType ?: ExerciseTrackingType.WEIGHT_REPS
    val showsStrengthSetup = !isCardioBlock && (
        trackingType == ExerciseTrackingType.WEIGHT_REPS ||
            trackingType == ExerciseTrackingType.BODYWEIGHT_REPS ||
            trackingType == ExerciseTrackingType.WEIGHTED_BODYWEIGHT ||
            trackingType == ExerciseTrackingType.ASSISTED_BODYWEIGHT
        )

    val allCompleted = log.sets.isNotEmpty() && log.sets.all { it.isCompleted }
    val cardAccentColor = when {
        allCompleted -> MaterialTheme.colorScheme.primary
        log.supersetGroupId != null -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val cardShape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(
                width = 1.dp,
                brush = cadenceSpecularBorder(
                    accentTint = if (allCompleted) MaterialTheme.colorScheme.primary else null,
                ),
                shape = cardShape,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .fillMaxHeight()
                    .background(cardAccentColor),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleCollapse),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = exercise?.name ?: log.exerciseId,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (isLivePr) {
                            CadenceBadgePill(
                                text = "Nouveau PR !",
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                contentColor = MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (log.supersetGroupId != null) {
                            Text(
                                text = stringResource(
                                    id = R.string.workout_badge_superset,
                                    log.supersetGroupId,
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (log.isSkipped) {
                            Text(
                                text = stringResource(id = R.string.workout_badge_skipped),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                    }

                    if (exercise?.pinnedNote?.isNotBlank() == true) {
                        Text(
                            text = "Note : ${exercise.pinnedNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (previousPerf != null) {
                        val summary = formatPreviousSummary(previousPerf, exercise, weightUnit)
                        if (summary.isNotEmpty()) {
                            Text(
                                text = stringResource(
                                    id = R.string.workout_prev_perf,
                                    previousPerf.date.toString(),
                                    summary,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Icon(
                    imageVector = if (isCollapsed) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                    contentDescription = null,
                )

                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(imageVector = Icons.Filled.MoreVert, contentDescription = null)
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(text = "Fiche & démo vidéo") },
                            onClick = {
                                showMenu = false
                                onOpenOverview()
                            },
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(
                                        id = if (log.isSkipped) {
                                            R.string.workout_action_unskip_exercise
                                        } else {
                                            R.string.workout_action_skip_exercise
                                        },
                                    ),
                                )
                            },
                            onClick = {
                                showMenu = false
                                onToggleSkip()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(text = "Note / Réglage machine") },
                            onClick = {
                                showMenu = false
                                onEditPinnedNote()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(text = stringResource(id = R.string.workout_action_swap_similar)) },
                            onClick = {
                                showMenu = false
                                onSwapSimilar()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(text = stringResource(id = R.string.workout_action_toggle_superset)) },
                            onClick = {
                                showMenu = false
                                onToggleSuperset()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(text = stringResource(id = R.string.workout_action_add_warmup)) },
                            onClick = {
                                showMenu = false
                                onAddWarmup()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(text = stringResource(id = R.string.workout_action_move_up)) },
                            onClick = {
                                showMenu = false
                                onMoveUp()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(text = stringResource(id = R.string.workout_action_move_down)) },
                            onClick = {
                                showMenu = false
                                onMoveDown()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(text = stringResource(id = R.string.workout_action_remove_exercise)) },
                            onClick = {
                                showMenu = false
                                onRemove()
                            },
                        )
                    }
                }
            }

            AnimatedVisibility(visible = !isCollapsed && !log.isSkipped) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (showsStrengthSetup) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            // Laterality / Weight entry mode chip
                            Box {
                                val modeLabel = when (effectiveMode) {
                                    WeightEntryMode.TOTAL_LOAD -> "2 mains • Total"
                                    WeightEntryMode.PER_DUMBBELL_BILATERAL -> "2 haltères • /main"
                                    WeightEntryMode.UNILATERAL_PER_SIDE -> "1 bras • /côté"
                                }
                                FilterChip(
                                    selected = effectiveMode != WeightEntryMode.TOTAL_LOAD,
                                    onClick = { showModeMenu = true },
                                    label = {
                                        Text(text = modeLabel, maxLines = 1, softWrap = false)
                                    },
                                )
                                DropdownMenu(
                                    expanded = showModeMenu,
                                    onDismissRequest = { showModeMenu = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(text = "2 mains • Charge totale") },
                                        onClick = {
                                            showModeMenu = false
                                            onUpdateSetup(WeightEntryMode.TOTAL_LOAD, log.pulleyRatio, log.gripVariant)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(text = "2 haltères • Par haltère") },
                                        onClick = {
                                            showModeMenu = false
                                            onUpdateSetup(
                                                WeightEntryMode.PER_DUMBBELL_BILATERAL,
                                                log.pulleyRatio,
                                                log.gripVariant,
                                            )
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(text = "1 bras • Par côté (G & D)") },
                                        onClick = {
                                            showModeMenu = false
                                            onUpdateSetup(
                                                WeightEntryMode.UNILATERAL_PER_SIDE,
                                                log.pulleyRatio,
                                                log.gripVariant,
                                            )
                                        },
                                    )
                                }
                            }

                            // Cable pulley ratio chip (only on cable exercises)
                            if (isCableExercise) {
                                val isDouble = log.pulleyRatio == PulleyRatio.DOUBLE_2_TO_1
                                FilterChip(
                                    selected = isDouble,
                                    onClick = {
                                        val nextRatio = if (isDouble) {
                                            PulleyRatio.SINGLE_1_TO_1
                                        } else {
                                            PulleyRatio.DOUBLE_2_TO_1
                                        }
                                        onUpdateSetup(log.weightEntryModeOverride, nextRatio, log.gripVariant)
                                    },
                                    label = {
                                        Text(
                                            text = if (isDouble) "Poulie 2:1 (double)" else "Poulie 1:1 (mono)",
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    },
                                )
                            }

                            // Grip / attachment chip (shown only when relevant or already set)
                            if (gripConfig != null || log.gripVariant.isNotBlank()) {
                                val options = gripConfig?.options ?: GRIP_PRESETS
                                val placeholder = gripConfig?.chipPlaceholder ?: "Prise…"
                                Box {
                                    FilterChip(
                                        selected = log.gripVariant.isNotBlank(),
                                        onClick = { showGripMenu = true },
                                        label = {
                                            Text(
                                                text = log.gripVariant.ifBlank { placeholder },
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        },
                                    )
                                    DropdownMenu(
                                        expanded = showGripMenu,
                                        onDismissRequest = { showGripMenu = false },
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(text = "Aucune") },
                                            onClick = {
                                                showGripMenu = false
                                                onUpdateSetup(log.weightEntryModeOverride, log.pulleyRatio, "")
                                            },
                                        )
                                        options.forEach { preset ->
                                            DropdownMenuItem(
                                                text = { Text(text = preset) },
                                                onClick = {
                                                    showGripMenu = false
                                                    onUpdateSetup(log.weightEntryModeOverride, log.pulleyRatio, preset)
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (effectiveMode == WeightEntryMode.UNILATERAL_PER_SIDE) {
                            Text(
                                text = "Unilatéral : poids et reps par bras (ex. 14 kg × 12 = 12 G + 12 D)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        } else if (effectiveMode == WeightEntryMode.PER_DUMBBELL_BILATERAL) {
                            Text(
                                text = "Haltères : saisir le poids d’un seul haltère (tonnage ×2)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                        if (isCableExercise && log.pulleyRatio == PulleyRatio.DOUBLE_2_TO_1) {
                            Text(
                                text = "Ratio 2:1 : charge ressentie ≈ moitié de la pile",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                    }

                    if (isCardioBlock) {
                        log.sets.forEach { setLog ->
                            CardioSetCard(
                                setLog = setLog,
                                exercise = exercise,
                                showDelete = log.sets.size > 1,
                                onToggleCompleted = { onToggleCompleted(setLog) },
                                onDelete = { onDeleteSet(setLog.id) },
                                onOpenKeypad = { field, title -> onOpenKeypad(setLog, field, title) },
                            )
                        }
                    } else {
                        log.sets.forEach { setLog ->
                            SetLogRow(
                                setLog = setLog,
                                exercise = exercise,
                                effectiveMode = effectiveMode,
                                pulleyRatio = log.pulleyRatio,
                                supportsPlateCalc = supportsPlates,
                                weightUnit = weightUnit,
                                weightStepKg = weightStepKg,
                                onAdjustWeight = { delta -> onAdjustWeight(setLog, delta) },
                                onAdjustReps = { delta -> onAdjustReps(setLog, delta) },
                                onAdjustRepsRight = { delta -> onAdjustRepsRight(setLog, delta) },
                                onToggleSplitSides = { onToggleSplitSides(setLog) },
                                onSetRir = { rir -> onSetRir(setLog, rir) },
                                onSetRirRight = { rir -> onSetRirRight(setLog, rir) },
                                onSetType = { type -> onSetType(setLog, type) },
                                onDelete = { onDeleteSet(setLog.id) },
                                onToggleCompleted = { onToggleCompleted(setLog) },
                                onOpenKeypad = { field, title -> onOpenKeypad(setLog, field, title) },
                                onOpenPlateCalc = {
                                    val w = setLog.weightKg ?: 20.0
                                    onOpenPlateCalc(w)
                                },
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onAddOrCopySet,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (isCardioBlock) {
                                "+ Ajouter un bloc / intervalle"
                            } else {
                                stringResource(
                                    id = if (log.sets.isNotEmpty()) {
                                        R.string.workout_add_copy_set
                                    } else {
                                        R.string.workout_add_empty_set
                                    },
                                )
                            },
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun SetLogRow(
    setLog: SetLog,
    exercise: Exercise?,
    effectiveMode: WeightEntryMode,
    pulleyRatio: PulleyRatio?,
    supportsPlateCalc: Boolean,
    weightUnit: WeightUnit,
    weightStepKg: Double,
    onAdjustWeight: (Double) -> Unit,
    onAdjustReps: (Double) -> Unit,
    onAdjustRepsRight: (Double) -> Unit,
    onToggleSplitSides: () -> Unit,
    onSetRir: (Int?) -> Unit,
    onSetRirRight: (Int?) -> Unit,
    onSetType: (SetType) -> Unit,
    onDelete: () -> Unit,
    onToggleCompleted: () -> Unit,
    onOpenKeypad: (KeypadField, String) -> Unit,
    onOpenPlateCalc: () -> Unit,
) {
    val trackingType = exercise?.trackingType ?: ExerciseTrackingType.WEIGHT_REPS
    var showSetMenu by remember { mutableStateOf(false) }
    var showRirMenu by remember { mutableStateOf(false) }
    var showRirRightMenu by remember { mutableStateOf(false) }

    val showsWeight = trackingType == ExerciseTrackingType.WEIGHT_REPS ||
        trackingType == ExerciseTrackingType.WEIGHTED_BODYWEIGHT ||
        trackingType == ExerciseTrackingType.ASSISTED_BODYWEIGHT ||
        trackingType == ExerciseTrackingType.WEIGHT_DISTANCE
    val showsReps = trackingType == ExerciseTrackingType.WEIGHT_REPS ||
        trackingType == ExerciseTrackingType.BODYWEIGHT_REPS ||
        trackingType == ExerciseTrackingType.WEIGHTED_BODYWEIGHT ||
        trackingType == ExerciseTrackingType.ASSISTED_BODYWEIGHT
    val showsDuration = trackingType == ExerciseTrackingType.TIME ||
        trackingType == ExerciseTrackingType.DISTANCE_TIME ||
        trackingType == ExerciseTrackingType.WEIGHT_DISTANCE
    val showsDistance = trackingType == ExerciseTrackingType.DISTANCE_TIME ||
        trackingType == ExerciseTrackingType.WEIGHT_DISTANCE

    val isUnilateral = effectiveMode == WeightEntryMode.UNILATERAL_PER_SIDE
    val hasSplit = isUnilateral && (setLog.repsRight != null || setLog.rirRight != null)

    Surface(
        color = if (setLog.isCompleted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        shape = MaterialTheme.shapes.small,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box {
                    val badge = when (setLog.setType) {
                        SetType.NORMAL -> "${setLog.setNumber}"
                        SetType.WARMUP -> "É"
                        SetType.FAILURE -> "${setLog.setNumber}*"
                        SetType.DROP_SET -> "${setLog.setNumber}D"
                        SetType.AMRAP -> "${setLog.setNumber}+"
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .size(width = 34.dp, height = 34.dp)
                            .clickable { showSetMenu = true },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showSetMenu,
                        onDismissRequest = { showSetMenu = false },
                    ) {
                        SetType.entries.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(text = stringResource(id = type.labelRes())) },
                                onClick = {
                                    showSetMenu = false
                                    onSetType(type)
                                },
                            )
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(text = stringResource(id = R.string.action_delete)) },
                            onClick = {
                                showSetMenu = false
                                onDelete()
                            },
                        )
                    }
                }

                if (showsWeight) {
                    val weightLabel = setLog.weightKg?.let { kg ->
                        UnitFormatter.formatWeight(kg, weightUnit)
                    } ?: "—"
                    val headerWeight = stringResource(id = R.string.workout_set_header_weight)
                    CompactValueStepper(
                        label = weightLabel,
                        onDecrement = { onAdjustWeight(-weightStepKg) },
                        onIncrement = { onAdjustWeight(weightStepKg) },
                        onTapValue = { onOpenKeypad(KeypadField.WEIGHT, headerWeight) },
                        modifier = Modifier.weight(1.25f),
                    )
                }

                if (showsReps) {
                    val repsLabel = setLog.reps?.let { r ->
                        val fmt = UnitFormatter.formatReps(r)
                        if (hasSplit) "G $fmt" else "$fmt r"
                    } ?: if (hasSplit) "G —" else "— r"
                    val headerReps = if (hasSplit) "Répétitions (Gauche)" else stringResource(id = R.string.workout_set_header_reps)
                    CompactValueStepper(
                        label = repsLabel,
                        onDecrement = { onAdjustReps(-1.0) },
                        onIncrement = { onAdjustReps(1.0) },
                        onTapValue = { onOpenKeypad(KeypadField.REPS, headerReps) },
                        modifier = Modifier.weight(1f),
                    )
                }

                if (showsDistance) {
                    val distLabel = setLog.distanceMeters?.let { UnitFormatter.formatDistance(it) } ?: "— m"
                    val headerDist = stringResource(id = R.string.workout_set_header_distance)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenKeypad(KeypadField.DISTANCE_METERS, headerDist) },
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = distLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                if (showsDuration) {
                    val durLabel = setLog.durationSeconds?.let { UnitFormatter.formatDuration(it) } ?: "— s"
                    val headerDur = stringResource(id = R.string.workout_set_header_time)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenKeypad(KeypadField.DURATION_SECONDS, headerDur) },
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = durLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // 1-tap RIR selector (0..4)
                Box {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.clickable { showRirMenu = true },
                    ) {
                        Text(
                            text = setLog.rir?.let { if (hasSplit) "RG$it" else "R$it" } ?: "RIR",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = showRirMenu,
                        onDismissRequest = { showRirMenu = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(text = "—") },
                            onClick = {
                                showRirMenu = false
                                onSetRir(null)
                            },
                        )
                        (0..4).forEach { rir ->
                            DropdownMenuItem(
                                text = { Text(text = if (hasSplit) "RIR G $rir" else "RIR $rir") },
                                onClick = {
                                    showRirMenu = false
                                    onSetRir(rir)
                                },
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onToggleCompleted,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = if (setLog.isCompleted) {
                            Icons.Filled.CheckCircle
                        } else {
                            Icons.Filled.RadioButtonUnchecked
                        },
                        contentDescription = null,
                        tint = if (setLog.isCompleted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }

            // Dedicated Right side row when unilateral L/R split is enabled
            if (hasSplit && showsReps) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 40.dp, end = 42.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = "D",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                    val rightLabel = setLog.repsRight?.let { r -> "${UnitFormatter.formatReps(r)} r" } ?: "— r"
                    CompactValueStepper(
                        label = rightLabel,
                        onDecrement = { onAdjustRepsRight(-1.0) },
                        onIncrement = { onAdjustRepsRight(1.0) },
                        onTapValue = { onOpenKeypad(KeypadField.REPS_RIGHT, "Répétitions (Droite)") },
                        modifier = Modifier.weight(1f),
                    )
                    Box {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.clickable { showRirRightMenu = true },
                        ) {
                            Text(
                                text = setLog.rirRight?.let { "RD$it" } ?: "RIR D",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = showRirRightMenu,
                            onDismissRequest = { showRirRightMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(text = "—") },
                                onClick = {
                                    showRirRightMenu = false
                                    onSetRirRight(null)
                                },
                            )
                            (0..4).forEach { rir ->
                                DropdownMenuItem(
                                    text = { Text(text = "RIR D $rir") },
                                    onClick = {
                                        showRirRightMenu = false
                                        onSetRirRight(rir)
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Secondary helper row: Pace, pulley 2:1 effective weight, G/D toggle, Plate calculator
            val paceUnit = exercise?.paceUnit
            val paceText = if (paceUnit != null && setLog.distanceMeters != null && setLog.durationSeconds != null) {
                UnitFormatter.formatPace(setLog.distanceMeters, setLog.durationSeconds, paceUnit)
            } else {
                null
            }
            val effectivePulleyLabel = if (
                showsWeight &&
                pulleyRatio == PulleyRatio.DOUBLE_2_TO_1 &&
                (setLog.weightKg ?: 0.0) > 0.0
            ) {
                "≈ ${UnitFormatter.formatWeight(setLog.weightKg!! * 0.5, weightUnit)} eff."
            } else {
                null
            }
            val showPlateCalcLink = supportsPlateCalc && showsWeight && (setLog.weightKg ?: 0.0) > 0.0
            val showSplitToggle = isUnilateral && showsReps

            if (paceText != null || effectivePulleyLabel != null || showPlateCalcLink || showSplitToggle) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (paceText != null) {
                        Text(
                            text = paceText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                    } else if (effectivePulleyLabel != null) {
                        Text(
                            text = effectivePulleyLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (showSplitToggle) {
                        Text(
                            text = if (hasSplit) "Fusionner G/D" else "Séparer G/D",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (hasSplit) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.secondary
                            },
                            modifier = Modifier.clickable(onClick = onToggleSplitSides),
                        )
                    }
                    if (showPlateCalcLink) {
                        Text(
                            text = stringResource(id = R.string.workout_plate_calc_title),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.clickable(onClick = onOpenPlateCalc),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactValueStepper(
    label: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onTapValue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .size(width = 28.dp, height = 34.dp)
                    .clickable(onClick = onDecrement),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "−",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onTapValue)
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .size(width = 28.dp, height = 34.dp)
                    .clickable(onClick = onIncrement),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "+",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun ActiveWorkoutBottomBar(
    timerState: RestTimerState,
    defaultRestSeconds: Int,
    onStartManualTimer: () -> Unit,
    onAdd30s: () -> Unit,
    onSkipTimer: () -> Unit,
    onAddExercise: () -> Unit,
    onFinish: () -> Unit,
) {
    val isDark = isCadenceDarkTheme()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer),
    ) {
        HorizontalDivider(
            color = if (isDark) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.08f)
            else MaterialTheme.colorScheme.outlineVariant,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (timerState) {
                is RestTimerState.Running -> {
                    val progress = (timerState.remainingSeconds.toFloat() /
                        timerState.totalDurationSeconds.coerceAtLeast(1).toFloat())
                        .coerceIn(0f, 1f)
                    CadenceProgressBar(
                        progress = progress,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = UnitFormatter.formatDuration(timerState.remainingSeconds),
                                style = CadenceMonoLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onAdd30s,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = stringResource(id = R.string.timer_action_add_30s),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                            TextButton(
                                onClick = onSkipTimer,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = stringResource(id = R.string.timer_action_skip),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }

                RestTimerState.Idle -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(
                                id = R.string.timer_idle_label,
                                UnitFormatter.formatDuration(defaultRestSeconds),
                            ),
                            style = CadenceMonoSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(onClick = onStartManualTimer) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(id = R.string.timer_action_start),
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(start = 4.dp),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onAddExercise,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                    Text(
                        text = stringResource(id = R.string.workout_add_exercise),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
                Button(
                    onClick = onFinish,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.workout_finish),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun SwapSimilarBottomSheet(
    suggestions: List<Exercise>,
    equipmentById: Map<String, Equipment>,
    onSelect: (Exercise) -> Unit,
    onDismiss: () -> Unit,
) {
    var previewExercise by remember { mutableStateOf<Exercise?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(0.92f),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(id = R.string.workout_swap_sheet_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(id = R.string.action_close),
                        )
                    }
                }
                if (suggestions.isEmpty()) {
                    Text(
                        text = stringResource(id = R.string.workout_swap_sheet_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(suggestions, key = { it.id }) { exercise ->
                            @OptIn(ExperimentalFoundationApi::class)
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = { onSelect(exercise) },
                                        onLongClick = { previewExercise = exercise },
                                    ),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = exercise.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = stringResource(id = exercise.primaryMuscle.labelRes()) +
                                                " • " + stringResource(id = exercise.movementPattern.labelRes()),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { previewExercise = exercise }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Info,
                                            contentDescription = "Aperçu",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    previewExercise?.let { exercise ->
        ExerciseQuickOverviewDialog(
            exercise = exercise,
            equipmentById = equipmentById,
            onDismiss = { previewExercise = null },
            onSelect = {
                previewExercise = null
                onSelect(exercise)
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FinishWorkoutDialog(
    initialSessionType: SessionType,
    liveMuscleVolume: Map<MuscleGroup, Double>,
    onDismiss: () -> Unit,
    onConfirm: (Double?, Int?, String, SessionType) -> Unit,
    onCancelSession: () -> Unit,
) {
    var selectedSessionType by remember(initialSessionType) { mutableStateOf(initialSessionType) }
    var selectedRpe by remember { mutableStateOf<Int?>(null) }
    var selectedFatigue by remember { mutableStateOf<Int?>(null) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.workout_finish_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (liveMuscleVolume.isNotEmpty()) {
                    Text(
                        text = "Muscles travaillés",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    MuscleBreakdownSection(
                        muscleVolumes = liveMuscleVolume,
                        figureHeight = 140.dp,
                        maxListItems = 5,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                Text(
                    text = "Type de séance",
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FINISH_SESSION_TYPES.forEach { type ->
                        FilterChip(
                            selected = selectedSessionType == type,
                            onClick = { selectedSessionType = type },
                            label = {
                                Text(
                                    text = stringResource(id = type.labelRes()),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            },
                        )
                    }
                }
                Text(
                    text = stringResource(id = R.string.workout_finish_rpe_label),
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    (6..10).forEach { rpe ->
                        FilterChip(
                            selected = selectedRpe == rpe,
                            onClick = { selectedRpe = if (selectedRpe == rpe) null else rpe },
                            label = { Text(text = rpe.toString(), maxLines = 1, softWrap = false) },
                        )
                    }
                }
                Text(
                    text = stringResource(id = R.string.workout_finish_fatigue_label),
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    (1..5).forEach { fatigue ->
                        FilterChip(
                            selected = selectedFatigue == fatigue,
                            onClick = { selectedFatigue = if (selectedFatigue == fatigue) null else fatigue },
                            label = { Text(text = fatigue.toString(), maxLines = 1, softWrap = false) },
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(text = stringResource(id = R.string.workout_finish_notes_label)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = onCancelSession) {
                    Text(
                        text = stringResource(id = R.string.workout_cancel_session),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(selectedRpe?.toDouble(), selectedFatigue, notes, selectedSessionType)
                },
            ) {
                Text(text = stringResource(id = R.string.workout_finish_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.action_cancel))
            }
        },
    )
}

private fun formatPreviousSummary(
    prev: PreviousExercisePerformance,
    exercise: Exercise?,
    weightUnit: WeightUnit,
): String {
    val best = prev.sets.firstOrNull() ?: return ""
    val parts = mutableListOf<String>()
    if (prev.gripVariant.isNotBlank()) {
        parts += prev.gripVariant
    }
    when (prev.pulleyRatio) {
        PulleyRatio.SINGLE_1_TO_1 -> parts += "1:1"
        PulleyRatio.DOUBLE_2_TO_1 -> parts += "2:1"
        null -> Unit
    }
    if (best.weightKg != null) {
        parts += UnitFormatter.formatWeight(best.weightKg, weightUnit)
    }
    val hasSplit = best.repsRight != null || best.rirRight != null
    if (hasSplit) {
        val g = best.reps?.let(UnitFormatter::formatReps) ?: "—"
        val d = best.repsRight?.let(UnitFormatter::formatReps) ?: g
        parts += "G $g / D $d"
    } else if (best.reps != null) {
        parts += "${UnitFormatter.formatReps(best.reps)} reps"
    }
    if (best.distanceMeters != null) {
        parts += UnitFormatter.formatDistance(best.distanceMeters)
    }
    if (best.durationSeconds != null) {
        parts += UnitFormatter.formatDuration(best.durationSeconds)
    }
    if (best.inclinePercent != null) {
        parts += "Incl. ${UnitFormatter.formatDecimal(best.inclinePercent, 1)}%"
    }
    if (best.avgSpeedKmh != null) {
        parts += "${UnitFormatter.formatDecimal(best.avgSpeedKmh, 1)} km/h"
    }
    if (best.machineCalories != null) {
        parts += "${best.machineCalories} kcal"
    }
    if (!hasSplit && best.rir != null) {
        parts += "RIR ${best.rir}"
    }
    if (exercise?.paceUnit != null && best.distanceMeters != null && best.durationSeconds != null) {
        UnitFormatter.formatPace(best.distanceMeters, best.durationSeconds, exercise.paceUnit)
            ?.let { parts += it }
    }
    return parts.joinToString(" × ")
}

@Composable
private fun CardioSetCard(
    setLog: SetLog,
    exercise: Exercise?,
    showDelete: Boolean,
    onToggleCompleted: () -> Unit,
    onDelete: () -> Unit,
    onOpenKeypad: (KeypadField, String) -> Unit,
) {
    val containerColor = if (setLog.isCompleted) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val paceUnit = exercise?.paceUnit
    val paceText = if (paceUnit != null && setLog.distanceMeters != null && setLog.durationSeconds != null) {
        UnitFormatter.formatPace(setLog.distanceMeters, setLog.durationSeconds, paceUnit)
    } else {
        null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .border(1.dp, cadenceSpecularBorder(), RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = if (showDelete) "BLOC #${setLog.setNumber}" else "SÉANCE CARDIO",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
                if (paceText != null) {
                    CadenceBadgePill(
                        text = paceText,
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        contentColor = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showDelete) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Supprimer le bloc",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                IconButton(onClick = onToggleCompleted, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = if (setLog.isCompleted) {
                            Icons.Filled.CheckCircle
                        } else {
                            Icons.Filled.RadioButtonUnchecked
                        },
                        contentDescription = null,
                        tint = if (setLog.isCompleted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }

        // Row 1: Duration & Distance
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CardioMetricInputTile(
                label = "DURÉE",
                value = setLog.durationSeconds?.let { UnitFormatter.formatDuration(it) } ?: "— min",
                onClick = { onOpenKeypad(KeypadField.DURATION_MINUTES, "Durée (minutes)") },
                modifier = Modifier.weight(1f),
            )
            CardioMetricInputTile(
                label = "DISTANCE",
                value = setLog.distanceMeters?.let { UnitFormatter.formatDistance(it) } ?: "— km",
                onClick = { onOpenKeypad(KeypadField.DISTANCE_KM, "Distance (km)") },
                modifier = Modifier.weight(1f),
            )
        }

        // Row 2: Incline & Avg Speed
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CardioMetricInputTile(
                label = "INCLINAISON",
                value = setLog.inclinePercent?.let { "${UnitFormatter.formatDecimal(it, 1)} %" } ?: "— %",
                onClick = { onOpenKeypad(KeypadField.INCLINE_PERCENT, "Inclinaison (%)") },
                modifier = Modifier.weight(1f),
            )
            CardioMetricInputTile(
                label = "VITESSE MOY.",
                value = setLog.avgSpeedKmh?.let { "${UnitFormatter.formatDecimal(it, 1)} km/h" } ?: "— km/h",
                onClick = { onOpenKeypad(KeypadField.AVG_SPEED_KMH, "Vitesse moyenne (km/h)") },
                modifier = Modifier.weight(1f),
            )
        }

        // Row 3: Machine Calories & Avg HR
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CardioMetricInputTile(
                label = "KCAL MACHINE",
                value = setLog.machineCalories?.let { "$it kcal" } ?: "— kcal",
                onClick = { onOpenKeypad(KeypadField.MACHINE_CALORIES, "Calories machine (kcal)") },
                modifier = Modifier.weight(1f),
            )
            CardioMetricInputTile(
                label = "FC MOY.",
                value = setLog.avgHeartRate?.let { "$it bpm" } ?: "— bpm",
                onClick = { onOpenKeypad(KeypadField.AVG_HEART_RATE, "FC moyenne (bpm)") },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun CardioMetricInputTile(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, cadenceSpecularBorder(), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = CadenceMonoMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
