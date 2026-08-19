package com.example.gym.domain.timer

import com.example.gym.domain.model.TimerSequence
import com.example.gym.domain.model.TimerState
import com.example.gym.domain.repository.ActiveWorkoutRepository
import com.example.gym.domain.repository.RepositoryResult
import com.example.gym.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.Flow

interface WorkoutTimerController {
    val state: Flow<TimerState?>
    suspend fun startSequence(sessionId: String, sequence: TimerSequence): RepositoryResult<Unit>
    suspend fun pause(sessionId: String): RepositoryResult<Unit>
    suspend fun resume(sessionId: String): RepositoryResult<Unit>
    suspend fun addTime(sessionId: String, seconds: Int): RepositoryResult<Unit>
    suspend fun skipPhase(sessionId: String): RepositoryResult<Unit>
    suspend fun cancel(sessionId: String): RepositoryResult<Unit>
    fun restore(sessionId: String)
}

expect class PlatformWorkoutTimerController(
    activeWorkoutRepository: ActiveWorkoutRepository,
    workoutRepository: WorkoutRepository
) : WorkoutTimerController
