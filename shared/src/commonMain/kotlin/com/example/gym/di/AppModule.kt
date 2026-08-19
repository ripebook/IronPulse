package com.example.gym.di

import com.example.gym.data.repository.RoutineRepositoryImpl
import com.example.gym.data.repository.WorkoutRepositoryImpl
import com.example.gym.data.repository.ActiveWorkoutRepositoryImpl
import com.example.gym.domain.repository.ActiveWorkoutRepository
import com.example.gym.domain.repository.RoutineRepository
import com.example.gym.domain.repository.WorkoutRepository
import com.example.gym.feature.calendar.CalendarViewModel
import com.example.gym.feature.cardio.CardioViewModel
import com.example.gym.feature.dashboard.DashboardViewModel
import com.example.gym.feature.settings.SettingsViewModel
import com.example.gym.feature.settings.CreateEditRoutineViewModel
import com.example.gym.feature.settings.CreateEditCardioViewModel
import com.example.gym.feature.strength.StrengthWorkoutViewModel
import com.example.gym.feature.strength.StrengthSelectionViewModel
import com.example.gym.domain.timer.PlatformWorkoutTimerController
import com.example.gym.domain.timer.WorkoutTimerController
import com.example.gym.domain.usecase.WorkoutCompletionCoordinator
import org.koin.core.context.startKoin
import org.koin.mp.KoinPlatform
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {

    single<RoutineRepository> { RoutineRepositoryImpl() }
    single<WorkoutRepository> { WorkoutRepositoryImpl() }
    single<ActiveWorkoutRepository> { ActiveWorkoutRepositoryImpl() }
    single<WorkoutTimerController> { PlatformWorkoutTimerController(get(), get()) }
    single { WorkoutCompletionCoordinator(get(), get()) }

    viewModel { DashboardViewModel(get(), get(), get(), get()) }
    viewModel { StrengthWorkoutViewModel(get(), get(), get(), get(), get()) }
    viewModel { CardioViewModel(get(), get(), get(), get(), get()) }
    viewModel { CalendarViewModel(get()) }
    viewModel { SettingsViewModel(get(), get()) }
    viewModel { CreateEditRoutineViewModel(get()) }
    viewModel { CreateEditCardioViewModel(get()) }
    viewModel { StrengthSelectionViewModel(get()) }
}

fun initKoin() {
    if (KoinPlatform.getKoinOrNull() == null) {
        startKoin { modules(appModule) }
    }
}
