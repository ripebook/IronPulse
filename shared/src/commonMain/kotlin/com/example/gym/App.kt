package com.example.gym

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.gym.core.components.GymBottomBar
import com.example.gym.core.navigation.NavGraph
import com.example.gym.core.navigation.Screen
import com.example.gym.core.navigation.WorkoutLaunchRequest
import com.example.gym.core.theme.GymTheme
import com.example.gym.core.util.LocalStrings
import com.example.gym.core.util.Strings
import com.example.gym.domain.repository.WorkoutRepository
import com.example.gym.domain.repository.ActiveWorkoutRepository
import com.example.gym.domain.model.StrengthWorkoutSnapshot
import org.koin.compose.koinInject
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.CompositionLocalProvider

private val bottomNavRoutes = setOf(
    Screen.Dashboard.route,
    Screen.Calendar.route,
    Screen.Settings.route
)

@Composable
fun App() {
    val workoutRepository = koinInject<WorkoutRepository>()
    val activeWorkoutRepository = koinInject<ActiveWorkoutRepository>()
    val language by workoutRepository.getAppLanguage().collectAsState(initial = "es")
    val strings = remember(language) {
        if (language == "en") Strings.English else Strings.Spanish
    }

    CompositionLocalProvider(LocalStrings provides strings) {
        GymTheme {
            val navController = rememberNavController()
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route
            val showBottomBar = currentRoute in bottomNavRoutes
            val activeWorkout by activeWorkoutRepository.observe().collectAsState()
            val requestedSessionId by WorkoutLaunchRequest.sessionId.collectAsState()

            LaunchedEffect(requestedSessionId, activeWorkout?.sessionId) {
                val requested = requestedSessionId ?: return@LaunchedEffect
                val active = activeWorkout?.takeIf { it.sessionId == requested } ?: return@LaunchedEffect
                val route = if (active is StrengthWorkoutSnapshot) {
                    Screen.StrengthWorkout.createRoute(active.routineId)
                } else {
                    Screen.CardioWorkout.createRoute(active.routineId)
                }
                navController.navigate(route) { launchSingleTop = true }
                WorkoutLaunchRequest.consume(requested)
            }

            val scrollResetKeys = remember { mutableStateMapOf<String, Int>() }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                NavGraph(
                    navController = navController,
                    scrollResetKeys = scrollResetKeys,
                    modifier = Modifier.fillMaxSize()
                )
                if (showBottomBar) {
                    GymBottomBar(
                        currentRoute = currentRoute,
                        onNavigate = { screen ->
                            scrollResetKeys[screen.route] = (scrollResetKeys[screen.route] ?: 0) + 1
                            navController.navigate(screen.route) {
                                popUpTo(Screen.Dashboard.route) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
    }
}
