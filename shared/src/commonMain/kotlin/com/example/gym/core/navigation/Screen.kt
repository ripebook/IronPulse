package com.example.gym.core.navigation

sealed class Screen(val route: String) {

    data object Dashboard : Screen("dashboard")
    data object Calendar : Screen("calendar")
    data object Settings : Screen("settings")

    data object StrengthSelection : Screen("strength/selection")
    data object StrengthWorkout : Screen("strength/{routineId}") {
        fun createRoute(routineId: String) = "strength/$routineId"
    }

    data object CardioSelection : Screen("cardio/selection")
    data object CardioWorkout : Screen("cardio/{routineId}") {
        fun createRoute(routineId: String) = "cardio/$routineId"
    }

    data object CreateRoutine : Screen("settings/routine/create")
    data object EditRoutine : Screen("settings/routine/{routineId}") {
        fun createRoute(routineId: String) = "settings/routine/$routineId"
    }

    data object CreateCardioRoutine : Screen("settings/cardio/create")
    data object EditCardioRoutine : Screen("settings/cardio/{routineId}") {
        fun createRoute(routineId: String) = "settings/cardio/$routineId"
    }

    data object ExportImport : Screen("settings/export-import")
}
