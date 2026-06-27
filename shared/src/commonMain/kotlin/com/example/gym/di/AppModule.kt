package com.example.gym.di

import com.example.gym.data.repository.RoutineRepositoryImpl
import com.example.gym.data.repository.WorkoutRepositoryImpl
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
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {

    single<RoutineRepository> { RoutineRepositoryImpl() }
    single<WorkoutRepository> { WorkoutRepositoryImpl() }

    viewModel { DashboardViewModel(get(), get()) }
    viewModel { StrengthWorkoutViewModel(get(), get()) }
    viewModel { CardioViewModel(get(), get()) }
    viewModel { CalendarViewModel(get()) }
    viewModel { SettingsViewModel(get(), get()) }
    viewModel { CreateEditRoutineViewModel(get()) }
    viewModel { CreateEditCardioViewModel(get()) }
    viewModel { StrengthSelectionViewModel(get()) }
}
