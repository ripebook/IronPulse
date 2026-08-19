package com.example.gym.domain.repository

import com.example.gym.domain.model.ActiveWorkoutSnapshot
import kotlinx.coroutines.flow.StateFlow

interface ActiveWorkoutRepository {
    fun observe(): StateFlow<ActiveWorkoutSnapshot?>
    fun observeLastError(): StateFlow<RepositoryError?>
    suspend fun create(snapshot: ActiveWorkoutSnapshot, replaceExisting: Boolean = false): RepositoryResult<ActiveWorkoutSnapshot>
    suspend fun update(
        sessionId: String,
        transform: (ActiveWorkoutSnapshot) -> ActiveWorkoutSnapshot
    ): RepositoryResult<ActiveWorkoutSnapshot>
    suspend fun complete(sessionId: String): RepositoryResult<Unit>
    suspend fun discard(sessionId: String): RepositoryResult<Unit>
}
