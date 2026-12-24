package com.bharath.homeforge.ui

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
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
import com.bharath.homeforge.LaunchRequest
import com.bharath.homeforge.data.HealthSync
import com.bharath.homeforge.data.UserPrefsRepository
import com.bharath.homeforge.reminders.ReminderScheduler
import com.bharath.homeforge.ui.screens.ActiveWorkoutBanner
import com.bharath.homeforge.ui.screens.CalendarScreen
import com.bharath.homeforge.ui.screens.CheckInScreen
import com.bharath.homeforge.ui.screens.CreditsScreen
import com.bharath.homeforge.ui.screens.ExerciseDetailScreen
import com.bharath.homeforge.ui.screens.HistoryScreen
import com.bharath.homeforge.ui.screens.LogScreen
import com.bharath.homeforge.ui.screens.OnboardingScreen
import com.bharath.homeforge.ui.screens.ProgressScreen
import com.bharath.homeforge.ui.screens.RoutinesScreen
import com.bharath.homeforge.ui.screens.SettingsScreen
import com.bharath.homeforge.ui.screens.WorkoutEditorScreen

private const val HISTORY_ROUTE = "history"
private const val EXERCISE_ROUTE = "exercise"
private const val CREDITS_ROUTE = "credits"
private const val CALENDAR_ROUTE = "calendar"
private const val CHECK_IN_ROUTE = "check_in"
private const val EDITOR_ROUTE = "workout"

private enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    Log("log", "Today", Icons.Filled.Today),
    Routines("routines", "Plan", Icons.Filled.FitnessCenter),
    Progress("progress", "Progress", Icons.AutoMirrored.Filled.ShowChart),
    Settings("settings", "Settings", Icons.Filled.Settings),
}

@Composable
fun HomeForgeApp(request: LaunchRequest?, onRequestHandled: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    var showOnboarding by remember { mutableStateOf(!prefs.getBoolean("onboarded", false)) }
    var startRoute by remember { mutableStateOf(Tab.Log.route) }

    // Again when the training days change, which a new plan does too.
    val trainingDays = UserPrefsRepository.get(context).userPrefs.collectAsStateWithLifecycle().value.trainingDays
    LaunchedEffect(trainingDays) { ReminderScheduler.schedule(context) }

    if (showOnboarding) {
        OnboardingScreen(
            onDone = { openSettings, goal, program, level ->
                UserPrefsRepository.get(context).apply {
                    update { it.copy(goal = goal, level = level, lastAnnouncedLevel = level) }
                    choosePlan(program)
                }
                prefs.edit().putBoolean("onboarded", true).apply()
                if (openSettings) startRoute = Tab.Settings.route
                showOnboarding = false
            },
        )
    } else {
        // Created here, outside the NavHost, so every screen shares the one running workout.
        val logVm: LogViewModel = viewModel()
        val userPrefs by logVm.userPrefs.collectAsStateWithLifecycle()
        WorkoutDimmer(
            active = logVm.workout != null,
            keepOn = logVm.workout?.pausedAt == null,
            dimAfterSeconds = userPrefs.dimAfterSeconds,
            wakeKey = Triple(logVm.restRemaining == 0, logVm.workSet, logVm.workPreparing),
        ) {
            MainScaffold(startRoute, logVm, request, onRequestHandled)
        }
    }
}

@Composable
private fun MainScaffold(startRoute: String, logVm: LogViewModel, request: LaunchRequest?, onRequestHandled: () -> Unit) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val openTab: (Tab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    // Not openTab: restoring the tab's saved stack could reopen an exercise page on top of it.
    val showWorkout: () -> Unit = {
        if (!navController.popBackStack(Tab.Log.route, inclusive = false)) {
            navController.navigate(Tab.Log.route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
            }
        }
    }

    // From the widget or a notification. Waits for the first screen, because the graph isn't set before that.
    val ready = backStackEntry != null
    LaunchedEffect(request, ready) {
        if (request == null || !ready) return@LaunchedEffect
        when (request) {
            LaunchRequest.START_WORKOUT -> {
                showWorkout()
                logVm.startNext()
            }
            LaunchRequest.CHECK_IN -> navController.navigate(CHECK_IN_ROUTE) { launchSingleTop = true }
        }
        onRequestHandled()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    tonalElevation = 0.dp,
                ) {
                    Tab.entries.forEach { tab ->
                        val selected = currentRoute == tab.route ||
                            (tab == Tab.Progress && currentRoute == HISTORY_ROUTE)
                        NavigationBarItem(
                            selected = selected,
                            onClick = { openTab(tab) },
                            icon = {
                                Icon(
                                    tab.icon,
                                    contentDescription = tab.label,
                                    modifier = Modifier.size(24.dp),
                                )
                            },
                            label = {
                                Text(
                                    tab.label,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            val activeWorkout = logVm.workout
            if (activeWorkout != null && currentRoute != Tab.Log.route) {
                ActiveWorkoutBanner(
                    workout = activeWorkout,
                    restRemaining = logVm.restRemaining,
                    onClick = showWorkout,
                )
            }
            NavHost(
                navController = navController,
                startDestination = startRoute,
                modifier = Modifier.weight(1f),
            ) {
                composable(Tab.Routines.route) {
                    RoutinesScreen(
                        onOpenExercise = { navController.navigate("$EXERCISE_ROUTE/${Uri.encode(it)}") },
                        onOpenCalendar = { navController.navigate(CALENDAR_ROUTE) },
                        onEditWorkout = { navController.navigate("$EDITOR_ROUTE/${it ?: 0L}") },
                        // Null while a workout is running: only one at a time.
                        onStartWorkout = if (logVm.workout != null) {
                            null
                        } else {
                            {
                                showWorkout()
                                logVm.startCustom(it)
                            }
                        },
                    )
                }
                composable(Tab.Log.route) {
                    LogScreen(
                        onOpenExercise = { navController.navigate("$EXERCISE_ROUTE/${Uri.encode(it)}") },
                        onOpenCalendar = { navController.navigate(CALENDAR_ROUTE) },
                        onOpenCheckIn = { navController.navigate(CHECK_IN_ROUTE) },
                        vm = logVm,
                    )
                }
                composable(Tab.Progress.route) {
                    ProgressScreen(
                        onOpenHistory = { navController.navigate(HISTORY_ROUTE) },
                        onOpenCheckIn = { navController.navigate(CHECK_IN_ROUTE) },
                    )
                }
                composable(Tab.Settings.route) {
                    SettingsScreen(onOpenCredits = { navController.navigate(CREDITS_ROUTE) })
                }
                composable(HISTORY_ROUTE) {
                    HistoryScreen(onBack = { navController.popBackStack() })
                }
                composable(
                    route = "$EXERCISE_ROUTE/{name}",
                    arguments = listOf(navArgument("name") { type = NavType.StringType }),
                ) { entry ->
                    ExerciseDetailScreen(
                        name = entry.arguments?.getString("name").orEmpty(),
                        bodyWeightKg = HealthSync.savedBodyWeight(LocalContext.current),
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(CHECK_IN_ROUTE) {
                    CheckInScreen(onBack = { navController.popBackStack() })
                }
                composable(
                    route = "$EDITOR_ROUTE/{${WorkoutEditorViewModel.ARG_ID}}",
                    arguments = listOf(navArgument(WorkoutEditorViewModel.ARG_ID) { type = NavType.LongType }),
                ) {
                    WorkoutEditorScreen(onBack = { navController.popBackStack() })
                }
                composable(CREDITS_ROUTE) {
                    CreditsScreen(onBack = { navController.popBackStack() })
                }
                composable(CALENDAR_ROUTE) {
                    CalendarScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}
