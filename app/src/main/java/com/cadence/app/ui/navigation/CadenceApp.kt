package com.cadence.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.cadence.app.R
import com.cadence.app.ui.MainViewModel
import com.cadence.app.ui.theme.CadenceDisplayFont
import com.cadence.app.ui.theme.cadenceSpecularBorder
import com.cadence.app.ui.theme.isCadenceDarkTheme
import com.cadence.app.ui.screen.backup.BackupScreen
import com.cadence.app.ui.screen.equipment.EquipmentScreen
import com.cadence.app.ui.screen.generator.WorkoutGeneratorScreen
import com.cadence.app.ui.screen.exercise.ExerciseDetailScreen
import com.cadence.app.ui.screen.exercise.ExerciseEditScreen
import com.cadence.app.ui.screen.exercise.ExerciseListScreen
import com.cadence.app.ui.screen.garmin.GarminSyncScreen
import com.cadence.app.ui.screen.history.HistoryDetailScreen
import com.cadence.app.ui.screen.history.HistoryScreen
import com.cadence.app.ui.screen.home.HomeScreen
import com.cadence.app.ui.screen.nutrition.BarcodeScannerScreen
import com.cadence.app.ui.screen.nutrition.FoodLibraryScreen
import com.cadence.app.ui.screen.nutrition.MealTemplatesScreen
import com.cadence.app.ui.screen.nutrition.NutritionGoalScreen
import com.cadence.app.ui.screen.nutrition.NutritionInsightsScreen
import com.cadence.app.ui.screen.nutrition.NutritionScreen
import com.cadence.app.ui.screen.nutrition.RecipesScreen
import com.cadence.app.ui.screen.progress.ProgressScreen
import com.cadence.app.ui.screen.routine.RoutineDetailScreen
import com.cadence.app.ui.screen.routine.RoutineListScreen
import com.cadence.app.ui.screen.settings.SettingsScreen
import com.cadence.app.ui.screen.training.TrainingScreen
import com.cadence.app.ui.screen.workout.ActiveWorkoutScreen

private data class TopLevelTab(
    val route: CadenceDestination,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val TopLevelTabs = listOf(
    TopLevelTab(
        route = CadenceDestination.HomeRoute,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
    ),
    TopLevelTab(
        route = CadenceDestination.TrainingRoute,
        labelRes = R.string.nav_training,
        selectedIcon = Icons.Filled.FitnessCenter,
        unselectedIcon = Icons.Outlined.FitnessCenter,
    ),
    TopLevelTab(
        route = CadenceDestination.ProgressRoute,
        labelRes = R.string.nav_progress,
        selectedIcon = Icons.AutoMirrored.Filled.ShowChart,
        unselectedIcon = Icons.AutoMirrored.Outlined.ShowChart,
    ),
    TopLevelTab(
        route = CadenceDestination.NutritionRoute,
        labelRes = R.string.nav_nutrition,
        selectedIcon = Icons.Filled.Restaurant,
        unselectedIcon = Icons.Outlined.Restaurant,
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CadenceApp(
    mainViewModel: MainViewModel = hiltViewModel(),
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val activeSessionName by mainViewModel.activeSessionName.collectAsStateWithLifecycle()
    val showNutritionModule by mainViewModel.showNutritionModule.collectAsStateWithLifecycle()
    val pendingSharedFileUri by mainViewModel.pendingSharedFileUri.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val visibleTabs = if (showNutritionModule) {
        TopLevelTabs
    } else {
        TopLevelTabs.filter { it.route != CadenceDestination.NutritionRoute }
    }

    LaunchedEffect(Unit) {
        mainViewModel.healthSyncMessage.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(pendingSharedFileUri) {
        if (pendingSharedFileUri != null) {
            navController.navigate(CadenceDestination.GarminSyncRoute) {
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(showNutritionModule, currentDestination) {
        if (!showNutritionModule && currentDestination?.hasRoute<CadenceDestination.NutritionRoute>() == true) {
            navController.navigate(CadenceDestination.HomeRoute) {
                popUpTo(navController.graph.findStartDestination().id) {
                    inclusive = false
                }
                launchSingleTop = true
            }
        }
    }

    val isTopLevel = TopLevelTabs.any { currentDestination?.hasRoute(it.route::class) == true } ||
        currentDestination == null
    val isSettingsScreen = currentDestination?.hasRoute<CadenceDestination.SettingsRoute>() == true
    val isActiveWorkoutScreen = currentDestination?.hasRoute<CadenceDestination.ActiveWorkoutRoute>() == true

    val topBarTitleRes = when {
        currentDestination?.hasRoute<CadenceDestination.TrainingRoute>() == true -> R.string.nav_training
        currentDestination?.hasRoute<CadenceDestination.ProgressRoute>() == true -> R.string.nav_progress
        currentDestination?.hasRoute<CadenceDestination.SettingsRoute>() == true -> R.string.nav_settings
        currentDestination?.hasRoute<CadenceDestination.ExerciseListRoute>() == true -> R.string.nav_exercises
        currentDestination?.hasRoute<CadenceDestination.ExerciseDetailRoute>() == true -> R.string.nav_exercise_detail
        currentDestination?.hasRoute<CadenceDestination.EquipmentRoute>() == true -> R.string.nav_equipment
        currentDestination?.hasRoute<CadenceDestination.ActiveWorkoutRoute>() == true -> R.string.nav_active_workout
        currentDestination?.hasRoute<CadenceDestination.HistoryRoute>() == true -> R.string.nav_history
        currentDestination?.hasRoute<CadenceDestination.HistoryDetailRoute>() == true -> R.string.nav_history_detail
        currentDestination?.hasRoute<CadenceDestination.RoutineListRoute>() == true -> R.string.nav_routines
        currentDestination?.hasRoute<CadenceDestination.RoutineDetailRoute>() == true -> R.string.nav_routine_detail
        currentDestination?.hasRoute<CadenceDestination.GarminSyncRoute>() == true -> R.string.nav_garmin
        currentDestination?.hasRoute<CadenceDestination.BackupRoute>() == true -> R.string.nav_backup
        currentDestination?.hasRoute<CadenceDestination.WorkoutGeneratorRoute>() == true -> R.string.nav_workout_generator
        currentDestination?.hasRoute<CadenceDestination.NutritionRoute>() == true -> R.string.nav_nutrition
        currentDestination?.hasRoute<CadenceDestination.FoodLibraryRoute>() == true -> R.string.nav_food_library
        currentDestination?.hasRoute<CadenceDestination.NutritionGoalRoute>() == true -> R.string.nav_nutrition_goals
        currentDestination?.hasRoute<CadenceDestination.MealTemplatesRoute>() == true -> R.string.nav_meal_templates
        currentDestination?.hasRoute<CadenceDestination.RecipesRoute>() == true -> R.string.nav_recipes
        currentDestination?.hasRoute<CadenceDestination.BarcodeScannerRoute>() == true -> R.string.nav_barcode_scanner
        currentDestination?.hasRoute<CadenceDestination.NutritionInsightsRoute>() == true -> R.string.nav_nutrition_insights
        currentDestination?.hasRoute<CadenceDestination.ExerciseEditRoute>() == true -> {
            val editRoute = backStackEntry?.toRoute<CadenceDestination.ExerciseEditRoute>()
            if (editRoute?.exerciseId == null) R.string.nav_exercise_create else R.string.nav_exercise_edit
        }
        else -> R.string.app_name
    }

    val isHomeScreen = currentDestination?.hasRoute<CadenceDestination.HomeRoute>() == true ||
        currentDestination == null
    val isDark = isCadenceDarkTheme()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    if (isHomeScreen) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                            )
                            Text(
                                text = "CADENCE",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = CadenceDisplayFont,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 2.2.sp,
                                    fontSize = 17.sp,
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(id = topBarTitleRes),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
                navigationIcon = {
                    if (!isTopLevel) {
                        Box(
                            modifier = Modifier
                                .padding(start = 12.dp, end = 4.dp)
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .border(1.dp, cadenceSpecularBorder(isDark), CircleShape)
                                .clickable { navController.popBackStack() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(id = R.string.action_back),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                },
                actions = {
                    if (!isSettingsScreen) {
                        Box(
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .border(1.dp, cadenceSpecularBorder(isDark), CircleShape)
                                .clickable {
                                    navController.navigate(CadenceDestination.SettingsRoute) {
                                        launchSingleTop = true
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = stringResource(id = R.string.nav_settings),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (isTopLevel) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    val dockShape = RoundedCornerShape(28.dp)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, cadenceSpecularBorder(isDark), dockShape),
                        shape = dockShape,
                        color = if (isDark) Color(0xFF131923) else Color.White,
                        shadowElevation = 10.dp,
                        tonalElevation = 0.dp,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            visibleTabs.forEach { tab ->
                                val selected = currentDestination?.hasRoute(tab.route::class) == true
                                val activeColor = MaterialTheme.colorScheme.primary
                                val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant
                                val pillShape = RoundedCornerShape(22.dp)

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(pillShape)
                                        .background(
                                            if (selected) activeColor.copy(alpha = 0.14f) else Color.Transparent,
                                        )
                                        .clickable {
                                            navController.navigate(tab.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(id = tab.labelRes),
                                        tint = if (selected) activeColor else inactiveColor,
                                        modifier = Modifier.size(21.dp),
                                    )
                                    Text(
                                        text = stringResource(id = tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.5.sp,
                                            letterSpacing = 0.2.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (selected) activeColor else inactiveColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            if (activeSessionName != null && !isActiveWorkoutScreen) {
                val bannerShape = RoundedCornerShape(16.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(bannerShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.42f),
                            bannerShape,
                        )
                        .clickable {
                            navController.navigate(CadenceDestination.ActiveWorkoutRoute) {
                                launchSingleTop = true
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SÉANCE EN COURS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                letterSpacing = 0.9.sp,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                        )
                        Text(
                            text = activeSessionName!!,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Reprendre",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            NavHost(
                navController = navController,
                startDestination = CadenceDestination.HomeRoute,
                modifier = Modifier.weight(1f),
            ) {
                composable<CadenceDestination.HomeRoute> {
                    HomeScreen(
                        onStartFreeWorkout = {
                            navController.navigate(CadenceDestination.ActiveWorkoutRoute) {
                                launchSingleTop = true
                            }
                        },
                        onOpenNutrition = {
                            navController.navigate(CadenceDestination.NutritionRoute) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                    )
                }
                composable<CadenceDestination.TrainingRoute> {
                    TrainingScreen(
                        onStartOrResumeWorkout = {
                            navController.navigate(CadenceDestination.ActiveWorkoutRoute) {
                                launchSingleTop = true
                            }
                        },
                        onOpenRoutines = {
                            navController.navigate(CadenceDestination.RoutineListRoute) {
                                launchSingleTop = true
                            }
                        },
                        onOpenHistory = {
                            navController.navigate(CadenceDestination.HistoryRoute) {
                                launchSingleTop = true
                            }
                        },
                        onOpenExercises = {
                            navController.navigate(CadenceDestination.ExerciseListRoute) {
                                launchSingleTop = true
                            }
                        },
                        onOpenEquipment = {
                            navController.navigate(CadenceDestination.EquipmentRoute) {
                                launchSingleTop = true
                            }
                        },
                        onOpenGarmin = {
                            navController.navigate(CadenceDestination.GarminSyncRoute) {
                                launchSingleTop = true
                            }
                        },
                        onOpenGenerator = {
                            navController.navigate(CadenceDestination.WorkoutGeneratorRoute) {
                                launchSingleTop = true
                            }
                        },
                    )
                }
                composable<CadenceDestination.ProgressRoute> {
                    ProgressScreen()
                }
                composable<CadenceDestination.SettingsRoute> {
                    SettingsScreen(
                        onOpenBackup = {
                            navController.navigate(CadenceDestination.BackupRoute) {
                                launchSingleTop = true
                            }
                        },
                    )
                }
                composable<CadenceDestination.ExerciseListRoute> {
                    ExerciseListScreen(
                        onOpenDetail = { exerciseId ->
                            navController.navigate(CadenceDestination.ExerciseDetailRoute(exerciseId))
                        },
                        onCreateExercise = {
                            navController.navigate(CadenceDestination.ExerciseEditRoute())
                        },
                        onOpenEquipment = {
                            navController.navigate(CadenceDestination.EquipmentRoute) {
                                launchSingleTop = true
                            }
                        },
                    )
                }
                composable<CadenceDestination.ExerciseDetailRoute> {
                    ExerciseDetailScreen(
                        onEditExercise = { exerciseId ->
                            navController.navigate(CadenceDestination.ExerciseEditRoute(exerciseId))
                        },
                    )
                }
                composable<CadenceDestination.ExerciseEditRoute> {
                    ExerciseEditScreen(
                        onSaved = { navController.popBackStack() },
                    )
                }
                composable<CadenceDestination.EquipmentRoute> {
                    EquipmentScreen()
                }
                composable<CadenceDestination.ActiveWorkoutRoute> {
                    ActiveWorkoutScreen(
                        onFinished = { completedSessionId ->
                            if (completedSessionId != null) {
                                navController.navigate(
                                    CadenceDestination.HistoryDetailRoute(completedSessionId),
                                ) {
                                    popUpTo<CadenceDestination.ActiveWorkoutRoute> {
                                        inclusive = true
                                    }
                                }
                            } else {
                                navController.popBackStack()
                            }
                        },
                    )
                }
                composable<CadenceDestination.HistoryRoute> {
                    HistoryScreen(
                        onOpenDetail = { sessionId ->
                            navController.navigate(CadenceDestination.HistoryDetailRoute(sessionId))
                        },
                    )
                }
                composable<CadenceDestination.HistoryDetailRoute> {
                    HistoryDetailScreen(
                        onDeleted = { navController.popBackStack() },
                        onRepeatStarted = {
                            navController.navigate(CadenceDestination.ActiveWorkoutRoute)
                        },
                    )
                }
                composable<CadenceDestination.RoutineListRoute> {
                    RoutineListScreen(
                        onOpenDetail = { routineId ->
                            navController.navigate(CadenceDestination.RoutineDetailRoute(routineId))
                        },
                    )
                }
                composable<CadenceDestination.RoutineDetailRoute> {
                    RoutineDetailScreen(
                        onWorkoutStarted = {
                            navController.navigate(CadenceDestination.ActiveWorkoutRoute) {
                                launchSingleTop = true
                            }
                        },
                    )
                }
                composable<CadenceDestination.GarminSyncRoute> {
                    GarminSyncScreen(
                        pendingSharedUri = pendingSharedFileUri,
                        onConsumePendingUri = mainViewModel::consumePendingSharedFileUri,
                    )
                }
                composable<CadenceDestination.BackupRoute> {
                    BackupScreen()
                }
                composable<CadenceDestination.WorkoutGeneratorRoute> {
                    WorkoutGeneratorScreen(
                        onWorkoutStarted = {
                            navController.navigate(CadenceDestination.ActiveWorkoutRoute) {
                                launchSingleTop = true
                            }
                        },
                        onRoutineSaved = { routineId ->
                            navController.navigate(CadenceDestination.RoutineDetailRoute(routineId)) {
                                launchSingleTop = true
                            }
                        },
                    )
                }
                composable<CadenceDestination.NutritionRoute> {
                    NutritionScreen(
                        onOpenFoods = {
                            navController.navigate(CadenceDestination.FoodLibraryRoute) {
                                launchSingleTop = true
                            }
                        },
                        onOpenTemplates = {
                            navController.navigate(CadenceDestination.MealTemplatesRoute) {
                                launchSingleTop = true
                            }
                        },
                        onOpenGoals = {
                            navController.navigate(CadenceDestination.NutritionGoalRoute) {
                                launchSingleTop = true
                            }
                        },
                        onOpenRecipes = {
                            navController.navigate(CadenceDestination.RecipesRoute) {
                                launchSingleTop = true
                            }
                        },
                        onOpenScanner = {
                            navController.navigate(CadenceDestination.BarcodeScannerRoute) {
                                launchSingleTop = true
                            }
                        },
                        onOpenInsights = {
                            navController.navigate(CadenceDestination.NutritionInsightsRoute) {
                                launchSingleTop = true
                            }
                        },
                    )
                }
                composable<CadenceDestination.FoodLibraryRoute> {
                    FoodLibraryScreen()
                }
                composable<CadenceDestination.NutritionGoalRoute> {
                    NutritionGoalScreen(
                        onSaved = { navController.popBackStack() },
                    )
                }
                composable<CadenceDestination.MealTemplatesRoute> {
                    MealTemplatesScreen(
                        onTemplateApplied = { navController.popBackStack() },
                    )
                }
                composable<CadenceDestination.RecipesRoute> {
                    RecipesScreen(
                        onRecipeAddedToMeal = { navController.popBackStack() },
                    )
                }
                composable<CadenceDestination.BarcodeScannerRoute> {
                    BarcodeScannerScreen()
                }
                composable<CadenceDestination.NutritionInsightsRoute> {
                    NutritionInsightsScreen()
                }
            }
        }
    }
}
