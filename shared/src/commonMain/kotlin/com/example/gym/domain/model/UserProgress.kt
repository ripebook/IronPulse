package com.example.gym.domain.model

data class UserProgress(
    val totalWorkouts: Int = 0,
    val currentStreak: Int = 0,
    val isStreakActiveToday: Boolean = false,
    val thisWeekWorkouts: Int = 0,
    val thisMonthWorkouts: Int = 0,
    val favoriteRoutine: String? = null
)
