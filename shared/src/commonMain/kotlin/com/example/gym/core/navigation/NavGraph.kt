package com.example.gym.core.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.savedstate.read
import com.example.gym.feature.calendar.CalendarScreen
import com.example.gym.feature.cardio.CardioSelectionScreen
import com.example.gym.feature.cardio.CardioWorkoutScreen
import com.example.gym.feature.dashboard.DashboardScreen
import com.example.gym.feature.settings.SettingsScreen
import com.example.gym.feature.settings.CreateEditRoutineScreen
import com.example.gym.feature.settings.CreateEditCardioScreen
import com.example.gym.feature.strength.StrengthWorkoutScreen
import com.example.gym.feature.strength.StrengthSelectionScreen
import com.example.gym.domain.model.StrengthWorkoutSnapshot

@Composable
fun NavGraph(
    navController: NavHostController,
    scrollResetKeys: Map<String, Int>,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Dashboard.route,
        modifier = modifier,
        enterTransition = { slideInHorizontally(animationSpec = tween(300)) { it } + fadeIn(animationSpec = tween(300)) },
        exitTransition = { scaleOut(targetScale = 0.95f, animationSpec = tween(300)) + fadeOut(animationSpec = tween(300)) },
        popEnterTransition = { scaleIn(initialScale = 0.95f, animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)) },
        popExitTransition = { slideOutHorizontally(animationSpec = tween(300)) { it } + fadeOut(animationSpec = tween(300)) }
    ) {
        composable(
            route = Screen.Dashboard.route,
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) {
            DashboardScreen(
                resetScrollKey = scrollResetKeys[Screen.Dashboard.route] ?: 0,
                onNavigateToStrength = {
                    navController.navigate(Screen.StrengthSelection.route)
                },
                onNavigateToCardio = {
                    navController.navigate(Screen.CardioSelection.route)
                },
                onContinueActiveWorkout = { active ->
                    val route = if (active is StrengthWorkoutSnapshot) {
                        Screen.StrengthWorkout.createRoute(active.routineId)
                    } else {
                        Screen.CardioWorkout.createRoute(active.routineId)
                    }
                    navController.navigate(route) { launchSingleTop = true }
                }
            )
        }

        composable(
            route = Screen.Calendar.route,
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) {
            CalendarScreen(
                resetScrollKey = scrollResetKeys[Screen.Calendar.route] ?: 0
            )
        }

        composable(
            route = Screen.Settings.route,
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) {
            SettingsScreen(
                navController = navController,
                resetScrollKey = scrollResetKeys[Screen.Settings.route] ?: 0,
                onNavigateToCreateRoutine = {
                    navController.navigate(Screen.CreateRoutine.route)
                },
                onNavigateToEditRoutine = { routineId ->
                    navController.navigate(Screen.EditRoutine.createRoute(routineId))
                },
                onNavigateToCreateCardioRoutine = {
                    navController.navigate(Screen.CreateCardioRoutine.route)
                },
                onNavigateToEditCardioRoutine = { routineId ->
                    navController.navigate(Screen.EditCardioRoutine.createRoute(routineId))
                }
            )
        }

        composable(
            route = Screen.CreateRoutine.route
        ) {
            CreateEditRoutineScreen(
                routineId = null,
                onBack = { message ->
                    if (message != null) {
                        navController.previousBackStackEntry?.savedStateHandle?.set("notification", message)
                    }
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.EditRoutine.route
        ) { backStackEntry ->
            val routineId = backStackEntry.arguments?.read { getString("routineId") }
            CreateEditRoutineScreen(
                routineId = routineId,
                onBack = { message ->
                    if (message != null) {
                        navController.previousBackStackEntry?.savedStateHandle?.set("notification", message)
                    }
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.CreateCardioRoutine.route
        ) {
            CreateEditCardioScreen(
                routineId = null,
                onBack = { message ->
                    if (message != null) {
                        navController.previousBackStackEntry?.savedStateHandle?.set("notification", message)
                    }
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.EditCardioRoutine.route
        ) { backStackEntry ->
            val routineId = backStackEntry.arguments?.read { getString("routineId") }
            CreateEditCardioScreen(
                routineId = routineId,
                onBack = { message ->
                    if (message != null) {
                        navController.previousBackStackEntry?.savedStateHandle?.set("notification", message)
                    }
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.StrengthSelection.route
        ) {
            StrengthSelectionScreen(
                onBack = { navController.popBackStack() },
                onSelectRoutine = { routineId ->
                    navController.navigate(Screen.StrengthWorkout.createRoute(routineId))
                }
            )
        }

        composable(
            route = Screen.StrengthWorkout.route
        ) { backStackEntry ->
            val routineId = backStackEntry.arguments?.read { getString("routineId") } ?: ""
            StrengthWorkoutScreen(
                routineId = routineId,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.CardioSelection.route
        ) {
            CardioSelectionScreen(
                onBack = { navController.popBackStack() },
                onStartWorkout = { routineId ->
                    navController.navigate(Screen.CardioWorkout.createRoute(routineId))
                }
            )
        }

        composable(route = Screen.CardioWorkout.route) { backStackEntry ->
            val routineId = backStackEntry.arguments?.read { getString("routineId") } ?: ""
            CardioWorkoutScreen(
                routineId = routineId,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
