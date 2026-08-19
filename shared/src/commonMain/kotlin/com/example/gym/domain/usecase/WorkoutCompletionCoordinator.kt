package com.example.gym.domain.usecase

import com.example.gym.core.util.currentTimeMillis
import com.example.gym.domain.model.ActiveWorkoutSnapshot
import com.example.gym.domain.model.toWorkoutSession
import com.example.gym.domain.model.withCompletionTime
import com.example.gym.domain.repository.ActiveWorkoutRepository
import com.example.gym.domain.repository.RepositoryResult
import com.example.gym.domain.repository.WorkoutRepository

class WorkoutCompletionCoordinator(
    private val activeWorkoutRepository: ActiveWorkoutRepository,
    private val workoutRepository: WorkoutRepository
) {
    suspend fun complete(snapshot: ActiveWorkoutSnapshot): RepositoryResult<Unit> {
        val completionResult = activeWorkoutRepository.update(snapshot.sessionId) {
            it.withCompletionTime(snapshot.completedAtMillis ?: currentTimeMillis())
        }
        val completedSnapshot = when (completionResult) {
            is RepositoryResult.Success -> completionResult.value
            is RepositoryResult.Failure -> return completionResult
        }
        val historyResult = workoutRepository.saveWorkoutSession(
            completedSnapshot.toWorkoutSession(currentTimeMillis())
        )
        if (historyResult is RepositoryResult.Failure) return historyResult
        return activeWorkoutRepository.complete(completedSnapshot.sessionId)
    }
}
