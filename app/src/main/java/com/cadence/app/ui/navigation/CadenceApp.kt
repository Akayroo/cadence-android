package com.cadence.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.cadence.app.R
import com.cadence.app.ui.screen.home.HomeScreen
import com.cadence.app.ui.screen.progress.ProgressScreen
import com.cadence.app.ui.screen.settings.SettingsScreen
import com.cadence.app.ui.screen.training.TrainingScreen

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
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CadenceApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isSettingsScreen = currentDestination?.hasRoute<CadenceDestination.SettingsRoute>() == true

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(text = stringResource(id = titleResFor(currentDestination)))
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
                navigationIcon = {
                    if (isSettingsScreen) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(id = R.string.action_back),
                            )
                        }
                    }
                },
                actions = {
                    if (!isSettingsScreen) {
                        IconButton(
                            onClick = {
                                navController.navigate(CadenceDestination.SettingsRoute) {
                                    launchSingleTop = true
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = stringResource(id = R.string.nav_settings),
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!isSettingsScreen) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                ) {
                    TopLevelTabs.forEach { tab ->
                        val selected = currentDestination?.hasRoute(tab.route::class) == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(id = tab.labelRes),
                                )
                            },
                            label = {
                                Text(text = stringResource(id = tab.labelRes))
                            },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = CadenceDestination.HomeRoute,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable<CadenceDestination.HomeRoute> {
                HomeScreen()
            }
            composable<CadenceDestination.TrainingRoute> {
                TrainingScreen()
            }
            composable<CadenceDestination.ProgressRoute> {
                ProgressScreen()
            }
            composable<CadenceDestination.SettingsRoute> {
                SettingsScreen()
            }
        }
    }
}

@StringRes
private fun titleResFor(destination: NavDestination?): Int = when {
    destination?.hasRoute<CadenceDestination.TrainingRoute>() == true -> R.string.nav_training
    destination?.hasRoute<CadenceDestination.ProgressRoute>() == true -> R.string.nav_progress
    destination?.hasRoute<CadenceDestination.SettingsRoute>() == true -> R.string.nav_settings
    else -> R.string.app_name
}
