package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.BearDatabase
import com.example.data.preferences.ThemePreferencesRepository
import com.example.data.repository.BearRepository
import com.example.ui.BearTrackerViewModel
import com.example.ui.screens.BearMapScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.HistoryStatsScreen
import com.example.ui.screens.LogBearScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.BearTrackerTheme

private const val ROUTE_CALENDAR = "calendar"
private const val ROUTE_MAP = "map"
private const val ROUTE_HISTORY = "history"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_LOG_BEAR_PATTERN = "log_bear?bearId={bearId}&packedDay={packedDay}"

private data class TopLevelDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topLevelDestinations = listOf(
    TopLevelDestination(
        route = ROUTE_CALENDAR,
        labelRes = R.string.nav_calendar,
        selectedIcon = Icons.Filled.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        testTag = "nav_tab_calendar"
    ),
    TopLevelDestination(
        route = ROUTE_MAP,
        labelRes = R.string.nav_map,
        selectedIcon = Icons.Filled.Map,
        unselectedIcon = Icons.Outlined.Map,
        testTag = "nav_tab_map"
    ),
    TopLevelDestination(
        route = ROUTE_HISTORY,
        labelRes = R.string.nav_history,
        selectedIcon = Icons.Filled.BarChart,
        unselectedIcon = Icons.Outlined.BarChart,
        testTag = "nav_tab_history"
    ),
    TopLevelDestination(
        route = ROUTE_SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_tab_settings"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BearTrackerApp()
        }
    }
}

@Composable
fun BearTrackerApp() {
    val context = LocalContext.current.applicationContext
    val repository = remember(context) {
        val db = BearDatabase.getInstance(context)
        BearRepository(db.bearDao(), db.savedPlaceDao())
    }
    val themePreferences = remember(context) {
        ThemePreferencesRepository(context)
    }
    val viewModel: BearTrackerViewModel = viewModel(
        factory = BearTrackerViewModel.factory(repository, themePreferences)
    )

    val themeSettings by viewModel.themeSettings.collectAsStateWithLifecycle()

    BearTrackerTheme(
        colorTheme = themeSettings.colorTheme,
        darkModePreference = themeSettings.darkMode
    ) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route
        val showTopLevelNav = currentRoute in setOf(
            ROUTE_CALENDAR,
            ROUTE_MAP,
            ROUTE_HISTORY,
            ROUTE_SETTINGS
        )

        fun navigateTopLevel(route: String) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        fun openLogBear(bearId: Long = -1L, packedDay: Int = -1) {
            navController.navigate("log_bear?bearId=$bearId&packedDay=$packedDay")
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
                bottomBar = {
                    if (showTopLevelNav && !useNavigationRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            topLevelDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                ) {
                    if (showTopLevelNav && useNavigationRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            topLevelDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_CALENDAR,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(ROUTE_CALENDAR) {
                            CalendarScreen(
                                viewModel = viewModel,
                                onLogBearClick = { day ->
                                    openLogBear(packedDay = day.toPackedInt())
                                },
                                onEditBearClick = { bearId ->
                                    openLogBear(bearId = bearId)
                                }
                            )
                        }

                        composable(ROUTE_MAP) {
                            BearMapScreen(
                                viewModel = viewModel,
                                onEditBearClick = { bearId ->
                                    openLogBear(bearId = bearId)
                                }
                            )
                        }

                        composable(ROUTE_HISTORY) {
                            HistoryStatsScreen(
                                viewModel = viewModel,
                                onEditBearClick = { bearId ->
                                    openLogBear(bearId = bearId)
                                }
                            )
                        }

                        composable(ROUTE_SETTINGS) {
                            SettingsScreen(viewModel = viewModel)
                        }

                        composable(
                            route = ROUTE_LOG_BEAR_PATTERN,
                            arguments = listOf(
                                navArgument("bearId") {
                                    type = NavType.LongType
                                    defaultValue = -1L
                                },
                                navArgument("packedDay") {
                                    type = NavType.IntType
                                    defaultValue = -1
                                }
                            )
                        ) { entry ->
                            val bearId = entry.arguments?.getLong("bearId")?.takeIf { it > 0L }
                            val packedDay = entry.arguments?.getInt("packedDay")?.takeIf { it > 0 }
                            LogBearScreen(
                                viewModel = viewModel,
                                editBearId = bearId,
                                initialPackedDay = packedDay,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
