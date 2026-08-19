package com.example.gym.domain.repository

import com.example.gym.domain.model.UserProgress
import com.example.gym.domain.model.WorkoutSession
import kotlinx.coroutines.flow.Flow

interface WorkoutRepository {
    fun getWorkoutHistory(): Flow<List<WorkoutSession>>
    fun getWorkoutsByDate(dateEpochMillis: Long): Flow<List<WorkoutSession>>
    fun getWorkoutDays(): Flow<Set<Long>>
    fun getUserProgress(): Flow<UserProgress>
    fun getLastError(): Flow<RepositoryError?>
    suspend fun saveWorkoutSession(session: WorkoutSession): RepositoryResult<Unit>
    fun getUserName(): Flow<String>
    suspend fun updateUserName(name: String)
    fun getShowBodyHighlight(): Flow<Boolean>
    suspend fun setShowBodyHighlight(enabled: Boolean)
    fun getAppLanguage(): Flow<String>
    suspend fun updateAppLanguage(lang: String)
    suspend fun clearAllData()
}
